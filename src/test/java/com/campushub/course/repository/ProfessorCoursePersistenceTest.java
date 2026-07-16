package com.campushub.course.repository;

import com.campushub.course.entity.Course;
import com.campushub.course.entity.ProfessorCourse;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:professor_course_persistence;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class ProfessorCoursePersistenceTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ProfessorCourseRepository professorCourseRepository;

    @Test
    void flywayShouldApplyReviewAndPlacementSchema() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("3");
    }

    @Test
    void shouldFindProfessorsByDepartmentAndNameIgnoringCase() {
        seedProfessor("Dr. Ananya Rao", "Computer Engineering", "ananya.rao@example.com");
        seedProfessor("Dr. Meera Iyer", "Information Technology", "meera.iyer@example.com");

        Page<Professor> byDepartment = professorRepository.findByDepartmentIgnoreCase(
                "computer engineering", PageRequest.of(0, 10));
        Page<Professor> byName = professorRepository.findByFullNameContainingIgnoreCase(
                "ANANYA", PageRequest.of(0, 10));

        assertThat(byDepartment.getContent())
                .extracting(Professor::getFullName)
                .containsExactly("Dr. Ananya Rao");
        assertThat(byName.getContent())
                .extracting(Professor::getEmail)
                .containsExactly("ananya.rao@example.com");
    }

    @Test
    void shouldReturnEmptyProfessorPageWhenNoProfessorMatches() {
        seedProfessor("Dr. Ananya Rao", "Computer Engineering", "ananya.empty@example.com");

        Page<Professor> result = professorRepository.findByFullNameContainingIgnoreCase(
                "missing", PageRequest.of(0, 10));

        assertThat(result).isEmpty();
    }

    @Test
    void shouldFindCoursesByDepartmentAndCodeOrTitleIgnoringCase() {
        seedCourse("CSE101", "Data Structures", "Computer Engineering", 4);
        seedCourse("IT201", "Cloud Computing", "Information Technology", 3);

        Page<Course> byDepartment = courseRepository.findByDepartmentIgnoreCase(
                "COMPUTER ENGINEERING", PageRequest.of(0, 10));
        Page<Course> byCode = courseRepository.searchByCodeOrTitle("cse", PageRequest.of(0, 10));
        Page<Course> byTitle = courseRepository.searchByCodeOrTitle("cloud", PageRequest.of(0, 10));

        assertThat(byDepartment.getContent())
                .extracting(Course::getCode)
                .containsExactly("CSE101");
        assertThat(byCode.getContent())
                .extracting(Course::getTitle)
                .containsExactly("Data Structures");
        assertThat(byTitle.getContent())
                .extracting(Course::getCode)
                .containsExactly("IT201");
    }

    @Test
    void shouldReturnEmptyCoursePageWhenNoCourseMatches() {
        seedCourse("CSE101", "Data Structures", "Computer Engineering", 4);

        Page<Course> result = courseRepository.searchByCodeOrTitle("biology", PageRequest.of(0, 10));

        assertThat(result).isEmpty();
    }

    @Test
    void shouldFindCoursesAssociatedWithProfessor() {
        Professor professor = seedProfessor("Dr. Ananya Rao", "Computer Engineering", "ananya.relationship@example.com");
        Course dataStructures = seedCourse("CSE201", "Data Structures", "Computer Engineering", 4);
        Course operatingSystems = seedCourse("CSE301", "Operating Systems", "Computer Engineering", 4);
        Course cloudComputing = seedCourse("IT201", "Cloud Computing", "Information Technology", 3);

        seedProfessorCourse(professor, dataStructures, "Fall 2026");
        seedProfessorCourse(professor, operatingSystems, "Spring 2027");
        seedProfessorCourse(
                seedProfessor("Dr. Meera Iyer", "Information Technology", "meera.relationship@example.com"),
                cloudComputing,
                "Fall 2026");

        Page<Course> professorCourses = courseRepository.findByProfessorId(professor.getId(), PageRequest.of(0, 10));
        Page<ProfessorCourse> assignments = professorCourseRepository.findByProfessor_Id(professor.getId(), PageRequest.of(0, 10));

        assertThat(professorCourses.getContent())
                .extracting(Course::getCode)
                .containsExactlyInAnyOrder("CSE201", "CSE301");
        assertThat(assignments.getContent())
                .extracting(ProfessorCourse::getSemester)
                .containsExactlyInAnyOrder("Fall 2026", "Spring 2027");
    }

    private Professor seedProfessor(String fullName, String department, String email) {
        Professor professor = new Professor();
        professor.setFullName(fullName);
        professor.setDepartment(department);
        professor.setDesignation("Assistant Professor");
        professor.setEmail(email);
        professor.setBio("Teaches core engineering subjects.");
        return professorRepository.saveAndFlush(professor);
    }

    private Course seedCourse(String code, String title, String department, int credits) {
        Course course = new Course();
        course.setCode(code);
        course.setTitle(title);
        course.setDepartment(department);
        course.setCredits(credits);
        return courseRepository.saveAndFlush(course);
    }

    private ProfessorCourse seedProfessorCourse(Professor professor, Course course, String semester) {
        ProfessorCourse professorCourse = new ProfessorCourse();
        professorCourse.setProfessor(professor);
        professorCourse.setCourse(course);
        professorCourse.setSemester(semester);
        return professorCourseRepository.saveAndFlush(professorCourse);
    }
}
