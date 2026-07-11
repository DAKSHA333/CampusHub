package com.campushub.professor.service;

import com.campushub.course.dto.CourseResponse;
import com.campushub.course.mapper.CourseMapper;
import com.campushub.course.repository.CourseRepository;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.dto.ProfessorResponse;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.mapper.ProfessorMapper;
import com.campushub.professor.repository.ProfessorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only query service for professor catalog operations.
 */
@Service
@Transactional(readOnly = true)
public class ProfessorQueryService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private static final Sort PROFESSOR_SORT = Sort.by(Sort.Order.asc("fullName"), Sort.Order.asc("id"));
    private static final Sort COURSE_SORT = Sort.by(Sort.Order.asc("code"), Sort.Order.asc("id"));

    private final ProfessorRepository professorRepository;
    private final CourseRepository courseRepository;
    private final ProfessorMapper professorMapper;
    private final CourseMapper courseMapper;

    /**
     * Creates the service.
     *
     * @param professorRepository professor repository
     * @param courseRepository course repository
     * @param professorMapper professor mapper
     * @param courseMapper course mapper
     */
    public ProfessorQueryService(
            ProfessorRepository professorRepository,
            CourseRepository courseRepository,
            ProfessorMapper professorMapper,
            CourseMapper courseMapper
    ) {
        this.professorRepository = professorRepository;
        this.courseRepository = courseRepository;
        this.professorMapper = professorMapper;
        this.courseMapper = courseMapper;
    }

    /**
     * Finds professors using optional department and name filters.
     *
     * @param department optional department filter
     * @param name optional professor name search
     * @param page page index
     * @param size page size
     * @return matching professors
     */
    public Page<ProfessorResponse> findProfessors(String department, String name, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, PROFESSOR_SORT);
        String normalizedDepartment = normalize(department);
        String normalizedName = normalize(name);

        Page<Professor> professors;
        if (normalizedDepartment != null && normalizedName != null) {
            professors = professorRepository.findByDepartmentIgnoreCaseAndFullNameContainingIgnoreCase(
                    normalizedDepartment, normalizedName, pageable);
        } else if (normalizedDepartment != null) {
            professors = professorRepository.findByDepartmentIgnoreCase(normalizedDepartment, pageable);
        } else if (normalizedName != null) {
            professors = professorRepository.findByFullNameContainingIgnoreCase(normalizedName, pageable);
        } else {
            professors = professorRepository.findAll(pageable);
        }

        return professors.map(professorMapper::toResponse);
    }

    /**
     * Finds a professor by id.
     *
     * @param id professor identifier
     * @return professor response
     */
    public ProfessorResponse getProfessor(Long id) {
        return professorRepository.findById(id)
                .map(professorMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Professor not found"));
    }

    /**
     * Finds courses associated with a professor.
     *
     * @param professorId professor identifier
     * @param page page index
     * @param size page size
     * @return associated courses
     */
    public Page<CourseResponse> findProfessorCourses(Long professorId, int page, int size) {
        if (!professorRepository.existsById(professorId)) {
            throw new ResourceNotFoundException("Professor not found");
        }
        return courseRepository.findByProfessorId(professorId, PageRequest.of(page, size, COURSE_SORT))
                .map(courseMapper::toResponse);
    }

    private String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
