package com.campushub.admin.controller;

import com.campushub.admin.dto.AdminUserResponse;
import com.campushub.admin.dto.AdminUserStatus;
import com.campushub.admin.service.AdminUserService;
import com.campushub.auth.entity.Role;
import com.campushub.common.PageResponse;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminUserService adminUserService;

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminShouldListInspectAndFilterUsers() throws Exception {
        when(adminUserService.findUsers(
                eq(Role.STUDENT),
                eq(AdminUserStatus.ACTIVE),
                eq("test"),
                eq(0),
                eq(5),
                eq("email,asc")))
                .thenReturn(new PageImpl<>(List.of(response(2L, Role.STUDENT, AdminUserStatus.ACTIVE)), PageRequest.of(0, 5), 1));
        when(adminUserService.getUser(2L)).thenReturn(response(2L, Role.STUDENT, AdminUserStatus.ACTIVE));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("role", "STUDENT")
                        .param("status", "ACTIVE")
                        .param("search", "test")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sort", "email,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].userId").value(2))
                .andExpect(jsonPath("$.data.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/v1/admin/users/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("user2@example.com"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminShouldChangeRoleAndStatus() throws Exception {
        when(adminUserService.changeRole(eq(2L), eq(Role.MODERATOR), eq("admin@example.com")))
                .thenReturn(response(2L, Role.MODERATOR, AdminUserStatus.ACTIVE));
        when(adminUserService.changeStatus(eq(2L), eq(AdminUserStatus.SUSPENDED), eq("admin@example.com")))
                .thenReturn(response(2L, Role.MODERATOR, AdminUserStatus.SUSPENDED));
        when(adminUserService.changeVerification(eq(2L), eq(true), eq("admin@example.com")))
                .thenReturn(verifiedResponse(2L, Role.MODERATOR, AdminUserStatus.ACTIVE, true));

        mockMvc.perform(patch("/api/v1/admin/users/2/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "MODERATOR"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MODERATOR"));

        mockMvc.perform(patch("/api/v1/admin/users/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "SUSPENDED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUSPENDED"));

        mockMvc.perform(patch("/api/v1/admin/users/2/verification")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "verified": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verified").value(true));

        verify(adminUserService).changeRole(2L, Role.MODERATOR, "admin@example.com");
        verify(adminUserService).changeStatus(2L, AdminUserStatus.SUSPENDED, "admin@example.com");
        verify(adminUserService).changeVerification(2L, true, "admin@example.com");
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void invalidMissingAndConflictResponsesShouldBeStable() throws Exception {
        when(adminUserService.getUser(404L)).thenThrow(new ResourceNotFoundException("User not found"));
        when(adminUserService.changeRole(eq(1L), any(Role.class), eq("admin@example.com")))
                .thenThrow(new ConflictException("Administrators cannot remove their own ADMIN role"));

        mockMvc.perform(get("/api/v1/admin/users").param("size", "101"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/admin/users").param("role", "SUPERADMIN"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/admin/users/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));

        mockMvc.perform(patch("/api/v1/admin/users/1/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "STUDENT"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Administrators cannot remove their own ADMIN role"));
    }

    @Test
    @WithMockUser(username = "moderator@example.com", roles = "MODERATOR")
    void moderatorShouldReceive403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void studentShouldReceive403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousShouldReceive401() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    private AdminUserResponse response(Long userId, Role role, AdminUserStatus status) {
        return verifiedResponse(userId, role, status, false);
    }

    private AdminUserResponse verifiedResponse(Long userId, Role role, AdminUserStatus status, boolean verified) {
        return new AdminUserResponse(
                userId,
                UUID.fromString("11111111-1111-1111-1111-11111111111" + userId),
                "User " + userId,
                "user" + userId + "@example.com",
                "+1-555-000" + userId,
                "Computer Science",
                "3",
                role,
                status,
                verified,
                status == AdminUserStatus.ACTIVE,
                null,
                Instant.parse("2026-07-12T00:00:00Z"),
                Instant.parse("2026-07-12T00:00:00Z")
        );
    }
}
