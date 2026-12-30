package com.steven.smartrehab.smartrehab_api.progress;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/therapist/patients/{patientId}/progress")
public class TherapistProgressController {

    private final ProgressService service;

    public TherapistProgressController(ProgressService service) {
        this.service = service;
    }

    @GetMapping
    public ProgressResponse progress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID patientId,
            @RequestParam(required = false) String exerciseId,
            @RequestParam(required = false) String side,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.forTherapist(UUID.fromString(jwt.getSubject()), patientId, exerciseId, side, from, to);
    }
}