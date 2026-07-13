package com.campushub.review.dto;

import com.campushub.review.entity.ReviewStatus;

import java.time.Instant;

/**
 * API-safe review response projection.
 *
 * @param id review identifier
 * @param professorId professor identifier
 * @param courseId course identifier
 * @param semester reviewed semester
 * @param rating professor rating
 * @param difficulty optional difficulty rating
 * @param title review title
 * @param content review content
 * @param anonymous anonymous flag
 * @param status moderation status
 * @param createdAt creation timestamp
 * @param updatedAt update timestamp
 */
public record ReviewResponse(
        Long id,
        Long professorId,
        Long courseId,
        String semester,
        int rating,
        Integer difficulty,
        String title,
        String content,
        boolean anonymous,
        ReviewStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
