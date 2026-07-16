package com.campushub.integration;

import com.campushub.auth.entity.Role;
import com.campushub.course.entity.Course;
import com.campushub.course.entity.ProfessorCourse;
import com.campushub.course.repository.CourseRepository;
import com.campushub.course.repository.ProfessorCourseRepository;
import com.campushub.placement.entity.Company;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.nullValue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Critical V1 backend smoke flow using the real Spring context, Flyway schema, security filters, and services.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:v1_workflow_smoke;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.cors.allowed-origins=http://localhost:3000"
})
class V1WorkflowSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ProfessorCourseRepository professorCourseRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Professor professor;
    private Course course;
    private Company company;

    @BeforeEach
    void setUp() {
        company = seedCompany();
        professor = seedProfessor();
        course = seedCourse();
        ProfessorCourse professorCourse = new ProfessorCourse();
        professorCourse.setProfessor(professor);
        professorCourse.setCourse(course);
        professorCourse.setSemester("Fall 2026");
        professorCourseRepository.saveAndFlush(professorCourse);

        seedUser("moderator@example.com", Role.MODERATOR, true);
        seedUser("admin@example.com", Role.ADMIN, true);
        seedUser("suspended@example.com", Role.STUDENT, false);
    }

    @Test
    void v1CriticalWorkflowShouldPassThroughRealBackendContracts() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/admin/analytics/summary"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/professors")
                        .header("Origin", "http://localhost:3000"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));

        var registrationResult = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Smoke Student",
                                  "email": "smoke.student@example.com",
                                  "password": "Password123",
                                  "phone": "+91 9876543210",
                                  "department": "Computer Engineering",
                                  "year": "Second Year"
                                }
                                """))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.data.user.email").value("smoke.student@example.com"))
                        .andExpect(jsonPath("$.data.refreshToken").value(nullValue()))
                        .andReturn();
        JsonNode registration = json(registrationResult.getResponse().getContentAsString());
        String accessToken = registration.at("/data/accessToken").asText();
        Cookie refreshCookie = registrationResult.getResponse().getCookie("campushub_refresh");
        assertThat(refreshCookie).isNotNull();
        assertThat(refreshCookie.isHttpOnly()).isTrue();

        User smokeStudent = userRepository.findByEmailIgnoreCase("smoke.student@example.com").orElseThrow();
        smokeStudent.setVerified(true);
        userRepository.saveAndFlush(smokeStudent);

        var refreshResult = mockMvc.perform(post("/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").value(nullValue()))
                .andReturn();
        Cookie rotatedRefreshCookie = refreshResult.getResponse().getCookie("campushub_refresh");
        assertThat(rotatedRefreshCookie).isNotNull();

        mockMvc.perform(put("/users/me")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Smoke Student Updated",
                                  "department": "Computer Engineering",
                                  "year": "Third Year"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Smoke Student Updated"));

        mockMvc.perform(get("/api/v1/professors").param("name", "smoke"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(professor.getId()));
        mockMvc.perform(get("/api/v1/courses").param("search", "SMK101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(course.getId()));
        mockMvc.perform(get("/api/v1/professors/{id}/rating-summary", professor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalReviewCount").value(0));

        JsonNode review = json(mockMvc.perform(post("/api/v1/professors/{id}/reviews", professor.getId())
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "courseId": %d,
                                  "semester": "Fall 2026",
                                  "rating": 5,
                                  "difficulty": 3,
                                  "title": "Clear teaching",
                                  "content": "The lectures were structured and helpful.",
                                  "anonymous": false
                                }
                                """.formatted(course.getId())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        long reviewId = review.at("/data/id").asLong();

        mockMvc.perform(get("/api/v1/professors/{id}/reviews", professor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(put("/api/v1/reviews/{reviewId}", reviewId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rating": 4,
                                  "difficulty": 3,
                                  "title": "Updated clear teaching",
                                  "content": "Updated review content after more classes.",
                                  "anonymous": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rating").value(4));

        mockMvc.perform(get("/api/v1/placement/companies").param("search", "smoke"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(company.getId()));

        JsonNode entry = json(mockMvc.perform(post("/api/v1/placement/companies/{companyId}/entries", company.getId())
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entryType": "OA",
                                  "role": "Software Engineer Intern",
                                  "graduationYear": 2026,
                                  "difficulty": 3,
                                  "title": "Timed OA",
                                  "content": "Two coding questions and aptitude."
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        long entryId = entry.at("/data/id").asLong();

        mockMvc.perform(put("/api/v1/placement/entries/{entryId}", entryId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entryType": "INTERVIEW",
                                  "role": "Software Engineer",
                                  "graduationYear": 2026,
                                  "difficulty": 4,
                                  "title": "Technical interview",
                                  "content": "DSA, projects, and fundamentals."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.entryType").value("INTERVIEW"));

        mockMvc.perform(post("/api/v1/placement/entries/{entryId}/helpful", entryId)
                        .header("Authorization", bearer(accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.votedByCurrentUser").value(true));
        mockMvc.perform(delete("/api/v1/placement/entries/{entryId}/helpful", entryId)
                        .header("Authorization", bearer(accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.votedByCurrentUser").value(false));

        JsonNode report = json(mockMvc.perform(post("/api/v1/reports")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "REVIEW",
                                  "targetId": %d,
                                  "reason": "Spam",
                                  "details": "Smoke test report"
                                }
                                """.formatted(reviewId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        long reportId = report.at("/data/reportId").asLong();

        String moderatorToken = login("moderator@example.com");
        mockMvc.perform(get("/api/v1/admin/moderation/reports")
                        .header("Authorization", bearer(moderatorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(patch("/api/v1/admin/moderation/reports/{reportId}", reportId)
                        .header("Authorization", bearer(moderatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "RESOLVE_KEEP_CONTENT",
                                  "moderatorNote": "Smoke reviewed"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        String adminToken = login("admin@example.com");
        mockMvc.perform(get("/api/v1/admin/analytics/summary")
                        .header("Authorization", bearer(adminToken))
                        .param("from", "2026-01-01")
                        .param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers").value(4))
                .andExpect(jsonPath("$.data.totalReviews").value(1))
                .andExpect(jsonPath("$.data.totalPlacementEntries").value(1))
                .andExpect(jsonPath("$.data.totalReports").value(1));

        mockMvc.perform(delete("/api/v1/placement/entries/{entryId}", entryId)
                        .header("Authorization", bearer(accessToken)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/reviews/{reviewId}", reviewId)
                        .header("Authorization", bearer(accessToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/analytics/summary")
                        .header("Authorization", bearer(accessToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "suspended@example.com",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/auth/logout")
                        .cookie(rotatedRefreshCookie))
                .andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForObject("select count(*) from refresh_tokens where revoked = true", Long.class))
                .isGreaterThan(0);
    }

    private String login(String email) throws Exception {
        JsonNode login = json(mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "Password123"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        return login.at("/data/accessToken").asText();
    }

    private User seedUser(String email, Role role, boolean enabled) {
        User user = new User();
        user.setFullName(role + " Smoke");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("Password123"));
        user.setRole(role);
        user.setEnabled(enabled);
        return userRepository.saveAndFlush(user);
    }

    private Professor seedProfessor() {
        Professor seeded = new Professor();
        seeded.setFullName("Dr. Smoke Test");
        seeded.setDepartment("Computer Engineering");
        return professorRepository.saveAndFlush(seeded);
    }

    private Course seedCourse() {
        Course seeded = new Course();
        seeded.setCode("SMK101");
        seeded.setTitle("Smoke Testing");
        seeded.setDepartment("Computer Engineering");
        return courseRepository.saveAndFlush(seeded);
    }

    private Company seedCompany() {
        Company seeded = new Company();
        seeded.setName("Smoke Systems");
        seeded.setIndustry("Software");
        return companyRepository.saveAndFlush(seeded);
    }

    private JsonNode json(String body) throws Exception {
        return objectMapper.readTree(body);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
