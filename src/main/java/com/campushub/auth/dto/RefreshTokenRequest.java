package com.campushub.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for refresh token rotation.
 *
 * @param refreshToken current refresh token
 */
public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken
) {
}