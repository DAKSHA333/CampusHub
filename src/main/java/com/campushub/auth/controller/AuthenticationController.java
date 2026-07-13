package com.campushub.auth.controller;

import com.campushub.auth.dto.AuthenticationResponse;
import com.campushub.auth.dto.LoginRequest;
import com.campushub.auth.dto.RefreshTokenRequest;
import com.campushub.auth.dto.RegisterRequest;
import com.campushub.auth.exception.InvalidJwtException;
import com.campushub.auth.service.AuthenticationService;
import com.campushub.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes authentication endpoints for CampusHub.
 */
@RestController
@RequestMapping("/auth")
public class AuthenticationController {

    private final AuthenticationService authenticationService;
    private final String refreshCookieName;
    private final boolean refreshCookieSecure;
    private final String refreshCookieSameSite;
    private final String refreshCookieDomain;

    /**
     * Creates the controller.
     *
     * @param authenticationService authentication service
     */
    public AuthenticationController(
            AuthenticationService authenticationService,
            @Value("${app.auth.refresh-cookie.name:campushub_refresh}") String refreshCookieName,
            @Value("${app.auth.refresh-cookie.secure:false}") boolean refreshCookieSecure,
            @Value("${app.auth.refresh-cookie.same-site:Lax}") String refreshCookieSameSite,
            @Value("${app.auth.refresh-cookie.domain:}") String refreshCookieDomain
    ) {
        this.authenticationService = authenticationService;
        this.refreshCookieName = refreshCookieName;
        this.refreshCookieSecure = refreshCookieSecure;
        this.refreshCookieSameSite = refreshCookieSameSite;
        this.refreshCookieDomain = refreshCookieDomain;
    }

    /**
     * Registers a new user account.
     *
     * @param request registration payload
     * @return API response containing access token, refresh cookie, and user data
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthenticationResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthenticationResponse response = authenticationService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, refreshCookie(response.refreshToken()).toString())
                .body(ApiResponse.success("User registered successfully", withoutRefreshToken(response)));
    }

    /**
     * Authenticates a user and issues an access token plus refresh cookie.
     *
     * @param request login payload
     * @return API response containing access token, refresh cookie, and user data
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthenticationResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthenticationResponse response = authenticationService.login(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(response.refreshToken()).toString())
                .body(ApiResponse.success("Login successful", withoutRefreshToken(response)));
    }

    /**
     * Rotates a refresh token and returns a new access token plus refresh cookie.
     *
     * @param request optional refresh token payload for backward-compatible non-browser clients
     * @return API response containing rotated access token and refresh cookie
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthenticationResponse>> refresh(
            @RequestBody(required = false) RefreshTokenRequest request,
            @CookieValue(name = "${app.auth.refresh-cookie.name:campushub_refresh}", required = false) String refreshCookie
    ) {
        AuthenticationResponse response = authenticationService.refresh(refreshRequest(request, refreshCookie));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(response.refreshToken()).toString())
                .body(ApiResponse.success("Token refreshed successfully", withoutRefreshToken(response)));
    }

    /**
     * Revokes a refresh token.
     *
     * @param request optional refresh token payload for backward-compatible non-browser clients
     * @return success response
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestBody(required = false) RefreshTokenRequest request,
            @CookieValue(name = "${app.auth.refresh-cookie.name:campushub_refresh}", required = false) String refreshCookie
    ) {
        authenticationService.logout(refreshRequest(request, refreshCookie));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, expiredRefreshCookie().toString())
                .body(ApiResponse.success("Logout successful"));
    }

    private RefreshTokenRequest refreshRequest(RefreshTokenRequest request, String refreshCookie) {
        if (request != null && StringUtils.hasText(request.refreshToken())) {
            return request;
        }
        if (StringUtils.hasText(refreshCookie)) {
            return new RefreshTokenRequest(refreshCookie);
        }
        throw new InvalidJwtException("Refresh token is required");
    }

    private AuthenticationResponse withoutRefreshToken(AuthenticationResponse response) {
        return new AuthenticationResponse(
                response.accessToken(),
                null,
                response.tokenType(),
                response.expiresInSeconds(),
                response.user()
        );
    }

    private ResponseCookie refreshCookie(String refreshToken) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(refreshCookieName, refreshToken)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path("/auth")
                .maxAge(authenticationService.getRefreshTokenTtlSeconds());
        if (StringUtils.hasText(refreshCookieDomain)) {
            builder.domain(refreshCookieDomain);
        }
        return builder.build();
    }

    private ResponseCookie expiredRefreshCookie() {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(refreshCookieName, "")
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path("/auth")
                .maxAge(0);
        if (StringUtils.hasText(refreshCookieDomain)) {
            builder.domain(refreshCookieDomain);
        }
        return builder.build();
    }
}
