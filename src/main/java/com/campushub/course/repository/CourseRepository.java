package com.campushub.course.repository;

import com.campushub.course.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence access for course catalog records.
 */
public interface CourseRepository extends JpaRepository<Course, Long> {

    /**
     * Finds courses in a department using a case-insensitive match.
     *
     * @param department department name
     * @param pageable pagination information
     * @return matching courses
     */
    Page<Course> findByDepartmentIgnoreCase(String department, Pageable pageable);

    /**
     * Searches courses by code or title using a case-insensitive partial match.
     *
     * @param term course code or title fragment
     * @param pageable pagination information
     * @return matching courses
     */
    @Query("""
            select course
            from Course course
            where lower(course.code) like lower(concat('%', :term, '%'))
               or lower(course.title) like lower(concat('%', :term, '%'))
            """)
    Page<Course> searchByCodeOrTitle(@Param("term") String term, Pageable pageable);

    /**
     * Searches courses within a department by code or title using case-insensitive matches.
     *
     * @param department department name
     * @param term course code or title fragment
     * @param pageable pagination information
     * @return matching courses
     */
    @Query("""
            select course
            from Course course
            where lower(course.department) = lower(:department)
              and (
                  lower(course.code) like lower(concat('%', :term, '%'))
                  or lower(course.title) like lower(concat('%', :term, '%'))
              )
            """)
    Page<Course> searchByDepartmentAndCodeOrTitle(
            @Param("department") String department,
            @Param("term") String term,
            Pageable pageable
    );

    /**
     * Finds courses assigned to a professor.
     *
     * @param professorId professor identifier
     * @param pageable pagination information
     * @return associated courses
     */
    @Query(value = """
            select distinct course
            from Course course
            join ProfessorCourse professorCourse on professorCourse.course = course
            where professorCourse.professor.id = :professorId
            """,
            countQuery = """
                    select count(distinct course.id)
                    from Course course
                    join ProfessorCourse professorCourse on professorCourse.course = course
                    where professorCourse.professor.id = :professorId
                    """)
    Page<Course> findByProfessorId(@Param("professorId") Long professorId, Pageable pageable);
}
