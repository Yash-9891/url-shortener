package com.urlshortener.redirectservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Redirect Service Application - High-performance URL redirection.
 * 
 * Uses Spring WebFlux for non-blocking, reactive request handling.
 * Optimized for P95 latency < 10ms with cache-first architecture.
 */
@SpringBootApplication
public class RedirectServiceApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(RedirectServiceApplication.class, args);
    }
}
