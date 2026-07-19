package com.campushub.admin.service;

import com.campushub.admin.dto.AdminUserResponse;
import com.campushub.admin.dto.AdminUserStatus;
import com.campushub.admin.mapper.AdminUserMapper;
import com.campushub.audit.AuditLog;
import com.campushub.audit.AuditLogRepository;
import com.campushub.auth.entity.Role;
import com.campushub.auth.repository.RefreshTokenRepository;
import com.campushub.exception.BusinessException;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * ADMIN-only account-management workflow.
 */
@Service
public class AdminUserService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditLogRepository auditLogRepository;
    private final AdminUserMapper adminUserMapper;

    /**
     * Creates the service.
     *
     * @param userRepository user repository
     * @param refreshTokenRepository refresh token repository
     * @param auditLogRepository audit log repository
     * @param adminUserMapper mapper
     */
    public AdminUserService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuditLogRepository auditLogRepository,
            AdminUserMapper adminUserMapper
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditLogRepository = auditLogRepository;
        this.adminUserMapper = adminUserMapper;
    }

    /**
     * Finds users for administration.
     *
     * @param role optional role filter
     * @param status optional status filter
     * @param search optional email/name search
     * @param page page index
     * @param size page size
     * @param sort requested sort
     * @return user page
     */
    @Transactional(readOnly = true)
    public Page<AdminUserResponse> findUsers(
            Role role,
            AdminUserStatus status,
            String search,
            int page,
            int size,
            String sort
    ) {
        Specification<User> specification = Specification.allOf(
                role == null ? null : (root, query, builder) -> builder.equal(root.get("role"), role),
                status == null ? null : (root, query, builder) -> builder.equal(root.get("enabled"), status == AdminUserStatus.ACTIVE),
                searchSpec(normalize(search))
        );
        return userRepository.findAll(specification, PageRequest.of(page, size, parseSort(sort)))
                .map(adminUserMapper::toResponse);
    }

    /**
     * Gets a user detail.
     *
     * @param userId user id
     * @return user response
     */
    @Transactional(readOnly = true)
    public AdminUserResponse getUser(Long userId) {
        return userRepository.findById(userId)
                .map(adminUserMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /**
     * Changes a user's role.
     *
     * @param userId target user id
     * @param newRole new role
     * @param adminEmail acting admin email
     * @return updated user
     */
    @Transactional
    public AdminUserResponse changeRole(Long userId, Role newRole, String adminEmail) {
        try {
            User actor = actingAdmin(adminEmail);
            User target = lockedUser(userId);

            if (actor.getId().equals(target.getId()) && target.getRole() == Role.ADMIN && newRole != Role.ADMIN) {
                throw new ConflictException("Administrators cannot remove their own ADMIN role");
            }

            if (target.getRole() == newRole) {
                return adminUserMapper.toResponse(target);
            }

            if (target.getRole() == Role.ADMIN && newRole != Role.ADMIN) {
                assertFinalActiveAdminPreserved(target);
            }

            Role previousRole = target.getRole();
            target.setRole(newRole);
            audit(actor, "ADMIN_USER_ROLE_CHANGED", target, Map.of(
                    "previousRole", previousRole.name(),
                    "newRole", newRole.name()
            ));
            return adminUserMapper.toResponse(target);
        } catch (PessimisticLockingFailureException exception) {
            throw new ConflictException("User account changed concurrently");
        }
    }

    /**
     * Changes a user's account status.
     *
     * @param userId target user id
     * @param status new status
     * @param adminEmail acting admin email
     * @return updated user
     */
    @Transactional
    public AdminUserResponse changeStatus(Long userId, AdminUserStatus status, String adminEmail) {
        try {
            User actor = actingAdmin(adminEmail);
            User target = lockedUser(userId);
            boolean newEnabled = status == AdminUserStatus.ACTIVE;

            if (actor.getId().equals(target.getId()) && !newEnabled) {
                throw new ConflictException("Administrators cannot suspend their own account");
            }

            if (target.isEnabled() == newEnabled) {
                return adminUserMapper.toResponse(target);
            }

            if (target.getRole() == Role.ADMIN && !newEnabled) {
                assertFinalActiveAdminPreserved(target);
            }

            AdminUserStatus previousStatus = target.isEnabled() ? AdminUserStatus.ACTIVE : AdminUserStatus.SUSPENDED;
            target.setEnabled(newEnabled);
            if (!newEnabled) {
                refreshTokenRepository.deleteByUser_Id(target.getId());
            }
            audit(actor, newEnabled ? "ADMIN_USER_REACTIVATED" : "ADMIN_USER_SUSPENDED", target, Map.of(
                    "previousStatus", previousStatus.name(),
                    "newStatus", status.name()
            ));
            return adminUserMapper.toResponse(target);
        } catch (PessimisticLockingFailureException exception) {
            throw new ConflictException("User account changed concurrently");
        }
    }

    /**
     * Changes a user's verified account flag.
     *
     * @param userId target user id
     * @param verified new verified flag
     * @param adminEmail acting admin email
     * @return updated user
     */
    @Transactional
    public AdminUserResponse changeVerification(Long userId, boolean verified, String adminEmail) {
        try {
            User actor = actingAdmin(adminEmail);
            User target = lockedUser(userId);

            if (target.isVerified() == verified) {
                return adminUserMapper.toResponse(target);
            }

            boolean previousVerified = target.isVerified();
            target.setVerified(verified);
            audit(actor, verified ? "ADMIN_USER_VERIFIED" : "ADMIN_USER_UNVERIFIED", target, Map.of(
                    "previousVerified", previousVerified,
                    "newVerified", verified
            ));
            return adminUserMapper.toResponse(target);
        } catch (PessimisticLockingFailureException exception) {
            throw new ConflictException("User account changed concurrently");
        }
    }

    private Specification<User> searchSpec(String search) {
        if (search == null) {
            return null;
        }
        return (root, query, builder) -> {
            String like = "%" + search.toLowerCase(Locale.ROOT) + "%";
            return builder.or(
                    builder.like(builder.lower(root.get("email")), like),
                    builder.like(builder.lower(root.get("fullName")), like)
            );
        };
    }

    private Sort parseSort(String sort) {
        String normalized = sort == null || sort.isBlank() ? "createdAt,desc" : sort.trim();
        String[] parts = normalized.split(",");
        if (parts.length != 2) {
            throw new BusinessException("sort must use field,direction format");
        }
        String field = parts[0].trim();
        String direction = parts[1].trim().toLowerCase(Locale.ROOT);
        List<String> allowedFields = List.of("createdAt", "email", "fullName", "id");
        if (!allowedFields.contains(field) || (!"asc".equals(direction) && !"desc".equals(direction))) {
            throw new BusinessException("Unsupported user sort");
        }
        Sort.Direction sortDirection = "asc".equals(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort primary = Sort.by(sortDirection, field);
        return "id".equals(field) ? primary : primary.and(Sort.by(Sort.Direction.DESC, "id"));
    }

    private User actingAdmin(String email) {
        User actor = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        if (actor.getRole() != Role.ADMIN || !actor.isEnabled()) {
            throw new com.campushub.exception.ForbiddenException("ADMIN role required");
        }
        return actor;
    }

    private User lockedUser(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void assertFinalActiveAdminPreserved(User target) {
        List<User> activeAdmins = userRepository.findActiveAdminsForUpdate();
        long activeAdminCount = activeAdmins.stream().filter(User::isEnabled).filter(user -> user.getRole() == Role.ADMIN).count();
        if (target.isEnabled() && activeAdminCount <= 1) {
            throw new ConflictException("Cannot remove the final active ADMIN account");
        }
    }

    private void audit(User actor, String action, User target, Map<String, Object> metadata) {
        AuditLog auditLog = new AuditLog();
        auditLog.setActorUser(actor);
        auditLog.setAction(action);
        auditLog.setTargetType("USER");
        auditLog.setTargetId(target.getId());
        auditLog.setMetadata(metadata);
        auditLogRepository.save(auditLog);
    }

    private String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
