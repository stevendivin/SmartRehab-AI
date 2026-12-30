package com.steven.smartrehab.smartrehab_api.session;

import com.steven.smartrehab.smartrehab_api.error.ApiException;
import com.steven.smartrehab.smartrehab_api.exercise.ExerciseRepository;
import com.steven.smartrehab.smartrehab_api.link.TherapistPatientId;
import com.steven.smartrehab.smartrehab_api.link.TherapistPatientRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SessionService {

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    public record SaveResult(SessionResponse session, boolean created) {
    }

    private final SessionRepository sessions;
    private final ExerciseRepository exercises;
    private final TherapistPatientRepository links;

    public SessionService(SessionRepository sessions, ExerciseRepository exercises,
                          TherapistPatientRepository links) {
        this.sessions = sessions;
        this.exercises = exercises;
        this.links = links;
    }

    // Idempotent : rejouer le meme id ne cree pas de doublon et ne modifie rien.
    @Transactional
    public SaveResult save(UUID patientId, UUID id, SessionRequest request) {
        if (request.correctReps() + request.incorrectReps() != request.totalReps()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "correctReps + incorrectReps doit etre egal a totalReps.");
        }

        Session existing = sessions.findById(id).orElse(null);
        if (existing != null) {
            if (!existing.getPatientId().equals(patientId)) {
                throw new ApiException(HttpStatus.CONFLICT, "SESSION_ID_CONFLICT",
                        "Cet identifiant de séance est déjà utilisé.");
            }
            return new SaveResult(SessionResponse.from(existing), false);
        }

        if (!exercises.existsById(request.exerciseId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_EXERCISE", "Exercice inconnu.");
        }

        Session session = new Session(id, patientId, request.exerciseId(), request.side(),
                request.startedAt(), request.durationSeconds(), request.totalReps(),
                request.correctReps(), request.incorrectReps(), request.averageAngle());
        sessions.saveAndFlush(session);
        return new SaveResult(SessionResponse.from(session), true);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> list(UUID patientId, String exerciseId, Integer limit) {
        int size = limit == null ? DEFAULT_LIMIT : Math.max(1, Math.min(limit, MAX_LIMIT));
        PageRequest page = PageRequest.of(0, size);
        List<Session> found = (exerciseId == null || exerciseId.isBlank())
                ? sessions.findByPatientIdOrderByStartedAtDesc(patientId, page)
                : sessions.findByPatientIdAndExerciseIdOrderByStartedAtDesc(patientId, exerciseId, page);
        return found.stream().map(SessionResponse::from).toList();
    }

    // Le kine ne voit que les seances des patients qui lui sont lies.
    @Transactional(readOnly = true)
    public List<SessionResponse> listForTherapist(UUID therapistId, UUID patientId,
                                                  String exerciseId, Integer limit) {
        if (!links.existsById(new TherapistPatientId(therapistId, patientId))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "PATIENT_NOT_FOUND", "Patient introuvable.");
        }
        return list(patientId, exerciseId, limit);
    }

    @Transactional
    public void delete(UUID patientId, UUID id) {
        if (sessions.deleteOwned(id, patientId) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Séance introuvable.");
        }
    }
}