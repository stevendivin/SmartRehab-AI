package com.steven.smartrehab.smartrehab_api.link;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "therapist_patient")
@IdClass(TherapistPatientId.class)
public class TherapistPatient {

    @Id
    @Column(name = "therapist_id", nullable = false, updatable = false)
    private UUID therapistId;

    @Id
    @Column(name = "patient_id", nullable = false, updatable = false)
    private UUID patientId;

    @Column(name = "linked_at", nullable = false, updatable = false)
    private Instant linkedAt;

    protected TherapistPatient() {
        // requis par JPA
    }

    public UUID getTherapistId() {
        return therapistId;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public Instant getLinkedAt() {
        return linkedAt;
    }
}