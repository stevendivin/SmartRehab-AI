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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UnlinkIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void cleanDatabase() {
        users.deleteAll();
    }

    @Test
    void patient_unlinks_andBothListsBecomeEmpty() throws Exception {
        String therapist = register("kine@example.com", "Dr Martin", "THERAPIST");
        String patient = register("jean@example.com", "Jean", "PATIENT");
        linkPatientTo(patient, therapist);

        mvc.perform(delete("/api/v1/patient/therapists/" + userId(therapist))
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/patient/therapists").header("Authorization", bearer(patient)))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/therapist/patients").header("Authorization", bearer(therapist)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unlinkingTwice_returns404() throws Exception {
        String therapist = register("kine@example.com", "Dr Martin", "THERAPIST");
        String patient = register("jean@example.com", "Jean", "PATIENT");
        linkPatientTo(patient, therapist);

        mvc.perform(delete("/api/v1/patient/therapists/" + userId(therapist))
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/patient/therapists/" + userId(therapist))
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("LINK_NOT_FOUND"));
    }

    @Test
    void patient_cannotRemoveSomeoneElsesLink() throws Exception {
        String therapist = register("kine@example.com", "Dr Martin", "THERAPIST");
        String patient1 = register("jean@example.com", "Jean", "PATIENT");
        String patient2 = register("marie@example.com", "Marie", "PATIENT");
        linkPatientTo(patient1, therapist);

        mvc.perform(delete("/api/v1/patient/therapists/" + userId(therapist))
                        .header("Authorization", bearer(patient2)))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/therapist/patients").header("Authorization", bearer(therapist)))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void therapist_cannotUsePatientRoute_andAnonymousIsRejected() throws Exception {
        String therapist = register("kine@example.com", "Dr Martin", "THERAPIST");
        String path = "/api/v1/patient/therapists/" + userId(therapist);

        mvc.perform(delete(path).header("Authorization", bearer(therapist)))
                .andExpect(status().isForbidden());
        mvc.perform(delete(path))
                .andExpect(status().isUnauthorized());
    }

    private void linkPatientTo(String patient, String therapist) throws Exception {
        String invitation = mvc.perform(post("/api/v1/therapist/invitations")
                        .header("Authorization", bearer(therapist)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String code = JsonPath.read(invitation, "$.code");

        mvc.perform(post("/api/v1/patient/links")
                        .header("Authorization", bearer(patient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\"}"))
                .andExpect(status().isCreated());
    }

    private String register(String email, String displayName, String role) throws Exception {
        String request = """
                {"email":"%s","password":"motdepasse123","displayName":"%s","role":"%s"}
                """.formatted(email, displayName, role);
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
}