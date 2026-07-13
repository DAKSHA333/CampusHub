package com.campushub.placement.dto;

/**
 * Safe company summary embedded in placement entry responses.
 *
 * @param id company identifier
 * @param name company name
 * @param industry company industry
 */
public record PlacementCompanySummaryResponse(
        Long id,
        String name,
        String industry
) {
}
