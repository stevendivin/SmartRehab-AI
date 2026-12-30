package com.steven.smartrehab.smartrehab_api.link;

import com.steven.smartrehab.smartrehab_api.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LinkAttemptLimiter {

    private static final int MAX_FAILURES = 10;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<UUID, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public void checkAllowed(UUID patientId) {
        Deque<Instant> attempts = failures.get(patientId);
        if (attempts == null) {
            return;
        }
        synchronized (attempts) {
            purge(attempts);
            if (attempts.size() >= MAX_FAILURES) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
                        "Trop de tentatives. Réessayez plus tard.");
            }
        }
    }

    public void recordFailure(UUID patientId) {
        Deque<Instant> attempts = failures.computeIfAbsent(patientId, key -> new ArrayDeque<>());
        synchronized (attempts) {
            purge(attempts);
            attempts.addLast(Instant.now());
        }
    }

    public void reset(UUID patientId) {
        failures.remove(patientId);
    }

    private void purge(Deque<Instant> attempts) {
        Instant limit = Instant.now().minus(WINDOW);
        while (!attempts.isEmpty() && attempts.peekFirst().isBefore(limit)) {
            attempts.removeFirst();
        }
    }
}