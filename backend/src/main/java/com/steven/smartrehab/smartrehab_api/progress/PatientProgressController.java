package com.steven.smartrehab.smartrehab_api.progress;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patient/progress")
public class PatientProgressController {

    private final ProgressService service;

    public PatientProgressController(ProgressService service) {
        this.service = service;
    }

    @GetMapping
    public ProgressResponse progress(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String exerciseId,
            @RequestParam(required = false) String side,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.forPatient(UUID.fromString(jwt.getSubject()), exerciseId, side, from, to);
    }
}