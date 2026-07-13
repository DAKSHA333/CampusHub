package com.campushub.admin.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request for changing a user's account status.
 *
 * @param status new status
 */
public record AdminStatusUpdateRequest(
        @NotNull AdminUserStatus status
) {
}
