package com.steven.smartrehab.smartrehab_api.link;

import com.jayway.jsonpath.JsonPath;
import com.steven.smartrehab.smartrehab_api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InvitationIntegrationTest {

    private static final String INVITATIONS = "/api/v1/therapist/invitations";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private TherapistInvitationRepository invitations;

    @BeforeEach
    void cleanDatabase() {
        // les invitations et les tokens sont supprimes en cascade par la base
        users.deleteAll();
    }

    @Test
    void therapist_createsInvitationValidFor48Hours() throws Exception {
        String accessToken = registerAndGetAccessToken("kine@example.com", "THERAPIST");

        String body = mvc.perform(post(INVITATIONS).header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String code = JsonPath.read(body, "$.code");
        assertThat(code).matches("[A-HJ-NP-Z2-9]{8}");

        TherapistInvitation invitation = invitations.findById(code).orElseThrow();
        assertThat(invitation.getUsedAt()).isNull();
        assertThat(invitation.getExpiresAt()).isBetween(
                Instant.now().plus(47, ChronoUnit.HOURS),
                Instant.now().plus(49, ChronoUnit.HOURS));
    }

    @Test
    void patient_cannotCreateInvitation() throws Exception {
        String accessToken = registerAndGetAccessToken("jean@example.com", "PATIENT");

        mvc.perform(post(INVITATIONS).header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void withoutToken_returns401WithJsonBody() throws Exception {
        mvc.perform(post(INVITATIONS))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private String registerAndGetAccessToken(String email, String role) throws Exception {
        String request = """
                {"email":"%s","password":"motdepasse123","displayName":"Test","role":"%s"}
                """.formatted(email, role);
        String body = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}