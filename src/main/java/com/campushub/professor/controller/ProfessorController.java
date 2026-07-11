package com.campushub.professor.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.course.dto.CourseResponse;
import com.campushub.professor.dto.ProfessorResponse;
import com.campushub.professor.service.ProfessorQueryService;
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
 * Read-only professor catalog endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1/professors")
public class ProfessorController {

    private final ProfessorQueryService professorQueryService;

    /**
     * Creates the controller.
     *
     * @param professorQueryService professor query service
     */
    public ProfessorController(ProfessorQueryService professorQueryService) {
        this.professorQueryService = professorQueryService;
    }

    /**
     * Lists professors using optional filters.
     *
     * @param department optional department filter
     * @param name optional professor name search
     * @param page zero-based page index
     * @param size page size
     * @return professor page
     */
    @Operation(summary = "List professors", description = "Returns a paginated professor catalog with optional department and name filters.")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProfessorResponse>>> listProfessors(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "" + ProfessorQueryService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + ProfessorQueryService.DEFAULT_SIZE) @Min(1) @Max(ProfessorQueryService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Professors retrieved successfully",
                PageResponse.from(professorQueryService.findProfessors(department, name, page, size))));
    }

    /**
     * Gets a professor by id.
     *
     * @param id professor identifier
     * @return professor response
     */
    @Operation(summary = "Get professor", description = "Returns a professor by identifier.")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProfessorResponse>> getProfessor(@PathVariable @Min(1) Long id) {
        return ResponseEntity.ok(ApiResponse.success("Professor retrieved successfully",
                professorQueryService.getProfessor(id)));
    }

    /**
     * Lists courses associated with a professor.
     *
     * @param id professor identifier
     * @param page zero-based page index
     * @param size page size
     * @return course page
     */
    @Operation(summary = "List professor courses", description = "Returns courses associated with a professor.")
    @GetMapping("/{id}/courses")
    public ResponseEntity<ApiResponse<PageResponse<CourseResponse>>> listProfessorCourses(
            @PathVariable @Min(1) Long id,
            @RequestParam(defaultValue = "" + ProfessorQueryService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + ProfessorQueryService.DEFAULT_SIZE) @Min(1) @Max(ProfessorQueryService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Professor courses retrieved successfully",
                PageResponse.from(professorQueryService.findProfessorCourses(id, page, size))));
    }
}
