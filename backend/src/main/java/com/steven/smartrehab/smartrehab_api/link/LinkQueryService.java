package com.steven.smartrehab.smartrehab_api.link;

import com.steven.smartrehab.smartrehab_api.session.Session;
import com.steven.smartrehab.smartrehab_api.session.SessionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class LinkQueryService {

    // Le score porte sur les 10 dernieres seances.
    private static final int SCORE_WINDOW = 10;

    private final TherapistPatientRepository links;
    private final SessionRepository sessions;

    public LinkQueryService(TherapistPatientRepository links, SessionRepository sessions) {
        this.links = links;
        this.sessions = sessions;
    }

    @Transactional(readOnly = true)
    public List<TherapistSummary> therapistsOf(UUID patientId) {
        return links.findTherapistsOf(patientId).stream()
                .map(u -> new TherapistSummary(u.id(), u.displayName(), u.linkedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PatientSummary> patientsOf(UUID therapistId) {
        return links.findPatientsOf(therapistId).stream()
                .map(this::summarize)
                .toList();
    }

    private PatientSummary summarize(LinkedUser user) {
        List<Session> recent = sessions.findByPatientIdOrderByStartedAtDesc(
                user.id(), PageRequest.of(0, SCORE_WINDOW));
        int sessionCount = (int) sessions.countByPatientId(user.id());
        Instant lastSessionAt = recent.isEmpty() ? null : recent.get(0).getStartedAt();
        return new PatientSummary(user.id(), user.displayName(), user.linkedAt(),
                sessionCount, lastSessionAt, score(recent));
    }

    private static Integer score(List<Session> recent) {
        long total = 0;
        long correct = 0;
        for (Session s : recent) {
            total += s.getTotalReps();
            correct += s.getCorrectReps();
        }
        if (total == 0) {
            return null;
        }
        return (int) Math.round(100.0 * correct / total);
    }
}