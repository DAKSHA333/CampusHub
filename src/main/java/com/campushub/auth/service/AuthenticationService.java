package com.campushub.auth.service;

import com.campushub.auth.dto.AuthenticationResponse;
import com.campushub.auth.dto.LoginRequest;
import com.campushub.auth.dto.RefreshTokenRequest;
import com.campushub.auth.dto.RegisterRequest;

/**
 * Contract for authentication workflows.
 */
public interface AuthenticationService {

    /**
     * Registers a new user account.
     *
     * @param request registration payload
     * @return authentication result
     */
    AuthenticationResponse register(RegisterRequest request);

    /**
     * Authenticates an existing user.
     *
     * @param request login payload
     * @return authentication result
     */
    AuthenticationResponse login(LoginRequest request);

    /**
     * Rotates a refresh token and returns new tokens.
     *
     * @param request refresh token payload
     * @return authentication result
     */
    AuthenticationResponse refresh(RefreshTokenRequest request);

    /**
     * Revokes the presented refresh token.
     *
     * @param request refresh token payload
     */
    void logout(RefreshTokenRequest request);

    /**
     * Returns the configured refresh-token lifetime.
     *
     * @return refresh-token lifetime in seconds
     */
    long getRefreshTokenTtlSeconds();
}
