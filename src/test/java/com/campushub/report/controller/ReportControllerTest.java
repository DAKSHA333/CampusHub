package com.campushub.report.controller;

import com.campushub.exception.BusinessException;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.report.dto.ReportCreateRequest;
import com.campushub.report.dto.ReportResponse;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReportService reportService;

    @Test
    @WithMockUser(username = "reporter@example.com", roles = "STUDENT")
    void createReportShouldReturnSafeResponseAndUseAuthenticatedPrincipal() throws Exception {
        when(reportService.createReport(any(ReportCreateRequest.class), eq("reporter@example.com")))
                .thenReturn(reportResponse(ReportTargetType.REVIEW));

        mockMvc.perform(post("/api/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("REVIEW")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Report created successfully"))
                .andExpect(jsonPath("$.data.reportId").value(50))
                .andExpect(jsonPath("$.data.targetType").value("REVIEW"))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.reporterEmail").doesNotExist())
                .andExpect(jsonPath("$.data.reporterUserId").doesNotExist())
                .andExpect(jsonPath("$.data.resolutionNote").doesNotExist());

        verify(reportService).createReport(any(ReportCreateRequest.class), eq("reporter@example.com"));
    }

    @Test
    @WithMockUser(username = "reporter@example.com", roles = "STUDENT")
    void createReportShouldSupportPlacementEntryTargets() throws Exception {
        when(reportService.createReport(any(ReportCreateRequest.class), eq("reporter@example.com")))
                .thenReturn(reportResponse(ReportTargetType.PLACEMENT_ENTRY));

        mockMvc.perform(post("/api/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("PLACEMENT_ENTRY")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.targetType").value("PLACEMENT_ENTRY"));
    }

    @Test
    void createReportShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("REVIEW")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "reporter@example.com", roles = "STUDENT")
    void createReportShouldReturnStableErrors() throws Exception {
        when(reportService.createReport(any(ReportCreateRequest.class), eq("reporter@example.com")))
                .thenThrow(new BusinessException("Target type must be one of REVIEW, PLACEMENT_ENTRY"))
                .thenThrow(new ResourceNotFoundException("Report target not found"))
                .thenThrow(new ConflictException("You have already reported this content"));

        mockMvc.perform(post("/api/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("PROFESSOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Target type must be one of REVIEW, PLACEMENT_ENTRY"));

        mockMvc.perform(post("/api/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("REVIEW")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Report target not found"));

        mockMvc.perform(post("/api/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody("REVIEW")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You have already reported this content"));
    }

    @Test
    @WithMockUser(username = "reporter@example.com", roles = "STUDENT")
    void createReportShouldRejectBlankOrInvalidReason() throws Exception {
        mockMvc.perform(post("/api/v1/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "REVIEW",
                                  "targetId": 0,
                                  "reason": "   ",
                                  "details": "ignored"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    private String validBody(String targetType) {
        return """
                {
                  "targetType": "%s",
                  "targetId": 100,
                  "reason": "Spam",
                  "details": "Looks like spam"
                }
                """.formatted(targetType);
    }

    private ReportResponse reportResponse(ReportTargetType targetType) {
        return new ReportResponse(
                50L,
                targetType,
                100L,
                "Spam",
                "Looks like spam",
                ReportStatus.OPEN,
                Instant.parse("2026-07-12T00:00:00Z")
        );
    }
}
