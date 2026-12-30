package com.steven.smartrehab.smartrehab_api.link;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface TherapistPatientRepository extends JpaRepository<TherapistPatient, TherapistPatientId> {

    // Retourne 1 si le lien est cree, 0 s'il existait deja.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "INSERT INTO therapist_patient (therapist_id, patient_id, linked_at) "
            + "VALUES (:therapistId, :patientId, :linkedAt) "
            + "ON CONFLICT (therapist_id, patient_id) DO NOTHING", nativeQuery = true)
    int insertIfAbsent(@Param("therapistId") UUID therapistId,
                       @Param("patientId") UUID patientId,
                       @Param("linkedAt") Instant linkedAt);
}