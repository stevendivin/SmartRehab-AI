package com.steven.smartrehab.smartrehab_api.link;

import com.steven.smartrehab.smartrehab_api.session.SessionResponse;
import com.steven.smartrehab.smartrehab_api.session.SessionService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/therapist")
public class TherapistPatientController {

    private final LinkQueryService queryService;
    private final SessionService sessionService;

    public TherapistPatientController(LinkQueryService queryService, SessionService sessionService) {
        this.queryService = queryService;
        this.sessionService = sessionService;
    }

    @GetMapping("/patients")
    public List<PatientSummary> patients(@AuthenticationPrincipal Jwt jwt) {
        return queryService.patientsOf(UUID.fromString(jwt.getSubject()));
    }

    @GetMapping("/patients/{patientId}/sessions")
    public List<SessionResponse> patientSessions(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable UUID patientId,
                                                 @RequestParam(required = false) String exerciseId,
                                                 @RequestParam(required = false) Integer limit) {
        return sessionService.listForTherapist(UUID.fromString(jwt.getSubject()), patientId,
                exerciseId, limit);
    }
}