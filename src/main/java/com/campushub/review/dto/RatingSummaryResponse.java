package com.campushub.review.dto;

import java.math.BigDecimal;

/**
 * Professor rating aggregate response.
 *
 * @param professorId professor identifier
 * @param totalReviewCount visible review count
 * @param ratingsAvailable whether public aggregate scores are available under the SDD five-review threshold
 * @param averageOverallRating average value of the V2 reviews.rating column
 * @param averageDifficulty average value of the V2 reviews.difficulty column
 * @param averageTeachingQuality not available in the V2 schema
 * @param averageAttendanceStrictness not available in the V2 schema
 */
public record RatingSummaryResponse(
        Long professorId,
        long totalReviewCount,
        boolean ratingsAvailable,
        BigDecimal averageOverallRating,
        BigDecimal averageDifficulty,
        BigDecimal averageTeachingQuality,
        BigDecimal averageAttendanceStrictness
) {
}
