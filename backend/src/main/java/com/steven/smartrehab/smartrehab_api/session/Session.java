package com.steven.smartrehab.smartrehab_api.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sessions")
public class Session implements Persistable<UUID> {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private UUID patientId;

    @Column(name = "exercise_id", nullable = false, updatable = false)
    private String exerciseId;

    @Column(name = "side", nullable = false, updatable = false)
    private String side;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "duration_seconds", nullable = false, updatable = false)
    private int durationSeconds;

    @Column(name = "total_reps", nullable = false, updatable = false)
    private int totalReps;

    @Column(name = "correct_reps", nullable = false, updatable = false)
    private int correctReps;

    @Column(name = "incorrect_reps", nullable = false, updatable = false)
    private int incorrectReps;

    @Column(name = "average_angle", updatable = false)
    private Double averageAngle;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean newEntity;

    protected Session() {
        // requis par JPA
    }

    public Session(UUID id, UUID patientId, String exerciseId, String side, Instant startedAt,
                   int durationSeconds, int totalReps, int correctReps, int incorrectReps,
                   Double averageAngle) {
        this.id = id;
        this.patientId = patientId;
        this.exerciseId = exerciseId;
        this.side = side;
        this.startedAt = startedAt;
        this.durationSeconds = durationSeconds;
        this.totalReps = totalReps;
        this.correctReps = correctReps;
        this.incorrectReps = incorrectReps;
        this.averageAngle = averageAngle;
        this.createdAt = Instant.now();
        this.newEntity = true;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.newEntity = false;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public String getSide() {
        return side;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public int getTotalReps() {
        return totalReps;
    }

    public int getCorrectReps() {
        return correctReps;
    }

    public int getIncorrectReps() {
        return incorrectReps;
    }

    public Double getAverageAngle() {
        return averageAngle;
    }
}