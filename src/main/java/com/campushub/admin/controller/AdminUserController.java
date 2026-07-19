package com.campushub.admin.controller;

import com.campushub.admin.dto.AdminRoleUpdateRequest;
import com.campushub.admin.dto.AdminStatusUpdateRequest;
import com.campushub.admin.dto.AdminUserResponse;
import com.campushub.admin.dto.AdminUserStatus;
import com.campushub.admin.dto.AdminVerificationUpdateRequest;
import com.campushub.admin.service.AdminUserService;
import com.campushub.auth.entity.Role;
import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * ADMIN-only user management endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    /**
     * Creates the controller.
     *
     * @param adminUserService admin user service
     */
    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    /**
     * Lists users for account administration.
     *
     * @param role optional role filter
     * @param status optional status filter
     * @param search optional email/name search
     * @param page page index
     * @param size page size
     * @param sort sort in field,direction format
     * @return user page
     */
    @Operation(summary = "List users", description = "ADMIN-only user directory. Supports role, ACTIVE/SUSPENDED status, email/name search, pagination, and safe sorting.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Users retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "ADMIN role required")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminUserResponse>>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) AdminUserStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "" + AdminUserService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + AdminUserService.DEFAULT_SIZE) @Min(1) @Max(AdminUserService.MAX_SIZE) int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return ResponseEntity.ok(ApiResponse.success("Users retrieved successfully",
                PageResponse.from(adminUserService.findUsers(role, status, search, page, size, sort))));
    }

    /**
     * Gets a user detail.
     *
     * @param userId user identifier
     * @return user response
     */
    @Operation(summary = "Get user", description = "ADMIN-only safe user detail without password hashes or token data.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "ADMIN role required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<AdminUserResponse>> getUser(@PathVariable @Min(1) Long userId) {
        return ResponseEntity.ok(ApiResponse.success("User retrieved successfully", adminUserService.getUser(userId)));
    }

    /**
     * Changes a user's role.
     *
     * @param userId target user id
     * @param request role update request
     * @param principal acting admin
     * @return updated user
     */
    @Operation(summary = "Change user role", description = "ADMIN-only role change. Self-demotion and removing the final active ADMIN are rejected and successful changes are audited.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Role updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "ADMIN role required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Admin invariant conflict")
    })
    @PatchMapping("/{userId}/role")
    public ResponseEntity<ApiResponse<AdminUserResponse>> changeRole(
            @PathVariable @Min(1) Long userId,
            @Valid @RequestBody AdminRoleUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("User role updated successfully",
                adminUserService.changeRole(userId, request.role(), principal.getUsername())));
    }

    /**
     * Changes a user's account status.
     *
     * @param userId target user id
     * @param request status update request
     * @param principal acting admin
     * @return updated user
     */
    @Operation(summary = "Change user status", description = "ADMIN-only ACTIVE/SUSPENDED status change. Suspension revokes refresh tokens and old access tokens are rejected after the current enabled flag is checked.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Status updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "ADMIN role required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Admin invariant conflict")
    })
    @PatchMapping("/{userId}/status")
    public ResponseEntity<ApiResponse<AdminUserResponse>> changeStatus(
            @PathVariable @Min(1) Long userId,
            @Valid @RequestBody AdminStatusUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("User status updated successfully",
                adminUserService.changeStatus(userId, request.status(), principal.getUsername())));
    }

    /**
     * Changes a user's verification flag.
     *
     * @param userId target user id
     * @param request verification update request
     * @param principal acting admin
     * @return updated user
     */
    @Operation(summary = "Change user verification", description = "ADMIN-only verification change. Verified users can access write workflows guarded by the college-account verification policy.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Verification updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "ADMIN role required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    @PatchMapping("/{userId}/verification")
    public ResponseEntity<ApiResponse<AdminUserResponse>> changeVerification(
            @PathVariable @Min(1) Long userId,
            @Valid @RequestBody AdminVerificationUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("User verification updated successfully",
                adminUserService.changeVerification(userId, request.verified(), principal.getUsername())));
    }
}
