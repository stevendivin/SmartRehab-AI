package com.steven.smartrehab.remote

import android.content.Context
import com.steven.smartrehab.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient(context: Context) {

    val tokens = TokenStore(context)
    val api: ApiService

    init {
        val gson = GsonConverterFactory.create()

        // Client nu (sans intercepteur ni authenticator), reserve au renouvellement du token.
        val refreshClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
        val refreshApi = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(refreshClient)
            .addConverterFactory(gson)
            .build()
            .create(RefreshApi::class.java)

        // Pas d'en-tete Authorization sur /auth/* : un jeton expire y provoquerait un 401.
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val token = tokens.accessToken()
            val isAuthRoute = original.url.encodedPath.contains("/auth/")
            val request = if (token != null && !isAuthRoute) {
                original.newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                original
            }
            chain.proceed(request)
        }

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .authenticator(TokenAuthenticator(tokens, refreshApi))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        api = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(gson)
            .build()
            .create(ApiService::class.java)
    }
}