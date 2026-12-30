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
class TherapistSessionIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void cleanDatabase() {
        users.deleteAll();
    }

    @Test
    void therapist_readsSessionsOfLinkedPatient() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        linkPatientTo(patient, therapist);
        addSession(patient, "squat", "2026-12-01T10:00:00Z", 10, 8);
        addSession(patient, "knee_flexion", "2026-12-03T10:00:00Z", 10, 6);

        String path = "/api/v1/therapist/patients/" + userId(patient) + "/sessions";

        mvc.perform(get(path).header("Authorization", bearer(therapist)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].exerciseId").value("knee_flexion"));

        mvc.perform(get(path + "?exerciseId=squat").header("Authorization", bearer(therapist)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void therapist_cannotReadUnlinkedPatient() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        addSession(patient, "squat", "2026-12-01T10:00:00Z", 10, 8);

        mvc.perform(get("/api/v1/therapist/patients/" + userId(patient) + "/sessions")
                        .header("Authorization", bearer(therapist)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PATIENT_NOT_FOUND"));

        mvc.perform(get("/api/v1/therapist/patients/" + UUID.randomUUID() + "/sessions")
                        .header("Authorization", bearer(therapist)))
                .andExpect(status().isNotFound());
    }

    @Test
    void patientList_hasRealStats() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        linkPatientTo(patient, therapist);
        addSession(patient, "squat", "2026-12-01T10:00:00Z", 10, 8);
        addSession(patient, "knee_flexion", "2026-12-03T10:00:00Z", 10, 6);

        mvc.perform(get("/api/v1/therapist/patients").header("Authorization", bearer(therapist)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sessionCount").value(2))
                .andExpect(jsonPath("$[0].lastSessionAt").value("2026-12-03T10:00:00Z"))
                .andExpect(jsonPath("$[0].score").value(70));
    }

    @Test
    void routeIsReservedToTherapists() throws Exception {
        String patient = register("jean@example.com", "PATIENT");
        String path = "/api/v1/therapist/patients/" + userId(patient) + "/sessions";

        mvc.perform(get(path).header("Authorization", bearer(patient)))
                .andExpect(status().isForbidden());
        mvc.perform(get(path))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void afterUnlink_therapistLosesAccess() throws Exception {
        String therapist = register("kine@example.com", "THERAPIST");
        String patient = register("jean@example.com", "PATIENT");
        linkPatientTo(patient, therapist);

        mvc.perform(delete("/api/v1/patient/therapists/" + userId(therapist))
                        .header("Authorization", bearer(patient)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/therapist/patients/" + userId(patient) + "/sessions")
                        .header("Authorization", bearer(therapist)))
                .andExpect(status().isNotFound());
    }

    private void addSession(String patient, String exerciseId, String startedAt,
                            int total, int correct) throws Exception {
        String body = "{\"exerciseId\":\"" + exerciseId + "\",\"side\":\"left\",\"startedAt\":\"" + startedAt
                + "\",\"durationSeconds\":60,\"totalReps\":" + total + ",\"correctReps\":" + correct
                + ",\"incorrectReps\":" + (total - correct) + ",\"averageAngle\":80}";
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