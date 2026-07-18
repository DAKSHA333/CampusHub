package com.campushub.community.controller;

import com.campushub.common.ApiResponse;
import com.campushub.community.dto.CommunitySessionResponse;
import com.campushub.community.dto.CommunitySessionStatusResponse;
import com.campushub.community.session.CommunityPrincipal;
import com.campushub.community.session.CommunitySessionService;
import com.campushub.features.FeatureFlagService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/community/sessions")
public class CommunitySessionController {

    private final CommunitySessionService sessionService;
    private final FeatureFlagService featureFlagService;

    public CommunitySessionController(CommunitySessionService sessionService, FeatureFlagService featureFlagService) {
        this.sessionService = sessionService;
        this.featureFlagService = featureFlagService;
    }

    @Operation(summary = "Create Community session", description = "Creates a pseudonymous Community session. The returned token is sensitive and is only returned at creation or rotation.")
    @PostMapping
    public ResponseEntity<ApiResponse<CommunitySessionResponse>> create(HttpServletRequest request) {
        featureFlagService.requireCommunity();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Community session created successfully",
                        sessionService.create(clientIp(request), request.getHeader("User-Agent"))));
    }

    @Operation(summary = "Get current Community session", description = "Requires X-Community-Session.")
    @GetMapping("/current")
    public ResponseEntity<ApiResponse<CommunitySessionStatusResponse>> current(@AuthenticationPrincipal CommunityPrincipal principal) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community session retrieved successfully", sessionService.current(principal)));
    }

    @Operation(summary = "Rotate Community session token", description = "Requires X-Community-Session and returns a new sensitive token. The old token is invalidated.")
    @PostMapping("/rotate")
    public ResponseEntity<ApiResponse<CommunitySessionResponse>> rotate(@AuthenticationPrincipal CommunityPrincipal principal) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community session rotated successfully", sessionService.rotate(principal)));
    }

    @Operation(summary = "Revoke current Community session", description = "Requires X-Community-Session.")
    @DeleteMapping("/current")
    public ResponseEntity<ApiResponse<Void>> revoke(@AuthenticationPrincipal CommunityPrincipal principal) {
        featureFlagService.requireCommunity();
        sessionService.revoke(principal);
        return ResponseEntity.ok(ApiResponse.success("Community session revoked successfully"));
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
    }
}
