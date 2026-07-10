package com.campushub.auth.repository;

import com.campushub.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence access for refresh tokens.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    /**
     * Finds a refresh token by its hashed value.
     *
     * @param tokenHash hashed refresh token
     * @return matching refresh token if present
     */
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Deletes all tokens belonging to a user.
     *
     * @param userId user identifier
     */
    void deleteByUser_Id(Long userId);
}