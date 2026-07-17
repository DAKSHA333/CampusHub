package com.campushub.ratelimit;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bounded local fallback used when Redis is unavailable.
 */
@Component
public class InMemoryRateLimitStore {

    private final RateLimitProperties properties;
    private final Clock clock;
    private final Map<String, Counter> counters = new LinkedHashMap<>(128, 0.75f, true);

    @Autowired
    public InMemoryRateLimitStore(RateLimitProperties properties) {
        this(properties, Clock.systemUTC());
    }

    InMemoryRateLimitStore(RateLimitProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public synchronized RateLimitResult consume(String key, RateLimitPolicy policy) {
        long now = clock.millis();
        long windowMillis = policy.window().toMillis();
        long windowStart = now - (now % windowMillis);
        Counter counter = counters.get(key);
        if (counter == null || counter.windowStart != windowStart) {
            evictIfNeeded();
            counter = new Counter(windowStart, 0);
            counters.put(key, counter);
        }
        counter.count++;
        long retryAfter = Math.max(1, ((windowStart + windowMillis) - now + 999) / 1000);
        long remaining = Math.max(0, policy.capacity() - counter.count);
        return new RateLimitResult(counter.count <= policy.capacity(), retryAfter, remaining);
    }

    private void evictIfNeeded() {
        while (counters.size() >= Math.max(1, properties.getFallbackMaxBuckets())) {
            String eldest = counters.keySet().iterator().next();
            counters.remove(eldest);
        }
    }

    private static class Counter {
        private final long windowStart;
        private int count;

        private Counter(long windowStart, int count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }
}
