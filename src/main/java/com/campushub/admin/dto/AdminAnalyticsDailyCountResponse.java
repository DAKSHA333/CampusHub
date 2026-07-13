package com.campushub.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * Daily count bucket for compact admin analytics charts.
 */
@Schema(description = "Daily count bucket for admin analytics")
public record AdminAnalyticsDailyCountResponse(
        @Schema(description = "UTC calendar date", example = "2026-07-12")
        LocalDate date,

        @Schema(description = "Count for the date", example = "7")
        long count
) {
}
