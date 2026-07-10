package com.campushub.user.repository;

import com.campushub.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence access for user accounts.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by email address using a case-insensitive match.
     *
     * @param email email address
     * @return matching user if present
     */
    Optional<User> findByEmailIgnoreCase(String email);

    /**
     * Finds a user by its public UUID.
     *
     * @param uuid public user identifier
     * @return matching user if present
     */
    Optional<User> findByUuid(UUID uuid);

    /**
     * Checks whether a user exists for the given email address.
     *
     * @param email email address
     * @return true when an account already exists
     */
    boolean existsByEmailIgnoreCase(String email);
}