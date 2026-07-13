package com.campushub.report.controller;

import com.campushub.common.PageResponse;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.report.dto.ModerationAction;
import com.campushub.report.dto.ModerationReportDetailResponse;
import com.campushub.report.dto.ModerationReportSummaryResponse;
import com.campushub.report.dto.ModerationTargetResponse;
import com.campushub.report.dto.ReportResolutionRequest;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.service.ModerationReportService;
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
class ModerationReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ModerationReportService moderationReportService;

    @Test
    @WithMockUser(username = "mod@example.com", roles = "MODERATOR")
    void moderatorShouldListReportsWithFilters() throws Exception {
        when(moderationReportService.findReports(
                eq(ReportStatus.OPEN),
                eq(ReportTargetType.REVIEW),
                eq(Instant.parse("2026-07-01T00:00:00Z")),
                eq(Instant.parse("2026-07-12T00:00:00Z")),
                eq(0),
                eq(5)))
                .thenReturn(new PageImpl<>(List.of(summary()), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/v1/admin/moderation/reports")
                        .param("status", "OPEN")
                        .param("targetType", "REVIEW")
                        .param("createdFrom", "2026-07-01T00:00:00Z")
                        .param("createdTo", "2026-07-12T00:00:00Z")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].reportId").value(50))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void adminShouldGetDetailAndResolve() throws Exception {
        when(moderationReportService.getReport(50L)).thenReturn(detail(true));
        when(moderationReportService.resolveReport(eq(50L), any(ReportResolutionRequest.class), eq("admin@example.com")))
                .thenReturn(detail(true));

        mockMvc.perform(get("/api/v1/admin/moderation/reports/50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reportId").value(50))
                .andExpect(jsonPath("$.data.target.available").value(true))
                .andExpect(jsonPath("$.data.target.professorId").value(10));

        mockMvc.perform(patch("/api/v1/admin/moderation/reports/50")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "RESOLVE_KEEP_CONTENT",
                                  "moderatorNote": "Reviewed"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Report resolved successfully"));

        verify(moderationReportService).resolveReport(eq(50L), any(ReportResolutionRequest.class), eq("admin@example.com"));
    }

    @Test
    @WithMockUser(username = "mod@example.com", roles = "MODERATOR")
    void detailShouldShowDeletedTargetStateAndMissingReport404() throws Exception {
        when(moderationReportService.getReport(51L)).thenReturn(detail(false));
        when(moderationReportService.getReport(404L)).thenThrow(new ResourceNotFoundException("Report not found"));

        mockMvc.perform(get("/api/v1/admin/moderation/reports/51"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.target.available").value(false))
                .andExpect(jsonPath("$.data.target.status").value("DELETED"));

        mockMvc.perform(get("/api/v1/admin/moderation/reports/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Report not found"));
    }

    @Test
    @WithMockUser(username = "mod@example.com", roles = "MODERATOR")
    void invalidParametersAndTransitionsShouldReturnStableErrors() throws Exception {
        when(moderationReportService.resolveReport(eq(50L), any(ReportResolutionRequest.class), eq("mod@example.com")))
                .thenThrow(new ConflictException("Report has already been resolved"));

        mockMvc.perform(get("/api/v1/admin/moderation/reports")
                        .param("status", "BAD"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/admin/moderation/reports")
                        .param("size", "101"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/admin/moderation/reports/50")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "REJECT_REPORT"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Report has already been resolved"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void studentShouldReceive403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/moderation/reports"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousShouldReceive401() throws Exception {
        mockMvc.perform(get("/api/v1/admin/moderation/reports"))
                .andExpect(status().isUnauthorized());
    }

    private ModerationReportSummaryResponse summary() {
        return new ModerationReportSummaryResponse(
                50L,
                ReportTargetType.REVIEW,
                100L,
                "Spam",
                ReportStatus.OPEN,
                Instant.parse("2026-07-12T00:00:00Z")
        );
    }

    private ModerationReportDetailResponse detail(boolean targetAvailable) {
        return new ModerationReportDetailResponse(
                targetAvailable ? 50L : 51L,
                ReportTargetType.REVIEW,
                100L,
                "Spam",
                "Details",
                ReportStatus.OPEN,
                Instant.parse("2026-07-12T00:00:00Z"),
                null,
                targetAvailable
                        ? new ModerationTargetResponse(true, "REVIEW", "Title", "Content", "APPROVED", 10L, 20L, null)
                        : new ModerationTargetResponse(false, "REVIEW", null, null, "DELETED", null, null, null)
        );
    }
}
