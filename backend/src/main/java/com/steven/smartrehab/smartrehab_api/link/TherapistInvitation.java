package com.steven.smartrehab.smartrehab_api.link;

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
@Table(name = "therapist_invitations")
public class TherapistInvitation implements Persistable<String> {

    @Id
    @Column(name = "code", nullable = false, updatable = false, length = 12)
    private String code;

    @Column(name = "therapist_id", nullable = false, updatable = false)
    private UUID therapistId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean newEntity = true;

    protected TherapistInvitation() {
        // requis par JPA
    }

    public TherapistInvitation(String code, UUID therapistId, Instant expiresAt) {
        this.code = code;
        this.therapistId = therapistId;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }

    @Override
    public String getId() {
        return code;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostPersist
    @PostLoad
    void markNotNew() {
        this.newEntity = false;
    }

    public String getCode() {
        return code;
    }

    public UUID getTherapistId() {
        return therapistId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}