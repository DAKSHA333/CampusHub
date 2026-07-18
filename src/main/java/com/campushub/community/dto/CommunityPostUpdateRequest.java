package com.campushub.community.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommunityPostUpdateRequest(
        @NotBlank @Size(min = 5, max = 160) String title,
        @NotBlank @Size(max = 5000) String body
) {
}
