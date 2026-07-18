package com.campushub.community.dto;

import java.util.UUID;

public record CommunityPollOptionResponse(
        UUID publicId,
        String text,
        int displayOrder,
        int voteCount,
        int percentage,
        boolean selectedByCurrentSession
) {
}
