package com.steven.smartrehab.remote

import android.content.Context
import com.steven.smartrehab.data.local.AppDatabase

// Une seule instance du client reseau et du gestionnaire de synchronisation pour toute l'application.
object Services {

    @Volatile
    private var client: ApiClient? = null

    @Volatile
    private var sync: SyncManager? = null

    fun apiClient(context: Context): ApiClient {
        return client ?: synchronized(this) {
            client ?: ApiClient(context.applicationContext).also { client = it }
        }
    }

    fun syncManager(context: Context): SyncManager {
        return sync ?: synchronized(this) {
            sync ?: SyncManager(
                AppDatabase.getDatabase(context),
                apiClient(context)
            ).also { sync = it }
        }
    }
}
