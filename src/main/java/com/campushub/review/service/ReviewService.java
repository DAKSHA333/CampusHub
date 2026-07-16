package com.campushub.review.service;

import com.campushub.course.entity.Course;
import com.campushub.course.repository.CourseRepository;
import com.campushub.course.repository.ProfessorCourseRepository;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.review.dto.ReviewCreateRequest;
import com.campushub.review.dto.ReviewResponse;
import com.campushub.review.dto.ReviewUpdateRequest;
import com.campushub.review.entity.Review;
import com.campushub.review.entity.ReviewStatus;
import com.campushub.review.mapper.ReviewMapper;
import com.campushub.review.repository.ReviewRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Write workflow for professor/course reviews.
 */
@Service
public class ReviewService {

    private static final String DUPLICATE_REVIEW_MESSAGE = "You have already reviewed this professor and course";

    private final ReviewRepository reviewRepository;
    private final ProfessorRepository professorRepository;
    private final CourseRepository courseRepository;
    private final ProfessorCourseRepository professorCourseRepository;
    private final UserRepository userRepository;
    private final VerifiedAccountGuard verifiedAccountGuard;
    private final ReviewMapper reviewMapper;

    /**
     * Creates the service.
     *
     * @param reviewRepository review repository
     * @param professorRepository professor repository
     * @param courseRepository course repository
     * @param professorCourseRepository professor-course repository
     * @param userRepository user repository
     * @param verifiedAccountGuard verified-account guard
     * @param reviewMapper review mapper
     */
    public ReviewService(
            ReviewRepository reviewRepository,
            ProfessorRepository professorRepository,
            CourseRepository courseRepository,
            ProfessorCourseRepository professorCourseRepository,
            UserRepository userRepository,
            VerifiedAccountGuard verifiedAccountGuard,
            ReviewMapper reviewMapper
    ) {
        this.reviewRepository = reviewRepository;
        this.professorRepository = professorRepository;
        this.courseRepository = courseRepository;
        this.professorCourseRepository = professorCourseRepository;
        this.userRepository = userRepository;
        this.verifiedAccountGuard = verifiedAccountGuard;
        this.reviewMapper = reviewMapper;
    }

    /**
     * Creates a review for the authenticated user.
     *
     * @param professorId professor identifier
     * @param request request payload
     * @param authenticatedEmail authenticated principal email
     * @return created review
     */
    @Transactional
    public ReviewResponse createReview(Long professorId, ReviewCreateRequest request, String authenticatedEmail) {
        User user = currentUser(authenticatedEmail);
        verifiedAccountGuard.requireVerified(user);
        Professor professor = professorRepository.findById(professorId)
                .orElseThrow(() -> new ResourceNotFoundException("Professor not found"));
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        String semester = trimRequired(request.semester());

        validateProfessorCourseAssociation(professor.getId(), course.getId());

        if (reviewRepository.existsByUser_IdAndProfessor_IdAndCourse_Id(
                user.getId(), professor.getId(), course.getId())) {
            throw new ConflictException(DUPLICATE_REVIEW_MESSAGE);
        }

        Review review = new Review();
        review.setUser(user);
        review.setProfessor(professor);
        review.setCourse(course);
        review.setSemester(semester);
        applyReviewFields(review, request.rating(), request.difficulty(), request.title(), request.content(), request.anonymous());
        review.setStatus(ReviewStatus.APPROVED);

        try {
            return reviewMapper.toResponse(reviewRepository.saveAndFlush(review));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException(DUPLICATE_REVIEW_MESSAGE);
        }
    }

    /**
     * Updates an owned review.
     *
     * @param reviewId review identifier
     * @param request request payload
     * @param authenticatedEmail authenticated principal email
     * @return updated review
     */
    @Transactional
    public ReviewResponse updateReview(Long reviewId, ReviewUpdateRequest request, String authenticatedEmail) {
        User user = currentUser(authenticatedEmail);
        verifiedAccountGuard.requireVerified(user);
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        ensureOwner(review, user);

        applyReviewFields(review, request.rating(), request.difficulty(), request.title(), request.content(), request.anonymous());
        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    /**
     * Deletes an owned review.
     *
     * @param reviewId review identifier
     * @param authenticatedEmail authenticated principal email
     */
    @Transactional
    public void deleteReview(Long reviewId, String authenticatedEmail) {
        User user = currentUser(authenticatedEmail);
        verifiedAccountGuard.requireVerified(user);
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        ensureOwner(review, user);
        reviewRepository.delete(review);
    }

    private void applyReviewFields(
            Review review,
            Integer rating,
            Integer difficulty,
            String title,
            String content,
            boolean anonymous
    ) {
        review.setRating(rating);
        review.setDifficulty(difficulty);
        review.setTitle(trimOptional(title));
        review.setContent(trimRequired(content));
        review.setAnonymous(anonymous);
    }

    private void validateProfessorCourseAssociation(Long professorId, Long courseId) {
        if (!professorCourseRepository.existsByProfessor_IdAndCourse_Id(professorId, courseId)) {
            throw new ConflictException("Course is not associated with this professor");
        }
    }

    private void ensureOwner(Review review, User user) {
        if (!review.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Only the review owner may modify this review");
        }
    }

    private User currentUser(String authenticatedEmail) {
        return userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String trimRequired(String value) {
        return value.trim();
    }

    private String trimOptional(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
