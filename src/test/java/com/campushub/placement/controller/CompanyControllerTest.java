package com.campushub.placement.controller;

import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.CompanyResponse;
import com.campushub.placement.service.CompanyQueryService;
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
class CompanyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CompanyQueryService companyQueryService;

    @Test
    void listCompaniesShouldReturnPublicPaginatedResponse() throws Exception {
        when(companyQueryService.findCompanies("open", 0, 5))
                .thenReturn(new PageImpl<>(List.of(companyResponse()), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/v1/placement/companies")
                        .param("search", "open")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].name").value("OpenAI"))
                .andExpect(jsonPath("$.data.totalElements").value(1));

        verify(companyQueryService).findCompanies("open", 0, 5);
    }

    @Test
    void listCompaniesShouldReturnEmptyPageAndNormalizeBlankSearchThroughService() throws Exception {
        when(companyQueryService.findCompanies("   ", 0, 20))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/v1/placement/companies").param("search", "   "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void listCompaniesShouldRejectInvalidPagination() throws Exception {
        mockMvc.perform(get("/api/v1/placement/companies").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/placement/companies").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getCompanyShouldReturnCompanyOr404() throws Exception {
        when(companyQueryService.getCompany(1L)).thenReturn(companyResponse());
        when(companyQueryService.getCompany(99L)).thenThrow(new ResourceNotFoundException("Company not found"));

        mockMvc.perform(get("/api/v1/placement/companies/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("OpenAI"))
                .andExpect(jsonPath("$.data.industry").value("Artificial Intelligence"));

        mockMvc.perform(get("/api/v1/placement/companies/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Company not found"));
    }

    @Test
    void getCompanyShouldRejectInvalidId() throws Exception {
        mockMvc.perform(get("/api/v1/placement/companies/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    private CompanyResponse companyResponse() {
        return new CompanyResponse(
                1L,
                "OpenAI",
                "https://openai.com",
                "Artificial Intelligence",
                "AI research and deployment company.",
                true,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-11T00:00:00Z")
        );
    }
}
