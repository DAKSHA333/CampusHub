package com.campushub.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Compact ADMIN-only analytics summary for the V1 dashboard.
 */
@Schema(description = "Compact admin analytics summary")
public record AdminAnalyticsSummaryResponse(
        @Schema(description = "Inclusive UTC date range start", example = "2026-06-13")
        LocalDate from,

        @Schema(description = "Inclusive UTC date range end", example = "2026-07-12")
        LocalDate to,

        @Schema(description = "UTC timestamp when the summary was generated")
        Instant generatedAt,

        long totalUsers,
        long newUsersInRange,
        List<AdminAnalyticsGroupCountResponse> usersByRole,
        List<AdminAnalyticsGroupCountResponse> usersByStatus,
        long totalProfessors,
        long totalCourses,
        long totalReviews,
        long reviewsCreatedInRange,
        @Schema(description = "Average overall review rating rounded half-up to two decimals", example = "4.25")
        BigDecimal averageOverallRating,
        long totalCompanies,
        long totalPlacementEntries,
        long placementEntriesCreatedInRange,
        List<AdminAnalyticsGroupCountResponse> placementEntriesByType,
        long totalHelpfulVotes,
        long totalReports,
        long reportsCreatedInRange,
        long pendingReports,
        List<AdminAnalyticsGroupCountResponse> reportsByStatus,
        long moderationActionsInRange,
        @Schema(description = "Zero-filled report creation counts by UTC date")
        List<AdminAnalyticsDailyCountResponse> reportsCreatedDaily
) {
}
