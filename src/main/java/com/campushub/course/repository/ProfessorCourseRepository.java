package com.campushub.course.repository;

import com.campushub.course.entity.ProfessorCourse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for professor-course assignments.
 */
public interface ProfessorCourseRepository extends JpaRepository<ProfessorCourse, Long> {

    /**
     * Finds assignments for a professor.
     *
     * @param professorId professor identifier
     * @param pageable pagination information
     * @return matching assignments
     */
    Page<ProfessorCourse> findByProfessor_Id(Long professorId, Pageable pageable);

    /**
     * Finds assignments for a course.
     *
     * @param courseId course identifier
     * @param pageable pagination information
     * @return matching assignments
     */
    Page<ProfessorCourse> findByCourse_Id(Long courseId, Pageable pageable);

    /**
     * Checks whether a course is associated with a professor.
     *
     * @param professorId professor identifier
     * @param courseId course identifier
     * @return true when the association exists
     */
    boolean existsByProfessor_IdAndCourse_Id(Long professorId, Long courseId);
}
