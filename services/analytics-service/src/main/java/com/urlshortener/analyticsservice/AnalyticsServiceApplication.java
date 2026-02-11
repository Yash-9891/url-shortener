package com.urlshortener.analyticsservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Analytics Service Application - Processes click events and provides analytics.
 * 
 * Responsibilities:
 * - Consume click events from Kafka
 * - Store events in ClickHouse for fast aggregation
 * - Provide analytics API endpoints
 * - Real-time stats aggregation
 */
@SpringBootApplication
@EnableScheduling
public class AnalyticsServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(AnalyticsServiceApplication.class, args);
    }
}
