package com.campushub.review.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.review.dto.RatingSummaryResponse;
import com.campushub.review.dto.ReviewCreateRequest;
import com.campushub.review.dto.ReviewResponse;
import com.campushub.review.dto.ReviewUpdateRequest;
import com.campushub.review.service.ReviewQueryService;
import com.campushub.review.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Review write endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewService reviewService;
    private final ReviewQueryService reviewQueryService;

    /**
     * Creates the controller.
     *
     * @param reviewService review service
     * @param reviewQueryService review query service
     */
    public ReviewController(ReviewService reviewService, ReviewQueryService reviewQueryService) {
        this.reviewService = reviewService;
        this.reviewQueryService = reviewQueryService;
    }

    /**
     * Lists visible reviews for a professor.
     *
     * @param professorId professor identifier
     * @param courseId optional course filter
     * @param semester optional semester filter
     * @param sort sort key
     * @param page zero-based page index
     * @param size page size
     * @return review page
     */
    @Operation(summary = "List professor reviews", description = "Returns public approved reviews for a professor with optional course and semester filters.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Reviews retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Professor not found")
    })
    @GetMapping("/professors/{professorId}/reviews")
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> listProfessorReviews(
            @PathVariable @Min(1) Long professorId,
            @RequestParam(required = false) @Min(1) Long courseId,
            @RequestParam(required = false) @Size(max = 50) String semester,
            @RequestParam(defaultValue = ReviewQueryService.DEFAULT_SORT)
            @Pattern(regexp = "newest|oldest|ratingHigh|ratingLow",
                    message = "Sort must be one of newest, oldest, ratingHigh, ratingLow") String sort,
            @RequestParam(defaultValue = "" + ReviewQueryService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + ReviewQueryService.DEFAULT_SIZE) @Min(1) @Max(ReviewQueryService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Reviews retrieved successfully",
                PageResponse.from(reviewQueryService.findProfessorReviews(professorId, courseId, semester, sort, page, size))));
    }

    /**
     * Gets a visible review.
     *
     * @param reviewId review identifier
     * @return review response
     */
    @Operation(summary = "Get review", description = "Returns a public approved review by identifier.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Review retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Review not found")
    })
    @GetMapping("/reviews/{reviewId}")
    public ResponseEntity<ApiResponse<ReviewResponse>> getReview(@PathVariable @Min(1) Long reviewId) {
        return ResponseEntity.ok(ApiResponse.success("Review retrieved successfully",
                reviewQueryService.getReview(reviewId)));
    }

    /**
     * Gets professor rating summary.
     *
     * @param professorId professor identifier
     * @return rating summary
     */
    @Operation(summary = "Get professor rating summary", description = "Returns public aggregate ratings rounded half-up to two decimal places. Teaching quality and attendance strictness are null because V2 does not define those columns.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rating summary retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Professor not found")
    })
    @GetMapping("/professors/{professorId}/rating-summary")
    public ResponseEntity<ApiResponse<RatingSummaryResponse>> getProfessorRatingSummary(
            @PathVariable @Min(1) Long professorId
    ) {
        return ResponseEntity.ok(ApiResponse.success("Rating summary retrieved successfully",
                reviewQueryService.getProfessorRatingSummary(professorId)));
    }

    /**
     * Creates a professor/course review.
     *
     * @param professorId professor identifier
     * @param request request payload
     * @param principal authenticated principal
     * @return created review
     */
    @Operation(summary = "Create review", description = "Creates one authenticated student review for a professor/course/semester.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Review created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Professor or course not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Duplicate review or invalid professor-course association")
    })
    @PostMapping("/professors/{professorId}/reviews")
    public ResponseEntity<ApiResponse<ReviewResponse>> createReview(
            @PathVariable @Min(1) Long professorId,
            @Valid @RequestBody ReviewCreateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Review created successfully",
                        reviewService.createReview(professorId, request, principal.getUsername())));
    }

    /**
     * Updates an owned review.
     *
     * @param reviewId review identifier
     * @param request request payload
     * @param principal authenticated principal
     * @return updated review
     */
    @Operation(summary = "Update review", description = "Updates a review owned by the authenticated user.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Review updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Only the owner can update the review"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Review not found")
    })
    @PutMapping("/reviews/{reviewId}")
    public ResponseEntity<ApiResponse<ReviewResponse>> updateReview(
            @PathVariable @Min(1) Long reviewId,
            @Valid @RequestBody ReviewUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Review updated successfully",
                reviewService.updateReview(reviewId, request, principal.getUsername())));
    }

    /**
     * Deletes an owned review.
     *
     * @param reviewId review identifier
     * @param principal authenticated principal
     * @return success response
     */
    @Operation(summary = "Delete review", description = "Deletes a review owned by the authenticated user.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Review deleted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Only the owner can delete the review"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Review not found")
    })
    @DeleteMapping("/reviews/{reviewId}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
            @PathVariable @Min(1) Long reviewId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        reviewService.deleteReview(reviewId, principal.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Review deleted successfully"));
    }
}
