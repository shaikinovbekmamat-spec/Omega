package com.example.omega;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for Omega e-commerce platform.
 * Production-ready Spring Boot application with:
 * - Multi-module architecture (catalog, cart, identity, requests, etc.)
 * - PostgreSQL with Flyway migrations
 * - Spring Security with session management
 * - Caching for performance
 * - Async processing for background tasks
 * - Scheduled jobs for cleanup
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
public class OmegaApplication {

    public static void main(String[] args) {
        SpringApplication.run(OmegaApplication.class, args);
    }

}
