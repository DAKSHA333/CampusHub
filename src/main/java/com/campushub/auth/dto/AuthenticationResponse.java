package com.campushub.auth.dto;

import com.campushub.user.dto.UserResponse;

/**
 * Authentication result payload.
 *
 * @param accessToken JWT access token
 * @param refreshToken JWT refresh token when used internally; API responses expose null because the token is sent as an HttpOnly cookie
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
