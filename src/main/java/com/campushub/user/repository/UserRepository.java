package com.campushub.user.repository;

import com.campushub.user.entity.User;
import com.campushub.auth.entity.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence access for user accounts.
 */
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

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

    /**
     * Locks a user account for privileged account-management changes.
     *
     * @param id user identifier
     * @return locked user if present
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where user.id = :id")
    Optional<User> findByIdForUpdate(Long id);

    /**
     * Locks active administrators so final-admin invariants are evaluated atomically.
     *
     * @return locked active administrators
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where user.role = com.campushub.auth.entity.Role.ADMIN and user.enabled = true")
    List<User> findActiveAdminsForUpdate();

    /**
     * Counts active users for a role.
     *
     * @param role role
     * @return active user count
     */
    long countByRoleAndEnabledTrue(Role role);
}
