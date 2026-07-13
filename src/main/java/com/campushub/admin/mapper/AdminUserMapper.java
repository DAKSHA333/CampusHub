package com.campushub.admin.mapper;

import com.campushub.admin.dto.AdminUserResponse;
import com.campushub.admin.dto.AdminUserStatus;
import com.campushub.user.entity.User;
import org.springframework.stereotype.Component;

/**
 * Maps user entities into safe admin DTOs.
 */
@Component
public class AdminUserMapper {

    /**
     * Converts a user entity into an admin account response.
     *
     * @param user source user
     * @return safe admin response
     */
    public AdminUserResponse toResponse(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getUuid(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getDepartment(),
                user.getYear(),
                user.getRole(),
                user.isEnabled() ? AdminUserStatus.ACTIVE : AdminUserStatus.SUSPENDED,
                user.isVerified(),
                user.isEnabled(),
                user.getProfileImageUrl(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
