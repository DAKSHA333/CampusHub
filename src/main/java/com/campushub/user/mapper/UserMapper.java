package com.campushub.user.mapper;

import com.campushub.user.dto.UserResponse;
import com.campushub.user.entity.User;
import org.springframework.stereotype.Component;

/**
 * Maps user entities to API-safe response DTOs.
 */
@Component
public class UserMapper {

    /**
     * Converts a user entity into a public response projection.
     *
     * @param user source user entity
     * @return user response DTO
     */
    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getUuid(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getDepartment(),
                user.getYear(),
                user.getRole(),
                user.isVerified(),
                user.isEnabled(),
                user.getProfileImageUrl(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}