package com.steven.smartrehab.smartrehab_api.link;

import com.steven.smartrehab.smartrehab_api.error.ApiException;
import com.steven.smartrehab.smartrehab_api.user.User;
import com.steven.smartrehab.smartrehab_api.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class LinkService {

    private final TherapistInvitationRepository invitations;
    private final TherapistPatientRepository links;
    private final UserRepository users;
    private final LinkAttemptLimiter limiter;

    public LinkService(TherapistInvitationRepository invitations,
                       TherapistPatientRepository links,
                       UserRepository users,
                       LinkAttemptLimiter limiter) {
        this.invitations = invitations;
        this.links = links;
        this.users = users;
        this.limiter = limiter;
    }

    // Une ApiException annule la transaction : un code reste donc utilisable si le lien existe deja.
    @Transactional
    public LinkResponse link(UUID patientId, String rawCode) {
        limiter.checkAllowed(patientId);
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        Instant now = Instant.now();

        TherapistInvitation invitation = invitations.findById(code).orElse(null);
        if (invitation == null || invitations.claim(code, now) == 0) {
            limiter.recordFailure(patientId);
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVITATION_INVALID",
                    "Code d'invitation invalide, expiré ou déjà utilisé.");
        }

        if (links.insertIfAbsent(invitation.getTherapistId(), patientId, now) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_LINKED",
                    "Vous êtes déjà lié à ce kiné.");
        }

        User therapist = users.findById(invitation.getTherapistId())
                .orElseThrow(() -> new IllegalStateException("Kine introuvable."));
        limiter.reset(patientId);
        return new LinkResponse(therapist.getId(), therapist.getDisplayName());
    }

    @Transactional
    public void unlink(UUID patientId, UUID therapistId) {
        if (links.unlink(therapistId, patientId) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "LINK_NOT_FOUND", "Lien introuvable.");
        }
    }
}