package com.campushub.report.dto;

import com.campushub.report.entity.ReportTargetType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for reporting user-generated content.
 *
 * @param targetType report target type
 * @param targetId report target identifier
 * @param reason reason for report
 * @param details optional supporting details
 */
public record ReportCreateRequest(
        @Schema(example = "REVIEW", allowableValues = {"REVIEW", "PLACEMENT_ENTRY"})
        @NotNull(message = "Target type is required")
        ReportTargetType targetType,

        @Schema(example = "100")
        @NotNull(message = "Target id is required")
        @Min(value = 1, message = "Target id must be positive")
        Long targetId,

        @Schema(example = "Harassment")
        @NotBlank(message = "Reason is required")
        @Size(max = 100, message = "Reason must be at most 100 characters")
        String reason,

        @Schema(example = "The content includes personal attacks.")
        String details
) {
}
