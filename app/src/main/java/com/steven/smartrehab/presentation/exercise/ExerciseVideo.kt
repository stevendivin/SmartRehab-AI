package com.steven.smartrehab.presentation.exercise

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

// Identifiant de la video d'un exercice (res/raw/exercise_<id>.mp4), 0 si elle n'existe pas.
@Composable
fun rememberExerciseVideoRes(exerciseId: String): Int {
    val context = LocalContext.current
    return remember(exerciseId) {
        context.resources.getIdentifier("exercise_$exerciseId", "raw", context.packageName)
    }
}

// Video en boucle, sans son. Rapport 16/9.
@Composable
fun ExerciseVideo(videoRes: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp)),
        factory = {
            VideoView(context).apply {
                setVideoURI(Uri.parse("android.resource://${context.packageName}/$videoRes"))
                setOnPreparedListener { player ->
                    player.isLooping = true
                    player.setVolume(0f, 0f)
                    start()
                }
            }
        },
        onRelease = { it.stopPlayback() }
    )
}
