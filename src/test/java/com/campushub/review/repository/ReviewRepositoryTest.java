package com.campushub.review.repository;

import com.campushub.auth.entity.Role;
import com.campushub.course.entity.Course;
import com.campushub.course.entity.ProfessorCourse;
import com.campushub.course.repository.CourseRepository;
import com.campushub.course.repository.ProfessorCourseRepository;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.review.entity.Review;
import com.campushub.review.entity.ReviewStatus;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceUnitUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:review_repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class ReviewRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ProfessorCourseRepository professorCourseRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistReviewAndDetectExistingReview() {
        Seed seed = seedReviewGraph("student1@example.com", "CSE101");
        reviewRepository.saveAndFlush(review(seed));

        assertThat(reviewRepository.existsByUser_IdAndProfessor_IdAndCourse_Id(
                seed.user().getId(), seed.professor().getId(), seed.course().getId())).isTrue();
    }

    @Test
    void shouldEnforceUniqueReviewPerUserProfessorCourse() {
        Seed seed = seedReviewGraph("student2@example.com", "CSE102");
        reviewRepository.saveAndFlush(review(seed));

        Review duplicate = review(seed);
        duplicate.setSemester("Spring 2027");

        assertThatThrownBy(() -> reviewRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldListOnlyApprovedReviewsWithFiltersAndLoadedAssociations() {
        Seed seed = seedReviewGraph("student3@example.com", "CSE103");
        Review approved = review(seed);
        reviewRepository.saveAndFlush(approved);
        Review hidden = review(seedReviewGraph("student4@example.com", "CSE103B"));
        hidden.setStatus(ReviewStatus.HIDDEN);
        reviewRepository.saveAndFlush(hidden);
        entityManager.clear();

        var page = reviewRepository.findVisibleReviewsByProfessor(
                seed.professor().getId(),
                seed.course().getId(),
                "fall 2026",
                ReviewStatus.APPROVED,
                org.springframework.data.domain.PageRequest.of(0, 10));

        PersistenceUnitUtil persistenceUnitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().getFirst().getId()).isEqualTo(approved.getId());
        assertThat(persistenceUnitUtil.isLoaded(page.getContent().getFirst().getCourse())).isTrue();
        assertThat(persistenceUnitUtil.isLoaded(page.getContent().getFirst().getUser())).isTrue();
    }

    @Test
    void shouldListApprovedReviewsWhenOptionalFiltersAreNull() {
        Seed seed = seedReviewGraph("student-null-filters@example.com", "CSE105");
        Review approved = review(seed);
        reviewRepository.saveAndFlush(approved);
        entityManager.clear();

        var page = reviewRepository.findVisibleReviewsByProfessor(
                seed.professor().getId(),
                null,
                null,
                ReviewStatus.APPROVED,
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().getFirst().getId()).isEqualTo(approved.getId());
    }

    @Test
    void shouldAggregateOnlyApprovedReviews() {
        Seed seed = seedReviewGraph("student5@example.com", "CSE104");
        Review first = review(seed);
        first.setRating(5);
        first.setDifficulty(3);
        reviewRepository.saveAndFlush(first);

        Seed secondSeed = seedReviewGraph("student6@example.com", "CSE104B");
        Review second = review(secondSeed);
        second.setProfessor(seed.professor());
        second.setRating(4);
        second.setDifficulty(4);
        reviewRepository.saveAndFlush(second);

        Seed hiddenSeed = seedReviewGraph("student7@example.com", "CSE104C");
        Review hidden = review(hiddenSeed);
        hidden.setProfessor(seed.professor());
        hidden.setRating(1);
        hidden.setDifficulty(1);
        hidden.setStatus(ReviewStatus.HIDDEN);
        reviewRepository.saveAndFlush(hidden);

        var summary = reviewRepository.summarizeProfessorRatings(seed.professor().getId(), ReviewStatus.APPROVED);

        assertThat(summary.getTotalReviewCount()).isEqualTo(2);
        assertThat(summary.getAverageOverallRating()).isEqualTo(4.5);
        assertThat(summary.getAverageDifficulty()).isEqualTo(3.5);
    }

    private Seed seedReviewGraph(String email, String courseCode) {
        User user = new User();
        user.setFullName("Student");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(true);
        user = userRepository.saveAndFlush(user);

        Professor professor = new Professor();
        professor.setFullName("Dr. Rao");
        professor.setDepartment("Computer Engineering");
        professor = professorRepository.saveAndFlush(professor);

        Course course = new Course();
        course.setCode(courseCode);
        course.setTitle("Data Structures");
        course.setDepartment("Computer Engineering");
        course = courseRepository.saveAndFlush(course);

        ProfessorCourse professorCourse = new ProfessorCourse();
        professorCourse.setProfessor(professor);
        professorCourse.setCourse(course);
        professorCourse.setSemester("Fall 2026");
        professorCourseRepository.saveAndFlush(professorCourse);

        return new Seed(user, professor, course);
    }

    private Review review(Seed seed) {
        Review review = new Review();
        review.setUser(seed.user());
        review.setProfessor(seed.professor());
        review.setCourse(seed.course());
        review.setSemester("Fall 2026");
        review.setRating(5);
        review.setDifficulty(3);
        review.setContent("Great lectures");
        return review;
    }

    private record Seed(User user, Professor professor, Course course) {
    }
}
