package com.campushub.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldReturnTooManyRequestsWithRetryAfterAndStableErrorCode() throws Exception {
        RateLimitFilter filter = filterWithAuthLimit(1);
        MockHttpServletRequest firstRequest = new MockHttpServletRequest("POST", "/auth/login");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        MockHttpServletRequest secondRequest = new MockHttpServletRequest("POST", "/auth/login");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();

        filter.doFilter(firstRequest, firstResponse, new MockFilterChain());
        filter.doFilter(secondRequest, secondResponse, new MockFilterChain());

        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(429);
        assertThat(secondResponse.getHeader("Retry-After")).isNotBlank();
        assertThat(secondResponse.getContentAsString()).contains("RATE_LIMIT_EXCEEDED");
    }

    @Test
    void shouldUseAuthenticatedPrincipalForWriteBuckets() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("student@example.com", null, java.util.List.of()));
        RateLimitFilter filter = filterWithWriteLimit(1);

        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("POST", "/api/v1/reports"), firstResponse, new MockFilterChain());
        filter.doFilter(new MockHttpServletRequest("POST", "/api/v1/reports"), secondResponse, new MockFilterChain());

        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(429);
    }

    @Test
    void shouldFallbackToMemoryWhenRedisTemplateIsUnavailable() {
        RateLimitService service = new RateLimitService(noRedisTemplate(),
                new InMemoryRateLimitStore(new RateLimitProperties()));

        RateLimitResult result = service.consume("fallback:anon:127.0.0.1", new RateLimitPolicy("fallback", 1, Duration.ofMinutes(1)));

        assertThat(result.allowed()).isTrue();
    }

    private RateLimitFilter filterWithAuthLimit(int capacity) {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setPolicies(Map.of("auth", new RateLimitProperties.PolicyProperties(capacity, Duration.ofMinutes(1)),
                "default", new RateLimitProperties.PolicyProperties(100, Duration.ofMinutes(1))));
        RateLimitService service = new RateLimitService(noRedisTemplate(),
                new InMemoryRateLimitStore(properties));
        return new RateLimitFilter(properties, service, new ObjectMapper().findAndRegisterModules());
    }

    private RateLimitFilter filterWithWriteLimit(int capacity) {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setPolicies(Map.of("write", new RateLimitProperties.PolicyProperties(capacity, Duration.ofMinutes(1)),
                "default", new RateLimitProperties.PolicyProperties(100, Duration.ofMinutes(1))));
        RateLimitService service = new RateLimitService(noRedisTemplate(),
                new InMemoryRateLimitStore(properties));
        return new RateLimitFilter(properties, service, new ObjectMapper().findAndRegisterModules());
    }

    private ObjectProvider<StringRedisTemplate> noRedisTemplate() {
        return new ObjectProvider<>() {
            @Override
            public StringRedisTemplate getObject(Object... args) {
                return null;
            }

            @Override
            public StringRedisTemplate getIfAvailable() {
                return null;
            }

            @Override
            public StringRedisTemplate getIfUnique() {
                return null;
            }

            @Override
            public StringRedisTemplate getObject() {
                return null;
            }
        };
    }
}
