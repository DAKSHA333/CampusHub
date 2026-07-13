package com.campushub.report.dto;

import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;

import java.time.Instant;

/**
 * Safe report detail for moderators.
 *
 * @param reportId report identifier
 * @param targetType target type
 * @param targetId target identifier
 * @param reason report reason
 * @param details optional details
 * @param status report status
 * @param createdAt creation timestamp
 * @param resolvedAt resolution timestamp
 * @param target safe target snapshot
 */
public record ModerationReportDetailResponse(
        Long reportId,
        ReportTargetType targetType,
        Long targetId,
        String reason,
        String details,
        ReportStatus status,
        Instant createdAt,
        Instant resolvedAt,
        ModerationTargetResponse target
) {
}
