package com.campushub.report.dto;

import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;

import java.time.Instant;

/**
 * Report queue row for moderators.
 *
 * @param reportId report identifier
 * @param targetType target type
 * @param targetId target identifier
 * @param reason report reason
 * @param status report status
 * @param createdAt creation timestamp
 */
public record ModerationReportSummaryResponse(
        Long reportId,
        ReportTargetType targetType,
        Long targetId,
        String reason,
        ReportStatus status,
        Instant createdAt
) {
}
