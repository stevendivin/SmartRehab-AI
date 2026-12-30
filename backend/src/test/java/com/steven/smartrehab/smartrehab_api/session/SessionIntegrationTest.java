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
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SessionIntegrationTest {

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
    void put_createsThenReplaysWithoutDuplicate() throws Exception {
        String patient = register("jean@example.com", "PATIENT");
        UUID id = UUID.randomUUID();
        String body = sessionBody("knee_flexion", "left", "2026-12-01T10:00:00Z", 10, 8, 2, "92.5");

        putSession(patient, id, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.exerciseId").value("knee_flexion"))
                .andExpect(jsonPath("$.totalReps").value(10))
                .andExpect(jsonPath("$.averageAngle").value(92.5));

        putSession(patient, id, body).andExpect(status().isOk());

        mvc.perform(get("/api/v1/patient/sessions").header("Authorization", bearer(patient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void put_withoutAverageAngle_isAccepted() throws Exception {
        String patient = register("jean@example.com", "PATIENT");

        putSession(patient, UUID.randomUUID(),
                sessionBody("squat", "right", "2026-12-01T10:00:00Z", 5, 5, 0, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.averageAngle").doesNotExist());
    }

    @Test
    void put_sameIdFromAnotherPatient_returns409() throws Exception {
        String patient1 = register("jean@example.com", "PATIENT");
        String patient2 = register("marie@example.com", "PATIENT");
        UUID id = UUID.randomUUID();
        String body = sessionBody("squat", "left", "2026-12-01T10:00:00Z", 4, 3, 1, "80");

        putSession(patient1, id, body).andExpect(status().isCreated());
        putSession(patient2, id, body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SESSION_ID_CONFLICT"));
    }

    @Test
    void put_invalidContent_returns400() throws Exception {
        String patient = register("jean@example.com", "PATIENT");

        putSession(patient, UUID.randomUUID(),
                sessionBody("unknown_move", "left", "2026-12-01T10:00:00Z", 4, 3, 1, "80"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNKNOWN_EXERCISE"));

        putSession(patient, UUID.randomUUID(),
                sessionBody("squat", "left", "2026-12-01T10:00:00Z", 10, 3, 1, "80"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        putSession(patient, UUID.randomUUID(),
                sessionBody("squat", "up", "2026-12-01T10:00:00Z", 4, 3, 1, "80"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        putSession(patient, UUID.randomUUID(),
                sessionBody("squat", "left", "2026-12-01T10:00:00Z", 4, 3, 1, "250"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void list_isSortedFilteredAndIsolated() throws Exception {
        String patient1 = register("jean@example.com", "PATIENT");
        String patient2 = register("marie@example.com", "PATIENT");

        putSession(patient1, UUID.randomUUID(),
                sessionBody("squat", "left", "2026-12-01T10:00:00Z", 4, 4, 0, "80"))
                .andExpect(status().isCreated());
        putSession(patient1, UUID.randomUUID(),
                sessionBody("knee_flexion", "left", "2026-12-03T10:00:00Z", 6, 5, 1, "90"))
                .andExpect(status().isCreated());
        putSession(patient2, UUID.randomUUID(),
                sessionBody("squat", "left", "2026-12-02T10:00:00Z", 3, 3, 0, "70"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/patient/sessions").header("Authorization", bearer(patient1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].exerciseId").value("knee_flexion"))
                .andExpect(jsonPath("$[1].exerciseId").value("squat"));

        mvc.perform(get("/api/v1/patient/sessions?exerciseId=squat")
                        .header("Authorization", bearer(patient1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(get("/api/v1/patient/sessions?limit=1")
                        .header("Authorization", bearer(patient1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void therapist_isForbidden_andAnonymousIsRejected() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");

        mvc.perform(get("/api/v1/patient/sessions").header("Authorization", bearer(therapist)))
                .andExpect(status().isForbidden());
        putSession(therapist, UUID.randomUUID(),
                sessionBody("squat", "left", "2026-12-01T10:00:00Z", 1, 1, 0, "80"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/patient/sessions"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions putSession(String registration, UUID id, String body) throws Exception {
        return mvc.perform(put(BASE + id)
                .header("Authorization", bearer(registration))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static String sessionBody(String exerciseId, String side, String startedAt,
                                      int total, int correct, int incorrect, String angle) {
        String angleField = angle == null ? "" : ",\"averageAngle\":" + angle;
        return "{\"exerciseId\":\"" + exerciseId + "\",\"side\":\"" + side + "\",\"startedAt\":\"" + startedAt
                + "\",\"durationSeconds\":60,\"totalReps\":" + total + ",\"correctReps\":" + correct
                + ",\"incorrectReps\":" + incorrect + angleField + "}";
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