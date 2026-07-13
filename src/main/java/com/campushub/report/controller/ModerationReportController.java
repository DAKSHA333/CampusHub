package com.campushub.report.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.report.dto.ModerationReportDetailResponse;
import com.campushub.report.dto.ModerationReportSummaryResponse;
import com.campushub.report.dto.ReportResolutionRequest;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.service.ModerationReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Moderator report queue and resolution endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/moderation/reports")
public class ModerationReportController {

    private final ModerationReportService moderationReportService;

    /**
     * Creates the controller.
     *
     * @param moderationReportService moderation report service
     */
    public ModerationReportController(ModerationReportService moderationReportService) {
        this.moderationReportService = moderationReportService;
    }

    /**
     * Lists reports for moderation.
     *
     * @param status optional status filter
     * @param targetType optional target type filter
     * @param createdFrom optional creation start
     * @param createdTo optional creation end
     * @param page page index
     * @param size page size
     * @return report page
     */
    @Operation(summary = "List moderation reports", description = "Moderator/admin report queue. Defaults to oldest reports first with report id as a stable secondary sort.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Reports retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Moderator or admin role required")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ModerationReportSummaryResponse>>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportTargetType targetType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @RequestParam(defaultValue = "" + ModerationReportService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + ModerationReportService.DEFAULT_SIZE) @Min(1) @Max(ModerationReportService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Reports retrieved successfully",
                PageResponse.from(moderationReportService.findReports(status, targetType, createdFrom, createdTo, page, size))));
    }

    /**
     * Gets report details.
     *
     * @param reportId report identifier
     * @return report detail
     */
    @Operation(summary = "Get moderation report", description = "Returns safe report details plus reported content snapshot or deleted target state.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Report retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Moderator or admin role required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Report not found")
    })
    @GetMapping("/{reportId}")
    public ResponseEntity<ApiResponse<ModerationReportDetailResponse>> getReport(@PathVariable @Min(1) Long reportId) {
        return ResponseEntity.ok(ApiResponse.success("Report retrieved successfully",
                moderationReportService.getReport(reportId)));
    }

    /**
     * Resolves a report.
     *
     * @param reportId report identifier
     * @param request resolution request
     * @param principal authenticated moderator/admin
     * @return resolved report detail
     */
    @Operation(summary = "Resolve moderation report", description = "Resolves a report using RESOLVE_KEEP_CONTENT, RESOLVE_REMOVE_CONTENT, or REJECT_REPORT. Resolution is locked and audited.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Report resolved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Moderator or admin role required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Report not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Report already resolved")
    })
    @PatchMapping("/{reportId}")
    public ResponseEntity<ApiResponse<ModerationReportDetailResponse>> resolveReport(
            @PathVariable @Min(1) Long reportId,
            @Valid @RequestBody ReportResolutionRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Report resolved successfully",
                moderationReportService.resolveReport(reportId, request, principal.getUsername())));
    }
}
