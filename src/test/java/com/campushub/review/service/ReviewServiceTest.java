package com.campushub.review.service;

import com.campushub.auth.entity.Role;
import com.campushub.course.entity.Course;
import com.campushub.course.repository.CourseRepository;
import com.campushub.course.repository.ProfessorCourseRepository;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.review.dto.ReviewCreateRequest;
import com.campushub.review.dto.ReviewUpdateRequest;
import com.campushub.review.entity.Review;
import com.campushub.review.mapper.ReviewMapper;
import com.campushub.review.repository.ReviewRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProfessorRepository professorRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private ProfessorCourseRepository professorCourseRepository;

    @Mock
    private UserRepository userRepository;

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(
                reviewRepository,
                professorRepository,
                courseRepository,
                professorCourseRepository,
                userRepository,
                new ReviewMapper());
    }

    @Test
    void createReviewShouldPersistAuthenticatedUsersReview() {
        User user = user(1L, "student@example.com");
        Professor professor = professor(10L);
        Course course = course(20L);
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));
        when(professorRepository.findById(10L)).thenReturn(Optional.of(professor));
        when(courseRepository.findById(20L)).thenReturn(Optional.of(course));
        when(professorCourseRepository.existsByProfessor_IdAndCourse_Id(10L, 20L)).thenReturn(true);
        when(reviewRepository.existsByUser_IdAndProfessor_IdAndCourse_IdAndSemesterIgnoreCase(1L, 10L, 20L, "Fall 2026"))
                .thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(invocation -> {
            Review review = invocation.getArgument(0);
            ReflectionTestUtils.setField(review, "id", 100L);
            ReflectionTestUtils.setField(review, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
            ReflectionTestUtils.setField(review, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
            return review;
        });

        var response = reviewService.createReview(10L, createRequest(), "student@example.com");

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.content()).isEqualTo("Great lectures");
        assertThat(response.semester()).isEqualTo("Fall 2026");
    }

    @Test
    void createReviewShouldReturn404ForMissingProfessorOrCourse() {
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user(1L, "student@example.com")));
        when(professorRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.createReview(10L, createRequest(), "student@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Professor not found");

        when(professorRepository.findById(10L)).thenReturn(Optional.of(professor(10L)));
        when(courseRepository.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.createReview(10L, createRequest(), "student@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course not found");
    }

    @Test
    void createReviewShouldRejectUnassociatedCourseAndDuplicateReview() {
        stubCreateDependencies();
        when(professorCourseRepository.existsByProfessor_IdAndCourse_Id(10L, 20L)).thenReturn(false);

        assertThatThrownBy(() -> reviewService.createReview(10L, createRequest(), "student@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Course is not associated with this professor");

        when(professorCourseRepository.existsByProfessor_IdAndCourse_Id(10L, 20L)).thenReturn(true);
        when(reviewRepository.existsByUser_IdAndProfessor_IdAndCourse_IdAndSemesterIgnoreCase(1L, 10L, 20L, "Fall 2026"))
                .thenReturn(true);

        assertThatThrownBy(() -> reviewService.createReview(10L, createRequest(), "student@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("You have already reviewed this professor and course for the semester");
    }

    @Test
    void createReviewShouldConvertDatabaseUniquenessViolationToConflict() {
        stubCreateDependencies();
        when(professorCourseRepository.existsByProfessor_IdAndCourse_Id(10L, 20L)).thenReturn(true);
        when(reviewRepository.existsByUser_IdAndProfessor_IdAndCourse_IdAndSemesterIgnoreCase(1L, 10L, 20L, "Fall 2026"))
                .thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> reviewService.createReview(10L, createRequest(), "student@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("You have already reviewed this professor and course for the semester");
    }

    @Test
    void updateAndDeleteShouldRequireOwnership() {
        User owner = user(1L, "owner@example.com");
        Review review = review(100L, owner);
        when(userRepository.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(owner));
        when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));
        when(reviewRepository.save(review)).thenReturn(review);

        var response = reviewService.updateReview(100L, updateRequest(), "owner@example.com");

        assertThat(response.rating()).isEqualTo(4);
        assertThat(response.content()).isEqualTo("Updated content");

        reviewService.deleteReview(100L, "owner@example.com");
        verify(reviewRepository).delete(review);
    }

    @Test
    void updateAndDeleteShouldReturn403ForNonOwner() {
        User owner = user(1L, "owner@example.com");
        User other = user(2L, "other@example.com");
        when(userRepository.findByEmailIgnoreCase("other@example.com")).thenReturn(Optional.of(other));
        when(reviewRepository.findById(100L)).thenReturn(Optional.of(review(100L, owner)));

        assertThatThrownBy(() -> reviewService.updateReview(100L, updateRequest(), "other@example.com"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Only the review owner may modify this review");
        assertThatThrownBy(() -> reviewService.deleteReview(100L, "other@example.com"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Only the review owner may modify this review");
    }

    private void stubCreateDependencies() {
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user(1L, "student@example.com")));
        when(professorRepository.findById(10L)).thenReturn(Optional.of(professor(10L)));
        when(courseRepository.findById(20L)).thenReturn(Optional.of(course(20L)));
    }

    private ReviewCreateRequest createRequest() {
        return new ReviewCreateRequest(20L, " Fall 2026 ", 5, 3, " Helpful ", " Great lectures ", false);
    }

    private ReviewUpdateRequest updateRequest() {
        return new ReviewUpdateRequest(4, 2, " Updated ", " Updated content ", true);
    }

    private Review review(Long id, User user) {
        Review review = new Review();
        ReflectionTestUtils.setField(review, "id", id);
        ReflectionTestUtils.setField(review, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(review, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        review.setUser(user);
        review.setProfessor(professor(10L));
        review.setCourse(course(20L));
        review.setSemester("Fall 2026");
        review.setRating(5);
        review.setContent("Original content");
        return review;
    }

    private User user(Long id, String email) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        ReflectionTestUtils.setField(user, "uuid", UUID.randomUUID());
        ReflectionTestUtils.setField(user, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(user, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        user.setEmail(email);
        user.setFullName("Student");
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        return user;
    }

    private Professor professor(Long id) {
        Professor professor = new Professor();
        ReflectionTestUtils.setField(professor, "id", id);
        ReflectionTestUtils.setField(professor, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(professor, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        professor.setFullName("Dr. Rao");
        professor.setDepartment("Computer Engineering");
        return professor;
    }

    private Course course(Long id) {
        Course course = new Course();
        ReflectionTestUtils.setField(course, "id", id);
        ReflectionTestUtils.setField(course, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(course, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        course.setCode("CSE101");
        course.setTitle("Data Structures");
        course.setDepartment("Computer Engineering");
        return course;
    }
}
