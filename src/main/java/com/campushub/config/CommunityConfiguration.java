package com.campushub.config;

import com.campushub.community.session.CommunitySessionFilter;
import com.campushub.community.session.CommunitySessionProperties;
import com.campushub.community.session.CommunitySessionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(CommunitySessionProperties.class)
public class CommunityConfiguration {

    @Bean
    public CommunitySessionFilter communitySessionFilter(CommunitySessionService communitySessionService, ObjectMapper objectMapper) {
        return new CommunitySessionFilter(communitySessionService, objectMapper);
    }
}
