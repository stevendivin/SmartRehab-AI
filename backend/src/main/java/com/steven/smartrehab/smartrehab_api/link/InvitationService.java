package com.steven.smartrehab.smartrehab_api.link;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class InvitationService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final Duration TTL = Duration.ofHours(48);

    private final SecureRandom random = new SecureRandom();
    private final TherapistInvitationRepository invitations;

    public InvitationService(TherapistInvitationRepository invitations) {
        this.invitations = invitations;
    }

    @Transactional
    public TherapistInvitation create(UUID therapistId) {
        Instant expiresAt = Instant.now().plus(TTL).truncatedTo(ChronoUnit.SECONDS);
        for (int attempt = 0; attempt < 5; attempt++) {
            String code = randomCode();
            if (!invitations.existsById(code)) {
                return invitations.saveAndFlush(new TherapistInvitation(code, therapistId, expiresAt));
            }
        }
        throw new IllegalStateException("Impossible de generer un code d'invitation unique.");
    }

    private String randomCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}