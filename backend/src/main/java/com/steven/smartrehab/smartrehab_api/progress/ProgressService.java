package com.steven.smartrehab.smartrehab_api.progress;

import com.steven.smartrehab.smartrehab_api.error.ApiException;
import com.steven.smartrehab.smartrehab_api.link.TherapistPatientId;
import com.steven.smartrehab.smartrehab_api.link.TherapistPatientRepository;
import com.steven.smartrehab.smartrehab_api.session.Session;
import com.steven.smartrehab.smartrehab_api.session.SessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProgressService {

    private static final int DEFAULT_DAYS = 30;
    private static final int MAX_DAYS = 366;

    private final SessionRepository sessions;
    private final TherapistPatientRepository links;

    public ProgressService(SessionRepository sessions, TherapistPatientRepository links) {
        this.sessions = sessions;
        this.links = links;
    }

    @Transactional(readOnly = true)
    public ProgressResponse forPatient(UUID patientId, String exerciseId, String side,
                                       LocalDate from, LocalDate to) {
        return compute(patientId, exerciseId, side, from, to);
    }

    @Transactional(readOnly = true)
    public ProgressResponse forTherapist(UUID therapistId, UUID patientId, String exerciseId,
                                         String side, LocalDate from, LocalDate to) {
        if (!links.existsById(new TherapistPatientId(therapistId, patientId))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "PATIENT_NOT_FOUND", "Patient introuvable.");
        }
        return compute(patientId, exerciseId, side, from, to);
    }

    private ProgressResponse compute(UUID patientId, String exerciseId, String side,
                                     LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(ZoneOffset.UTC);
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
        if (start.isAfter(end)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "from doit etre avant ou egal a to.");
        }
        if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_DAYS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "La periode ne peut pas depasser " + MAX_DAYS + " jours.");
        }
        String exerciseFilter = blankToNull(exerciseId);
        String sideFilter = blankToNull(side);
        if (sideFilter != null && !sideFilter.equals("left") && !sideFilter.equals("right")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "side doit valoir left ou right.");
        }

        Instant fromInstant = start.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toExclusive = end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        List<Session> found = sessions
                .findByPatientIdAndStartedAtGreaterThanEqualAndStartedAtLessThan(patientId, fromInstant, toExclusive)
                .stream()
                .filter(s -> exerciseFilter == null || s.getExerciseId().equals(exerciseFilter))
                .filter(s -> sideFilter == null || s.getSide().equals(sideFilter))
                .toList();

        Map<LocalDate, List<Session>> byDay = found.stream()
                .collect(Collectors.groupingBy(s -> s.getStartedAt().atZone(ZoneOffset.UTC).toLocalDate()));

        List<ProgressPoint> points = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            ProgressSummary stats = summarize(byDay.getOrDefault(day, List.of()));
            points.add(new ProgressPoint(day, stats.sessionCount(), stats.totalReps(),
                    stats.correctReps(), stats.correctRate(), stats.averageAngle()));
        }
        return new ProgressResponse(start, end, summarize(found), points);
    }

    private static ProgressSummary summarize(List<Session> list) {
        int total = 0;
        int correct = 0;
        double angleSum = 0;
        int angleCount = 0;
        for (Session s : list) {
            total += s.getTotalReps();
            correct += s.getCorrectReps();
            if (s.getAverageAngle() != null) {
                angleSum += s.getAverageAngle();
                angleCount++;
            }
        }
        Double rate = total == 0 ? null : round1(100.0 * correct / total);
        Double angle = angleCount == 0 ? null : round1(angleSum / angleCount);
        return new ProgressSummary(list.size(), total, correct, rate, angle);
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}