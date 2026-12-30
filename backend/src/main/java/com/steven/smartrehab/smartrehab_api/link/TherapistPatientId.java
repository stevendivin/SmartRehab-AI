package com.steven.smartrehab.smartrehab_api.link;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class TherapistPatientId implements Serializable {

    private UUID therapistId;
    private UUID patientId;

    public TherapistPatientId() {
    }

    public TherapistPatientId(UUID therapistId, UUID patientId) {
        this.therapistId = therapistId;
        this.patientId = patientId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TherapistPatientId other)) {
            return false;
        }
        return Objects.equals(therapistId, other.therapistId) && Objects.equals(patientId, other.patientId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(therapistId, patientId);
    }
}