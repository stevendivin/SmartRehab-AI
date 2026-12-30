package com.steven.smartrehab.smartrehab_api.session;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SessionRepository extends JpaRepository<Session, UUID> {

    List<Session> findByPatientIdOrderByStartedAtDesc(UUID patientId, Pageable pageable);

    List<Session> findByPatientIdAndExerciseIdOrderByStartedAtDesc(UUID patientId, String exerciseId,
                                                                   Pageable pageable);
}