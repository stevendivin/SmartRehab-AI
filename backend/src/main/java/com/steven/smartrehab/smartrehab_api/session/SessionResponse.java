package com.steven.smartrehab.smartrehab_api.session;

import java.time.Instant;
import java.util.UUID;

public record SessionResponse(
        UUID id,
        String exerciseId,
        String side,
        Instant startedAt,
        int durationSeconds,
        int totalReps,
        int correctReps,
        int incorrectReps,
        Double averageAngle) {

    static SessionResponse from(Session s) {
        return new SessionResponse(s.getId(), s.getExerciseId(), s.getSide(), s.getStartedAt(),
                s.getDurationSeconds(), s.getTotalReps(), s.getCorrectReps(), s.getIncorrectReps(),
                s.getAverageAngle());
    }
}