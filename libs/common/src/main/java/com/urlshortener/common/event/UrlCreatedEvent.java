package com.urlshortener.common.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Event emitted when a new URL is created.
 */
public record UrlCreatedEvent(
    UUID eventId,
    Instant timestamp,
    String aggregateId,
    String shortCode,
    String originalUrl,
    String userId,
    boolean isCustomAlias,
    String brandedDomain,
    Instant expiresAt,
    Map<String, String> metadata
) implements DomainEvent {
    
    public UrlCreatedEvent {
        if (eventId == null) eventId = UUID.randomUUID();
        if (timestamp == null) timestamp = Instant.now();
    }
    
    @Override
    public String eventType() {
        return "URL_CREATED";
    }
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private UUID eventId = UUID.randomUUID();
        private Instant timestamp = Instant.now();
        private String aggregateId;
        private String shortCode;
        private String originalUrl;
        private String userId;
        private boolean isCustomAlias;
        private String brandedDomain;
        private Instant expiresAt;
        private Map<String, String> metadata = Map.of();
        
        public Builder eventId(UUID eventId) { this.eventId = eventId; return this; }
        public Builder timestamp(Instant timestamp) { this.timestamp = timestamp; return this; }
        public Builder aggregateId(String aggregateId) { this.aggregateId = aggregateId; return this; }
        public Builder shortCode(String shortCode) { this.shortCode = shortCode; this.aggregateId = shortCode; return this; }
        public Builder originalUrl(String originalUrl) { this.originalUrl = originalUrl; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder isCustomAlias(boolean isCustomAlias) { this.isCustomAlias = isCustomAlias; return this; }
        public Builder brandedDomain(String brandedDomain) { this.brandedDomain = brandedDomain; return this; }
        public Builder expiresAt(Instant expiresAt) { this.expiresAt = expiresAt; return this; }
        public Builder metadata(Map<String, String> metadata) { this.metadata = metadata; return this; }
        
        public UrlCreatedEvent build() {
            return new UrlCreatedEvent(eventId, timestamp, aggregateId, shortCode, 
                originalUrl, userId, isCustomAlias, brandedDomain, expiresAt, metadata);
        }
    }
}
