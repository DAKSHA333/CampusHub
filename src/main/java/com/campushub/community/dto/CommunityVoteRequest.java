package com.campushub.community.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CommunityVoteRequest(@NotNull UUID optionPublicId) {
}
