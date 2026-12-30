package com.steven.smartrehab.remote

import androidx.room.withTransaction
import com.steven.smartrehab.data.local.AppDatabase
import com.steven.smartrehab.data.local.PendingDeletionEntity
import com.steven.smartrehab.data.local.SessionEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import java.util.UUID

// Enregistre les seances en local puis les envoie au serveur quand c'est possible.
// Tout echec reseau laisse la seance (ou la suppression) en attente : elle repartira plus tard.
class SyncManager(
    private val database: AppDatabase,
    private val client: ApiClient
) {

    private val dao = database.sessionDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    // Enregistre une seance terminee. Elle appartient au compte patient connecte, sinon a personne.
    suspend fun saveSession(
        exerciseId: String,
        side: String,
        exerciseName: String,
        startedAtMillis: Long,
        durationSeconds: Int,
        totalReps: Int,
        correctReps: Int,
        incorrectReps: Int,
        averageAngle: Double
    ) {
        val user = withContext(Dispatchers.IO) { client.tokens.currentUser() }
        val owner = if (user != null && user.role == ROLE_PATIENT) user.id else null

        dao.insertSession(
            SessionEntity(
                exerciseName = exerciseName,
                date = startedAtMillis,
                durationSeconds = durationSeconds,
                totalReps = totalReps,
                correctReps = correctReps,
                incorrectReps = incorrectReps,
                averageAmplitude = averageAngle,
                remoteId = UUID.randomUUID().toString(),
                exerciseId = exerciseId,
                side = side,
                ownerId = owner,
                synced = false
            )
        )
        if (owner != null) syncSoon()
    }

    // Supprime la seance du telephone. Si le serveur l'a recue, la suppression lui sera transmise.
    suspend fun deleteSession(session: SessionEntity) {
        database.withTransaction {
            dao.deleteSessionById(session.id)
            val owner = session.ownerId
            if (session.synced && owner != null) {
                dao.insertPendingDeletion(PendingDeletionEntity(session.remoteId, owner))
            }
        }
        syncSoon()
    }

    // Lance une synchronisation en arriere-plan, sans attendre le resultat.
    fun syncSoon() {
        scope.launch {
            try {
                syncNow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Reessaye au prochain declenchement.
            }
        }
    }

    suspend fun syncNow() {
        withContext(Dispatchers.IO) {
            val user = client.tokens.currentUser() ?: return@withContext
            if (user.role != ROLE_PATIENT) return@withContext

            mutex.withLock {
                dao.adoptOrphanSessions(user.id)
                if (pushDeletions(user.id)) {
                    pushSessions(user.id)
                }
            }
        }
    }

    // Retourne false si la connexion pose probleme (on reessaiera plus tard).
    private suspend fun pushDeletions(ownerId: String): Boolean {
        for (pending in dao.getPendingDeletions(ownerId)) {
            try {
                val response = client.api.deleteSession(pending.remoteId)
                if (response.isSuccessful || response.code() == 404) {
                    dao.removePendingDeletion(pending.remoteId)
                } else if (shouldRetryLater(response.code())) {
                    return false
                }
            } catch (e: IOException) {
                return false
            }
        }
        return true
    }

    private suspend fun pushSessions(ownerId: String) {
        for (session in dao.getPendingSessions(ownerId)) {
            if (session.exerciseId.isEmpty() || session.side.isEmpty()) continue
            try {
                val response = client.api.putSession(session.remoteId, session.toRequest())
                if (response.isSuccessful) {
                    dao.markSynced(session.id)
                    // La seance a pu etre supprimee pendant l'envoi : on retire alors la copie du serveur.
                    if (dao.getSessionById(session.id) == null) {
                        client.api.deleteSession(session.remoteId)
                    }
                } else if (shouldRetryLater(response.code())) {
                    return
                }
                // Autre erreur 4xx : la seance est refusee, on passe a la suivante.
            } catch (e: IOException) {
                return
            }
        }
    }

    private fun shouldRetryLater(code: Int): Boolean =
        code == 401 || code == 408 || code == 429 || code >= 500

    private fun SessionEntity.toRequest() = SessionRequest(
        exerciseId = exerciseId,
        side = side,
        startedAt = Instant.ofEpochMilli(date).toString(),
        durationSeconds = durationSeconds,
        totalReps = totalReps,
        correctReps = correctReps,
        incorrectReps = incorrectReps,
        averageAngle = if (averageAmplitude > 0.0) averageAmplitude.coerceIn(0.0, 180.0) else null
    )

    private companion object {
        const val ROLE_PATIENT = "PATIENT"
    }
}
