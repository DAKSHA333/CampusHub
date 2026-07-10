package com.campushub.user.controller;

import com.campushub.common.ApiResponse;
import com.campushub.user.dto.UpdateUserRequest;
import com.campushub.user.dto.UserResponse;
import com.campushub.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes authenticated user profile operations.
 */
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    /**
     * Creates the controller.
     *
     * @param userService user profile service
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Returns the current user's profile.
     *
     * @param principal authenticated user principal
     * @return API response containing the current profile
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(@AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails principal) {
        return ResponseEntity.ok(ApiResponse.success("Current user profile", userService.getCurrentUser(principal.getUsername())));
    }

    /**
     * Updates the current user's profile.
     *
     * @param principal authenticated user principal
     * @param request profile update payload
     * @return API response containing the updated profile
     */
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateCurrentUser(
            @AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails principal,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully",
                userService.updateCurrentUser(principal.getUsername(), request)));
    }
}