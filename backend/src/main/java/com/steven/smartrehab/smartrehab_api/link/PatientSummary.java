package com.steven.smartrehab.smartrehab_api.link;

import java.time.Instant;
import java.util.UUID;

public record PatientSummary(UUID patientId,
                             String displayName,
                             Instant linkedAt,
                             int sessionCount,
                             Instant lastSessionAt,
                             Integer score) {
}