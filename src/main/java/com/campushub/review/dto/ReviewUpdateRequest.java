package com.campushub.review.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating an owned review.
 *
 * @param rating professor rating from 1 to 5
 * @param difficulty optional difficulty rating from 1 to 5
 * @param title optional review title
 * @param content review content
 * @param anonymous whether the review should hide the author in future read APIs
 */
public record ReviewUpdateRequest(
        @Schema(example = "4")
        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        Integer rating,

        @Schema(example = "3")
        @Min(value = 1, message = "Difficulty must be at least 1")
        @Max(value = 5, message = "Difficulty must be at most 5")
        Integer difficulty,

        @Schema(example = "Updated review")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @Schema(example = "Updated review text after completing the course.")
        @NotBlank(message = "Content is required")
        String content,

        @Schema(example = "false")
        boolean anonymous
) {
}
