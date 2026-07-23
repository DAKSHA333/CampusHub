package com.campushub.course.service;

import com.campushub.course.dto.CourseResponse;
import com.campushub.course.entity.Course;
import com.campushub.course.mapper.CourseMapper;
import com.campushub.course.repository.CourseRepository;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.dto.ProfessorResponse;
import com.campushub.professor.mapper.ProfessorMapper;
import com.campushub.professor.repository.ProfessorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only query service for course catalog operations.
 */
@Service
@Transactional(readOnly = true)
public class CourseQueryService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private static final Sort COURSE_SORT = Sort.by(Sort.Order.asc("code"), Sort.Order.asc("id"));
    private static final Sort PROFESSOR_SORT = Sort.by(Sort.Order.asc("fullName"), Sort.Order.asc("id"));

    private final CourseRepository courseRepository;
    private final ProfessorRepository professorRepository;
    private final CourseMapper courseMapper;
    private final ProfessorMapper professorMapper;

    /**
     * Creates the service.
     *
     * @param courseRepository course repository
     * @param professorRepository professor repository
     * @param courseMapper course mapper
     * @param professorMapper professor mapper
     */
    public CourseQueryService(
            CourseRepository courseRepository,
            ProfessorRepository professorRepository,
            CourseMapper courseMapper,
            ProfessorMapper professorMapper
    ) {
        this.courseRepository = courseRepository;
        this.professorRepository = professorRepository;
        this.courseMapper = courseMapper;
        this.professorMapper = professorMapper;
    }

    /**
     * Finds courses using optional department and search filters.
     *
     * @param department optional department filter
     * @param search optional course code/title search
     * @param page page index
     * @param size page size
     * @return matching courses
     */
    public Page<CourseResponse> findCourses(String department, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, COURSE_SORT);
        String normalizedDepartment = normalize(department);
        String normalizedSearch = normalize(search);

        Page<Course> courses;
        if (normalizedDepartment != null && normalizedSearch != null) {
            courses = courseRepository.searchByDepartmentAndCodeOrTitle(normalizedDepartment, normalizedSearch, pageable);
        } else if (normalizedDepartment != null) {
            courses = courseRepository.findByDepartmentIgnoreCase(normalizedDepartment, pageable);
        } else if (normalizedSearch != null) {
            courses = courseRepository.searchByCodeOrTitle(normalizedSearch, pageable);
        } else {
            courses = courseRepository.findAll(pageable);
        }

        return courses.map(courseMapper::toResponse);
    }

    /**
     * Finds a course by id.
     *
     * @param id course identifier
     * @return course response
     */
    public CourseResponse getCourse(Long id) {
        return courseRepository.findById(id)
                .map(courseMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    /**
     * Finds professors associated with a course.
     *
     * @param courseId course identifier
     * @param page page index
     * @param size page size
     * @return associated professors
     */
    public Page<ProfessorResponse> findCourseProfessors(Long courseId, int page, int size) {
        if (!courseRepository.existsById(courseId)) {
            throw new ResourceNotFoundException("Course not found");
        }
        return professorRepository.findByCourseId(courseId, PageRequest.of(page, size, PROFESSOR_SORT))
                .map(professorMapper::toResponse);
    }

    private String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
