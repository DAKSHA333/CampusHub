package com.campushub.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * Enables JPA auditing for created and updated timestamps.
 * The configuration is intentionally centralized for the modular monolith.
 */
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "utcDateTimeProvider")
public class AuditingConfig {

    /**
     * Provides a UTC clock for deterministic auditing timestamps.
     *
     * @return UTC clock bean
     */
    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    /**
     * Supplies timestamps for Spring Data auditing annotations.
     *
     * @param utcClock UTC clock bean
     * @return date-time provider bean
     */
    @Bean(name = "utcDateTimeProvider")
    public DateTimeProvider utcDateTimeProvider(Clock utcClock) {
        return () -> Optional.of(Instant.now(utcClock));
    }
}