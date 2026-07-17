package com.campushub.ratelimit;

import java.time.Duration;

/**
 * A named request limit.
 */
public record RateLimitPolicy(String name, int capacity, Duration window) {
}
