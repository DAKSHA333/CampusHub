package com.campushub.validation;

/**
 * Shared validation constants for CampusHub.
 * These values centralize reusable validation limits and messages.
 */
public final class ValidationConstants {

    /** Default maximum page size for list endpoints. */
    public static final int MAX_PAGE_SIZE = 100;

    /** Default minimum page size for list endpoints. */
    public static final int MIN_PAGE_SIZE = 1;

    private ValidationConstants() {
        throw new IllegalStateException("Utility class");
    }
}