package com.campushub.placement.dto;

import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;

import java.time.Instant;

/**
 * API-safe placement entry response.
 *
 * @param id placement entry identifier
 * @param company safe company summary
 * @param entryType placement entry category
 * @param role role or job profile
 * @param graduationYear optional graduation year
 * @param difficulty optional difficulty rating
 * @param title entry title
 * @param content entry content
 * @param status moderation status
 * @param helpfulCount helpful vote count
 * @param createdAt creation timestamp
 * @param updatedAt update timestamp
 */
public record PlacementEntryResponse(
        Long id,
        PlacementCompanySummaryResponse company,
        PlacementEntryType entryType,
        String role,
        Integer graduationYear,
        Integer difficulty,
        String title,
        String content,
        PlacementEntryStatus status,
        int helpfulCount,
        Instant createdAt,
        Instant updatedAt
) {
}
