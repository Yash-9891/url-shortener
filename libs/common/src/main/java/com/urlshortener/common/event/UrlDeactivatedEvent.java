package com.urlshortener.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Event emitted when a URL is deactivated by user or system.
 */
public record UrlDeactivatedEvent(
    UUID eventId,
    Instant timestamp,
    String aggregateId,
    String shortCode,
    String userId,
    String reason
) implements DomainEvent {
    
    public UrlDeactivatedEvent {
        if (eventId == null) eventId = UUID.randomUUID();
        if (timestamp == null) timestamp = Instant.now();
        if (aggregateId == null) aggregateId = shortCode;
    }
    
    @Override
    public String eventType() {
        return "URL_DEACTIVATED";
    }
    
    public static UrlDeactivatedEvent of(String shortCode, String userId, String reason) {
        return new UrlDeactivatedEvent(UUID.randomUUID(), Instant.now(), shortCode, shortCode, userId, reason);
    }
}
