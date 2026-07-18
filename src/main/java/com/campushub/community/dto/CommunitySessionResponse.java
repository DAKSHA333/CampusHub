package com.campushub.community.dto;

import java.time.Instant;
import java.util.UUID;

public record CommunitySessionResponse(
        String sessionToken,
        UUID publicId,
        String displayName,
        String avatarSeed,
        Instant expiresAt
) {
}
