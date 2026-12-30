package com.steven.smartrehab.remote

import android.content.Context

// Une seule instance du client reseau pour toute l'application.
object Services {

    @Volatile
    private var client: ApiClient? = null

    fun apiClient(context: Context): ApiClient {
        return client ?: synchronized(this) {
            client ?: ApiClient(context.applicationContext).also { client = it }
        }
    }
}