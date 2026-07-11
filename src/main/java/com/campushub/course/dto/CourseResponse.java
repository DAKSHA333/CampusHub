package com.campushub.course.dto;

import java.time.Instant;

/**
 * API-safe course response projection.
 *
 * @param id course identifier
 * @param code course code
 * @param title course title
 * @param department department name
 * @param credits course credit value
 * @param active active catalog flag
 * @param createdAt creation timestamp
 * @param updatedAt update timestamp
 */
public record CourseResponse(
        Long id,
        String code,
        String title,
        String department,
        Integer credits,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
