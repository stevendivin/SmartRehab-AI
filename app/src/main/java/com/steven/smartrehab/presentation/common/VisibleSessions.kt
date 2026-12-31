package com.steven.smartrehab.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.steven.smartrehab.data.local.AppDatabase
import com.steven.smartrehab.data.local.SessionEntity
import com.steven.smartrehab.remote.Services
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

// Seances visibles sur ce telephone : celles du compte patient connecte,
// plus celles faites sans compte. Les seances d'un autre compte ne s'affichent jamais.
@Composable
fun rememberVisibleSessions(): State<List<SessionEntity>> {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val client = remember { Services.apiClient(context) }

    // null : pas encore charge. Chaine vide : aucun compte patient connecte.
    var owner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        owner = withContext(Dispatchers.IO) {
            val user = client.tokens.currentUser()
            if (user != null && user.role == "PATIENT") user.id else ""
        }
    }

    val flow = remember(owner) {
        owner?.let { database.sessionDao().getSessionsFor(it) } ?: flowOf(emptyList())
    }
    return flow.collectAsState(initial = emptyList())
}
