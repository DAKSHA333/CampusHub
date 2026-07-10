package com.campushub.auth.dto;

import com.campushub.user.dto.UserResponse;

/**
 * Authentication result payload.
 *
 * @param accessToken JWT access token
 * @param refreshToken JWT refresh token
 * @param tokenType token type, typically Bearer
 * @param expiresInSeconds access token lifetime in seconds
 * @param user authenticated user snapshot
 */
public record AuthenticationResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserResponse user
) {
}