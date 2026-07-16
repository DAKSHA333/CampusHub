package com.campushub.features;

import java.util.Map;

/**
 * Safe public feature flag payload.
 */
public record FeatureFlagsResponse(Map<String, Boolean> features) {
}
