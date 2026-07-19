package com.campushub.admin.dto;

import jakarta.validation.constraints.NotNull;

/**
 * ADMIN-only verification update request.
 *
 * @param verified new verified flag
 */
public record AdminVerificationUpdateRequest(
        @NotNull Boolean verified
) {
}
