package com.urlshortener.redirectservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.urlshortener.common.domain.UrlMapping;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Service for looking up URLs with cache-first strategy.
 * Optimized for minimal latency with reactive operations.
 */
@Service
public class UrlLookupService {
    
    private static final Logger log = LoggerFactory.getLogger(UrlLookupService.class);
    private static final String CACHE_PREFIX = "url:";
    private static final Duration L1_TTL = Duration.ofMinutes(5);
    
    private final ReactiveStringRedisTemplate redisTemplate;
    private final ReactiveCassandraUrlRepository cassandraRepository;
    private final ObjectMapper objectMapper;
    
    // L1 in-process cache for ultra-low latency
    private final Cache<String, UrlMapping> localCache;
    
    public UrlLookupService(
            ReactiveStringRedisTemplate redisTemplate,
            ReactiveCassandraUrlRepository cassandraRepository,
            ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.cassandraRepository = cassandraRepository;
        this.objectMapper = objectMapper;
        
        this.localCache = Caffeine.newBuilder()
            .maximumSize(50_000)  // Higher for redirect service
            .expireAfterWrite(L1_TTL)
            .recordStats()
            .build();
    }
    
    /**
     * Look up URL with cache-first strategy.
     * L1 (Caffeine) -> L2 (Redis) -> L3 (Cassandra)
     */
    public Mono<UrlMapping> lookup(String shortCode) {
        // L1: Check local cache first (synchronous, ~1µs)
        UrlMapping local = localCache.getIfPresent(shortCode);
        if (local != null) {
            log.trace("L1 hit: {}", shortCode);
            return Mono.just(local);
        }
        
        // L2: Check Redis (async, ~1-5ms)
        return lookupFromRedis(shortCode)
            .doOnNext(mapping -> {
                log.trace("L2 hit: {}", shortCode);
                localCache.put(shortCode, mapping);
            })
            .switchIfEmpty(
                // L3: Fallback to Cassandra (~5-20ms)
                lookupFromCassandra(shortCode)
                    .doOnNext(mapping -> {
                        log.trace("L3 hit: {}", shortCode);
                        localCache.put(shortCode, mapping);
                        cacheInRedis(shortCode, mapping);
                    })
            );
    }
    
    private Mono<UrlMapping> lookupFromRedis(String shortCode) {
        return redisTemplate.opsForValue()
            .get(CACHE_PREFIX + shortCode)
            .flatMap(json -> {
                try {
                    return Mono.just(objectMapper.readValue(json, UrlMapping.class));
                } catch (Exception e) {
                    log.warn("Failed to deserialize from Redis: {}", shortCode);
                    return Mono.empty();
                }
            })
            .onErrorResume(e -> {
                log.warn("Redis lookup failed for {}: {}", shortCode, e.getMessage());
                return Mono.empty(); // Graceful degradation
            });
    }
    
    private Mono<UrlMapping> lookupFromCassandra(String shortCode) {
        return cassandraRepository.findByShortCode(shortCode)
            .onErrorResume(e -> {
                log.error("Cassandra lookup failed for {}: {}", shortCode, e.getMessage());
                return Mono.empty();
            });
    }
    
    private void cacheInRedis(String shortCode, UrlMapping mapping) {
        try {
            String json = objectMapper.writeValueAsString(mapping);
            redisTemplate.opsForValue()
                .set(CACHE_PREFIX + shortCode, json, Duration.ofHours(24))
                .subscribe(
                    success -> log.trace("Cached in Redis: {}", shortCode),
                    error -> log.warn("Failed to cache in Redis: {}", shortCode)
                );
        } catch (Exception e) {
            log.warn("Failed to serialize for Redis: {}", shortCode);
        }
    }
    
    /**
     * Get cache statistics for monitoring.
     */
    public CacheStats getCacheStats() {
        var stats = localCache.stats();
        return new CacheStats(
            stats.hitCount(),
            stats.missCount(),
            stats.hitRate(),
            localCache.estimatedSize()
        );
    }
    
    public record CacheStats(
        long hits,
        long misses,
        double hitRate,
        long size
    ) {}
}
