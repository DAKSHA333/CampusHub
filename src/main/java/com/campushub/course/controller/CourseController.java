package com.campushub.course.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.course.dto.CourseResponse;
import com.campushub.course.service.CourseQueryService;
import com.campushub.professor.dto.ProfessorResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only course catalog endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final CourseQueryService courseQueryService;

    /**
     * Creates the controller.
     *
     * @param courseQueryService course query service
     */
    public CourseController(CourseQueryService courseQueryService) {
        this.courseQueryService = courseQueryService;
    }

    /**
     * Lists courses using optional filters.
     *
     * @param department optional department filter
     * @param search optional course code/title search
     * @param page zero-based page index
     * @param size page size
     * @return course page
     */
    @Operation(summary = "List courses", description = "Returns a paginated course catalog with optional department and code/title search.")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CourseResponse>>> listCourses(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "" + CourseQueryService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + CourseQueryService.DEFAULT_SIZE) @Min(1) @Max(CourseQueryService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Courses retrieved successfully",
                PageResponse.from(courseQueryService.findCourses(department, search, page, size))));
    }

    /**
     * Gets a course by id.
     *
     * @param id course identifier
     * @return course response
     */
    @Operation(summary = "Get course", description = "Returns a course by identifier.")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CourseResponse>> getCourse(@PathVariable @Min(1) Long id) {
        return ResponseEntity.ok(ApiResponse.success("Course retrieved successfully",
                courseQueryService.getCourse(id)));
    }

    /**
     * Lists professors associated with a course.
     *
     * @param id course identifier
     * @param page zero-based page index
     * @param size page size
     * @return professor page
     */
    @Operation(summary = "List course professors", description = "Returns professors associated with a course.")
    @GetMapping("/{id}/professors")
    public ResponseEntity<ApiResponse<PageResponse<ProfessorResponse>>> listCourseProfessors(
            @PathVariable @Min(1) Long id,
            @RequestParam(defaultValue = "" + CourseQueryService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + CourseQueryService.DEFAULT_SIZE) @Min(1) @Max(CourseQueryService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Course professors retrieved successfully",
                PageResponse.from(courseQueryService.findCourseProfessors(id, page, size))));
    }
}
