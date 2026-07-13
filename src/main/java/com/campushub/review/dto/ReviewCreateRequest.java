package com.campushub.review.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating a professor/course review.
 *
 * @param courseId selected course identifier
 * @param semester semester reviewed
 * @param rating professor rating from 1 to 5
 * @param difficulty optional difficulty rating from 1 to 5
 * @param title optional review title
 * @param content review content
 * @param anonymous whether the review should hide the author in future read APIs
 */
public record ReviewCreateRequest(
        @Schema(example = "10")
        @NotNull(message = "Course is required")
        @Min(value = 1, message = "Course id must be positive")
        Long courseId,

        @Schema(example = "Fall 2026")
        @NotBlank(message = "Semester is required")
        @Size(max = 50, message = "Semester must be at most 50 characters")
        String semester,

        @Schema(example = "5")
        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        Integer rating,

        @Schema(example = "3")
        @Min(value = 1, message = "Difficulty must be at least 1")
        @Max(value = 5, message = "Difficulty must be at most 5")
        Integer difficulty,

        @Schema(example = "Helpful and structured")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @Schema(example = "Explains data structures clearly and gives useful assignments.")
        @NotBlank(message = "Content is required")
        String content,

        @Schema(example = "false")
        boolean anonymous
) {
}
