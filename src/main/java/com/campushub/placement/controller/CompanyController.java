package com.campushub.placement.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.placement.dto.CompanyResponse;
import com.campushub.placement.service.CompanyQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only placement company directory endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1/placement/companies")
public class CompanyController {

    private final CompanyQueryService companyQueryService;

    /**
     * Creates the controller.
     *
     * @param companyQueryService company query service
     */
    public CompanyController(CompanyQueryService companyQueryService) {
        this.companyQueryService = companyQueryService;
    }

    /**
     * Lists companies using optional name search.
     *
     * @param search optional company name search
     * @param page zero-based page index
     * @param size page size
     * @return company page
     */
    @Operation(summary = "List placement companies", description = "Returns a public paginated company directory sorted alphabetically by company name. Supports case-insensitive name search. Sector filtering is not exposed because V2 has no sector column.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Companies retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CompanyResponse>>> listCompanies(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "" + CompanyQueryService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + CompanyQueryService.DEFAULT_SIZE) @Min(1) @Max(CompanyQueryService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Companies retrieved successfully",
                PageResponse.from(companyQueryService.findCompanies(search, page, size))));
    }

    /**
     * Gets a company by id.
     *
     * @param companyId company identifier
     * @return company response
     */
    @Operation(summary = "Get placement company", description = "Returns a public company directory entry without placement entries.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Company retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Company not found")
    })
    @GetMapping("/{companyId}")
    public ResponseEntity<ApiResponse<CompanyResponse>> getCompany(@PathVariable @Min(1) Long companyId) {
        return ResponseEntity.ok(ApiResponse.success("Company retrieved successfully",
                companyQueryService.getCompany(companyId)));
    }
}
