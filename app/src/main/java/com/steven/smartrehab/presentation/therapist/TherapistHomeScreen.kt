package com.steven.smartrehab.presentation.therapist

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steven.smartrehab.remote.InvitationDto
import com.steven.smartrehab.remote.PatientSummaryDto
import com.steven.smartrehab.remote.Services
import com.steven.smartrehab.remote.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun relativeDay(iso: String?): String {
    if (iso == null) return "Aucune séance"
    return try {
        val days = ((System.currentTimeMillis() - Instant.parse(iso).toEpochMilli()) / 86_400_000L).toInt()
        when {
            days <= 0 -> "Dernière séance : aujourd'hui"
            days == 1 -> "Dernière séance : hier"
            else -> "Dernière séance : il y a $days jours"
        }
    } catch (e: Exception) {
        "Dernière séance : $iso"
    }
}

private fun formatExpiry(iso: String): String = try {
    DateTimeFormatter.ofPattern("d MMM 'à' HH:mm", Locale.FRANCE)
        .withZone(ZoneId.systemDefault())
        .format(Instant.parse(iso))
} catch (e: Exception) {
    iso
}

@Composable
fun TherapistHomeScreen(
    accountLabel: String,
    onAccountClick: () -> Unit,
    onPatientClick: (PatientSummaryDto) -> Unit = {}
) {
    val context = LocalContext.current
    val api = remember { Services.apiClient(context).api }
    val scope = rememberCoroutineScope()

    var patients by remember { mutableStateOf<List<PatientSummaryDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    var invitation by remember { mutableStateOf<InvitationDto?>(null) }
    var inviteBusy by remember { mutableStateOf(false) }
    var inviteError by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            try {
                patients = api.patients()
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mes patients",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            TextButton(onClick = onAccountClick) {
                Text(accountLabel)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                scope.launch {
                    inviteBusy = true
                    inviteError = null
                    try {
                        invitation = api.createInvitation()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        inviteError = e.toUserMessage()
                    } finally {
                        inviteBusy = false
                    }
                }
            },
            enabled = !inviteBusy,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (inviteBusy) "Création du code..." else "Inviter un patient")
        }

        inviteError?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val count = patients?.size
            Text(
                when {
                    count == null -> ""
                    count == 0 -> "Aucun patient"
                    count == 1 -> "1 patient"
                    else -> "$count patients"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            TextButton(onClick = { load() }, enabled = !loading) {
                Text(if (loading) "Chargement..." else "Actualiser")
            }
        }

        val list = patients
        when {
            error != null && list == null -> {
                Text(error ?: "", color = MaterialTheme.colorScheme.error)
            }
            list == null -> {
                Text(
                    "Chargement...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            list.isEmpty() -> {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    "Aucun patient pour l'instant. Appuyez sur « Inviter un patient », " +
                            "puis donnez-lui le code : il le saisit dans Mon profil sur son téléphone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.patientId }) { patient ->
                        PatientCard(patient, onClick = { onPatientClick(patient) })
                    }
                }
            }
        }
    }

    invitation?.let { inv ->
        AlertDialog(
            onDismissRequest = { invitation = null },
            title = { Text("Code d'invitation") },
            text = {
                Column {
                    Text(
                        inv.code,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 4.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Valable jusqu'au ${formatExpiry(inv.expiresAt)}, usage unique. " +
                                "Le patient le saisit dans Mon profil, rubrique Mon kiné.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Code SmartRehab", inv.code))
                            Toast.makeText(context, "Code copié", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Copier")
                        }
                        OutlinedButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Code d'invitation SmartRehab AI : ${inv.code} " +
                                            "(valable 48 h). Saisissez-le dans Mon profil, rubrique Mon kiné."
                                )
                            }
                            context.startActivity(Intent.createChooser(intent, "Partager le code"))
                        }) {
                            Text("Partager")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { invitation = null }) {
                    Text("Fermer")
                }
            }
        )
    }
}

@Composable
private fun PatientCard(patient: PatientSummaryDto, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    patient.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    if (patient.sessionCount == 0) "Aucune séance"
                    else "${patient.sessionCount} séance(s)",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    relativeDay(patient.lastSessionAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                val score = patient.score
                Text(
                    if (score != null) "$score %" else "--",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        score == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        score >= 75 -> MaterialTheme.colorScheme.primary
                        score >= 50 -> Color(0xFFFFC107)
                        else -> MaterialTheme.colorScheme.error
                    }
                )
                Text(
                    "correctes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
