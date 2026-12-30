package com.steven.smartrehab.smartrehab_api.link;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/therapist")
public class InvitationController {

    private final InvitationService invitationService;

    public InvitationController(InvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @PostMapping("/invitations")
    public ResponseEntity<InvitationResponse> create(@AuthenticationPrincipal Jwt jwt) {
        TherapistInvitation invitation = invitationService.create(UUID.fromString(jwt.getSubject()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new InvitationResponse(invitation.getCode(), invitation.getExpiresAt()));
    }
}