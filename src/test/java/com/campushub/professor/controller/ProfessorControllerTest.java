package com.campushub.professor.controller;

import com.campushub.course.dto.CourseResponse;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.dto.ProfessorResponse;
import com.campushub.professor.service.ProfessorQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProfessorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProfessorQueryService professorQueryService;

    @Test
    void listProfessorsShouldReturnPublicPaginatedResponse() throws Exception {
        when(professorQueryService.findProfessors("Computer Engineering", "Rao", 0, 5))
                .thenReturn(new PageImpl<>(List.of(professorResponse()), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/v1/professors")
                        .param("department", "Computer Engineering")
                        .param("name", "Rao")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(1))
                .andExpect(jsonPath("$.data.content[0].fullName").value("Dr. Ananya Rao"))
                .andExpect(jsonPath("$.data.totalElements").value(1));

        verify(professorQueryService).findProfessors("Computer Engineering", "Rao", 0, 5);
    }

    @Test
    void listProfessorsShouldReturnEmptyPage() throws Exception {
        when(professorQueryService.findProfessors(null, "missing", 0, 20))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/v1/professors").param("name", "missing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void getProfessorShouldReturnProfessorOr404() throws Exception {
        when(professorQueryService.getProfessor(1L)).thenReturn(professorResponse());
        when(professorQueryService.getProfessor(99L)).thenThrow(new ResourceNotFoundException("Professor not found"));

        mockMvc.perform(get("/api/v1/professors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("ananya.rao@example.com"));

        mockMvc.perform(get("/api/v1/professors/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Professor not found"));
    }

    @Test
    void listProfessorCoursesShouldReturnAssociatedCourses() throws Exception {
        when(professorQueryService.findProfessorCourses(1L, 0, 20))
                .thenReturn(new PageImpl<>(List.of(courseResponse()), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/v1/professors/1/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].code").value("CSE101"));
    }

    @Test
    void professorEndpointsShouldRejectInvalidPaginationAndIds() throws Exception {
        mockMvc.perform(get("/api/v1/professors").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/professors").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/professors/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    private ProfessorResponse professorResponse() {
        return new ProfessorResponse(
                1L,
                "Dr. Ananya Rao",
                "Computer Engineering",
                "Assistant Professor",
                "ananya.rao@example.com",
                "Bio",
                BigDecimal.ZERO,
                0,
                true,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-11T00:00:00Z")
        );
    }

    private CourseResponse courseResponse() {
        return new CourseResponse(
                10L,
                "CSE101",
                "Data Structures",
                "Computer Engineering",
                4,
                true,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-11T00:00:00Z")
        );
    }
}
