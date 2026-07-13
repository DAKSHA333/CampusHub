package com.campushub.placement.controller;

import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.HelpfulVoteResponse;
import com.campushub.placement.service.HelpfulVoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HelpfulVoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HelpfulVoteService helpfulVoteService;

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void addHelpfulVoteShouldRequireAuthenticationAndReturnState() throws Exception {
        when(helpfulVoteService.addVote(100L, "student@example.com"))
                .thenReturn(new HelpfulVoteResponse(100L, 1L, true));

        mockMvc.perform(post("/api/v1/placement/entries/100/helpful"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Helpful vote saved successfully"))
                .andExpect(jsonPath("$.data.entryId").value(100))
                .andExpect(jsonPath("$.data.helpfulCount").value(1))
                .andExpect(jsonPath("$.data.votedByCurrentUser").value(true))
                .andExpect(jsonPath("$.data.email").doesNotExist())
                .andExpect(jsonPath("$.data.userId").doesNotExist());

        verify(helpfulVoteService).addVote(100L, "student@example.com");
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void removeHelpfulVoteShouldReturnIdempotentState() throws Exception {
        when(helpfulVoteService.removeVote(100L, "student@example.com"))
                .thenReturn(new HelpfulVoteResponse(100L, 0L, false));

        mockMvc.perform(delete("/api/v1/placement/entries/100/helpful"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Helpful vote removed successfully"))
                .andExpect(jsonPath("$.data.helpfulCount").value(0))
                .andExpect(jsonPath("$.data.votedByCurrentUser").value(false));
    }

    @Test
    void writeHelpfulVoteEndpointsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/placement/entries/100/helpful"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/v1/placement/entries/100/helpful"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getHelpfulVoteStateShouldBePublicForAnonymousRequests() throws Exception {
        when(helpfulVoteService.getVoteState(100L))
                .thenReturn(new HelpfulVoteResponse(100L, 3L, false));

        mockMvc.perform(get("/api/v1/placement/entries/100/helpful"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Helpful vote state retrieved successfully"))
                .andExpect(jsonPath("$.data.entryId").value(100))
                .andExpect(jsonPath("$.data.helpfulCount").value(3))
                .andExpect(jsonPath("$.data.votedByCurrentUser").value(false));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void getHelpfulVoteStateShouldReportAuthenticatedUserState() throws Exception {
        when(helpfulVoteService.getVoteState(100L, "student@example.com"))
                .thenReturn(new HelpfulVoteResponse(100L, 3L, true));

        mockMvc.perform(get("/api/v1/placement/entries/100/helpful"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.helpfulCount").value(3))
                .andExpect(jsonPath("$.data.votedByCurrentUser").value(true));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void helpfulVoteEndpointsShouldReturn404ForMissingEntry() throws Exception {
        when(helpfulVoteService.addVote(404L, "student@example.com"))
                .thenThrow(new ResourceNotFoundException("Placement entry not found"));
        when(helpfulVoteService.removeVote(404L, "student@example.com"))
                .thenThrow(new ResourceNotFoundException("Placement entry not found"));
        when(helpfulVoteService.getVoteState(404L, "student@example.com"))
                .thenThrow(new ResourceNotFoundException("Placement entry not found"));

        mockMvc.perform(post("/api/v1/placement/entries/404/helpful"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Placement entry not found"));

        mockMvc.perform(delete("/api/v1/placement/entries/404/helpful"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Placement entry not found"));

        mockMvc.perform(get("/api/v1/placement/entries/404/helpful"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Placement entry not found"));
    }
}
