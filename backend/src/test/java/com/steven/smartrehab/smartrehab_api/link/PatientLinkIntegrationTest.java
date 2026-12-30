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
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PatientLinkIntegrationTest {

    private static final String LINKS = "/api/v1/patient/links";
    private static final String INVITATIONS = "/api/v1/therapist/invitations";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private TherapistInvitationRepository invitations;

    @Autowired
    private TherapistPatientRepository links;

    @BeforeEach
    void cleanDatabase() {
        // liens, invitations et tokens sont supprimes en cascade par la base
        users.deleteAll();
    }

    @Test
    void patient_linksWithValidCode_evenInLowercase() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        String code = createInvitation(therapist);

        mvc.perform(post(LINKS)
                        .header("Authorization", bearer(patient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(linkBody(code.toLowerCase(Locale.ROOT))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.therapistId").value(userId(therapist)))
                .andExpect(jsonPath("$.displayName").value("Test"));

        assertThat(links.count()).isEqualTo(1);
        assertThat(invitations.findById(code).orElseThrow().getUsedAt()).isNotNull();
    }

    @Test
    void usedCode_isRejectedForAnotherPatient() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient1 = register("jean@example.com", "PATIENT");
        String patient2 = register("marie@example.com", "PATIENT");
        String code = createInvitation(therapist);

        link(patient1, code).andExpect(status().isCreated());
        link(patient2, code)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVITATION_INVALID"));
    }

    @Test
    void expiredCode_isRejected() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        invitations.save(new TherapistInvitation("EXPIRED2", UUID.fromString(userId(therapist)),
                Instant.now().minusSeconds(60)));

        link(patient, "EXPIRED2")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVITATION_INVALID"));
    }

    @Test
    void unknownCode_isRejected() throws Exception {
        String patient = register("jean@example.com", "PATIENT");

        link(patient, "ZZZZZZZZ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVITATION_INVALID"));
    }

    @Test
    void alreadyLinked_returns409AndKeepsCodeUsable() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        String code1 = createInvitation(therapist);
        String code2 = createInvitation(therapist);

        link(patient, code1).andExpect(status().isCreated());
        link(patient, code2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_LINKED"));

        assertThat(invitations.findById(code2).orElseThrow().getUsedAt()).isNull();
        assertThat(links.count()).isEqualTo(1);
    }

    @Test
    void therapist_cannotUsePatientLinkRoute() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");

        link(therapist, "ABCDEFGH")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void tooManyInvalidCodes_returns429() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        String validCode = createInvitation(therapist);

        for (int i = 0; i < 10; i++) {
            link(patient, "BADCODE" + i).andExpect(status().isBadRequest());
        }

        link(patient, validCode)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));
    }

    private org.springframework.test.web.servlet.ResultActions link(String registrationBody, String code)
            throws Exception {
        return mvc.perform(post(LINKS)
                .header("Authorization", bearer(registrationBody))
                .contentType(MediaType.APPLICATION_JSON)
                .content(linkBody(code)));
    }

    private String createInvitation(String therapistRegistrationBody) throws Exception {
        String body = mvc.perform(post(INVITATIONS)
                        .header("Authorization", bearer(therapistRegistrationBody)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.code");
    }

    private String register(String email, String role) throws Exception {
        String request = """
                {"email":"%s","password":"motdepasse123","displayName":"Test","role":"%s"}
                """.formatted(email, role);
        return mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private static String bearer(String registrationBody) {
        String accessToken = JsonPath.read(registrationBody, "$.accessToken");
        return "Bearer " + accessToken;
    }

    private static String userId(String registrationBody) {
        return JsonPath.read(registrationBody, "$.user.id");
    }

    private static String linkBody(String code) {
        return """
                {"code":"%s"}
                """.formatted(code);
    }
}