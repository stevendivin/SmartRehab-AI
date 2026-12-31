package com.steven.smartrehab.presentation.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steven.smartrehab.data.local.UserPreferences
import com.steven.smartrehab.remote.LinkRequest
import com.steven.smartrehab.remote.Services
import com.steven.smartrehab.remote.TherapistDto
import com.steven.smartrehab.remote.UserDto
import com.steven.smartrehab.remote.apiErrorCode
import com.steven.smartrehab.remote.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val CODE_LENGTH = 8

private fun formatLinkDate(iso: String): String = try {
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRANCE)
        .withZone(ZoneId.systemDefault())
        .format(Instant.parse(iso))
} catch (e: Exception) {
    iso
}

private fun linkErrorMessage(e: Throwable): String = when (e.apiErrorCode()) {
    "INVITATION_INVALID" -> "Code inconnu, expiré ou déjà utilisé. Demandez un nouveau code à votre kiné."
    "ALREADY_LINKED" -> "Vous êtes déjà suivi par ce kiné."
    "TOO_MANY_ATTEMPTS" -> "Trop d'essais invalides. Réessayez dans 15 minutes."
    else -> e.toUserMessage()
}

@Composable
fun ProfileScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }
    val client = remember { Services.apiClient(context) }
    val api = client.api
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(prefs.userName) }
    var side by remember { mutableStateOf(prefs.defaultSide) }
    var saved by remember { mutableStateOf(false) }

    // Compte connecte (null = invite ou pas encore charge)
    var user by remember { mutableStateOf<UserDto?>(null) }
    var userLoaded by remember { mutableStateOf(false) }

    // Kines lies (null = pas encore charge)
    var therapists by remember { mutableStateOf<List<TherapistDto>?>(null) }
    var listError by remember { mutableStateOf<String?>(null) }

    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var linkMessage by remember { mutableStateOf<String?>(null) }
    var linkIsError by remember { mutableStateOf(false) }
    var therapistToRemove by remember { mutableStateOf<TherapistDto?>(null) }

    suspend fun refreshTherapists() {
        try {
            therapists = api.therapists()
            listError = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            listError = e.toUserMessage()
        }
    }

    LaunchedEffect(Unit) {
        user = withContext(Dispatchers.IO) { client.tokens.currentUser() }
        userLoaded = true
        if (user?.role == "PATIENT") refreshTherapists()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Mon profil", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))

        if (user != null) {
            // Compte connecte : l'identite vient du compte, pas d'un champ local
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(user?.displayName.orEmpty(), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        user?.email.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (user?.role == "THERAPIST") "Compte kiné" else "Compte patient",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 40) {
                        name = it
                        saved = false
                    }
                },
                label = { Text("Prénom ou nom") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Côté suivi par défaut", style = MaterialTheme.typography.bodyMedium)
        Text(
            "Le côté à rééduquer. Vous pourrez le changer avant chaque séance.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = side == "left",
                onClick = {
                    side = "left"
                    saved = false
                },
                label = { Text("Côté gauche") }
            )
            FilterChip(
                selected = side == "right",
                onClick = {
                    side = "right"
                    saved = false
                },
                label = { Text("Côté droit") }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (user == null) prefs.userName = name
                prefs.defaultSide = side
                saved = true
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Enregistrer")
        }

        if (saved) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Profil enregistré", color = MaterialTheme.colorScheme.primary)
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Mon kine
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Mon kiné", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                when {
                    !userLoaded -> {
                        Text(
                            "Chargement...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    user == null -> {
                        Text(
                            "Connectez-vous avec un compte patient pour être suivi par un kiné.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    user?.role != "PATIENT" -> {
                        Text(
                            "Ce compte est un compte kiné. La liaison se fait depuis un compte patient.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        Text(
                            "Entrez le code à 8 caractères donné par votre kiné. Il est valable 48 heures et ne sert qu'une fois.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = code,
                            onValueChange = {
                                code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(CODE_LENGTH)
                                linkMessage = null
                            },
                            label = { Text("Code d'invitation") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    linkMessage = null
                                    try {
                                        val response = api.link(LinkRequest(code))
                                        linkMessage = "Vous êtes maintenant suivi par ${response.displayName}."
                                        linkIsError = false
                                        code = ""
                                        refreshTherapists()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        linkMessage = linkErrorMessage(e)
                                        linkIsError = true
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = code.length == CODE_LENGTH && !busy,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(if (busy) "Liaison en cours..." else "Me lier à ce kiné")
                        }

                        linkMessage?.let {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (linkIsError) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Kinés qui vous suivent", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))

                        val list = therapists
                        when {
                            listError != null -> {
                                Text(
                                    listError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                TextButton(onClick = { scope.launch { refreshTherapists() } }) {
                                    Text("Réessayer")
                                }
                            }
                            list == null -> {
                                Text(
                                    "Chargement...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            list.isEmpty() -> {
                                Text(
                                    "Aucun kiné pour l'instant.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            else -> {
                                list.forEach { therapist ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(therapist.displayName, fontWeight = FontWeight.Bold)
                                            Text(
                                                "Depuis le ${formatLinkDate(therapist.linkedAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(onClick = { therapistToRemove = therapist }) {
                                            Text("Retirer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("À propos", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "SmartRehab AI est un outil de suivi personnel. Il ne constitue pas un dispositif médical " +
                            "et ne remplace pas l'avis d'un professionnel de santé. Sans compte, vos données " +
                            "restent sur ce téléphone. Avec un compte patient, vos séances sont envoyées au serveur " +
                            "et ne sont visibles que par les kinés que vous avez liés.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Retour")
        }
    }

    therapistToRemove?.let { therapist ->
        AlertDialog(
            onDismissRequest = { therapistToRemove = null },
            title = { Text("Retirer ${therapist.displayName} ?") },
            text = {
                Text(
                    "Ce kiné ne verra plus vos séances. Vos séances ne sont pas supprimées. " +
                            "Pour être de nouveau suivi par lui, il faudra un nouveau code."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = therapist.therapistId
                        therapistToRemove = null
                        scope.launch {
                            try {
                                val response = api.unlink(id)
                                // 404 : le lien n'existe deja plus, la liste sera simplement rafraichie
                                if (!response.isSuccessful && response.code() != 404) {
                                    linkMessage = "Impossible de retirer ce kiné pour le moment."
                                    linkIsError = true
                                }
                                refreshTherapists()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                linkMessage = e.toUserMessage()
                                linkIsError = true
                            }
                        }
                    }
                ) {
                    Text("Retirer")
                }
            },
            dismissButton = {
                TextButton(onClick = { therapistToRemove = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}
