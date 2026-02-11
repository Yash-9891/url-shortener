package com.urlshortener.urlservice.application.service;

import com.urlshortener.common.domain.UrlMapping;
import com.urlshortener.common.event.UrlCreatedEvent;
import com.urlshortener.common.exception.AliasAlreadyExistsException;
import com.urlshortener.common.exception.InvalidUrlException;
import com.urlshortener.common.id.DistributedIdGenerator;
import com.urlshortener.urlservice.application.port.in.CreateUrlUseCase;
import com.urlshortener.urlservice.application.port.in.GetUrlUseCase;
import com.urlshortener.urlservice.application.port.in.ManageUrlUseCase;
import com.urlshortener.urlservice.application.port.out.EventPublisherPort;
import com.urlshortener.urlservice.application.port.out.UrlCachePort;
import com.urlshortener.urlservice.application.port.out.UrlRepository;

import org.apache.commons.validator.routines.UrlValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Core URL service implementing all URL-related use cases.
 * This is the application service layer in hexagonal architecture.
 */
@Service
public class UrlService implements CreateUrlUseCase, GetUrlUseCase, ManageUrlUseCase {
    
    private static final Logger log = LoggerFactory.getLogger(UrlService.class);
    
    // Custom alias validation pattern: alphanumeric, hyphens, underscores
    private static final Pattern ALIAS_PATTERN = Pattern.compile("^[a-zA-Z0-9-_]{3,20}$");
    private static final int DEFAULT_SHORT_CODE_LENGTH = 7;
    private static final Duration DEFAULT_CACHE_TTL = Duration.ofHours(24);
    
    private final UrlRepository urlRepository;
    private final UrlCachePort urlCache;
    private final EventPublisherPort eventPublisher;
    private final DistributedIdGenerator idGenerator;
    private final UrlValidator urlValidator;
    
    public UrlService(
            UrlRepository urlRepository,
            UrlCachePort urlCache,
            EventPublisherPort eventPublisher,
            DistributedIdGenerator idGenerator) {
        this.urlRepository = urlRepository;
        this.urlCache = urlCache;
        this.eventPublisher = eventPublisher;
        this.idGenerator = idGenerator;
        this.urlValidator = new UrlValidator(new String[]{"http", "https"});
    }
    
    @Override
    @Transactional
    public UrlMapping createUrl(CreateUrlCommand command) {
        log.info("Creating URL for: {}", maskUrl(command.originalUrl()));
        
        // Validate original URL
        validateOriginalUrl(command.originalUrl());
        
        // Determine short code
        String shortCode;
        if (command.hasCustomAlias()) {
            shortCode = validateAndReserveAlias(command.customAlias());
        } else {
            shortCode = generateUniqueShortCode();
        }
        
        // Build URL mapping
        UrlMapping urlMapping = UrlMapping.builder()
            .shortCode(shortCode)
            .originalUrl(command.originalUrl())
            .userId(command.userId())
            .createdAt(Instant.now())
            .expiresAt(command.expiresAt())
            .isActive(true)
            .isCustomAlias(command.hasCustomAlias())
            .brandedDomain(command.brandedDomain())
            .geoTargets(command.geoTargets())
            .deviceTargets(command.deviceTargets())
            .metadata(command.metadata())
            .build();
        
        // Persist to database
        UrlMapping saved = urlRepository.save(urlMapping);
        
        // Cache the mapping
        Duration cacheTtl = calculateCacheTtl(saved);
        urlCache.put(shortCode, saved, cacheTtl);
        
        // Publish creation event
        publishCreationEvent(saved);
        
        log.info("Created short URL: {} -> {}", shortCode, maskUrl(command.originalUrl()));
        return saved;
    }
    
    @Override
    public Optional<UrlMapping> getUrl(String shortCode) {
        // Try cache first
        Optional<UrlMapping> cached = urlCache.get(shortCode);
        if (cached.isPresent()) {
            log.debug("Cache hit for: {}", shortCode);
            return cached;
        }
        
        // Fallback to database
        log.debug("Cache miss for: {}, fetching from database", shortCode);
        Optional<UrlMapping> fromDb = urlRepository.findByShortCode(shortCode);
        
        // Populate cache on miss
        fromDb.ifPresent(mapping -> {
            Duration ttl = calculateCacheTtl(mapping);
            urlCache.put(shortCode, mapping, ttl);
        });
        
        return fromDb;
    }
    
    @Override
    public Optional<UrlMapping> getAccessibleUrl(String shortCode) {
        return getUrl(shortCode).filter(UrlMapping::isAccessible);
    }
    
    @Override
    public boolean exists(String shortCode) {
        return urlCache.exists(shortCode) || urlRepository.existsByShortCode(shortCode);
    }
    
    @Override
    public boolean isAliasAvailable(String alias) {
        if (!ALIAS_PATTERN.matcher(alias).matches()) {
            return false; // Invalid format
        }
        return !exists(alias);
    }
    
    @Override
    public java.util.List<UrlMapping> getUrlsByUser(String userId) {
        if (userId == null || userId.isBlank()) {
            return java.util.Collections.emptyList();
        }
        return urlRepository.findByUserId(userId, 100, 0); // Limit to 100 most recent
    }
    
    @Override
    @Transactional
    public void deactivateUrl(String shortCode, String userId) {
        log.info("Deactivating URL: {} by user: {}", shortCode, userId);
        urlRepository.updateActiveStatus(shortCode, false);
        urlCache.invalidate(shortCode);
    }
    
    @Override
    @Transactional
    public void reactivateUrl(String shortCode, String userId) {
        log.info("Reactivating URL: {} by user: {}", shortCode, userId);
        urlRepository.updateActiveStatus(shortCode, true);
        urlCache.invalidate(shortCode);
    }
    
    @Override
    @Transactional
    public void updateExpiration(String shortCode, String userId, Instant newExpiry) {
        log.info("Updating expiration for: {} to: {}", shortCode, newExpiry);
        // This would require a more complex update - simplified for now
        urlCache.invalidate(shortCode);
    }
    
    @Override
    @Transactional
    public void deleteUrl(String shortCode, String userId) {
        log.info("Deleting URL: {} by user: {}", shortCode, userId);
        deactivateUrl(shortCode, userId); // Soft delete
    }
    
    // Private helper methods
    
    private void validateOriginalUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new InvalidUrlException("URL cannot be null or blank");
        }
        if (url.length() > 2048) {
            throw new InvalidUrlException(url, "URL exceeds maximum length of 2048 characters");
        }
        if (!urlValidator.isValid(url)) {
            throw new InvalidUrlException(url, "Invalid URL format");
        }
    }
    
    private String validateAndReserveAlias(String alias) {
        if (!ALIAS_PATTERN.matcher(alias).matches()) {
            throw new InvalidUrlException(alias, "Invalid alias format. Use 3-20 alphanumeric characters, hyphens, or underscores");
        }
        if (exists(alias)) {
            throw new AliasAlreadyExistsException(alias);
        }
        return alias;
    }
    
    private String generateUniqueShortCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String code = idGenerator.generateShortCode(DEFAULT_SHORT_CODE_LENGTH);
            if (!exists(code)) {
                return code;
            }
            log.warn("Short code collision on attempt {}: {}", attempt + 1, code);
        }
        // Fallback to longer code
        return idGenerator.generateShortCode(DEFAULT_SHORT_CODE_LENGTH + 1);
    }
    
    private Duration calculateCacheTtl(UrlMapping mapping) {
        if (mapping.expiresAt() == null) {
            return DEFAULT_CACHE_TTL;
        }
        Duration untilExpiry = Duration.between(Instant.now(), mapping.expiresAt());
        if (untilExpiry.isNegative()) {
            return Duration.ZERO;
        }
        // Cache for min(24h, time until expiry) + jitter
        Duration baseTtl = untilExpiry.compareTo(DEFAULT_CACHE_TTL) < 0 ? untilExpiry : DEFAULT_CACHE_TTL;
        long jitterMs = (long) (Math.random() * 600_000); // 0-10 min jitter
        return baseTtl.plusMillis(jitterMs);
    }
    
    private void publishCreationEvent(UrlMapping mapping) {
        UrlCreatedEvent event = UrlCreatedEvent.builder()
            .shortCode(mapping.shortCode())
            .originalUrl(mapping.originalUrl())
            .userId(mapping.userId())
            .isCustomAlias(mapping.isCustomAlias())
            .brandedDomain(mapping.brandedDomain())
            .expiresAt(mapping.expiresAt())
            .metadata(mapping.metadata())
            .build();
        
        eventPublisher.publish(event);
    }
    
    private String maskUrl(String url) {
        if (url == null || url.length() <= 30) {
            return url;
        }
        return url.substring(0, 30) + "...";
    }
}
