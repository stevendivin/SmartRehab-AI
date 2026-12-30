package com.steven.smartrehab.remote

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.steven.smartrehab.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Necessite : backend demarre sur le PC et utilisateur jean@example.com (PATIENT)
// dans la base de developpement. Utilise une base Room en memoire : l'historique
// reel du telephone n'est pas touche.
@RunWith(AndroidJUnit4::class)
class ApiSyncTest {

    @Test
    fun pendingSession_isUploaded_thenDeleted() {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val client = ApiClient(context)
            client.tokens.clear()
            client.tokens.saveSession(
                client.api.login(LoginRequest("jean@example.com", "motdepasse123"))
            )

            val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
            val sync = SyncManager(database, client)
            try {
                sync.saveSession(
                    exerciseId = "squat",
                    side = "left",
                    exerciseName = "Squat (gauche)",
                    startedAtMillis = System.currentTimeMillis(),
                    durationSeconds = 30,
                    totalReps = 4,
                    correctReps = 3,
                    incorrectReps = 1,
                    averageAngle = 95.0
                )
                sync.syncNow()

                val local = database.sessionDao().getAllSessions().first()
                assertEquals(1, local.size)
                assertTrue(local[0].synced)

                val remote = client.api.sessions(limit = 200)
                assertTrue(remote.any { it.id == local[0].remoteId })

                sync.deleteSession(local[0])
                sync.syncNow()

                val after = client.api.sessions(limit = 200)
                assertFalse(after.any { it.id == local[0].remoteId })
            } finally {
                database.close()
                client.tokens.clear()
            }
        }
    }
}
