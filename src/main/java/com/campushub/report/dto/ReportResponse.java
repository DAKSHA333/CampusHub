package com.campushub.report.dto;

import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;

import java.time.Instant;

/**
 * API-safe report response.
 *
 * @param reportId report identifier
 * @param targetType target type
 * @param targetId target identifier
 * @param reason report reason
 * @param details optional report details
 * @param status report lifecycle status
 * @param createdAt creation timestamp
 */
public record ReportResponse(
        Long reportId,
        ReportTargetType targetType,
        Long targetId,
        String reason,
        String details,
        ReportStatus status,
        Instant createdAt
) {
}
