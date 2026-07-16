package com.campushub.features;

import com.campushub.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public feature discovery endpoint for frontend navigation.
 */
@RestController
@RequestMapping("/api/v1/features")
public class FeatureController {

    private final FeatureFlagService featureFlagService;

    public FeatureController(FeatureFlagService featureFlagService) {
        this.featureFlagService = featureFlagService;
    }

    @Operation(summary = "List public feature flags", description = "Returns safe public module availability flags.")
    @GetMapping
    public ResponseEntity<ApiResponse<FeatureFlagsResponse>> getFeatures() {
        return ResponseEntity.ok(ApiResponse.success("Feature flags retrieved successfully", featureFlagService.publicFlags()));
    }
}
