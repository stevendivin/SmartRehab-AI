package com.steven.smartrehab.smartrehab_api.progress;

import java.time.LocalDate;

public record ProgressPoint(
        LocalDate date,
        int sessionCount,
        int totalReps,
        int correctReps,
        Double correctRate,
        Double averageAngle) {
}