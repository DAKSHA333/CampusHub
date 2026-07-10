package com.campushub.user.dto;

import com.campushub.auth.entity.Role;

import java.time.Instant;
import java.util.UUID;

/**
 * Public projection of a user account.
 *
 * @param uuid stable external identifier
 * @param fullName display name
 * @param email email address
 * @param phone phone number
 * @param department department name
 * @param year academic year
 * @param role assigned role
 * @param verified verification flag
 * @param enabled enabled flag
 * @param profileImageUrl profile image URL
 * @param createdAt creation timestamp
 * @param updatedAt last update timestamp
 */
public record UserResponse(
        UUID uuid,
        String fullName,
        String email,
        String phone,
        String department,
        String year,
        Role role,
        boolean verified,
        boolean enabled,
        String profileImageUrl,
        Instant createdAt,
        Instant updatedAt
) {
}