package com.campushub.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for resolving a report.
 *
 * @param action moderation resolution action
 * @param moderatorNote optional note stored in the schema resolution note
 */
public record ReportResolutionRequest(
        @Schema(example = "RESOLVE_KEEP_CONTENT",
                allowableValues = {"RESOLVE_KEEP_CONTENT", "RESOLVE_REMOVE_CONTENT", "REJECT_REPORT"})
        @NotNull(message = "Action is required")
        ModerationAction action,

        @Schema(example = "Reviewed by moderator.")
        String moderatorNote
) {
}
