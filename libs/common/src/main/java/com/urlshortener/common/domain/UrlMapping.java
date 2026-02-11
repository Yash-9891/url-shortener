package com.urlshortener.common.domain;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Core domain model representing a shortened URL.
 * Immutable value object following DDD principles.
 */
public record UrlMapping(
    String shortCode,
    String originalUrl,
    String userId,
    Instant createdAt,
    Instant expiresAt,
    boolean isActive,
    boolean isCustomAlias,
    String brandedDomain,
    Map<String, String> geoTargets,
    Map<String, String> deviceTargets,
    Map<String, String> metadata
) {
    public UrlMapping {
        Objects.requireNonNull(shortCode, "shortCode cannot be null");
        Objects.requireNonNull(originalUrl, "originalUrl cannot be null");
        Objects.requireNonNull(createdAt, "createdAt cannot be null");
        
        if (shortCode.isBlank()) {
            throw new IllegalArgumentException("shortCode cannot be blank");
        }
        if (originalUrl.isBlank()) {
            throw new IllegalArgumentException("originalUrl cannot be blank");
        }
        if (originalUrl.length() > 2048) {
            throw new IllegalArgumentException("originalUrl exceeds maximum length of 2048");
        }
        
        // Ensure immutable copies
        geoTargets = geoTargets != null ? Map.copyOf(geoTargets) : Map.of();
        deviceTargets = deviceTargets != null ? Map.copyOf(deviceTargets) : Map.of();
        metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
    }
    
    /**
     * Check if URL has expired.
     */
    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }
    
    /**
     * Check if URL is accessible (active and not expired).
     */
    public boolean isAccessible() {
        return isActive && !isExpired();
    }
    
    /**
     * Get target URL based on geo location.
     */
    public String getTargetUrl(String countryCode) {
        if (countryCode != null && geoTargets.containsKey(countryCode)) {
            return geoTargets.get(countryCode);
        }
        return originalUrl;
    }
    
    /**
     * Get target URL based on device type.
     */
    public String getTargetUrlForDevice(String deviceType) {
        if (deviceType != null && deviceTargets.containsKey(deviceType)) {
            return deviceTargets.get(deviceType);
        }
        return originalUrl;
    }
    
    /**
     * Builder for creating UrlMapping instances.
     */
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private String shortCode;
        private String originalUrl;
        private String userId;
        private Instant createdAt = Instant.now();
        private Instant expiresAt;
        private boolean isActive = true;
        private boolean isCustomAlias = false;
        private String brandedDomain;
        private Map<String, String> geoTargets = Map.of();
        private Map<String, String> deviceTargets = Map.of();
        private Map<String, String> metadata = Map.of();
        
        public Builder shortCode(String shortCode) {
            this.shortCode = shortCode;
            return this;
        }
        
        public Builder originalUrl(String originalUrl) {
            this.originalUrl = originalUrl;
            return this;
        }
        
        public Builder userId(String userId) {
            this.userId = userId;
            return this;
        }
        
        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        
        public Builder expiresAt(Instant expiresAt) {
            this.expiresAt = expiresAt;
            return this;
        }
        
        public Builder isActive(boolean isActive) {
            this.isActive = isActive;
            return this;
        }
        
        public Builder isCustomAlias(boolean isCustomAlias) {
            this.isCustomAlias = isCustomAlias;
            return this;
        }
        
        public Builder brandedDomain(String brandedDomain) {
            this.brandedDomain = brandedDomain;
            return this;
        }
        
        public Builder geoTargets(Map<String, String> geoTargets) {
            this.geoTargets = geoTargets;
            return this;
        }
        
        public Builder deviceTargets(Map<String, String> deviceTargets) {
            this.deviceTargets = deviceTargets;
            return this;
        }
        
        public Builder metadata(Map<String, String> metadata) {
            this.metadata = metadata;
            return this;
        }
        
        public UrlMapping build() {
            return new UrlMapping(
                shortCode, originalUrl, userId, createdAt, expiresAt,
                isActive, isCustomAlias, brandedDomain,
                geoTargets, deviceTargets, metadata
            );
        }
    }
}
