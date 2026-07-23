package com.campushub.professor.repository;

import com.campushub.professor.entity.Professor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence access for professor catalog records.
 */
public interface ProfessorRepository extends JpaRepository<Professor, Long> {

    /**
     * Finds professors in a department using a case-insensitive match.
     *
     * @param department department name
     * @param pageable pagination information
     * @return matching professors
     */
    Page<Professor> findByDepartmentIgnoreCase(String department, Pageable pageable);

    /**
     * Searches professors by full name using a case-insensitive partial match.
     *
     * @param fullName professor name fragment
     * @param pageable pagination information
     * @return matching professors
     */
    Page<Professor> findByFullNameContainingIgnoreCase(String fullName, Pageable pageable);

    /**
     * Searches professors by department and full name using case-insensitive matches.
     *
     * @param department department name
     * @param fullName professor name fragment
     * @param pageable pagination information
     * @return matching professors
     */
    Page<Professor> findByDepartmentIgnoreCaseAndFullNameContainingIgnoreCase(
            String department,
            String fullName,
            Pageable pageable
    );

    /**
     * Finds professors assigned to a course.
     *
     * @param courseId course identifier
     * @param pageable pagination information
     * @return associated professors
     */
    @Query(value = """
            select distinct professor
            from Professor professor
            join ProfessorCourse professorCourse on professorCourse.professor = professor
            where professorCourse.course.id = :courseId
            """,
            countQuery = """
                    select count(distinct professor.id)
                    from Professor professor
                    join ProfessorCourse professorCourse on professorCourse.professor = professor
                    where professorCourse.course.id = :courseId
                    """)
    Page<Professor> findByCourseId(@Param("courseId") Long courseId, Pageable pageable);
}
