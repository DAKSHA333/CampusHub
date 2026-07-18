package com.campushub.community.controller;

import com.campushub.common.ApiResponse;
import com.campushub.community.dto.CommunityReportRequest;
import com.campushub.community.dto.CommunityReportResponse;
import com.campushub.community.service.CommunityReportService;
import com.campushub.community.session.CommunityPrincipal;
import com.campushub.features.FeatureFlagService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/community/reports")
public class CommunityReportController {

    private final CommunityReportService reportService;
    private final FeatureFlagService featureFlagService;

    public CommunityReportController(CommunityReportService reportService, FeatureFlagService featureFlagService) {
        this.reportService = reportService;
        this.featureFlagService = featureFlagService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CommunityReportResponse>> create(
            @Valid @RequestBody CommunityReportRequest request,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Community report submitted successfully", reportService.createReport(request, principal)));
    }
}
