package com.campushub.professor.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * API-safe professor response projection.
 *
 * @param id professor identifier
 * @param fullName professor display name
 * @param department department name
 * @param designation academic designation
 * @param email professor email
 * @param bio professor biography
 * @param averageRating cached average rating
 * @param reviewCount cached review count
 * @param active active catalog flag
 * @param createdAt creation timestamp
 * @param updatedAt update timestamp
 */
public record ProfessorResponse(
        Long id,
        String fullName,
        String department,
        String designation,
        String email,
        String bio,
        BigDecimal averageRating,
        int reviewCount,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
