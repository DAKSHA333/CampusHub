package com.campushub.config;

import com.campushub.ratelimit.RateLimitFilter;
import com.campushub.ratelimit.RateLimitProperties;
import com.campushub.ratelimit.RateLimitService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitConfiguration {

    @Bean
    public RateLimitFilter rateLimitFilter(
            RateLimitProperties properties,
            RateLimitService rateLimitService,
            ObjectMapper objectMapper
    ) {
        return new RateLimitFilter(properties, rateLimitService, objectMapper);
    }
}
