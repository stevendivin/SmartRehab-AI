package com.steven.smartrehab.smartrehab_api.progress;

public record ProgressSummary(
        int sessionCount,
        int totalReps,
        int correctReps,
        Double correctRate,
        Double averageAngle) {
}