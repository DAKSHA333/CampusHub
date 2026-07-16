package com.campushub.marketplace.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.marketplace.dto.MarketplaceListingRequest;
import com.campushub.marketplace.dto.MarketplaceListingResponse;
import com.campushub.marketplace.dto.UpdateMarketplaceStatusRequest;
import com.campushub.marketplace.entity.MarketplaceCategory;
import com.campushub.marketplace.entity.MarketplaceCondition;
import com.campushub.marketplace.entity.MarketplaceListingStatus;
import com.campushub.marketplace.service.MarketplaceService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * Marketplace endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1")
public class MarketplaceController {

    private final MarketplaceService marketplaceService;

    public MarketplaceController(MarketplaceService marketplaceService) {
        this.marketplaceService = marketplaceService;
    }

    @Operation(summary = "List marketplace listings", description = "Lists active listings by default and redacts contact values unless the user is verified.")
    @GetMapping("/marketplace/listings")
    public ResponseEntity<ApiResponse<PageResponse<MarketplaceListingResponse>>> list(
            @RequestParam(required = false) MarketplaceCategory category,
            @RequestParam(required = false) MarketplaceCondition condition,
            @RequestParam(required = false) BigDecimal minimumPrice,
            @RequestParam(required = false) BigDecimal maximumPrice,
            @RequestParam(required = false) @Size(max = 150) String location,
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) MarketplaceListingStatus status,
            @RequestParam(defaultValue = "" + MarketplaceService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + MarketplaceService.DEFAULT_SIZE) @Min(1) @Max(MarketplaceService.MAX_SIZE) int size,
            @AuthenticationPrincipal UserDetails principal
    ) {
        String email = principal == null ? null : principal.getUsername();
        return ResponseEntity.ok(ApiResponse.success("Marketplace listings retrieved successfully",
                PageResponse.from(marketplaceService.list(category, condition, minimumPrice, maximumPrice,
                        location, search, status, page, size, email))));
    }

    @GetMapping("/marketplace/listings/{id}")
    public ResponseEntity<ApiResponse<MarketplaceListingResponse>> get(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        String email = principal == null ? null : principal.getUsername();
        return ResponseEntity.ok(ApiResponse.success("Marketplace listing retrieved successfully", marketplaceService.get(id, email)));
    }

    @PostMapping("/marketplace/listings")
    public ResponseEntity<ApiResponse<MarketplaceListingResponse>> create(
            @Valid @RequestBody MarketplaceListingRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Marketplace listing created successfully", marketplaceService.create(request, principal.getUsername())));
    }

    @PutMapping("/marketplace/listings/{id}")
    public ResponseEntity<ApiResponse<MarketplaceListingResponse>> update(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody MarketplaceListingRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Marketplace listing updated successfully",
                marketplaceService.update(id, request, principal.getUsername())));
    }

    @DeleteMapping("/marketplace/listings/{id}")
    public ResponseEntity<ApiResponse<Void>> close(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        marketplaceService.close(id, principal.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Marketplace listing closed successfully"));
    }

    @PatchMapping("/marketplace/listings/{id}/status")
    public ResponseEntity<ApiResponse<MarketplaceListingResponse>> updateStatus(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody UpdateMarketplaceStatusRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Marketplace listing status updated successfully",
                marketplaceService.updateStatus(id, request.status(), principal.getUsername())));
    }

    @PostMapping("/marketplace/listings/{id}/favorites")
    public ResponseEntity<ApiResponse<MarketplaceListingResponse>> favorite(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(ApiResponse.success("Marketplace favorite saved successfully",
                marketplaceService.favorite(id, principal.getUsername())));
    }

    @DeleteMapping("/marketplace/listings/{id}/favorites")
    public ResponseEntity<ApiResponse<Void>> removeFavorite(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        marketplaceService.removeFavorite(id, principal.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Marketplace favorite removed successfully"));
    }

    @GetMapping("/users/me/marketplace-listings")
    public ResponseEntity<ApiResponse<PageResponse<MarketplaceListingResponse>>> myListings(
            @RequestParam(defaultValue = "" + MarketplaceService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + MarketplaceService.DEFAULT_SIZE) @Min(1) @Max(MarketplaceService.MAX_SIZE) int size,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("My marketplace listings retrieved successfully",
                PageResponse.from(marketplaceService.myListings(principal.getUsername(), page, size))));
    }

    @GetMapping("/users/me/marketplace-favorites")
    public ResponseEntity<ApiResponse<PageResponse<MarketplaceListingResponse>>> myFavorites(
            @RequestParam(defaultValue = "" + MarketplaceService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + MarketplaceService.DEFAULT_SIZE) @Min(1) @Max(MarketplaceService.MAX_SIZE) int size,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("My marketplace favorites retrieved successfully",
                PageResponse.from(marketplaceService.myFavorites(principal.getUsername(), page, size))));
    }
}
