package com.campushub.review.controller;

import com.campushub.exception.ConflictException;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.review.dto.RatingSummaryResponse;
import com.campushub.review.dto.ReviewCreateRequest;
import com.campushub.review.dto.ReviewResponse;
import com.campushub.review.dto.ReviewUpdateRequest;
import com.campushub.review.entity.ReviewStatus;
import com.campushub.review.service.ReviewQueryService;
import com.campushub.review.service.ReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReviewService reviewService;

    @MockBean
    private ReviewQueryService reviewQueryService;

    @Test
    void listProfessorReviewsShouldBePublicAndSupportFilters() throws Exception {
        when(reviewQueryService.findProfessorReviews(10L, 20L, "Fall 2026", "newest", 0, 5))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(
                        List.of(reviewResponse()),
                        org.springframework.data.domain.PageRequest.of(0, 5),
                        1));

        mockMvc.perform(get("/api/v1/professors/10/reviews")
                        .param("courseId", "20")
                        .param("semester", "Fall 2026")
                        .param("sort", "newest")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(100))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void listProfessorReviewsShouldReturnEmptyPageAndValidateParameters() throws Exception {
        when(reviewQueryService.findProfessorReviews(10L, null, null, "newest", 0, 20))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(
                        List.of(),
                        org.springframework.data.domain.PageRequest.of(0, 20),
                        0));

        mockMvc.perform(get("/api/v1/professors/10/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty());

        mockMvc.perform(get("/api/v1/professors/10/reviews").param("size", "101"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/professors/10/reviews").param("sort", "unknown"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getReviewAndSummaryShouldBePublicAndReturn404WhenMissing() throws Exception {
        when(reviewQueryService.getReview(100L)).thenReturn(reviewResponse());
        when(reviewQueryService.getReview(404L)).thenThrow(new ResourceNotFoundException("Review not found"));
        when(reviewQueryService.getProfessorRatingSummary(10L)).thenReturn(new RatingSummaryResponse(
                10L,
                2L,
                true,
                new BigDecimal("4.50"),
                new BigDecimal("3.50"),
                null,
                null));

        mockMvc.perform(get("/api/v1/reviews/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(100));

        mockMvc.perform(get("/api/v1/reviews/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Review not found"));

        mockMvc.perform(get("/api/v1/professors/10/rating-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalReviewCount").value(2))
                .andExpect(jsonPath("$.data.ratingsAvailable").value(true))
                .andExpect(jsonPath("$.data.averageOverallRating").value(4.50))
                .andExpect(jsonPath("$.data.averageTeachingQuality").doesNotExist());
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void createReviewShouldReturnCreatedResponse() throws Exception {
        when(reviewService.createReview(eq(10L), any(ReviewCreateRequest.class), eq("student@example.com")))
                .thenReturn(reviewResponse());

        mockMvc.perform(post("/api/v1/professors/10/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Review created successfully"))
                .andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.data.rating").value(5));

        verify(reviewService).createReview(eq(10L), any(ReviewCreateRequest.class), eq("student@example.com"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void createReviewShouldReturn404And409FromServiceRules() throws Exception {
        when(reviewService.createReview(eq(404L), any(ReviewCreateRequest.class), eq("student@example.com")))
                .thenThrow(new ResourceNotFoundException("Professor not found"));
        when(reviewService.createReview(eq(10L), any(ReviewCreateRequest.class), eq("student@example.com")))
                .thenThrow(new ConflictException("Course is not associated with this professor"));

        mockMvc.perform(post("/api/v1/professors/404/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Professor not found"));

        mockMvc.perform(post("/api/v1/professors/10/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Course is not associated with this professor"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void createReviewShouldRejectInvalidRatingAndBlankContent() throws Exception {
        mockMvc.perform(post("/api/v1/professors/10/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "courseId": 20,
                                  "semester": "Fall 2026",
                                  "rating": 6,
                                  "difficulty": 3,
                                  "content": "   ",
                                  "anonymous": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void updateAndDeleteShouldWorkForAuthenticatedOwner() throws Exception {
        when(reviewService.updateReview(eq(100L), any(ReviewUpdateRequest.class), eq("student@example.com")))
                .thenReturn(reviewResponse());

        mockMvc.perform(put("/api/v1/reviews/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Review updated successfully"))
                .andExpect(jsonPath("$.data.id").value(100));

        mockMvc.perform(delete("/api/v1/reviews/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Review deleted successfully"));

        verify(reviewService).updateReview(eq(100L), any(ReviewUpdateRequest.class), eq("student@example.com"));
        verify(reviewService).deleteReview(100L, "student@example.com");
    }

    @Test
    @WithMockUser(username = "other@example.com", roles = "STUDENT")
    void updateAndDeleteShouldReturn403ForNonOwner() throws Exception {
        when(reviewService.updateReview(eq(100L), any(ReviewUpdateRequest.class), eq("other@example.com")))
                .thenThrow(new ForbiddenException("Only the review owner may modify this review"));
        org.mockito.Mockito.doThrow(new ForbiddenException("Only the review owner may modify this review"))
                .when(reviewService).deleteReview(100L, "other@example.com");

        mockMvc.perform(put("/api/v1/reviews/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only the review owner may modify this review"));

        mockMvc.perform(delete("/api/v1/reviews/100"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only the review owner may modify this review"));
    }

    @Test
    void writeEndpointsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/professors/10/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/v1/reviews/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/v1/reviews/100"))
                .andExpect(status().isUnauthorized());
    }

    private String validCreateBody() {
        return """
                {
                  "courseId": 20,
                  "semester": "Fall 2026",
                  "rating": 5,
                  "difficulty": 3,
                  "title": "Helpful",
                  "content": "Great lectures",
                  "anonymous": false
                }
                """;
    }

    private String validUpdateBody() {
        return """
                {
                  "rating": 4,
                  "difficulty": 2,
                  "title": "Updated",
                  "content": "Updated content",
                  "anonymous": true
                }
                """;
    }

    private ReviewResponse reviewResponse() {
        return new ReviewResponse(
                100L,
                10L,
                20L,
                "Fall 2026",
                5,
                3,
                "Helpful",
                "Great lectures",
                false,
                ReviewStatus.APPROVED,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-11T00:00:00Z")
        );
    }
}
