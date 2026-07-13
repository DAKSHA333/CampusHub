package com.campushub.placement.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.placement.dto.PlacementEntryCreateRequest;
import com.campushub.placement.dto.PlacementEntryResponse;
import com.campushub.placement.dto.PlacementEntryUpdateRequest;
import com.campushub.placement.service.PlacementEntryQueryService;
import com.campushub.placement.service.PlacementEntryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Placement entry creation and browsing endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1/placement")
public class PlacementEntryController {

    private final PlacementEntryService placementEntryService;
    private final PlacementEntryQueryService placementEntryQueryService;

    /**
     * Creates the controller.
     *
     * @param placementEntryService placement entry command service
     * @param placementEntryQueryService placement entry query service
     */
    public PlacementEntryController(
            PlacementEntryService placementEntryService,
            PlacementEntryQueryService placementEntryQueryService
    ) {
        this.placementEntryService = placementEntryService;
        this.placementEntryQueryService = placementEntryQueryService;
    }

    /**
     * Creates an authenticated placement entry for a company.
     *
     * @param companyId company identifier
     * @param request request payload
     * @param principal authenticated principal
     * @return created placement entry
     */
    @Operation(summary = "Create placement entry", description = "Creates an authenticated placement entry for a company. Contributor identity is taken from the validated JWT security context.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Placement entry created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Company not found")
    })
    @PostMapping("/companies/{companyId}/entries")
    public ResponseEntity<ApiResponse<PlacementEntryResponse>> createEntry(
            @PathVariable @Min(1) Long companyId,
            @Valid @RequestBody PlacementEntryCreateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Placement entry created successfully",
                        placementEntryService.createEntry(companyId, request, principal.getUsername())));
    }

    /**
     * Lists public placement entries for a company.
     *
     * @param companyId company identifier
     * @param type optional entry type filter
     * @param role optional role filter
     * @param graduationYear optional graduation year filter
     * @param difficulty optional difficulty filter
     * @param page page index
     * @param size page size
     * @return placement entry page
     */
    @Operation(summary = "List company placement entries", description = "Returns public approved placement entries for a company, newest first, with optional type, role, graduation year, and difficulty filters.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Placement entries retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Company not found")
    })
    @GetMapping("/companies/{companyId}/entries")
    public ResponseEntity<ApiResponse<PageResponse<PlacementEntryResponse>>> listCompanyEntries(
            @PathVariable @Min(1) Long companyId,
            @RequestParam(required = false) @Size(max = 30) String type,
            @RequestParam(required = false) @Size(max = 150) String role,
            @RequestParam(required = false) @Min(2000) @Max(2100) Integer graduationYear,
            @RequestParam(required = false) @Min(1) @Max(5) Integer difficulty,
            @RequestParam(defaultValue = "" + PlacementEntryQueryService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + PlacementEntryQueryService.DEFAULT_SIZE) @Min(1) @Max(PlacementEntryQueryService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Placement entries retrieved successfully",
                PageResponse.from(placementEntryQueryService.findCompanyEntries(
                        companyId, type, role, graduationYear, difficulty, page, size))));
    }

    /**
     * Gets a public placement entry.
     *
     * @param entryId placement entry identifier
     * @return placement entry response
     */
    @Operation(summary = "Get placement entry", description = "Returns a public approved placement entry without exposing contributor email or private user data.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Placement entry retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Placement entry not found")
    })
    @GetMapping("/entries/{entryId}")
    public ResponseEntity<ApiResponse<PlacementEntryResponse>> getEntry(@PathVariable @Min(1) Long entryId) {
        return ResponseEntity.ok(ApiResponse.success("Placement entry retrieved successfully",
                placementEntryQueryService.getEntry(entryId)));
    }

    /**
     * Updates an owned placement entry.
     *
     * @param entryId placement entry identifier
     * @param request request payload
     * @param principal authenticated principal
     * @return updated placement entry
     */
    @Operation(summary = "Update placement entry", description = "Updates user-editable fields for an entry owned by the authenticated contributor. Company, contributor, status, helpful count, and timestamps cannot be changed.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Placement entry updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Only the contributor can update the entry"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Placement entry not found")
    })
    @PutMapping("/entries/{entryId}")
    public ResponseEntity<ApiResponse<PlacementEntryResponse>> updateEntry(
            @PathVariable @Min(1) Long entryId,
            @Valid @RequestBody PlacementEntryUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Placement entry updated successfully",
                placementEntryService.updateEntry(entryId, request, principal.getUsername())));
    }

    /**
     * Deletes an owned placement entry.
     *
     * @param entryId placement entry identifier
     * @param principal authenticated principal
     * @return success response
     */
    @Operation(summary = "Delete placement entry", description = "Hard-deletes an entry owned by the authenticated contributor. Dependent helpful votes are removed by the database ON DELETE CASCADE constraint.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Placement entry deleted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Only the contributor can delete the entry"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Placement entry not found")
    })
    @DeleteMapping("/entries/{entryId}")
    public ResponseEntity<ApiResponse<Void>> deleteEntry(
            @PathVariable @Min(1) Long entryId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        placementEntryService.deleteEntry(entryId, principal.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Placement entry deleted successfully"));
    }
}
