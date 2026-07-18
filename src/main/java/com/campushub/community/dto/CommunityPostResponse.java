package com.campushub.community.dto;

import com.campushub.community.entity.CommunityPostType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CommunityPostResponse(
        UUID publicId,
        CommunityPostType type,
        String title,
        String body,
        String bodyPreview,
        UUID authorPublicId,
        String authorDisplayName,
        int commentCount,
        int voteCount,
        Instant createdAt,
        Instant updatedAt,
        boolean ownedByCurrentSession,
        List<CommunityPollOptionResponse> pollOptions
) {
}
