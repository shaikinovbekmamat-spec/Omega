package com.example.omega.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA configuration for automatic auditing (createdAt, updatedAt).
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
