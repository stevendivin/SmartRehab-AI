package com.steven.smartrehab.smartrehab_api.session;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SessionRepository extends JpaRepository<Session, UUID> {

    List<Session> findByPatientIdOrderByStartedAtDesc(UUID patientId, Pageable pageable);

    List<Session> findByPatientIdAndExerciseIdOrderByStartedAtDesc(UUID patientId, String exerciseId,
                                                                   Pageable pageable);

    List<Session> findByPatientIdAndStartedAtGreaterThanEqualAndStartedAtLessThan(
            UUID patientId, Instant fromInclusive, Instant toExclusive);

    long countByPatientId(UUID patientId);

    // Retourne 1 si la seance du patient a ete supprimee, 0 sinon.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Session s where s.id = :id and s.patientId = :patientId")
    int deleteOwned(@Param("id") UUID id, @Param("patientId") UUID patientId);
}