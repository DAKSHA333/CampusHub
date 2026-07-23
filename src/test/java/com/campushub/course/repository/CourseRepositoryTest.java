package com.campushub.course.repository;

import com.campushub.course.entity.Course;
import com.campushub.course.entity.ProfessorCourse;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:course_repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class CourseRepositoryTest {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private ProfessorCourseRepository professorCourseRepository;

    @Test
    void shouldFindCoursesAssociatedWithProfessorUsingStableCourseSort() {
        Professor professor = professorRepository.saveAndFlush(professor("Dr. Production"));
        Course operatingSystems = courseRepository.saveAndFlush(course("CS204", "Operating Systems"));
        Course dataStructures = courseRepository.saveAndFlush(course("CS101", "Data Structures"));
        courseRepository.saveAndFlush(course("CS999", "Unrelated Course"));

        professorCourseRepository.saveAndFlush(professorCourse(professor, operatingSystems));
        professorCourseRepository.saveAndFlush(professorCourse(professor, dataStructures));

        var page = courseRepository.findByProfessorId(
                professor.getId(),
                PageRequest.of(0, 20, Sort.by(Sort.Order.asc("code"), Sort.Order.asc("id"))));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent())
                .extracting(Course::getCode)
                .containsExactly("CS101", "CS204");
    }

    @Test
    void shouldFindProfessorsAssociatedWithCourseUsingStableProfessorSort() {
        Course course = courseRepository.saveAndFlush(course("CS204", "Operating Systems"));
        Professor grace = professorRepository.saveAndFlush(professor("Grace Hopper"));
        Professor ada = professorRepository.saveAndFlush(professor("Ada Lovelace"));
        professorRepository.saveAndFlush(professor("Unrelated Professor"));

        professorCourseRepository.saveAndFlush(professorCourse(grace, course));
        professorCourseRepository.saveAndFlush(professorCourse(ada, course));

        var page = professorRepository.findByCourseId(
                course.getId(),
                PageRequest.of(0, 20, Sort.by(Sort.Order.asc("fullName"), Sort.Order.asc("id"))));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent())
                .extracting(Professor::getFullName)
                .containsExactly("Ada Lovelace", "Grace Hopper");
    }

    private Professor professor(String name) {
        Professor professor = new Professor();
        professor.setFullName(name);
        professor.setDepartment("Computer Engineering");
        return professor;
    }

    private Course course(String code, String title) {
        Course course = new Course();
        course.setCode(code);
        course.setTitle(title);
        course.setDepartment("Computer Engineering");
        return course;
    }

    private ProfessorCourse professorCourse(Professor professor, Course course) {
        ProfessorCourse professorCourse = new ProfessorCourse();
        professorCourse.setProfessor(professor);
        professorCourse.setCourse(course);
        professorCourse.setSemester("Fall 2026");
        return professorCourse;
    }
}
