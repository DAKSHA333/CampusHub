package com.campushub.course.mapper;

import com.campushub.course.dto.CourseResponse;
import com.campushub.course.entity.Course;
import org.springframework.stereotype.Component;

/**
 * Maps course entities into response DTOs.
 */
@Component
public class CourseMapper {

    /**
     * Converts a course entity to an API response.
     *
     * @param course source course
     * @return course response DTO
     */
    public CourseResponse toResponse(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getCode(),
                course.getTitle(),
                course.getDepartment(),
                course.getCredits(),
                course.isActive(),
                course.getCreatedAt(),
                course.getUpdatedAt()
        );
    }
}
