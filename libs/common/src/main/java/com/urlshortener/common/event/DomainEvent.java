package com.urlshortener.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base interface for all domain events.
 * Events are immutable and contain metadata for tracing.
 */
public sealed interface DomainEvent permits 
    UrlCreatedEvent, 
    UrlClickedEvent, 
    UrlDeactivatedEvent,
    UrlExpiredEvent {
    
    UUID eventId();
    Instant timestamp();
    String aggregateId();
    String eventType();
}
