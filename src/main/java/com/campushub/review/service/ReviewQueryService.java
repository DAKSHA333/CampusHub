package com.campushub.review.service;

import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.review.dto.RatingSummaryResponse;
import com.campushub.review.dto.ReviewResponse;
import com.campushub.review.entity.ReviewStatus;
import com.campushub.review.mapper.ReviewMapper;
import com.campushub.review.repository.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Read-only query service for review browsing and rating summaries.
 */
@Service
@Transactional(readOnly = true)
public class ReviewQueryService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;
    public static final String DEFAULT_SORT = "newest";

    private static final int AVERAGE_SCALE = 2;
    private static final int PUBLIC_RATING_THRESHOLD = 5;

    private final ReviewRepository reviewRepository;
    private final ProfessorRepository professorRepository;
    private final ReviewMapper reviewMapper;

    /**
     * Creates the service.
     *
     * @param reviewRepository review repository
     * @param professorRepository professor repository
     * @param reviewMapper review mapper
     */
    public ReviewQueryService(
            ReviewRepository reviewRepository,
            ProfessorRepository professorRepository,
            ReviewMapper reviewMapper
    ) {
        this.reviewRepository = reviewRepository;
        this.professorRepository = professorRepository;
        this.reviewMapper = reviewMapper;
    }

    /**
     * Finds visible professor reviews.
     *
     * @param professorId professor identifier
     * @param courseId optional course filter
     * @param semester optional semester filter
     * @param sort sort key
     * @param page page index
     * @param size page size
     * @return visible review page
     */
    public Page<ReviewResponse> findProfessorReviews(
            Long professorId,
            Long courseId,
            String semester,
            String sort,
            int page,
            int size
    ) {
        ensureProfessorExists(professorId);
        return reviewRepository.findVisibleReviewsByProfessor(
                        professorId,
                        courseId,
                        normalize(semester),
                        ReviewStatus.APPROVED,
                        PageRequest.of(page, size, sortFor(sort)))
                .map(reviewMapper::toResponse);
    }

    /**
     * Finds a visible review by id.
     *
     * @param reviewId review identifier
     * @return visible review response
     */
    public ReviewResponse getReview(Long reviewId) {
        return reviewRepository.findByIdAndStatus(reviewId, ReviewStatus.APPROVED)
                .map(reviewMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    /**
     * Summarizes visible ratings for a professor.
     *
     * @param professorId professor identifier
     * @return rating summary
     */
    public RatingSummaryResponse getProfessorRatingSummary(Long professorId) {
        ensureProfessorExists(professorId);
        ReviewRepository.ReviewRatingSummaryProjection summary =
                reviewRepository.summarizeProfessorRatings(professorId, ReviewStatus.APPROVED);

        long total = summary == null ? 0 : summary.getTotalReviewCount();
        boolean ratingsAvailable = total >= PUBLIC_RATING_THRESHOLD;
        return new RatingSummaryResponse(
                professorId,
                total,
                ratingsAvailable,
                ratingsAvailable ? round(summary == null ? null : summary.getAverageOverallRating()) : null,
                ratingsAvailable ? round(summary == null ? null : summary.getAverageDifficulty()) : null,
                null,
                null
        );
    }

    private void ensureProfessorExists(Long professorId) {
        if (!professorRepository.existsById(professorId)) {
            throw new ResourceNotFoundException("Professor not found");
        }
    }

    private Sort sortFor(String sort) {
        return switch (sort == null ? DEFAULT_SORT : sort) {
            case "oldest" -> Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));
            case "ratingHigh" -> Sort.by(Sort.Order.desc("rating"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
            case "ratingLow" -> Sort.by(Sort.Order.asc("rating"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
            default -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        };
    }

    private BigDecimal round(Double value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(AVERAGE_SCALE, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(value).setScale(AVERAGE_SCALE, RoundingMode.HALF_UP);
    }

    private String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
