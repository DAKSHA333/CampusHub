package com.campushub.placement.controller;

import com.campushub.common.ApiResponse;
import com.campushub.placement.dto.HelpfulVoteResponse;
import com.campushub.placement.service.HelpfulVoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Helpful vote endpoints for placement entries.
 */
@Validated
@RestController
@RequestMapping("/api/v1/placement/entries/{entryId}/helpful")
public class HelpfulVoteController {

    private final HelpfulVoteService helpfulVoteService;

    /**
     * Creates the controller.
     *
     * @param helpfulVoteService helpful vote service
     */
    public HelpfulVoteController(HelpfulVoteService helpfulVoteService) {
        this.helpfulVoteService = helpfulVoteService;
    }

    /**
     * Adds the current user's helpful vote.
     *
     * @param entryId placement entry identifier
     * @param principal authenticated principal
     * @return helpful vote state
     */
    @Operation(summary = "Mark placement entry helpful", description = "Adds the authenticated user's helpful vote. Duplicate votes are treated as idempotent success. Users may vote on their own entries.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Helpful vote saved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Placement entry not found")
    })
    @PostMapping
    public ResponseEntity<ApiResponse<HelpfulVoteResponse>> addHelpfulVote(
            @PathVariable @Min(1) Long entryId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Helpful vote saved successfully",
                helpfulVoteService.addVote(entryId, principal.getUsername())));
    }

    /**
     * Removes the current user's helpful vote.
     *
     * @param entryId placement entry identifier
     * @param principal authenticated principal
     * @return helpful vote state
     */
    @Operation(summary = "Remove placement entry helpful vote", description = "Removes the authenticated user's helpful vote. Missing votes are treated as idempotent success.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Helpful vote removed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Placement entry not found")
    })
    @DeleteMapping
    public ResponseEntity<ApiResponse<HelpfulVoteResponse>> removeHelpfulVote(
            @PathVariable @Min(1) Long entryId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Helpful vote removed successfully",
                helpfulVoteService.removeVote(entryId, principal.getUsername())));
    }

    /**
     * Gets helpful vote state.
     *
     * @param entryId placement entry identifier
     * @param principal optional authenticated principal
     * @return helpful vote state
     */
    @Operation(summary = "Get placement entry helpful vote state", description = "Returns helpful count publicly. When authenticated, votedByCurrentUser reflects the current user's vote; anonymous requests return false.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Helpful vote state retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Placement entry not found")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<HelpfulVoteResponse>> getHelpfulVoteState(
            @PathVariable @Min(1) Long entryId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        HelpfulVoteResponse response = principal == null
                ? helpfulVoteService.getVoteState(entryId)
                : helpfulVoteService.getVoteState(entryId, principal.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Helpful vote state retrieved successfully", response));
    }
}
