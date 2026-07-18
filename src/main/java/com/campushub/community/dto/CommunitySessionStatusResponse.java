package com.campushub.community.dto;

import java.time.Instant;
import java.util.UUID;

public record CommunitySessionStatusResponse(
        UUID publicId,
        String displayName,
        String avatarSeed,
        Instant expiresAt
) {
}
