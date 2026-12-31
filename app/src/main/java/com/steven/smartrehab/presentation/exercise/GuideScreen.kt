package com.steven.smartrehab.presentation.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val generalTips = listOf(
    "Éclairage de face, pas de fenêtre derrière vous.",
    "Vêtements ajustés, les vêtements amples gênent la détection.",
    "Une seule personne dans le champ de la caméra.",
    "Téléphone posé sur un support stable, il ne doit pas bouger."
)

private const val PAGE_COUNT = 4

@Composable
fun GuideScreen(
    exerciseId: String,
    side: String,
    onStart: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val exercise = exerciseList.firstOrNull { it.id == exerciseId }
    val steps = exercise?.instructions ?: emptyList()
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val checks = remember { mutableStateListOf(false, false, false, false) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        TextButton(onClick = onBack) {
            Text("Retour")
        }

        Text(
            exerciseFullName(exerciseId, side),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Étape ${pagerState.currentPage + 1} sur $PAGE_COUNT, faites glisser pour avancer",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            pageSpacing = 12.dp
        ) { page ->
            Card(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    when (page) {
                        0 -> PlacementPage(
                            side = side,
                            profileView = exercise?.profileView ?: false,
                            distance = exercise?.distance ?: "2 m",
                            first = steps.getOrNull(0),
                            second = steps.getOrNull(1)
                        )
                        1 -> StartPositionPage(
                            exerciseId = exerciseId,
                            side = side,
                            text = steps.getOrNull(2)
                        )
                        2 -> MovementPage(
                            exerciseId = exerciseId,
                            side = side,
                            text = steps.getOrNull(3)
                        )
                        else -> ChecklistPage(checks = checks)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PageDots(current = pagerState.currentPage)

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pagerState.currentPage < PAGE_COUNT - 1) {
                OutlinedButton(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text("Suivant")
                }
            }
            Button(
                onClick = onStart,
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Text("Commencer")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PageTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
private fun PlacementPage(
    side: String,
    profileView: Boolean,
    distance: String,
    first: String?,
    second: String?
) {
    PageTitle("Placez le téléphone")
    CameraSetupDiagram(
        profileView = profileView,
        distanceLabel = distance,
        modifier = Modifier.fillMaxWidth().height(190.dp)
    )
    Spacer(modifier = Modifier.height(16.dp))
    first?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    Spacer(modifier = Modifier.height(8.dp))
    second?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        "Vous suivez votre côté ${sideLabel(side)} : la jambe ou le bras ${sideLabel(side)} doit être visible.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun StartPositionPage(exerciseId: String, side: String, text: String?) {
    PageTitle("Position de départ")
    StickFigure(
        exerciseId = exerciseId,
        side = side,
        progress = 0f,
        modifier = Modifier.fillMaxWidth().height(230.dp)
    )
    Spacer(modifier = Modifier.height(16.dp))
    text?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
}

@Composable
private fun MovementPage(exerciseId: String, side: String, text: String?) {
    PageTitle("Le mouvement")
    // Video de demonstration si elle existe, sinon le bonhomme anime
    val videoRes = rememberExerciseVideoRes(exerciseId)
    if (videoRes != 0) {
        ExerciseVideo(videoRes = videoRes)
    } else {
        AnimatedFigure(
            exerciseId = exerciseId,
            side = side,
            modifier = Modifier.fillMaxWidth().height(230.dp)
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    text?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    if (videoRes == 0) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Les points colorés sont les articulations suivies par la caméra.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChecklistPage(checks: MutableList<Boolean>) {
    PageTitle("Dernières vérifications")
    Text(
        "Cochez au fur et à mesure. Ce n'est pas obligatoire pour commencer.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(8.dp))
    generalTips.forEachIndexed { index, tip ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { checks[index] = !checks[index] }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checks[index],
                onCheckedChange = { checks[index] = it }
            )
            Text(tip, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun PageDots(current: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(PAGE_COUNT) { index ->
            val selected = index == current
            Spacer(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(if (selected) 24.dp else 8.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    )
            )
        }
    }
}
