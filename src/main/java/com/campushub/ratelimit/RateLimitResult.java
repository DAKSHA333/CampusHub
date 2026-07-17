package com.campushub.ratelimit;

/**
 * Result of consuming one request from a bucket.
 */
public record RateLimitResult(boolean allowed, long retryAfterSeconds, long remaining) {
}
