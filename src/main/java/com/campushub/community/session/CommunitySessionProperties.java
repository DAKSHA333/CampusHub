package com.campushub.community.session;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.community.anonymous-session")
public class CommunitySessionProperties {

    private Duration ttl = Duration.ofDays(30);
    private String tokenPepper = "dev-only-community-token-pepper-change-me";
    private Duration lastSeenUpdateInterval = Duration.ofMinutes(5);

    public Duration getTtl() {
        return ttl;
    }

    public void setTtl(Duration ttl) {
        this.ttl = ttl;
    }

    public String getTokenPepper() {
        return tokenPepper;
    }

    public void setTokenPepper(String tokenPepper) {
        this.tokenPepper = tokenPepper;
    }

    public Duration getLastSeenUpdateInterval() {
        return lastSeenUpdateInterval;
    }

    public void setLastSeenUpdateInterval(Duration lastSeenUpdateInterval) {
        this.lastSeenUpdateInterval = lastSeenUpdateInterval;
    }
}
