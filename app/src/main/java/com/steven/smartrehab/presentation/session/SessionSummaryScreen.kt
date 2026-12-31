package com.steven.smartrehab.presentation.session

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steven.smartrehab.analysis.QualityThresholds
import com.steven.smartrehab.analysis.SessionQuality
import java.util.Locale

@Composable
fun SessionSummaryScreen(
    exerciseName: String,
    durationSeconds: Int,
    totalReps: Int,
    correctReps: Int,
    incorrectReps: Int,
    averageAngle: Double,
    quality: SessionQuality? = null,
    onDone: () -> Unit = {}
) {
    val score = if (totalReps > 0) (correctReps * 100 / totalReps) else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("Séance terminée", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(exerciseName, style = MaterialTheme.typography.bodyLarge)

        Spacer(modifier = Modifier.height(24.dp))

        SummaryRow("Durée", "${durationSeconds / 60}:${(durationSeconds % 60).toString().padStart(2, '0')}")
        SummaryRow("Répétitions", "$totalReps")
        SummaryRow("Correctes", "$correctReps")
        SummaryRow("À corriger", "$incorrectReps")
        SummaryRow("Angle moyen atteint", if (averageAngle > 0.0) "${averageAngle.toInt()}°" else "--")
        SummaryRow("Score", "$score %")

        if (quality != null && quality.totalReps > 0) {
            Spacer(modifier = Modifier.height(24.dp))
            QualityCard(quality)
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text("Retour à l'accueil")
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun QualityCard(quality: SessionQuality) {
    val minSeconds = QualityThresholds.MIN_REP_DURATION_MS / 1000.0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Qualité du mouvement", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            SummaryRow(
                "Durée moyenne d'une répétition",
                String.format(Locale.FRANCE, "%.1f s", quality.averageDurationSeconds)
            )
            SummaryRow("Trop rapides", "${quality.tooFastReps} sur ${quality.totalReps}")
            SummaryRow("Saccadées", "${quality.jerkyReps} sur ${quality.totalReps}")
            if (quality.trunkLeanEvaluated) {
                SummaryRow("Tronc penché", "${quality.leanReps} sur ${quality.totalReps}")
            }

            val advice = buildList {
                if (quality.tooFastReps * 2 > quality.totalReps) {
                    add(
                        String.format(
                            Locale.FRANCE,
                            "Ralentissez : visez au moins %.1f s par répétition.",
                            minSeconds
                        )
                    )
                }
                if (quality.jerkyReps * 2 > quality.totalReps) {
                    add("Gardez un mouvement continu, sans à-coups ni arrêts.")
                }
                if (quality.trunkLeanEvaluated && quality.leanReps * 2 > quality.totalReps) {
                    add("Gardez le tronc droit, sans vous pencher pour aider le mouvement.")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (advice.isEmpty()) {
                Text(
                    "Bon contrôle du mouvement.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                advice.forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}
