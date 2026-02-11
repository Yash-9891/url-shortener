package com.urlshortener.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Event emitted when a URL is clicked/accessed.
 * Contains rich metadata for analytics processing.
 */
public record UrlClickedEvent(
    UUID eventId,
    Instant timestamp,
    String aggregateId,
    String shortCode,
    String originalUrl,
    
    // Geo data
    String countryCode,
    String region,
    String city,
    Double latitude,
    Double longitude,
    
    // Device data
    String deviceType,
    String os,
    String browser,
    boolean isBot,
    
    // Referrer
    String referrerDomain,
    String referrerUrl,
    
    // Request metadata
    String ipHash,
    String userAgent,
    
    // Intelligence
    Float fraudScore,
    boolean isSuspicious
) implements DomainEvent {
    
    public UrlClickedEvent {
        if (eventId == null) eventId = UUID.randomUUID();
        if (timestamp == null) timestamp = Instant.now();
        if (aggregateId == null) aggregateId = shortCode;
    }
    
    @Override
    public String eventType() {
        return "URL_CLICKED";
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
        private String countryCode;
        private String region;
        private String city;
        private Double latitude;
        private Double longitude;
        private String deviceType;
        private String os;
        private String browser;
        private boolean isBot;
        private String referrerDomain;
        private String referrerUrl;
        private String ipHash;
        private String userAgent;
        private Float fraudScore = 0.0f;
        private boolean isSuspicious;
        
        public Builder eventId(UUID eventId) { this.eventId = eventId; return this; }
        public Builder timestamp(Instant timestamp) { this.timestamp = timestamp; return this; }
        public Builder shortCode(String shortCode) { this.shortCode = shortCode; this.aggregateId = shortCode; return this; }
        public Builder originalUrl(String originalUrl) { this.originalUrl = originalUrl; return this; }
        public Builder countryCode(String countryCode) { this.countryCode = countryCode; return this; }
        public Builder region(String region) { this.region = region; return this; }
        public Builder city(String city) { this.city = city; return this; }
        public Builder latitude(Double latitude) { this.latitude = latitude; return this; }
        public Builder longitude(Double longitude) { this.longitude = longitude; return this; }
        public Builder deviceType(String deviceType) { this.deviceType = deviceType; return this; }
        public Builder os(String os) { this.os = os; return this; }
        public Builder browser(String browser) { this.browser = browser; return this; }
        public Builder isBot(boolean isBot) { this.isBot = isBot; return this; }
        public Builder referrerDomain(String referrerDomain) { this.referrerDomain = referrerDomain; return this; }
        public Builder referrerUrl(String referrerUrl) { this.referrerUrl = referrerUrl; return this; }
        public Builder ipHash(String ipHash) { this.ipHash = ipHash; return this; }
        public Builder userAgent(String userAgent) { this.userAgent = userAgent; return this; }
        public Builder fraudScore(Float fraudScore) { this.fraudScore = fraudScore; return this; }
        public Builder isSuspicious(boolean isSuspicious) { this.isSuspicious = isSuspicious; return this; }
        
        public UrlClickedEvent build() {
            return new UrlClickedEvent(eventId, timestamp, aggregateId, shortCode, originalUrl,
                countryCode, region, city, latitude, longitude,
                deviceType, os, browser, isBot,
                referrerDomain, referrerUrl, ipHash, userAgent,
                fraudScore, isSuspicious);
        }
    }
}
