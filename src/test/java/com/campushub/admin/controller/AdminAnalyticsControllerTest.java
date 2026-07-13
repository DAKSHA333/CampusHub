package com.campushub.admin.controller;

import com.campushub.admin.dto.AdminAnalyticsDailyCountResponse;
import com.campushub.admin.dto.AdminAnalyticsGroupCountResponse;
import com.campushub.admin.dto.AdminAnalyticsSummaryResponse;
import com.campushub.admin.service.AdminAnalyticsService;
import com.campushub.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminAnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminAnalyticsService adminAnalyticsService;

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminShouldGetAnalyticsSummaryWithDateRange() throws Exception {
        when(adminAnalyticsService.getSummary(eq(LocalDate.parse("2026-07-01")), eq(LocalDate.parse("2026-07-12"))))
                .thenReturn(summary());

        mockMvc.perform(get("/api/v1/admin/analytics/summary")
                        .param("from", "2026-07-01")
                        .param("to", "2026-07-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Admin analytics summary retrieved successfully"))
                .andExpect(jsonPath("$.data.totalUsers").value(10))
                .andExpect(jsonPath("$.data.usersByRole[0].key").value("STUDENT"))
                .andExpect(jsonPath("$.data.averageOverallRating").value(4.25))
                .andExpect(jsonPath("$.data.reportsCreatedDaily[0].date").value("2026-07-01"));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void invalidDateAndRangeShouldReturn400() throws Exception {
        when(adminAnalyticsService.getSummary(eq(LocalDate.parse("2026-07-12")), eq(LocalDate.parse("2026-07-01"))))
                .thenThrow(new BusinessException("from must be before or equal to to"));

        mockMvc.perform(get("/api/v1/admin/analytics/summary").param("from", "not-a-date"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/admin/analytics/summary")
                        .param("from", "2026-07-12")
                        .param("to", "2026-07-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("from must be before or equal to to"));
    }

    @Test
    @WithMockUser(username = "moderator@example.com", roles = "MODERATOR")
    void moderatorShouldReceive403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/analytics/summary"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void studentShouldReceive403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/analytics/summary"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousShouldReceive401() throws Exception {
        mockMvc.perform(get("/api/v1/admin/analytics/summary"))
                .andExpect(status().isUnauthorized());
    }

    private AdminAnalyticsSummaryResponse summary() {
        return new AdminAnalyticsSummaryResponse(
                LocalDate.parse("2026-07-01"),
                LocalDate.parse("2026-07-12"),
                Instant.parse("2026-07-12T00:00:00Z"),
                10,
                2,
                List.of(new AdminAnalyticsGroupCountResponse("STUDENT", 8)),
                List.of(new AdminAnalyticsGroupCountResponse("ACTIVE", 9)),
                3,
                4,
                5,
                1,
                new BigDecimal("4.25"),
                6,
                7,
                2,
                List.of(new AdminAnalyticsGroupCountResponse("OA", 2)),
                8,
                9,
                3,
                4,
                List.of(new AdminAnalyticsGroupCountResponse("OPEN", 4)),
                1,
                List.of(new AdminAnalyticsDailyCountResponse(LocalDate.parse("2026-07-01"), 3))
        );
    }
}
