package com.campushub.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRateLimitStoreTest {

    @Test
    void shouldRejectRequestsAfterBucketCapacityIsConsumed() {
        RateLimitProperties properties = new RateLimitProperties();
        InMemoryRateLimitStore store = new InMemoryRateLimitStore(properties);
        RateLimitPolicy policy = new RateLimitPolicy("test", 1, Duration.ofMinutes(1));

        RateLimitResult first = store.consume("test:anon:127.0.0.1", policy);
        RateLimitResult second = store.consume("test:anon:127.0.0.1", policy);

        assertThat(first.allowed()).isTrue();
        assertThat(first.remaining()).isZero();
        assertThat(second.allowed()).isFalse();
        assertThat(second.retryAfterSeconds()).isPositive();
    }

    @Test
    void shouldKeepAuthenticatedAndAnonymousBucketsSeparate() {
        RateLimitProperties properties = new RateLimitProperties();
        InMemoryRateLimitStore store = new InMemoryRateLimitStore(properties);
        RateLimitPolicy policy = new RateLimitPolicy("test", 1, Duration.ofMinutes(1));

        assertThat(store.consume("test:anon:127.0.0.1", policy).allowed()).isTrue();
        assertThat(store.consume("test:user:student@example.com", policy).allowed()).isTrue();
        assertThat(store.consume("test:anon:127.0.0.1", policy).allowed()).isFalse();
    }
}
