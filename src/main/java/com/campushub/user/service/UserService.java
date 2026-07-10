package com.campushub.user.service;

import com.campushub.user.dto.UpdateUserRequest;
import com.campushub.user.dto.UserResponse;

import java.util.UUID;

/**
 * Contract for authenticated user profile operations.
 */
public interface UserService {

    /**
     * Returns the currently authenticated user's profile.
     *
     * @param email authenticated email
     * @return user profile
     */
    UserResponse getCurrentUser(String email);

    /**
     * Updates the current user's profile.
     *
     * @param email authenticated email
    * @param request updated profile data
     * @return updated profile
     */
    UserResponse updateCurrentUser(String email, UpdateUserRequest request);

    /**
     * Finds a user profile by UUID.
     *
     * @param uuid public user identifier
     * @return user profile
     */
    UserResponse getByUuid(UUID uuid);
}