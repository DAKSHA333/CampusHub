package com.campushub.features;

/**
 * Raised when a disabled module is requested.
 */
public class FeatureDisabledException extends RuntimeException {

    public FeatureDisabledException(String featureName) {
        super("The " + featureName + " feature is currently unavailable");
    }
}
