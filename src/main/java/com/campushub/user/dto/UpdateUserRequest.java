package com.campushub.user.dto;

import jakarta.validation.constraints.Size;

/**
 * Request payload for updating the authenticated user's profile.
 *
 * @param fullName display name
 * @param phone phone number
 * @param department department name
 * @param year academic year
 * @param profileImageUrl profile image URL
 */
public record UpdateUserRequest(
        @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
        String fullName,

        @Size(max = 20, message = "Phone must be at most 20 characters")
        String phone,

        @Size(max = 100, message = "Department must be at most 100 characters")
        String department,

        @Size(max = 50, message = "Year must be at most 50 characters")
        String year,

        @Size(max = 500, message = "Profile image URL must be at most 500 characters")
        String profileImageUrl
) {
}