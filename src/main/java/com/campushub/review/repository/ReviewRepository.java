package com.campushub.review.repository;

import com.campushub.review.entity.Review;
import com.campushub.review.entity.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Persistence access for professor/course reviews.
 */
public interface ReviewRepository extends JpaRepository<Review, Long> {

    /**
     * Checks whether a user already reviewed a professor/course/semester.
     *
     * @param userId user identifier
     * @param professorId professor identifier
     * @param courseId course identifier
     * @param semester semester value
     * @return true when a duplicate review exists
     */
    boolean existsByUser_IdAndProfessor_IdAndCourse_IdAndSemesterIgnoreCase(
            Long userId,
            Long professorId,
            Long courseId,
            String semester
    );

    /**
     * Finds visible reviews for a professor using optional filters.
     *
     * @param professorId professor identifier
     * @param courseId optional course identifier
     * @param semester optional semester filter
     * @param status visible review status
     * @param pageable pagination information
     * @return matching reviews
     */
    @EntityGraph(attributePaths = {"professor", "course", "user"})
    @Query("""
            select review
            from Review review
            where review.professor.id = :professorId
              and review.status = :status
              and (:courseId is null or review.course.id = :courseId)
              and (:semester is null or lower(review.semester) = lower(:semester))
            """)
    Page<Review> findVisibleReviewsByProfessor(
            @Param("professorId") Long professorId,
            @Param("courseId") Long courseId,
            @Param("semester") String semester,
            @Param("status") ReviewStatus status,
            Pageable pageable
    );

    /**
     * Finds a visible review by id.
     *
     * @param id review identifier
     * @param status visible review status
     * @return matching review if present
     */
    @EntityGraph(attributePaths = {"professor", "course", "user"})
    Optional<Review> findByIdAndStatus(Long id, ReviewStatus status);

    /**
     * Aggregates visible ratings for a professor.
     *
     * @param professorId professor identifier
     * @param status visible review status
     * @return rating summary projection
     */
    @Query("""
            select count(review.id) as totalReviewCount,
                   avg(review.rating) as averageOverallRating,
                   avg(review.difficulty) as averageDifficulty
            from Review review
            where review.professor.id = :professorId
              and review.status = :status
            """)
    ReviewRatingSummaryProjection summarizeProfessorRatings(
            @Param("professorId") Long professorId,
            @Param("status") ReviewStatus status
    );

    /**
     * Projection for professor review rating aggregates.
     */
    interface ReviewRatingSummaryProjection {

        /**
         * Returns total visible reviews.
         *
         * @return total review count
         */
        long getTotalReviewCount();

        /**
         * Returns average overall rating.
         *
         * @return average rating
         */
        Double getAverageOverallRating();

        /**
         * Returns average difficulty.
         *
         * @return average difficulty
         */
        Double getAverageDifficulty();
    }
}
