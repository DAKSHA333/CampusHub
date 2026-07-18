package com.campushub.features;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Central feature flag lookup and guard service.
 */
@Service
public class FeatureFlagService {

    private final FeatureProperties properties;

    public FeatureFlagService(FeatureProperties properties) {
        this.properties = properties;
    }

    public void requireNotes() {
        require("notes", properties.isNotes());
    }

    public void requireEvents() {
        require("events", properties.isEvents());
    }

    public void requireMarketplace() {
        require("marketplace", properties.isMarketplace());
    }

    public void requireCommunity() {
        require("community", properties.isCommunity());
    }

    public FeatureFlagsResponse publicFlags() {
        Map<String, Boolean> flags = new LinkedHashMap<>();
        flags.put("notes", properties.isNotes());
        flags.put("events", properties.isEvents());
        flags.put("marketplace", properties.isMarketplace());
        flags.put("community", properties.isCommunity());
        flags.put("confessions", properties.isConfessions());
        flags.put("resumeBuilder", properties.isResumeBuilder());
        flags.put("lostAndFound", properties.isLostAndFound());
        flags.put("aiSummaries", properties.isAiSummaries());
        flags.put("semanticSearch", properties.isSemanticSearch());
        flags.put("notifications", properties.isNotifications());
        return new FeatureFlagsResponse(flags);
    }

    private void require(String featureName, boolean enabled) {
        if (!enabled) {
            throw new FeatureDisabledException(featureName);
        }
    }
}
