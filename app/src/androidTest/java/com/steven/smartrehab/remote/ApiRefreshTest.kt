package com.steven.smartrehab.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException

// Necessite : backend demarre sur le PC et utilisateur jean@example.com dans la base de developpement.
@RunWith(AndroidJUnit4::class)
class ApiRefreshTest {

    @Test
    fun expiredAccessToken_isRefreshedTransparently() {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val client = ApiClient(context)
            client.tokens.clear()

            val auth = client.api.login(LoginRequest("jean@example.com", "motdepasse123"))
            // On simule un access token expire : jeton invalide, refresh token valide.
            client.tokens.saveTokens("jeton.invalide.expire", auth.refreshToken)

            val me = client.api.me()
            assertEquals("jean@example.com", me.email)
            assertNotEquals("jeton.invalide.expire", client.tokens.accessToken())

            client.tokens.clear()
        }
    }

    @Test
    fun invalidRefreshToken_clearsSessionAndReturns401() {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val client = ApiClient(context)
            client.tokens.saveTokens("jeton.invalide.expire", "refresh-invalide")

            try {
                client.api.me()
                fail("Une erreur 401 etait attendue")
            } catch (e: HttpException) {
                assertEquals(401, e.code())
            }
            assertNull(client.tokens.accessToken())
        }
    }
}