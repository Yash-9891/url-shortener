package com.urlshortener.redirectservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.urlshortener.common.event.UrlClickedEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for publishing click events to Kafka.
 * Uses fire-and-forget pattern to minimize redirect latency.
 */
@Service
public class ClickEventService {
    
    private static final Logger log = LoggerFactory.getLogger(ClickEventService.class);
    
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    
    @Value("${kafka.topics.click-events:click-events}")
    private String clickEventsTopic;
    
    public ClickEventService(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }
    
    /**
     * Publish click event asynchronously.
     * Fire-and-forget to avoid blocking redirect.
     */
    public void publishClick(UrlClickedEvent event) {
        try {
            String key = event.shortCode();
            String value = objectMapper.writeValueAsString(event);
            
            kafkaTemplate.send(clickEventsTopic, key, value)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("Failed to publish click event for {}: {}", 
                            event.shortCode(), ex.getMessage());
                    } else {
                        log.trace("Published click event for {} to partition {} offset {}",
                            event.shortCode(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                    }
                });
                
        } catch (Exception e) {
            log.warn("Failed to serialize click event for {}: {}", 
                event.shortCode(), e.getMessage());
        }
    }
}
