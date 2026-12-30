package com.steven.smartrehab.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.steven.smartrehab.remote.AuthRepository
import com.steven.smartrehab.remote.UserDto
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    auth: AuthRepository,
    user: UserDto?,
    onLoggedOut: () -> Unit,
    onLoginClick: () -> Unit,
    onBack: () -> Unit
) {
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack, enabled = !loading) {
            Text("Retour")
        }
        Text("Mon compte", style = MaterialTheme.typography.headlineMedium)

        if (user != null) {
            Text(user.displayName, style = MaterialTheme.typography.titleLarge)
            Text(user.email, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (user.role == "THERAPIST") "Kinésithérapeute" else "Patient",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = {
                    loading = true
                    scope.launch {
                        auth.logout()
                        loading = false
                        onLoggedOut()
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Se déconnecter")
            }
        } else {
            Text(
                "Vous utilisez l'application sans compte. Vos séances restent sur ce téléphone.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onLoginClick, modifier = Modifier.fillMaxWidth()) {
                Text("Se connecter ou créer un compte")
            }
        }
    }
}