package com.campushub.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationBoundaryTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicCatalogAndFeatureReadsShouldAllowAnonymousAccess() throws Exception {
        mockMvc.perform(get("/api/v1/features"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/professors"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/courses"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/placement/companies"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/marketplace/listings"))
                .andExpect(status().isOk());
    }

    @Test
    void writeEndpointsShouldRejectAnonymousAccessBeforeValidation() throws Exception {
        mockMvc.perform(post("/api/v1/notes"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/events"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/marketplace/listings"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/professors/1/reviews"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/placement/companies/1/entries"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/reports"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpointsShouldRejectAnonymousAccess() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/moderation/reports"))
                .andExpect(status().isUnauthorized());
    }
}
