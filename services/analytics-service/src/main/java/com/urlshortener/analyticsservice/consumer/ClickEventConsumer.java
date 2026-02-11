package com.urlshortener.analyticsservice.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.urlshortener.analyticsservice.repository.ClickEventRepository;
import com.urlshortener.common.event.UrlClickedEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Kafka consumer for click events.
 * Processes events in batches for better throughput.
 */
@Component
public class ClickEventConsumer {
    
    private static final Logger log = LoggerFactory.getLogger(ClickEventConsumer.class);
    
    private final ObjectMapper objectMapper;
    private final ClickEventRepository clickEventRepository;
    
    public ClickEventConsumer(ObjectMapper objectMapper, ClickEventRepository clickEventRepository) {
        this.objectMapper = objectMapper;
        this.clickEventRepository = clickEventRepository;
    }
    
    /**
     * Consume click events in batches.
     * Uses manual acknowledgment for at-least-once delivery.
     */
    @KafkaListener(
        topics = "${kafka.topics.click-events:click-events}",
        groupId = "${spring.kafka.consumer.group-id:analytics-service}",
        containerFactory = "batchKafkaListenerContainerFactory"
    )
    public void consumeClickEvents(List<String> messages, Acknowledgment ack) {
        log.debug("Received batch of {} click events", messages.size());
        
        try {
            List<UrlClickedEvent> events = messages.stream()
                .map(this::deserializeEvent)
                .filter(event -> event != null)
                .toList();
            
            if (!events.isEmpty()) {
                clickEventRepository.batchInsert(events);
                log.info("Processed {} click events", events.size());
            }
            
            ack.acknowledge();
            
        } catch (Exception e) {
            log.error("Failed to process click events batch", e);
            // Don't acknowledge - events will be redelivered
        }
    }
    
    private UrlClickedEvent deserializeEvent(String json) {
        try {
            return objectMapper.readValue(json, UrlClickedEvent.class);
        } catch (Exception e) {
            log.warn("Failed to deserialize click event: {}", e.getMessage());
            return null;
        }
    }
}
