package com.campushub.community.controller;

import com.campushub.community.repository.AnonymousSessionRepository;
import com.campushub.community.repository.CommunityCommentRepository;
import com.campushub.community.repository.CommunityPollOptionRepository;
import com.campushub.community.repository.CommunityPollVoteRepository;
import com.campushub.community.repository.CommunityPostRepository;
import com.campushub.community.repository.CommunityReportRepository;
import com.campushub.community.session.CommunitySessionFilter;
import com.campushub.features.FeatureProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CommunityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AnonymousSessionRepository sessionRepository;

    @Autowired
    private CommunityPostRepository postRepository;

    @Autowired
    private CommunityCommentRepository commentRepository;

    @Autowired
    private CommunityPollOptionRepository optionRepository;

    @Autowired
    private CommunityPollVoteRepository voteRepository;

    @Autowired
    private CommunityReportRepository reportRepository;

    @Autowired
    private FeatureProperties featureProperties;

    @BeforeEach
    void setUp() {
        featureProperties.setCommunity(true);
        clearCommunityTables();
    }

    @AfterEach
    void tearDown() {
        featureProperties.setCommunity(true);
        clearCommunityTables();
    }

    @Test
    void sessionCreateRotateAndRevokeShouldReturnTokenOnlyToClientAndRejectOldToken() throws Exception {
        JsonNode created = createSession();
        String token = created.at("/data/sessionToken").asText();
        assertThat(token).isNotBlank();
        assertThat(sessionRepository.findAll()).singleElement()
                .satisfies(session -> assertThat(session.getTokenHash()).doesNotContain(token));

        JsonNode rotated = objectMapper.readTree(mockMvc.perform(post("/api/v1/community/sessions/rotate")
                        .header(CommunitySessionFilter.HEADER_NAME, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString());

        String newToken = rotated.at("/data/sessionToken").asText();
        mockMvc.perform(get("/api/v1/community/sessions/current")
                        .header(CommunitySessionFilter.HEADER_NAME, token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errors[0]").value("COMMUNITY_SESSION_INVALID"));

        mockMvc.perform(delete("/api/v1/community/sessions/current")
                        .header(CommunitySessionFilter.HEADER_NAME, newToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/community/sessions/current")
                        .header(CommunitySessionFilter.HEADER_NAME, newToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errors[0]").value("COMMUNITY_SESSION_REVOKED"));
    }

    @Test
    void postsCommentsPollsAndReportsShouldWorkWithOwnershipBoundaries() throws Exception {
        String ownerToken = createSession().at("/data/sessionToken").asText();
        String otherToken = createSession().at("/data/sessionToken").asText();

        JsonNode post = objectMapper.readTree(mockMvc.perform(post("/api/v1/community/posts")
                        .header(CommunitySessionFilter.HEADER_NAME, ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "DISCUSSION",
                                  "title": "How do you prepare?",
                                  "body": "Share calm and practical placement preparation ideas."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.ownedByCurrentSession").value(true))
                .andReturn().getResponse().getContentAsString());
        String postId = post.at("/data/publicId").asText();

        mockMvc.perform(get("/api/v1/community/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].publicId").value(postId));

        mockMvc.perform(patch("/api/v1/community/posts/{postId}", postId)
                        .header(CommunitySessionFilter.HEADER_NAME, otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Changed by someone else","body":"This should not be allowed."}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errors[0]").value("COMMUNITY_NOT_OWNER"));

        JsonNode comment = objectMapper.readTree(mockMvc.perform(post("/api/v1/community/posts/{postId}/comments", postId)
                        .header(CommunitySessionFilter.HEADER_NAME, ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Helpful thread.\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        String commentId = comment.at("/data/publicId").asText();

        mockMvc.perform(post("/api/v1/community/reports")
                        .header(CommunitySessionFilter.HEADER_NAME, otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "COMMENT",
                                  "targetPublicId": "%s",
                                  "reason": "SPAM"
                                }
                                """.formatted(commentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"));

        mockMvc.perform(post("/api/v1/community/reports")
                        .header(CommunitySessionFilter.HEADER_NAME, otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "COMMENT",
                                  "targetPublicId": "%s",
                                  "reason": "SPAM"
                                }
                                """.formatted(commentId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0]").value("COMMUNITY_REPORT_DUPLICATE"));

        mockMvc.perform(delete("/api/v1/community/posts/{postId}", postId)
                        .header(CommunitySessionFilter.HEADER_NAME, ownerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/community/posts/{postId}", postId))
                .andExpect(status().isNotFound());
    }

    @Test
    void pollShouldRejectDuplicateVotes() throws Exception {
        String token = createSession().at("/data/sessionToken").asText();
        JsonNode poll = objectMapper.readTree(mockMvc.perform(post("/api/v1/community/posts")
                        .header(CommunitySessionFilter.HEADER_NAME, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "POLL",
                                  "title": "Best interview language?",
                                  "body": "Choose one option.",
                                  "pollOptions": ["Java", "Python"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        String postId = poll.at("/data/publicId").asText();
        String optionId = poll.at("/data/pollOptions/0/publicId").asText();

        mockMvc.perform(post("/api/v1/community/posts/{postId}/votes", postId)
                        .header(CommunitySessionFilter.HEADER_NAME, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionPublicId\":\"%s\"}".formatted(optionId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.voteCount").value(1));

        mockMvc.perform(post("/api/v1/community/posts/{postId}/votes", postId)
                        .header(CommunitySessionFilter.HEADER_NAME, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionPublicId\":\"%s\"}".formatted(optionId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0]").value("COMMUNITY_ALREADY_VOTED"));
    }

    @Test
    void featureDisabledShouldReturnStableResponse() throws Exception {
        featureProperties.setCommunity(false);

        mockMvc.perform(post("/api/v1/community/sessions"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errors[0]").value("FEATURE_DISABLED"));
    }

    private JsonNode createSession() throws Exception {
        return objectMapper.readTree(mockMvc.perform(post("/api/v1/community/sessions"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sessionToken").isNotEmpty())
                .andExpect(jsonPath("$.data.displayName").isNotEmpty())
                .andReturn().getResponse().getContentAsString());
    }

    private void clearCommunityTables() {
        reportRepository.deleteAll();
        voteRepository.deleteAll();
        optionRepository.deleteAll();
        commentRepository.deleteAll();
        postRepository.deleteAll();
        sessionRepository.deleteAll();
    }
}
