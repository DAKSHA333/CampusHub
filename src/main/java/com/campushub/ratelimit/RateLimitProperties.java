package com.campushub.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Configurable rate-limit policies.
 */
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;
    private int fallbackMaxBuckets = 10_000;
    private Map<String, PolicyProperties> policies = defaultPolicies();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getFallbackMaxBuckets() {
        return fallbackMaxBuckets;
    }

    public void setFallbackMaxBuckets(int fallbackMaxBuckets) {
        this.fallbackMaxBuckets = fallbackMaxBuckets;
    }

    public Map<String, PolicyProperties> getPolicies() {
        return policies;
    }

    public void setPolicies(Map<String, PolicyProperties> policies) {
        this.policies = policies;
    }

    public RateLimitPolicy policy(String name) {
        PolicyProperties policy = policies.getOrDefault(name, policies.get("default"));
        return new RateLimitPolicy(name, policy.getCapacity(), policy.getWindow());
    }

    private Map<String, PolicyProperties> defaultPolicies() {
        Map<String, PolicyProperties> defaults = new HashMap<>();
        defaults.put("default", new PolicyProperties(120, Duration.ofMinutes(1)));
        defaults.put("auth", new PolicyProperties(10, Duration.ofMinutes(1)));
        defaults.put("write", new PolicyProperties(30, Duration.ofMinutes(1)));
        defaults.put("upload", new PolicyProperties(5, Duration.ofMinutes(1)));
        return defaults;
    }

    public static class PolicyProperties {

        private int capacity = 60;
        private Duration window = Duration.ofMinutes(1);

        public PolicyProperties() {
        }

        public PolicyProperties(int capacity, Duration window) {
            this.capacity = capacity;
            this.window = window;
        }

        public int getCapacity() {
            return capacity;
        }

        public void setCapacity(int capacity) {
            this.capacity = capacity;
        }

        public Duration getWindow() {
            return window;
        }

        public void setWindow(Duration window) {
            this.window = window;
        }
    }
}
