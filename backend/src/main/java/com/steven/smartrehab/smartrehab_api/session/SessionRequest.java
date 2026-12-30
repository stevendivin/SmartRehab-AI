package com.steven.smartrehab.smartrehab_api.session;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record SessionRequest(
        @NotBlank @Size(max = 64) String exerciseId,
        @NotNull @Pattern(regexp = "left|right") String side,
        @NotNull Instant startedAt,
        @Min(0) @Max(86400) int durationSeconds,
        @Min(0) @Max(10000) int totalReps,
        @Min(0) @Max(10000) int correctReps,
        @Min(0) @Max(10000) int incorrectReps,
        @DecimalMin("0.0") @DecimalMax("180.0") Double averageAngle) {
}