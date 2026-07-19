package com.campushub.admin.service;

import com.campushub.admin.dto.AdminUserStatus;
import com.campushub.admin.mapper.AdminUserMapper;
import com.campushub.audit.AuditLog;
import com.campushub.audit.AuditLogRepository;
import com.campushub.auth.entity.Role;
import com.campushub.auth.repository.RefreshTokenRepository;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    private AdminUserService adminUserService;

    @BeforeEach
    void setUp() {
        adminUserService = new AdminUserService(
                userRepository,
                refreshTokenRepository,
                auditLogRepository,
                new AdminUserMapper());
    }

    @Test
    void findUsersShouldApplyFiltersAndSafeSort() {
        User student = user(2L, "student@example.com", Role.STUDENT, true);
        when(userRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(student)));

        var result = adminUserService.findUsers(Role.STUDENT, AdminUserStatus.ACTIVE, " student ", 0, 20, "email,asc");

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).email()).isEqualTo("student@example.com");
        assertThat(result.getContent().get(0).status()).isEqualTo(AdminUserStatus.ACTIVE);
    }

    @Test
    void invalidSortShouldReturnBusinessError() {
        assertThatThrownBy(() -> adminUserService.findUsers(null, null, null, 0, 20, "password,asc"))
                .isInstanceOf(com.campushub.exception.BusinessException.class)
                .hasMessage("Unsupported user sort");
    }

    @Test
    void changeRoleShouldAuditSuccessfulChangeAndSkipIdempotentAudit() {
        User actor = user(1L, "admin@example.com", Role.ADMIN, true);
        User target = user(2L, "student@example.com", Role.STUDENT, true);
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));

        var updated = adminUserService.changeRole(2L, Role.MODERATOR, "admin@example.com");

        assertThat(updated.role()).isEqualTo(Role.MODERATOR);
        ArgumentCaptor<AuditLog> audit = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo("ADMIN_USER_ROLE_CHANGED");
        assertThat(audit.getValue().getTargetType()).isEqualTo("USER");

        adminUserService.changeRole(2L, Role.MODERATOR, "admin@example.com");
        verify(auditLogRepository, org.mockito.Mockito.times(1)).save(any(AuditLog.class));
    }

    @Test
    void selfDemotionAndFinalAdminRemovalShouldReturnConflict() {
        User actor = user(1L, "admin@example.com", Role.ADMIN, true);
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(actor));

        assertThatThrownBy(() -> adminUserService.changeRole(1L, Role.STUDENT, "admin@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Administrators cannot remove their own ADMIN role");

        User target = user(2L, "other-admin@example.com", Role.ADMIN, true);
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));
        when(userRepository.findActiveAdminsForUpdate()).thenReturn(List.of(target));

        assertThatThrownBy(() -> adminUserService.changeRole(2L, Role.STUDENT, "admin@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Cannot remove the final active ADMIN account");
    }

    @Test
    void changeStatusShouldSuspendReactivateRevokeTokensAndAudit() {
        User actor = user(1L, "admin@example.com", Role.ADMIN, true);
        User target = user(2L, "student@example.com", Role.STUDENT, true);
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));

        var suspended = adminUserService.changeStatus(2L, AdminUserStatus.SUSPENDED, "admin@example.com");

        assertThat(suspended.status()).isEqualTo(AdminUserStatus.SUSPENDED);
        verify(refreshTokenRepository).deleteByUser_Id(2L);

        var reactivated = adminUserService.changeStatus(2L, AdminUserStatus.ACTIVE, "admin@example.com");

        assertThat(reactivated.status()).isEqualTo(AdminUserStatus.ACTIVE);
        verify(auditLogRepository, org.mockito.Mockito.times(2)).save(any(AuditLog.class));
    }

    @Test
    void changeVerificationShouldUpdateFlagAndAuditOnlyRealChanges() {
        User actor = user(1L, "admin@example.com", Role.ADMIN, true);
        User target = user(2L, "student@example.com", Role.STUDENT, true);
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));

        var verified = adminUserService.changeVerification(2L, true, "admin@example.com");

        assertThat(verified.verified()).isTrue();
        ArgumentCaptor<AuditLog> audit = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo("ADMIN_USER_VERIFIED");
        assertThat(audit.getValue().getTargetId()).isEqualTo(2L);

        adminUserService.changeVerification(2L, true, "admin@example.com");
        verify(auditLogRepository, org.mockito.Mockito.times(1)).save(any(AuditLog.class));

        var unverified = adminUserService.changeVerification(2L, false, "admin@example.com");

        assertThat(unverified.verified()).isFalse();
        verify(auditLogRepository, org.mockito.Mockito.times(2)).save(any(AuditLog.class));
    }

    @Test
    void selfSuspensionAndMissingUserShouldFailWithoutAudit() {
        User actor = user(1L, "admin@example.com", Role.ADMIN, true);
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(actor));

        assertThatThrownBy(() -> adminUserService.changeStatus(1L, AdminUserStatus.SUSPENDED, "admin@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Administrators cannot suspend their own account");

        when(userRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminUserService.getUser(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found");

        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    private User user(Long id, String email, Role role, boolean enabled) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        ReflectionTestUtils.setField(user, "uuid", UUID.randomUUID());
        ReflectionTestUtils.setField(user, "createdAt", Instant.parse("2026-07-12T00:00:00Z"));
        ReflectionTestUtils.setField(user, "updatedAt", Instant.parse("2026-07-12T00:00:00Z"));
        user.setFullName("Test User");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(role);
        user.setEnabled(enabled);
        return user;
    }
}
