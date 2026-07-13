package com.campushub.placement.dto;

import java.time.Instant;

/**
 * API-safe company directory response.
 *
 * @param id company identifier
 * @param name company name
 * @param website company website
 * @param industry industry from the V2 schema
 * @param description company description
 * @param active active directory flag
 * @param createdAt creation timestamp
 * @param updatedAt update timestamp
 */
public record CompanyResponse(
        Long id,
        String name,
        String website,
        String industry,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
