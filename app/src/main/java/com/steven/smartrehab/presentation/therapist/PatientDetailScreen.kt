package com.steven.smartrehab.presentation.therapist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steven.smartrehab.presentation.exercise.exerciseDisplayName
import com.steven.smartrehab.presentation.exercise.sideLabel
import com.steven.smartrehab.remote.ProgressDto
import com.steven.smartrehab.remote.ProgressPointDto
import com.steven.smartrehab.remote.Services
import com.steven.smartrehab.remote.SessionDto
import com.steven.smartrehab.remote.toUserMessage
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val exerciseFilters = listOf(
    null to "Tous",
    "knee_flexion" to "Genou",
    "arm_raise" to "Bras",
    "squat" to "Squat",
    "leg_raise" to "Jambe"
)

private val sideFilters = listOf(
    null to "Les deux côtés",
    "left" to "Gauche",
    "right" to "Droit"
)

private val periodFilters = listOf(7 to "7 jours", 30 to "30 jours", 90 to "90 jours")

private fun formatDateTime(iso: String): String = try {
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.FRANCE)
        .withZone(ZoneId.systemDefault())
        .format(Instant.parse(iso))
} catch (e: Exception) {
    iso
}

private fun formatDay(isoDate: String): String = try {
    DateTimeFormatter.ofPattern("d MMM", Locale.FRANCE).format(LocalDate.parse(isoDate))
} catch (e: Exception) {
    isoDate
}

@Composable
fun PatientDetailScreen(
    patientId: String,
    patientName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val api = remember { Services.apiClient(context).api }

    var exercise by remember { mutableStateOf<String?>(null) }
    var side by remember { mutableStateOf<String?>(null) }
    var days by remember { mutableStateOf(30) }
    var reload by remember { mutableStateOf(0) }

    var progress by remember { mutableStateOf<ProgressDto?>(null) }
    var sessions by remember { mutableStateOf<List<SessionDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(exercise, side, days, reload) {
        loading = true
        try {
            val today = LocalDate.now(ZoneOffset.UTC)
            val from = today.minusDays((days - 1).toLong()).toString()
            val to = today.toString()
            progress = api.patientProgress(patientId, exercise, side, from, to)
            sessions = api.patientSessions(patientId, exercise, 200)
            error = null
            loading = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.toUserMessage()
            loading = false
        }
    }

    // Seances de la periode et du cote choisis (l'API filtre l'exercice mais pas le cote)
    val periodStart = LocalDate.now(ZoneOffset.UTC)
        .minusDays((days - 1).toLong())
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
    val visibleSessions = (sessions ?: emptyList()).filter { s ->
        val inPeriod = try {
            !Instant.parse(s.startedAt).isBefore(periodStart)
        } catch (e: Exception) {
            true
        }
        inPeriod && (side == null || s.side == side)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("Retour") }
            Text(patientName, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "Suivi des exercices",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    exerciseFilters.forEach { (id, label) ->
                        FilterChip(
                            selected = exercise == id,
                            onClick = { exercise = id },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sideFilters.forEach { (id, label) ->
                        FilterChip(
                            selected = side == id,
                            onClick = { side = id },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    periodFilters.forEach { (value, label) ->
                        FilterChip(
                            selected = days == value,
                            onClick = { days = value },
                            label = { Text(label) }
                        )
                    }
                }
                if (loading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        if (error != null) {
            item {
                Text(error ?: "", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reload++ }) { Text("Réessayer") }
            }
        }

        progress?.let { p ->
            item { SummaryCard(p) }
            item { ChartCard(p.points) }
        }

        item {
            Text(
                "Séances (${visibleSessions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (sessions != null && visibleSessions.isEmpty()) {
            item {
                Text(
                    "Aucune séance sur cette période avec ces filtres.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(visibleSessions, key = { it.id }) { session ->
            SessionCard(session)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SummaryCard(progress: ProgressDto) {
    val s = progress.summary
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Stat("Séances", s.sessionCount.toString())
            Stat("Répétitions", s.totalReps.toString())
            Stat("Correctes", s.correctRate?.let { "${it.toInt()} %" } ?: "--")
            Stat("Angle moyen", s.averageAngle?.let { "${it.toInt()}°" } ?: "--")
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartCard(points: List<ProgressPointDto>) {
    val hasData = points.any { it.correctRate != null }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Répétitions correctes par jour", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            if (!hasData) {
                Text(
                    "Aucune donnée sur cette période.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row {
                    Column(
                        modifier = Modifier.height(160.dp).padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        listOf("100 %", "50 %", "0 %").forEach {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    RateChart(points, Modifier.weight(1f).height(160.dp))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        formatDay(points.first().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatDay(points.last().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Un point par jour avec seance ; les points sont relies, les jours sans seance sont sautes
@Composable
private fun RateChart(points: List<ProgressPointDto>, modifier: Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Canvas(modifier = modifier) {
        val pad = 6.dp.toPx()
        val w = size.width
        val plotH = size.height - 2 * pad

        listOf(0f, 0.5f, 1f).forEach { f ->
            val y = pad + plotH - f * plotH
            drawLine(gridColor, Offset(0f, y), Offset(w, y), 1.dp.toPx())
        }

        val n = points.size
        var previous: Offset? = null
        points.forEachIndexed { index, point ->
            val rate = point.correctRate ?: return@forEachIndexed
            val x = if (n <= 1) w / 2f else w * index / (n - 1)
            val y = pad + plotH - (rate.toFloat().coerceIn(0f, 100f) / 100f) * plotH
            val current = Offset(x, y)
            previous?.let {
                drawLine(lineColor, it, current, 3.dp.toPx(), StrokeCap.Round)
            }
            drawCircle(lineColor, 4.dp.toPx(), current)
            previous = current
        }
    }
}

@Composable
private fun SessionCard(session: SessionDto) {
    val rate = if (session.totalReps > 0) session.correctReps * 100 / session.totalReps else 0
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${exerciseDisplayName(session.exerciseId)} (${sideLabel(session.side)})",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    formatDateTime(session.startedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${session.totalReps} répétitions, ${session.correctReps} correctes, " +
                            "${session.incorrectReps} à corriger",
                    style = MaterialTheme.typography.bodySmall
                )
                val angle = session.averageAngle
                Text(
                    (if (angle != null) "Angle moyen : ${angle.toInt()}°, " else "") +
                            "durée ${session.durationSeconds} s",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "$rate %",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    rate >= 75 -> MaterialTheme.colorScheme.primary
                    rate >= 50 -> androidx.compose.ui.graphics.Color(0xFFFFC107)
                    else -> MaterialTheme.colorScheme.error
                }
            )
        }
    }
}
