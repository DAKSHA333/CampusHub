package com.campushub.report.dto;

/**
 * Safe reported target snapshot for moderation decisions.
 *
 * @param available whether the target still exists
 * @param targetKind target kind
 * @param title target title
 * @param content target content
 * @param status target moderation/status value
 * @param professorId professor identifier for reviews
 * @param courseId course identifier for reviews
 * @param companyId company identifier for placement entries
 */
public record ModerationTargetResponse(
        boolean available,
        String targetKind,
        String title,
        String content,
        String status,
        Long professorId,
        Long courseId,
        Long companyId
) {
}
