package com.steven.smartrehab.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

// Necessite : backend demarre sur le PC, telephone sur le meme Wi-Fi,
// et l'utilisateur jean@example.com present dans la base de developpement.
@RunWith(AndroidJUnit4::class)
class ApiSmokeTest {

    @Test
    fun loginMeAndExercises() {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val client = ApiClient(context)
            client.tokens.clear()

            val auth = client.api.login(LoginRequest("jean@example.com", "motdepasse123"))
            client.tokens.saveSession(auth)
            assertNotNull(client.tokens.accessToken())
            assertEquals("jean@example.com", client.tokens.currentUser()?.email)

            val me = client.api.me()
            assertEquals("jean@example.com", me.email)

            val exercises = client.api.exercises()
            assertEquals(4, exercises.size)

            client.tokens.clear()
        }
    }
}