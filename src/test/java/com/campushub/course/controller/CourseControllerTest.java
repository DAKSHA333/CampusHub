package com.campushub.course.controller;

import com.campushub.course.dto.CourseResponse;
import com.campushub.course.service.CourseQueryService;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.dto.ProfessorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CourseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CourseQueryService courseQueryService;

    @Test
    void listCoursesShouldReturnPublicPaginatedResponse() throws Exception {
        when(courseQueryService.findCourses("Computer Engineering", "data", 0, 5))
                .thenReturn(new PageImpl<>(List.of(courseResponse()), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/v1/courses")
                        .param("department", "Computer Engineering")
                        .param("search", "data")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].code").value("CSE101"))
                .andExpect(jsonPath("$.data.totalElements").value(1));

        verify(courseQueryService).findCourses("Computer Engineering", "data", 0, 5);
    }

    @Test
    void listCoursesShouldReturnEmptyPage() throws Exception {
        when(courseQueryService.findCourses(null, "missing", 0, 20))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/v1/courses").param("search", "missing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void getCourseShouldReturnCourseOr404() throws Exception {
        when(courseQueryService.getCourse(1L)).thenReturn(courseResponse());
        when(courseQueryService.getCourse(99L)).thenThrow(new ResourceNotFoundException("Course not found"));

        mockMvc.perform(get("/api/v1/courses/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Data Structures"));

        mockMvc.perform(get("/api/v1/courses/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Course not found"));
    }

    @Test
    void listCourseProfessorsShouldReturnPublicPaginatedResponse() throws Exception {
        when(courseQueryService.findCourseProfessors(1L, 0, 5))
                .thenReturn(new PageImpl<>(List.of(professorResponse()), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/v1/courses/1/professors")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].fullName").value("Ada Lovelace"))
                .andExpect(jsonPath("$.data.totalElements").value(1));

        verify(courseQueryService).findCourseProfessors(1L, 0, 5);
    }

    @Test
    void courseEndpointsShouldRejectInvalidPaginationAndIds() throws Exception {
        mockMvc.perform(get("/api/v1/courses").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/courses").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/courses/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/courses/1/professors").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    private CourseResponse courseResponse() {
        return new CourseResponse(
                1L,
                "CSE101",
                "Data Structures",
                "Computer Engineering",
                4,
                true,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-11T00:00:00Z")
        );
    }

    private ProfessorResponse professorResponse() {
        return new ProfessorResponse(
                1L,
                "Ada Lovelace",
                "Computer Engineering",
                "Professor",
                "ada@example.com",
                "Algorithms",
                null,
                0,
                true,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-11T00:00:00Z")
        );
    }
}
