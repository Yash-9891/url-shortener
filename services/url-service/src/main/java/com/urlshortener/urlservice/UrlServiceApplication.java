package com.urlshortener.urlservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * URL Service Application - Handles URL creation, management, and retrieval.
 * 
 * Core capabilities:
 * - URL shortening with unique code generation
 * - Custom aliases and branded domains
 * - TTL and expiration management
 * - Event publishing for analytics
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
public class UrlServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(UrlServiceApplication.class, args);
    }
}
