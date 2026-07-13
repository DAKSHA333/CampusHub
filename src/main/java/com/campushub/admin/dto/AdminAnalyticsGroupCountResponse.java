package com.campushub.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Grouped count bucket for compact admin analytics.
 */
@Schema(description = "Grouped count bucket for admin analytics")
public record AdminAnalyticsGroupCountResponse(
        @Schema(description = "Group key", example = "STUDENT")
        String key,

        @Schema(description = "Count for the group", example = "42")
        long count
) {
}
