package com.steven.smartrehab.remote

import android.content.Context
import kotlinx.coroutines.CancellationException

class AuthRepository(context: Context, private val client: ApiClient) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun currentUser(): UserDto? = client.tokens.currentUser()

    // Mode sans compte choisi par l'utilisateur.
    fun isGuest(): Boolean = prefs.getBoolean(KEY_GUEST, false)

    fun continueAsGuest() {
        prefs.edit().putBoolean(KEY_GUEST, true).apply()
    }

    suspend fun login(email: String, password: String): Result<UserDto> = call {
        val auth = client.api.login(LoginRequest(email.trim().lowercase(), password))
        client.tokens.saveSession(auth)
        setGuest(false)
        auth.user
    }

    suspend fun register(
        displayName: String,
        email: String,
        password: String,
        role: String
    ): Result<UserDto> = call {
        val auth = client.api.register(
            RegisterRequest(email.trim().lowercase(), password, displayName.trim(), role)
        )
        client.tokens.saveSession(auth)
        setGuest(false)
        auth.user
    }

    // Deconnexion : on previent le serveur si possible, mais la session locale est toujours effacee.
    suspend fun logout() {
        val refresh = client.tokens.refreshToken()
        if (refresh != null) {
            try {
                client.api.logout(RefreshRequest(refresh))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // serveur injoignable : on continue
            }
        }
        client.tokens.clear()
        setGuest(false)
    }

    private fun setGuest(value: Boolean) {
        prefs.edit().putBoolean(KEY_GUEST, value).apply()
    }

    private suspend fun <T> call(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val PREFS_NAME = "smartrehab_app"
        const val KEY_GUEST = "guest"
    }
}