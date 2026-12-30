package com.steven.smartrehab.smartrehab_api.link;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/therapist")
public class TherapistPatientController {

    private final LinkQueryService queryService;

    public TherapistPatientController(LinkQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/patients")
    public List<PatientSummary> patients(@AuthenticationPrincipal Jwt jwt) {
        return queryService.patientsOf(UUID.fromString(jwt.getSubject()));
    }
}