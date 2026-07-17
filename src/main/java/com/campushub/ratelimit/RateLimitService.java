package com.campushub.ratelimit;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Consumes request buckets using Redis when available and bounded memory otherwise.
 */
@Service
public class RateLimitService {

    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final InMemoryRateLimitStore fallbackStore;

    public RateLimitService(ObjectProvider<StringRedisTemplate> redisTemplateProvider, InMemoryRateLimitStore fallbackStore) {
        this.redisTemplateProvider = redisTemplateProvider;
        this.fallbackStore = fallbackStore;
    }

    public RateLimitResult consume(String key, RateLimitPolicy policy) {
        StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
        if (redisTemplate == null) {
            return fallbackStore.consume(key, policy);
        }
        try {
            String redisKey = "campushub:rate-limit:" + key;
            Long count = redisTemplate.opsForValue().increment(redisKey);
            if (count != null && count == 1L) {
                redisTemplate.expire(redisKey, policy.window());
            }
            Long ttl = redisTemplate.getExpire(redisKey);
            long retryAfter = ttl == null || ttl <= 0 ? policy.window().toSeconds() : Math.max(1, ttl);
            long used = count == null ? policy.capacity() + 1L : count;
            return new RateLimitResult(used <= policy.capacity(), retryAfter, Math.max(0, policy.capacity() - used));
        } catch (RedisConnectionFailureException | IllegalStateException exception) {
            return fallbackStore.consume(key, policy);
        }
    }
}
