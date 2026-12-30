package com.steven.smartrehab.smartrehab_api.link;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patient")
public class PatientLinkController {

    private final LinkService linkService;
    private final LinkQueryService queryService;

    public PatientLinkController(LinkService linkService, LinkQueryService queryService) {
        this.linkService = linkService;
        this.queryService = queryService;
    }

    @PostMapping("/links")
    public ResponseEntity<LinkResponse> link(@AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody LinkRequest request) {
        LinkResponse response = linkService.link(UUID.fromString(jwt.getSubject()), request.code());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/therapists")
    public List<TherapistSummary> therapists(@AuthenticationPrincipal Jwt jwt) {
        return queryService.therapistsOf(UUID.fromString(jwt.getSubject()));
    }

    @DeleteMapping("/therapists/{therapistId}")
    public ResponseEntity<Void> unlink(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID therapistId) {
        linkService.unlink(UUID.fromString(jwt.getSubject()), therapistId);
        return ResponseEntity.noContent().build();
    }
}