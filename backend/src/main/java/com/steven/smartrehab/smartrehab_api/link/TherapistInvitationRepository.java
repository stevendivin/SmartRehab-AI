package com.steven.smartrehab.smartrehab_api.link;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface TherapistInvitationRepository extends JpaRepository<TherapistInvitation, String> {

    // Marque le code comme utilise seulement s'il est encore valable. Retourne 1 si reussi, 0 sinon.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update TherapistInvitation i set i.usedAt = :now "
            + "where i.code = :code and i.usedAt is null and i.expiresAt > :now")
    int claim(@Param("code") String code, @Param("now") Instant now);
}