package com.campushub.auth.controller;

import com.campushub.auth.dto.AuthenticationResponse;
import com.campushub.auth.dto.LoginRequest;
import com.campushub.auth.dto.RefreshTokenRequest;
import com.campushub.auth.dto.RegisterRequest;
import com.campushub.auth.entity.Role;
import com.campushub.auth.service.AuthenticationService;
import com.campushub.common.ApiResponse;
import com.campushub.user.dto.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
  controllers = AuthenticationController.class,
  excludeFilters = {
    @ComponentScan.Filter(type = FilterType.REGEX, pattern = "com\\.campushub\\.security\\..*"),
    @ComponentScan.Filter(type = FilterType.REGEX, pattern = "com\\.campushub\\.auth\\.security\\..*")
  },
  excludeAutoConfiguration = {
    SecurityAutoConfiguration.class,
    SecurityFilterAutoConfiguration.class
  }
)
@AutoConfigureMockMvc(addFilters = false)
class AuthenticationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthenticationService authenticationService;

    @Test
    void registerShouldReturnCreatedResponseEnvelope() throws Exception {
        when(authenticationService.register(any(RegisterRequest.class))).thenReturn(sampleAuthenticationResponse());
        when(authenticationService.getRefreshTokenTtlSeconds()).thenReturn(604800L);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Jane Student",
                                  "email": "jane.student@campushub.edu",
                                  "password": "Password123!",
                                  "phone": "+1-555-1010",
                                  "department": "Computer Science",
                                  "year": "3"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User registered successfully"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(jsonPath("$.data.refreshToken").value(nullValue()))
                .andExpect(header().string("Set-Cookie", containsString("campushub_refresh=refresh-token")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Lax")))
                .andExpect(jsonPath("$.data.user.email").value("jane.student@campushub.edu"));
    }

    @Test
    void loginShouldReturnOkResponseEnvelope() throws Exception {
        when(authenticationService.login(any(LoginRequest.class))).thenReturn(sampleAuthenticationResponse());
        when(authenticationService.getRefreshTokenTtlSeconds()).thenReturn(604800L);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "jane.student@campushub.edu",
                                  "password": "Password123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.data.refreshToken").value(nullValue()))
                .andExpect(header().string("Set-Cookie", containsString("campushub_refresh=refresh-token")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Lax")));
    }

    private AuthenticationResponse sampleAuthenticationResponse() {
        return new AuthenticationResponse(
                "access-token",
                "refresh-token",
                "Bearer",
                900L,
                new UserResponse(
                        UUID.fromString("11111111-1111-1111-1111-111111111111"),
                        "Jane Student",
                        "jane.student@campushub.edu",
                        "+1-555-1010",
                        "Computer Science",
                        "3",
                        Role.STUDENT,
                        false,
                        true,
                        null,
                        Instant.parse("2026-07-10T00:00:00Z"),
                        Instant.parse("2026-07-10T00:00:00Z")
                )
        );
    }
}
