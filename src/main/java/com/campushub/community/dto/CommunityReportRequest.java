package com.campushub.community.dto;

import com.campushub.community.entity.CommunityReportReason;
import com.campushub.community.entity.CommunityReportTargetType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CommunityReportRequest(
        @NotNull CommunityReportTargetType targetType,
        @NotNull UUID targetPublicId,
        @NotNull CommunityReportReason reason,
        @Size(max = 1000) String details
) {
}
