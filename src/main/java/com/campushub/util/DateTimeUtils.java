package com.campushub.util;

import java.time.Clock;
import java.time.Instant;

/**
 * Time utility methods shared by the backend foundation.
 * All timestamps are normalized to UTC to keep persistence and API responses consistent.
 */
public final class DateTimeUtils {

    private static final Clock UTC_CLOCK = Clock.systemUTC();

    private DateTimeUtils() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Returns the current UTC instant.
     *
     * @return current timestamp in UTC
     */
    public static Instant nowUtc() {
        return UTC_CLOCK.instant();
    }
}