package com.campushub.admin.dto;

import com.campushub.auth.entity.Role;

import java.time.Instant;
import java.util.UUID;

/**
 * Safe account projection for admin user management.
 *
 * @param userId internal user identifier used by admin endpoints
 * @param uuid public user identifier
 * @param fullName display name
 * @param email email address
 * @param phone phone number
 * @param department department
 * @param year academic year
 * @param role account role
 * @param status admin account status
 * @param verified verification flag
 * @param enabled raw enabled flag backing status
 * @param profileImageUrl profile image URL
 * @param createdAt creation time
 * @param updatedAt update time
 */
public record AdminUserResponse(
        Long userId,
        UUID uuid,
        String fullName,
        String email,
        String phone,
        String department,
        String year,
        Role role,
        AdminUserStatus status,
        boolean verified,
        boolean enabled,
        String profileImageUrl,
        Instant createdAt,
        Instant updatedAt
) {
}
