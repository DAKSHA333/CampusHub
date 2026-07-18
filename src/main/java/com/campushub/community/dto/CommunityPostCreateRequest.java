package com.campushub.community.dto;

import com.campushub.community.entity.CommunityPostType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CommunityPostCreateRequest(
        @NotNull CommunityPostType type,
        @NotBlank @Size(min = 5, max = 160) String title,
        @NotBlank @Size(max = 5000) String body,
        @Size(max = 6) List<@NotBlank @Size(max = 100) String> pollOptions
) {
}
