package com.steven.smartrehab.presentation.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steven.smartrehab.data.local.AppDatabase
import com.steven.smartrehab.data.local.SessionEntity
import com.steven.smartrehab.data.local.UserPreferences

data class ExerciseInfo(
    val id: String,
    val name: String,
    val hint: String,
    val instructions: List<String>,
    val isAvailable: Boolean,
    val zone: String = "",
    val distance: String = "2 m",
    val profileView: Boolean = false
)

val exerciseList = listOf(
    ExerciseInfo(
        id = "knee_flexion",
        name = "Flexion du genou",
        hint = "Jambe entièrement visible, de face ou de profil",
        instructions = listOf(
            "Posez le téléphone contre un support stable, à hauteur de hanche.",
            "Placez-vous à environ 2 mètres, la jambe entière visible de la hanche à la cheville.",
            "Position de départ : jambe tendue.",
            "Pliez le genou le plus possible, puis revenez jambe tendue. Une répétition est comptée quand le mouvement est complet."
        ),
        isAvailable = true,
        zone = "Genou",
        distance = "2 m",
        profileView = true
    ),
    ExerciseInfo(
        id = "arm_raise",
        name = "Élévation du bras",
        hint = "De face, hanche, épaule et coude visibles",
        instructions = listOf(
            "Posez le téléphone contre un support stable, à hauteur de poitrine.",
            "Placez-vous à environ 2 mètres, face à la caméra, de la tête aux hanches visibles.",
            "Position de départ : bras tendu le long du corps.",
            "Levez le bras tendu sur le côté jusqu'à l'horizontale ou plus haut, puis redescendez en contrôlant le mouvement."
        ),
        isAvailable = true,
        zone = "Épaule",
        distance = "2 m",
        profileView = false
    ),
    ExerciseInfo(
        id = "squat",
        name = "Squat",
        hint = "De profil, reculer pour voir tout le corps",
        instructions = listOf(
            "Posez le téléphone contre un support stable, à hauteur de hanche.",
            "Placez-vous de profil, le côté suivi vers la caméra, à environ 2,5 mètres pour voir la tête et les pieds.",
            "Position de départ : debout, bien droit, pieds écartés à la largeur des épaules. Restez immobile une seconde.",
            "Descendez jusqu'à ce que les cuisses soient proches de l'horizontale, puis remontez complètement."
        ),
        isAvailable = true,
        zone = "Cuisses et genoux",
        distance = "2,5 m",
        profileView = true
    ),
    ExerciseInfo(
        id = "leg_raise",
        name = "Élévation de jambe",
        hint = "De profil, jambe tendue",
        instructions = listOf(
            "Posez le téléphone contre un support stable, à hauteur de hanche.",
            "Placez-vous de profil, le côté suivi vers la caméra, à environ 2,5 mètres pour voir tout le corps.",
            "Position de départ : debout, corps droit. Appuyez-vous sur un mur ou une chaise si besoin.",
            "Levez la jambe tendue vers l'avant jusqu'à l'horizontale, puis redescendez en contrôlant le mouvement."
        ),
        isAvailable = true,
        zone = "Hanche",
        distance = "2,5 m",
        profileView = true
    )
)

fun exerciseDisplayName(id: String): String =
    exerciseList.firstOrNull { it.id == id }?.name ?: "Flexion du genou"

fun sideLabel(side: String): String = if (side == "right") "droite" else "gauche"

fun exerciseFullName(id: String, side: String): String =
    "${exerciseDisplayName(id)} (${sideLabel(side)})"

// Resume de la derniere seance de cet exercice pour le cote choisi, ou null s'il n'y en a pas
private fun lastSessionLabel(
    sessions: List<SessionEntity>,
    exercise: ExerciseInfo,
    side: String
): String? {
    val fullName = exerciseFullName(exercise.id, side)
    val last = sessions.filter { it.exerciseName == fullName }.maxByOrNull { it.date } ?: return null
    val days = ((System.currentTimeMillis() - last.date) / 86_400_000L).toInt()
    val quand = when {
        days <= 0 -> "Aujourd'hui"
        days == 1 -> "Hier"
        else -> "Il y a $days jours"
    }
    val score = if (last.totalReps > 0) last.correctReps * 100 / last.totalReps else 0
    return "$quand : ${last.totalReps} répétitions, $score % correctes"
}

@Composable
fun ExerciseScreen(
    onExerciseSelected: (exerciseId: String, side: String) -> Unit = { _, _ -> },
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }
    val database = remember { AppDatabase.getDatabase(context) }
    val sessions by database.sessionDao().getAllSessions().collectAsState(initial = emptyList())
    var side by remember { mutableStateOf(prefs.defaultSide) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        TextButton(onClick = onBack) {
            Text("Retour")
        }

        Text("Que voulez-vous travailler ?", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Choisissez le côté à suivre, puis un exercice.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        SideSelector(side = side, onChange = { side = it; prefs.defaultSide = it })

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(exerciseList) { exercise ->
                ExerciseCard(
                    exercise = exercise,
                    side = side,
                    lastSession = lastSessionLabel(sessions, exercise, side),
                    onClick = { if (exercise.isAvailable) onExerciseSelected(exercise.id, side) }
                )
            }
        }
    }
}

@Composable
private fun SideSelector(side: String, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        SideOption(
            label = "Côté gauche",
            selected = side == "left",
            modifier = Modifier.weight(1f),
            onClick = { onChange("left") }
        )
        SideOption(
            label = "Côté droit",
            selected = side == "right",
            modifier = Modifier.weight(1f),
            onClick = { onChange("right") }
        )
    }
}

@Composable
private fun SideOption(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ExerciseCard(
    exercise: ExerciseInfo,
    side: String,
    lastSession: String?,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                StickFigure(
                    exerciseId = exercise.id,
                    side = side,
                    progress = 1f,
                    modifier = Modifier.fillMaxSize().padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.size(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (exercise.zone.isNotEmpty()) {
                    Text(
                        exercise.zone,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    if (exercise.isAvailable) exercise.hint else "Bientôt disponible",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lastSession != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        lastSession,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
