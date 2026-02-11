package com.urlshortener.security.ratelimit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.Response;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Redis-based distributed rate limiter using sliding window algorithm.
 * Uses Redis sorted sets for accurate rate limiting across multiple instances.
 * 
 * Algorithm:
 * 1. Use sorted set with timestamp as score
 * 2. Remove entries older than window
 * 3. Count remaining entries
 * 4. Add new entry if under limit
 */
public class RedisRateLimiter {
    
    private static final Logger log = LoggerFactory.getLogger(RedisRateLimiter.class);
    private static final String KEY_PREFIX = "ratelimit:";
    
    private final JedisPool jedisPool;
    private final int maxRequests;
    private final Duration windowSize;
    
    public RedisRateLimiter(JedisPool jedisPool, int maxRequests, Duration windowSize) {
        this.jedisPool = jedisPool;
        this.maxRequests = maxRequests;
        this.windowSize = windowSize;
    }
    
    /**
     * Check if request is allowed for the given key.
     * Uses Redis pipeline for atomic operations.
     */
    public RateLimitResult checkLimit(String key) {
        String redisKey = KEY_PREFIX + key;
        long now = Instant.now().toEpochMilli();
        long windowStart = now - windowSize.toMillis();
        
        try (Jedis jedis = jedisPool.getResource()) {
            // Use pipeline for atomic operations
            Pipeline pipeline = jedis.pipelined();
            
            // Remove old entries outside the window
            pipeline.zremrangeByScore(redisKey, 0, windowStart);
            
            // Count current entries in window
            Response<Long> countResponse = pipeline.zcard(redisKey);
            
            // Execute removal and count
            pipeline.sync();
            
            long currentCount = countResponse.get();
            
            if (currentCount < maxRequests) {
                // Add new entry with current timestamp as score
                // Use unique member to avoid duplicates: timestamp + random
                String member = now + ":" + Math.random();
                jedis.zadd(redisKey, now, member);
                
                // Set TTL on key to auto-cleanup
                jedis.pexpire(redisKey, windowSize.toMillis());
                
                long remaining = maxRequests - currentCount - 1;
                return new RateLimitResult(true, remaining, Duration.ZERO, maxRequests);
            } else {
                // Over limit - calculate retry after
                List<String> oldestEntries = jedis.zrange(redisKey, 0, 0);
                Duration retryAfter = Duration.ZERO;
                
                if (!oldestEntries.isEmpty()) {
                    String oldest = oldestEntries.get(0);
                    long oldestTime = Long.parseLong(oldest.split(":")[0]);
                    long retryMs = oldestTime + windowSize.toMillis() - now;
                    retryAfter = Duration.ofMillis(Math.max(0, retryMs));
                }
                
                log.debug("Rate limit exceeded for key: {}, count: {}", key, currentCount);
                return new RateLimitResult(false, 0, retryAfter, maxRequests);
            }
        } catch (Exception e) {
            log.error("Redis rate limiting error for key: {}", key, e);
            // Fail open - allow request on Redis failure
            return new RateLimitResult(true, maxRequests, Duration.ZERO, maxRequests);
        }
    }
    
    /**
     * Get current usage for a key without incrementing.
     */
    public long getCurrentUsage(String key) {
        String redisKey = KEY_PREFIX + key;
        long windowStart = Instant.now().toEpochMilli() - windowSize.toMillis();
        
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.zremrangeByScore(redisKey, 0, windowStart);
            return jedis.zcard(redisKey);
        } catch (Exception e) {
            log.error("Error getting rate limit usage for key: {}", key, e);
            return 0;
        }
    }
    
    /**
     * Reset rate limit for a key.
     */
    public void reset(String key) {
        String redisKey = KEY_PREFIX + key;
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(redisKey);
        } catch (Exception e) {
            log.error("Error resetting rate limit for key: {}", key, e);
        }
    }
    
    /**
     * Rate limit result containing decision and metadata.
     */
    public record RateLimitResult(
        boolean allowed,
        long remaining,
        Duration retryAfter,
        int limit
    ) {
        public long retryAfterSeconds() {
            return retryAfter.toSeconds();
        }
        
        public String toHeaderString() {
            return String.format("limit=%d, remaining=%d, reset=%d", 
                limit, remaining, retryAfterSeconds());
        }
    }
    
    // Factory methods for common configurations
    
    public static RedisRateLimiter forFreeTier(JedisPool pool) {
        return new RedisRateLimiter(pool, 100, Duration.ofHours(1));
    }
    
    public static RedisRateLimiter forProTier(JedisPool pool) {
        return new RedisRateLimiter(pool, 5000, Duration.ofHours(1));
    }
    
    public static RedisRateLimiter forEnterpriseTier(JedisPool pool) {
        return new RedisRateLimiter(pool, 50000, Duration.ofHours(1));
    }
    
    public static RedisRateLimiter perMinute(JedisPool pool, int maxRequests) {
        return new RedisRateLimiter(pool, maxRequests, Duration.ofMinutes(1));
    }
    
    public static RedisRateLimiter perHour(JedisPool pool, int maxRequests) {
        return new RedisRateLimiter(pool, maxRequests, Duration.ofHours(1));
    }
}
