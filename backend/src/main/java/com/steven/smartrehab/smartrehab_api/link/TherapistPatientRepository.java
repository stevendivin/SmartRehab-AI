package com.steven.smartrehab.smartrehab_api.link;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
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

    // Retourne 1 si le lien a ete supprime, 0 s'il n'existait pas.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TherapistPatient tp "
            + "where tp.therapistId = :therapistId and tp.patientId = :patientId")
    int unlink(@Param("therapistId") UUID therapistId, @Param("patientId") UUID patientId);

    @Query("select new com.steven.smartrehab.smartrehab_api.link.LinkedUser(u.id, u.displayName, tp.linkedAt) "
            + "from TherapistPatient tp join User u on u.id = tp.therapistId "
            + "where tp.patientId = :patientId order by tp.linkedAt desc")
    List<LinkedUser> findTherapistsOf(@Param("patientId") UUID patientId);

    @Query("select new com.steven.smartrehab.smartrehab_api.link.LinkedUser(u.id, u.displayName, tp.linkedAt) "
            + "from TherapistPatient tp join User u on u.id = tp.patientId "
            + "where tp.therapistId = :therapistId order by tp.linkedAt desc")
    List<LinkedUser> findPatientsOf(@Param("therapistId") UUID therapistId);
}