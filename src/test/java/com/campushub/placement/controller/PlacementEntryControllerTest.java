package com.campushub.placement.controller;

import com.campushub.exception.BusinessException;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.PlacementCompanySummaryResponse;
import com.campushub.placement.dto.PlacementEntryCreateRequest;
import com.campushub.placement.dto.PlacementEntryResponse;
import com.campushub.placement.dto.PlacementEntryUpdateRequest;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import com.campushub.placement.service.PlacementEntryQueryService;
import com.campushub.placement.service.PlacementEntryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PlacementEntryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PlacementEntryService placementEntryService;

    @MockBean
    private PlacementEntryQueryService placementEntryQueryService;

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void createEntryShouldReturnCreatedResponseAndUseAuthenticatedPrincipal() throws Exception {
        when(placementEntryService.createEntry(eq(10L), any(PlacementEntryCreateRequest.class), eq("student@example.com")))
                .thenReturn(entryResponse(PlacementEntryType.OA));

        mockMvc.perform(post("/api/v1/placement/companies/10/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("OA")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Placement entry created successfully"))
                .andExpect(jsonPath("$.data.entryType").value("OA"))
                .andExpect(jsonPath("$.data.company.name").value("OpenAI"))
                .andExpect(jsonPath("$.data.company.industry").value("Artificial Intelligence"));

        verify(placementEntryService).createEntry(eq(10L), any(PlacementEntryCreateRequest.class), eq("student@example.com"));
    }

    @Test
    void createEntryShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/placement/companies/10/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("OA")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void createEntryShouldReturn404AndRejectInvalidPayloads() throws Exception {
        when(placementEntryService.createEntry(eq(99L), any(PlacementEntryCreateRequest.class), eq("student@example.com")))
                .thenThrow(new ResourceNotFoundException("Company not found"));

        mockMvc.perform(post("/api/v1/placement/companies/99/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("INTERVIEW")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Company not found"));

        mockMvc.perform(post("/api/v1/placement/companies/10/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entryType": "INVALID",
                                  "role": "SDE",
                                  "graduationYear": 2026,
                                  "difficulty": 3,
                                  "title": "OA",
                                  "content": "Useful content"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request body"));

        mockMvc.perform(post("/api/v1/placement/companies/10/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entryType": "OA",
                                  "role": "   ",
                                  "graduationYear": 1999,
                                  "difficulty": 6,
                                  "title": "   ",
                                  "content": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void listEntriesShouldBePublicAndSupportCombinedFilters() throws Exception {
        when(placementEntryQueryService.findCompanyEntries(10L, "oa", "SDE", 2026, 3, 0, 5))
                .thenReturn(new PageImpl<>(List.of(entryResponse(PlacementEntryType.OA)), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/v1/placement/companies/10/entries")
                        .param("type", "oa")
                        .param("role", "SDE")
                        .param("graduationYear", "2026")
                        .param("difficulty", "3")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].entryType").value("OA"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void listEntriesShouldReturnEmptyPageAndValidateParameters() throws Exception {
        when(placementEntryQueryService.findCompanyEntries(10L, null, null, null, null, 0, 20))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        when(placementEntryQueryService.findCompanyEntries(10L, "bad", null, null, null, 0, 20))
                .thenThrow(new BusinessException("Entry type must be one of OA, INTERVIEW, EXPERIENCE"));

        mockMvc.perform(get("/api/v1/placement/companies/10/entries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty());

        mockMvc.perform(get("/api/v1/placement/companies/10/entries").param("type", "bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Entry type must be one of OA, INTERVIEW, EXPERIENCE"));

        mockMvc.perform(get("/api/v1/placement/companies/10/entries").param("size", "101"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/placement/companies/10/entries").param("difficulty", "6"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getEntryShouldBePublicAndReturn404WhenMissing() throws Exception {
        when(placementEntryQueryService.getEntry(100L)).thenReturn(entryResponse(PlacementEntryType.EXPERIENCE));
        when(placementEntryQueryService.getEntry(404L))
                .thenThrow(new ResourceNotFoundException("Placement entry not found"));

        mockMvc.perform(get("/api/v1/placement/entries/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.data.entryType").value("EXPERIENCE"))
                .andExpect(jsonPath("$.data.company.id").value(10));

        mockMvc.perform(get("/api/v1/placement/entries/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Placement entry not found"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void updateEntryShouldReturnUpdatedResponseAndUseAuthenticatedPrincipal() throws Exception {
        when(placementEntryService.updateEntry(eq(100L), any(PlacementEntryUpdateRequest.class), eq("student@example.com")))
                .thenReturn(updatedEntryResponse());

        mockMvc.perform(put("/api/v1/placement/entries/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Placement entry updated successfully"))
                .andExpect(jsonPath("$.data.entryType").value("INTERVIEW"))
                .andExpect(jsonPath("$.data.role").value("Software Engineer"))
                .andExpect(jsonPath("$.data.graduationYear").value(2027))
                .andExpect(jsonPath("$.data.difficulty").value(4))
                .andExpect(jsonPath("$.data.title").value("Technical Round"))
                .andExpect(jsonPath("$.data.content").value("DSA and project discussion"));

        verify(placementEntryService).updateEntry(eq(100L), any(PlacementEntryUpdateRequest.class), eq("student@example.com"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void updateEntryShouldRejectInvalidPayloadsAndProtectedFieldsAreNotInDto() throws Exception {
        mockMvc.perform(put("/api/v1/placement/entries/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 999,
                                  "companyId": 999,
                                  "userId": 999,
                                  "status": "HIDDEN",
                                  "helpfulCount": 99,
                                  "entryType": "OA",
                                  "role": "   ",
                                  "graduationYear": 1999,
                                  "difficulty": 6,
                                  "title": "   ",
                                  "content": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));

        mockMvc.perform(put("/api/v1/placement/entries/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entryType": "BAD",
                                  "role": "SDE",
                                  "graduationYear": 2026,
                                  "difficulty": 3,
                                  "title": "OA",
                                  "content": "Useful content"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request body"));
    }

    @Test
    @WithMockUser(username = "other@example.com", roles = "STUDENT")
    void updateAndDeleteShouldReturn403ForNonOwner() throws Exception {
        when(placementEntryService.updateEntry(eq(100L), any(PlacementEntryUpdateRequest.class), eq("other@example.com")))
                .thenThrow(new ForbiddenException("Only the placement entry contributor may modify this entry"));
        org.mockito.Mockito.doThrow(new ForbiddenException("Only the placement entry contributor may modify this entry"))
                .when(placementEntryService).deleteEntry(100L, "other@example.com");

        mockMvc.perform(put("/api/v1/placement/entries/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only the placement entry contributor may modify this entry"));

        mockMvc.perform(delete("/api/v1/placement/entries/100"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only the placement entry contributor may modify this entry"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void updateAndDeleteShouldReturn404WhenMissingOrRepeated() throws Exception {
        when(placementEntryService.updateEntry(eq(404L), any(PlacementEntryUpdateRequest.class), eq("student@example.com")))
                .thenThrow(new ResourceNotFoundException("Placement entry not found"));
        org.mockito.Mockito.doThrow(new ResourceNotFoundException("Placement entry not found"))
                .when(placementEntryService).deleteEntry(404L, "student@example.com");

        mockMvc.perform(put("/api/v1/placement/entries/404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Placement entry not found"));

        mockMvc.perform(delete("/api/v1/placement/entries/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Placement entry not found"));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void deleteEntryShouldReturnEstablishedDeleteResponse() throws Exception {
        mockMvc.perform(delete("/api/v1/placement/entries/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Placement entry deleted successfully"));

        verify(placementEntryService).deleteEntry(100L, "student@example.com");
    }

    @Test
    void updateAndDeleteShouldRequireAuthentication() throws Exception {
        mockMvc.perform(put("/api/v1/placement/entries/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/v1/placement/entries/100"))
                .andExpect(status().isUnauthorized());
    }

    private String validCreateBody(String type) {
        return """
                {
                  "entryType": "%s",
                  "role": "SDE Intern",
                  "graduationYear": 2026,
                  "difficulty": 3,
                  "title": "OA Round",
                  "content": "Useful placement experience"
                }
                """.formatted(type);
    }

    private String validUpdateBody() {
        return """
                {
                  "entryType": "INTERVIEW",
                  "role": "Software Engineer",
                  "graduationYear": 2027,
                  "difficulty": 4,
                  "title": "Technical Round",
                  "content": "DSA and project discussion"
                }
                """;
    }

    private PlacementEntryResponse entryResponse(PlacementEntryType type) {
        return new PlacementEntryResponse(
                100L,
                new PlacementCompanySummaryResponse(10L, "OpenAI", "Artificial Intelligence"),
                type,
                "SDE Intern",
                2026,
                3,
                "OA Round",
                "Useful placement experience",
                PlacementEntryStatus.APPROVED,
                0,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-11T00:00:00Z")
        );
    }

    private PlacementEntryResponse updatedEntryResponse() {
        return new PlacementEntryResponse(
                100L,
                new PlacementCompanySummaryResponse(10L, "OpenAI", "Artificial Intelligence"),
                PlacementEntryType.INTERVIEW,
                "Software Engineer",
                2027,
                4,
                "Technical Round",
                "DSA and project discussion",
                PlacementEntryStatus.APPROVED,
                0,
                Instant.parse("2026-07-11T00:00:00Z"),
                Instant.parse("2026-07-12T00:00:00Z")
        );
    }
}
