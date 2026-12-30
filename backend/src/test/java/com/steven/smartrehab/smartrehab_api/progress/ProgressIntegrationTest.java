package com.steven.smartrehab.smartrehab_api.progress;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProgressIntegrationTest {

    private static final String PROGRESS = "/api/v1/patient/progress";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void cleanDatabase() {
        users.deleteAll();
    }

    @Test
    void patientProgress_aggregatesPerDayAndSummary() throws Exception {
        String patient = register("jean@example.com", "PATIENT");
        addSession(patient, "squat", "2026-12-01T09:00:00Z", 10, 8, 80);
        addSession(patient, "squat", "2026-12-01T18:00:00Z", 10, 6, 90);
        addSession(patient, "knee_flexion", "2026-12-03T10:00:00Z", 10, 10, 100);

        mvc.perform(get(PROGRESS + "?from=2026-12-01&to=2026-12-03")
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-12-01"))
                .andExpect(jsonPath("$.to").value("2026-12-03"))
                .andExpect(jsonPath("$.points.length()").value(3))
                .andExpect(jsonPath("$.points[0].date").value("2026-12-01"))
                .andExpect(jsonPath("$.points[0].sessionCount").value(2))
                .andExpect(jsonPath("$.points[0].totalReps").value(20))
                .andExpect(jsonPath("$.points[0].correctReps").value(14))
                .andExpect(jsonPath("$.points[0].correctRate").value(70.0))
                .andExpect(jsonPath("$.points[0].averageAngle").value(85.0))
                .andExpect(jsonPath("$.points[1].sessionCount").value(0))
                .andExpect(jsonPath("$.points[1].correctRate").doesNotExist())
                .andExpect(jsonPath("$.points[2].correctRate").value(100.0))
                .andExpect(jsonPath("$.summary.sessionCount").value(3))
                .andExpect(jsonPath("$.summary.totalReps").value(30))
                .andExpect(jsonPath("$.summary.correctReps").value(24))
                .andExpect(jsonPath("$.summary.correctRate").value(80.0))
                .andExpect(jsonPath("$.summary.averageAngle").value(90.0));

        mvc.perform(get(PROGRESS + "?from=2026-12-01&to=2026-12-03&exerciseId=squat")
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.sessionCount").value(2));
    }

    @Test
    void patientProgress_defaultsToLast30Days() throws Exception {
        String patient = register("jean@example.com", "PATIENT");

        mvc.perform(get(PROGRESS).header("Authorization", bearer(patient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points.length()").value(30))
                .andExpect(jsonPath("$.summary.sessionCount").value(0))
                .andExpect(jsonPath("$.summary.correctRate").doesNotExist());
    }

    @Test
    void patientProgress_rejectsInvalidParameters() throws Exception {
        String patient = register("jean@example.com", "PATIENT");

        mvc.perform(get(PROGRESS + "?from=2025-01-01&to=2026-12-01")
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mvc.perform(get(PROGRESS + "?from=2026-12-05&to=2026-12-01")
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mvc.perform(get(PROGRESS + "?side=up")
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void therapistProgress_requiresLink() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String stranger = register("autre@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        linkPatientTo(patient, therapist);
        addSession(patient, "squat", "2026-12-01T09:00:00Z", 10, 8, 80);

        String path = "/api/v1/therapist/patients/" + userId(patient) + "/progress?from=2026-12-01&to=2026-12-02";

        mvc.perform(get(path).header("Authorization", bearer(therapist)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.sessionCount").value(1))
                .andExpect(jsonPath("$.points.length()").value(2));

        mvc.perform(get(path).header("Authorization", bearer(stranger)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PATIENT_NOT_FOUND"));

        mvc.perform(get(path).header("Authorization", bearer(patient)))
                .andExpect(status().isForbidden());
    }

    private void addSession(String patient, String exerciseId, String startedAt,
                            int total, int correct, int angle) throws Exception {
        String body = "{\"exerciseId\":\"" + exerciseId + "\",\"side\":\"left\",\"startedAt\":\"" + startedAt
                + "\",\"durationSeconds\":60,\"totalReps\":" + total + ",\"correctReps\":" + correct
                + ",\"incorrectReps\":" + (total - correct) + ",\"averageAngle\":" + angle + "}";
        mvc.perform(put("/api/v1/patient/sessions/" + UUID.randomUUID())
                        .header("Authorization", bearer(patient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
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
}