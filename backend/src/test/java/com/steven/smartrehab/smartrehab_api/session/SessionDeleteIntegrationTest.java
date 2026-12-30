package com.steven.smartrehab.smartrehab_api.session;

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

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SessionDeleteIntegrationTest {

    private static final String BASE = "/api/v1/patient/sessions/";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void cleanDatabase() {
        users.deleteAll();
    }

    @Test
    void patient_deletesOwnSession_thenGets404() throws Exception {
        String patient = register("jean@example.com", "PATIENT");
        UUID id = createSession(patient);

        mvc.perform(delete(BASE + id).header("Authorization", bearer(patient)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/patient/sessions").header("Authorization", bearer(patient)))
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(delete(BASE + id).header("Authorization", bearer(patient)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"));
    }

    @Test
    void patient_cannotDeleteSomeoneElsesSession() throws Exception {
        String owner = register("jean@example.com", "PATIENT");
        String other = register("marie@example.com", "PATIENT");
        UUID id = createSession(owner);

        mvc.perform(delete(BASE + id).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"));

        mvc.perform(get("/api/v1/patient/sessions").header("Authorization", bearer(owner)))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void therapist_isForbidden_andAnonymousIsRejected() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String path = BASE + UUID.randomUUID();

        mvc.perform(delete(path).header("Authorization", bearer(therapist)))
                .andExpect(status().isForbidden());
        mvc.perform(delete(path))
                .andExpect(status().isUnauthorized());
    }

    private UUID createSession(String patient) throws Exception {
        UUID id = UUID.randomUUID();
        String body = "{\"exerciseId\":\"squat\",\"side\":\"left\",\"startedAt\":\"2026-12-01T10:00:00Z\","
                + "\"durationSeconds\":60,\"totalReps\":4,\"correctReps\":3,\"incorrectReps\":1,"
                + "\"averageAngle\":80}";
        mvc.perform(put(BASE + id)
                        .header("Authorization", bearer(patient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        return id;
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
}