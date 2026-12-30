package com.steven.smartrehab.smartrehab_api.progress;

import java.time.LocalDate;
import java.util.List;

public record ProgressResponse(
        LocalDate from,
        LocalDate to,
        ProgressSummary summary,
        List<ProgressPoint> points) {
}