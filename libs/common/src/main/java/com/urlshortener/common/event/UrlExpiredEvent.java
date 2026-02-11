package com.urlshortener.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Event emitted when a URL expires.
 */
public record UrlExpiredEvent(
    UUID eventId,
    Instant timestamp,
    String aggregateId,
    String shortCode,
    Instant expiresAt
) implements DomainEvent {
    
    public UrlExpiredEvent {
        if (eventId == null) eventId = UUID.randomUUID();
        if (timestamp == null) timestamp = Instant.now();
        if (aggregateId == null) aggregateId = shortCode;
    }
    
    @Override
    public String eventType() {
        return "URL_EXPIRED";
    }
    
    public static UrlExpiredEvent of(String shortCode, Instant expiresAt) {
        return new UrlExpiredEvent(UUID.randomUUID(), Instant.now(), shortCode, shortCode, expiresAt);
    }
}
