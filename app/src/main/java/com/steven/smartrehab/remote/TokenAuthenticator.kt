package com.steven.smartrehab.remote

import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST
import java.io.IOException

// Version non suspendue de /auth/refresh, utilisee uniquement par l'authenticator.
interface RefreshApi {
    @POST("auth/refresh")
    fun refresh(@Body body: RefreshRequest): Call<AuthResponse>
}

class TokenAuthenticator(
    private val tokens: TokenStore,
    private val refreshApi: RefreshApi
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Jamais de renouvellement pour /auth/* ni en boucle.
        if (response.request.url.encodedPath.contains("/auth/")) return null
        if (priorResponseCount(response) > 2) return null

        return synchronized(lock) {
            val sentToken = response.request.header("Authorization")?.removePrefix("Bearer ")
            val currentToken = tokens.accessToken()

            // Une autre requete a deja renouvele le token pendant l'attente du verrou.
            if (currentToken != null && currentToken != sentToken) {
                return@synchronized withToken(response.request, currentToken)
            }

            val refreshToken = tokens.refreshToken() ?: return@synchronized null

            val result = try {
                refreshApi.refresh(RefreshRequest(refreshToken)).execute()
            } catch (e: IOException) {
                return@synchronized null
            }

            if (!result.isSuccessful) {
                // Refresh token expire ou revoque : il faut se reconnecter.
                if (result.code() == 401) tokens.clear()
                return@synchronized null
            }

            val auth = result.body() ?: return@synchronized null
            tokens.saveTokens(auth.accessToken, auth.refreshToken)
            withToken(response.request, auth.accessToken)
        }
    }

    private fun withToken(request: Request, token: String): Request =
        request.newBuilder().header("Authorization", "Bearer $token").build()

    private fun priorResponseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}