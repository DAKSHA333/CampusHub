package com.campushub.course.service;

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
class CourseQueryServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private ProfessorRepository professorRepository;

    private final CourseMapper courseMapper = new CourseMapper();
    private final ProfessorMapper professorMapper = new ProfessorMapper();

    private CourseQueryService courseQueryService;

    @BeforeEach
    void setUp() {
        courseQueryService = new CourseQueryService(courseRepository, professorRepository, courseMapper, professorMapper);
    }

    @Test
    void findCoursesShouldNormalizeBlankFiltersAndUseStableSort() {
        when(courseRepository.findAll(any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(course(1L, "CSE101", "Data Structures"))));

        var result = courseQueryService.findCourses(" ", "", 0, 20);

        assertThat(result.getContent()).extracting("code").containsExactly("CSE101");
        verify(courseRepository).findAll(PageRequest.of(0, 20,
                Sort.by(Sort.Order.asc("code"), Sort.Order.asc("id"))));
    }

    @Test
    void findCoursesShouldApplyCombinedDepartmentAndSearchFilters() {
        when(courseRepository.searchByDepartmentAndCodeOrTitle(eq("Computer Engineering"), eq("data"), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(course(1L, "CSE101", "Data Structures"))));

        var result = courseQueryService.findCourses(" Computer Engineering ", " data ", 0, 20);

        assertThat(result.getContent()).extracting("title").containsExactly("Data Structures");
        verify(courseRepository).searchByDepartmentAndCodeOrTitle(eq("Computer Engineering"), eq("data"), any(PageRequest.class));
    }

    @Test
    void getCourseShouldReturnMappedDtoOrThrow404() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course(1L, "CSE101", "Data Structures")));
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(courseQueryService.getCourse(1L).code()).isEqualTo("CSE101");
        assertThatThrownBy(() -> courseQueryService.getCourse(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course not found");
    }

    @Test
    void findCourseProfessorsShouldVerifyCourseExistsBeforeQueryingProfessors() {
        when(courseRepository.existsById(2L)).thenReturn(true);
        when(professorRepository.findByCourseId(eq(2L), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(professor(1L, "Ada Lovelace"))));

        var result = courseQueryService.findCourseProfessors(2L, 0, 20);

        assertThat(result.getContent()).extracting("fullName").containsExactly("Ada Lovelace");
        verify(professorRepository).findByCourseId(eq(2L), any(PageRequest.class));
    }

    @Test
    void findCourseProfessorsShouldThrow404WhenCourseDoesNotExist() {
        when(courseRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> courseQueryService.findCourseProfessors(99L, 0, 20))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course not found");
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

    private Professor professor(Long id, String fullName) {
        Professor professor = new Professor();
        ReflectionTestUtils.setField(professor, "id", id);
        ReflectionTestUtils.setField(professor, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(professor, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        professor.setFullName(fullName);
        professor.setDepartment("Computer Engineering");
        professor.setDesignation("Professor");
        return professor;
    }
}
