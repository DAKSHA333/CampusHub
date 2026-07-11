package com.campushub.professor.service;

import com.campushub.course.entity.Course;
import com.campushub.course.mapper.CourseMapper;
import com.campushub.course.repository.CourseRepository;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.mapper.ProfessorMapper;
import com.campushub.professor.repository.ProfessorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfessorQueryServiceTest {

    @Mock
    private ProfessorRepository professorRepository;

    @Mock
    private CourseRepository courseRepository;

    private final ProfessorMapper professorMapper = new ProfessorMapper();

    private final CourseMapper courseMapper = new CourseMapper();

    private ProfessorQueryService professorQueryService;

    @BeforeEach
    void setUp() {
        professorQueryService = new ProfessorQueryService(
                professorRepository,
                courseRepository,
                professorMapper,
                courseMapper);
    }

    @Test
    void findProfessorsShouldNormalizeBlankFiltersAndUseStableSort() {
        Professor professor = professor(1L, "Dr. Ananya Rao", "Computer Engineering");
        when(professorRepository.findAll(any(PageRequest.class))).thenReturn(new PageImpl<>(List.of(professor)));

        var result = professorQueryService.findProfessors("  ", "", 0, 20);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().fullName()).isEqualTo("Dr. Ananya Rao");
        verify(professorRepository).findAll(PageRequest.of(0, 20,
                Sort.by(Sort.Order.asc("fullName"), Sort.Order.asc("id"))));
    }

    @Test
    void findProfessorsShouldApplyCombinedDepartmentAndNameFilters() {
        when(professorRepository.findByDepartmentIgnoreCaseAndFullNameContainingIgnoreCase(
                eq("Computer Engineering"), eq("Rao"), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(professor(1L, "Dr. Ananya Rao", "Computer Engineering"))));

        var result = professorQueryService.findProfessors(" Computer Engineering ", " Rao ", 0, 20);

        assertThat(result.getContent()).hasSize(1);
        verify(professorRepository).findByDepartmentIgnoreCaseAndFullNameContainingIgnoreCase(
                eq("Computer Engineering"), eq("Rao"), any(PageRequest.class));
    }

    @Test
    void getProfessorShouldReturnMappedDtoOrThrow404() {
        when(professorRepository.findById(1L)).thenReturn(Optional.of(professor(1L, "Dr. Ananya Rao", "Computer Engineering")));
        when(professorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(professorQueryService.getProfessor(1L).department()).isEqualTo("Computer Engineering");
        assertThatThrownBy(() -> professorQueryService.getProfessor(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Professor not found");
    }

    @Test
    void findProfessorCoursesShouldVerifyProfessorExistsBeforeQueryingCourses() {
        when(professorRepository.existsById(1L)).thenReturn(true);
        when(courseRepository.findByProfessorId(eq(1L), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(course(10L, "CSE101", "Data Structures"))));

        var result = professorQueryService.findProfessorCourses(1L, 0, 20);

        assertThat(result.getContent()).extracting("code").containsExactly("CSE101");
        verify(courseRepository).findByProfessorId(eq(1L), any(PageRequest.class));
    }

    @Test
    void findProfessorCoursesShouldThrow404WhenProfessorDoesNotExist() {
        when(professorRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> professorQueryService.findProfessorCourses(99L, 0, 20))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Professor not found");
    }

    private Professor professor(Long id, String fullName, String department) {
        Professor professor = new Professor();
        ReflectionTestUtils.setField(professor, "id", id);
        ReflectionTestUtils.setField(professor, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(professor, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        professor.setFullName(fullName);
        professor.setDepartment(department);
        professor.setDesignation("Assistant Professor");
        professor.setEmail("professor" + id + "@example.com");
        professor.setBio("Bio");
        return professor;
    }

    private Course course(Long id, String code, String title) {
        Course course = new Course();
        ReflectionTestUtils.setField(course, "id", id);
        ReflectionTestUtils.setField(course, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(course, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        course.setCode(code);
        course.setTitle(title);
        course.setDepartment("Computer Engineering");
        course.setCredits(4);
        return course;
    }
}
