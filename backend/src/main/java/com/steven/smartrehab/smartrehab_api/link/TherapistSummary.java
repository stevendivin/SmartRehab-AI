package com.steven.smartrehab.smartrehab_api.link;

import java.time.Instant;
import java.util.UUID;

public record TherapistSummary(UUID therapistId, String displayName, Instant linkedAt) {
}