package com.campushub.community.dto;

import java.time.Instant;
import java.util.UUID;

public record CommunityCommentResponse(
        UUID publicId,
        UUID parentCommentId,
        String body,
        UUID authorPublicId,
        String authorDisplayName,
        Instant createdAt,
        Instant updatedAt,
        boolean ownedByCurrentSession,
        boolean deleted
) {
}
