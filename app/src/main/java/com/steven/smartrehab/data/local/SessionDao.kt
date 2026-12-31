package com.steven.smartrehab.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Query("SELECT * FROM sessions ORDER BY date DESC")
    fun getAllSessions(): Flow<List<SessionEntity>>

    // Seances du compte donne, plus celles faites sans compte (chaine vide : aucun compte)
    @Query("SELECT * FROM sessions WHERE ownerId IS NULL OR ownerId = :ownerId ORDER BY date DESC")
    fun getSessionsFor(ownerId: String): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: Long): SessionEntity?

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    // Synchronisation

    // Les seances faites sans compte sont adoptees par le compte qui se connecte.
    @Query("UPDATE sessions SET ownerId = :ownerId WHERE ownerId IS NULL")
    suspend fun adoptOrphanSessions(ownerId: String): Int

    @Query("SELECT * FROM sessions WHERE synced = 0 AND ownerId = :ownerId ORDER BY date ASC")
    suspend fun getPendingSessions(ownerId: String): List<SessionEntity>

    @Query("UPDATE sessions SET synced = 1 WHERE id = :sessionId")
    suspend fun markSynced(sessionId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingDeletion(deletion: PendingDeletionEntity)

    @Query("SELECT * FROM pending_deletions WHERE ownerId = :ownerId")
    suspend fun getPendingDeletions(ownerId: String): List<PendingDeletionEntity>

    @Query("DELETE FROM pending_deletions WHERE remoteId = :remoteId")
    suspend fun removePendingDeletion(remoteId: String)
}
