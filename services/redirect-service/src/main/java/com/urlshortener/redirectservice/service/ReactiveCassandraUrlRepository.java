package com.urlshortener.redirectservice.service;

import com.urlshortener.common.domain.UrlMapping;

import org.springframework.data.cassandra.core.ReactiveCassandraOperations;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

/**
 * Reactive Cassandra repository for URL lookups.
 */
@Repository
public class ReactiveCassandraUrlRepository {
    
    private final ReactiveCassandraOperations cassandraOperations;
    
    public ReactiveCassandraUrlRepository(ReactiveCassandraOperations cassandraOperations) {
        this.cassandraOperations = cassandraOperations;
    }
    
    /**
     * Find URL by short code.
     */
    public Mono<UrlMapping> findByShortCode(String shortCode) {
        return cassandraOperations.selectOneById(shortCode, UrlEntity.class)
            .map(UrlEntity::toDomain);
    }
    
    // Inner entity class for Cassandra mapping
    @org.springframework.data.cassandra.core.mapping.Table("urls")
    static class UrlEntity {
        @org.springframework.data.cassandra.core.mapping.PrimaryKey("short_code")
        private String shortCode;
        
        @org.springframework.data.cassandra.core.mapping.Column("original_url")
        private String originalUrl;
        
        @org.springframework.data.cassandra.core.mapping.Column("user_id")
        private String userId;
        
        @org.springframework.data.cassandra.core.mapping.Column("created_at")
        private java.time.Instant createdAt;
        
        @org.springframework.data.cassandra.core.mapping.Column("expires_at")
        private java.time.Instant expiresAt;
        
        @org.springframework.data.cassandra.core.mapping.Column("is_active")
        private boolean isActive;
        
        @org.springframework.data.cassandra.core.mapping.Column("is_custom_alias")
        private boolean isCustomAlias;
        
        @org.springframework.data.cassandra.core.mapping.Column("branded_domain")
        private String brandedDomain;
        
        @org.springframework.data.cassandra.core.mapping.Column("geo_targets")
        private java.util.Map<String, String> geoTargets;
        
        @org.springframework.data.cassandra.core.mapping.Column("device_targets")
        private java.util.Map<String, String> deviceTargets;
        
        @org.springframework.data.cassandra.core.mapping.Column("metadata")
        private java.util.Map<String, String> metadata;
        
        public UrlMapping toDomain() {
            return UrlMapping.builder()
                .shortCode(shortCode)
                .originalUrl(originalUrl)
                .userId(userId)
                .createdAt(createdAt)
                .expiresAt(expiresAt)
                .isActive(isActive)
                .isCustomAlias(isCustomAlias)
                .brandedDomain(brandedDomain)
                .geoTargets(geoTargets != null ? geoTargets : java.util.Map.of())
                .deviceTargets(deviceTargets != null ? deviceTargets : java.util.Map.of())
                .metadata(metadata != null ? metadata : java.util.Map.of())
                .build();
        }
        
        // Getters and setters for Cassandra
        public String getShortCode() { return shortCode; }
        public void setShortCode(String shortCode) { this.shortCode = shortCode; }
        public String getOriginalUrl() { return originalUrl; }
        public void setOriginalUrl(String originalUrl) { this.originalUrl = originalUrl; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public java.time.Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }
        public java.time.Instant getExpiresAt() { return expiresAt; }
        public void setExpiresAt(java.time.Instant expiresAt) { this.expiresAt = expiresAt; }
        public boolean isActive() { return isActive; }
        public void setActive(boolean active) { isActive = active; }
        public boolean isCustomAlias() { return isCustomAlias; }
        public void setCustomAlias(boolean customAlias) { isCustomAlias = customAlias; }
        public String getBrandedDomain() { return brandedDomain; }
        public void setBrandedDomain(String brandedDomain) { this.brandedDomain = brandedDomain; }
        public java.util.Map<String, String> getGeoTargets() { return geoTargets; }
        public void setGeoTargets(java.util.Map<String, String> geoTargets) { this.geoTargets = geoTargets; }
        public java.util.Map<String, String> getDeviceTargets() { return deviceTargets; }
        public void setDeviceTargets(java.util.Map<String, String> deviceTargets) { this.deviceTargets = deviceTargets; }
        public java.util.Map<String, String> getMetadata() { return metadata; }
        public void setMetadata(java.util.Map<String, String> metadata) { this.metadata = metadata; }
    }
}
