package com.campushub.community.dto;

import com.campushub.community.entity.CommunityReportReason;
import com.campushub.community.entity.CommunityReportStatus;
import com.campushub.community.entity.CommunityReportTargetType;

import java.time.Instant;
import java.util.UUID;

public record CommunityReportResponse(
        UUID publicId,
        CommunityReportTargetType targetType,
        UUID targetPublicId,
        CommunityReportReason reason,
        CommunityReportStatus status,
        Instant createdAt
) {
}
