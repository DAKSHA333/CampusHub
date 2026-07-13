package com.campushub.placement.dto;

import com.campushub.placement.entity.PlacementEntryType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating a placement entry.
 *
 * @param entryType placement entry category
 * @param role role or job profile
 * @param graduationYear optional graduation year
 * @param difficulty optional difficulty rating from 1 to 5
 * @param title entry title
 * @param content entry content
 */
public record PlacementEntryCreateRequest(
        @Schema(example = "OA", allowableValues = {"OA", "INTERVIEW", "EXPERIENCE"})
        @NotNull(message = "Entry type is required")
        PlacementEntryType entryType,

        @Schema(example = "Software Engineer Intern")
        @NotBlank(message = "Role is required")
        @Size(max = 150, message = "Role must be at most 150 characters")
        String role,

        @Schema(example = "2026")
        @Min(value = 2000, message = "Graduation year must be at least 2000")
        @Max(value = 2100, message = "Graduation year must be at most 2100")
        Integer graduationYear,

        @Schema(example = "3")
        @Min(value = 1, message = "Difficulty must be at least 1")
        @Max(value = 5, message = "Difficulty must be at most 5")
        Integer difficulty,

        @Schema(example = "Two coding questions and aptitude")
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @Schema(example = "The OA had arrays, strings, and basic aptitude. Practice timed questions.")
        @NotBlank(message = "Content is required")
        String content
) {
}
