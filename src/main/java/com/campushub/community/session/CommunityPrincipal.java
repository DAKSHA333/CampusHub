package com.campushub.community.session;

import com.campushub.community.entity.AnonymousSessionStatus;

import java.security.Principal;
import java.util.UUID;

public record CommunityPrincipal(
        Long sessionId,
        UUID publicId,
        String displayName,
        AnonymousSessionStatus status
) implements Principal {

    @Override
    public String getName() {
        return publicId.toString();
    }
}
