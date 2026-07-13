package com.campushub.admin.dto;

import com.campushub.auth.entity.Role;
import jakarta.validation.constraints.NotNull;

/**
 * Request for changing a user's role.
 *
 * @param role new role
 */
public record AdminRoleUpdateRequest(
        @NotNull Role role
) {
}
