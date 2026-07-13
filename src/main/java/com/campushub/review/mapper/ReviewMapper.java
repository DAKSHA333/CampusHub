package com.campushub.review.mapper;

import com.campushub.review.dto.ReviewResponse;
import com.campushub.review.entity.Review;
import org.springframework.stereotype.Component;

/**
 * Maps review entities into response DTOs.
 */
@Component
public class ReviewMapper {

    /**
     * Converts a review entity to an API response.
     *
     * @param review source review
     * @return review response DTO
     */
    public ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getProfessor().getId(),
                review.getCourse().getId(),
                review.getSemester(),
                review.getRating(),
                review.getDifficulty(),
                review.getTitle(),
                review.getContent(),
                review.isAnonymous(),
                review.getStatus(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
