package com.steven.smartrehab.presentation.exercise

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Angles en degres. thigh, shin, arm, forearm : angle absolu depuis la verticale vers le bas,
// positif vers l'avant. lean : inclinaison du tronc vers l'avant.
data class FigurePose(
    val lean: Float,
    val thigh: Float,
    val shin: Float,
    val arm: Float,
    val forearm: Float
)

data class MovementSpec(
    val start: FigurePose,
    val end: FigurePose,
    // Squat : les deux jambes bougent, le sol suit la cheville
    val bothLegs: Boolean = false
)

private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

fun movementFor(exerciseId: String): MovementSpec = when (exerciseId) {
    "arm_raise" -> MovementSpec(
        start = FigurePose(0f, 0f, 0f, 5f, 5f),
        end = FigurePose(0f, 0f, 0f, 95f, 95f)
    )
    "squat" -> MovementSpec(
        start = FigurePose(0f, 0f, 0f, 0f, 0f),
        end = FigurePose(35f, 75f, -15f, 80f, 80f),
        bothLegs = true
    )
    "leg_raise" -> MovementSpec(
        start = FigurePose(0f, 0f, 0f, 0f, 0f),
        end = FigurePose(0f, 85f, 85f, 0f, 0f)
    )
    else -> MovementSpec(
        start = FigurePose(0f, 0f, 0f, 0f, 0f),
        end = FigurePose(0f, 0f, -100f, 0f, 0f)
    )
}

// progress : 0 = position de depart, 1 = fin du mouvement
@Composable
fun StickFigure(
    exerciseId: String,
    side: String,
    progress: Float,
    modifier: Modifier = Modifier,
    bodyColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier) {
        val spec = movementFor(exerciseId)
        val p = FigurePose(
            lean = mix(spec.start.lean, spec.end.lean, progress),
            thigh = mix(spec.start.thigh, spec.end.thigh, progress),
            shin = mix(spec.start.shin, spec.end.shin, progress),
            arm = mix(spec.start.arm, spec.end.arm, progress),
            forearm = mix(spec.start.forearm, spec.end.forearm, progress)
        )

        val u = size.height / 3.7f
        val dir = if (side == "right") 1f else -1f
        val thighLen = 0.9f
        val shinLen = 0.9f
        val torsoLen = 1.0f
        val headDist = 0.42f
        val upperArmLen = 0.65f
        val foreArmLen = 0.6f

        fun rad(deg: Float): Float = deg * PI.toFloat() / 180f
        fun down(from: Offset, len: Float, deg: Float) = Offset(
            from.x + dir * len * u * sin(rad(deg)),
            from.y + len * u * cos(rad(deg))
        )
        fun up(from: Offset, len: Float, deg: Float) = Offset(
            from.x + dir * len * u * sin(rad(deg)),
            from.y - len * u * cos(rad(deg))
        )

        val cx = size.width / 2f
        val groundY = size.height - 0.1f * u
        val ankleDrop = thighLen * cos(rad(p.thigh)) + shinLen * cos(rad(p.shin))
        val hipY = if (spec.bothLegs) groundY - ankleDrop * u else groundY - 1.8f * u
        val hip = Offset(cx, hipY)

        val shoulder = up(hip, torsoLen, p.lean)
        val head = up(hip, torsoLen + headDist, p.lean)
        val knee = down(hip, thighLen, p.thigh)
        val ankle = down(knee, shinLen, p.shin)
        val elbow = down(shoulder, upperArmLen, p.arm)
        val wrist = down(elbow, foreArmLen, p.forearm)

        val stroke = 0.13f * u
        val faint = bodyColor.copy(alpha = 0.35f)

        // Sol
        drawLine(
            color = faint,
            start = Offset(cx - 1.6f * u, groundY),
            end = Offset(cx + 1.6f * u, groundY),
            strokeWidth = 0.05f * u,
            cap = StrokeCap.Round
        )

        // Jambe d'appui (fixe) quand une seule jambe bouge
        if (!spec.bothLegs) {
            drawLine(faint, hip, Offset(hip.x, hip.y + 1.8f * u), stroke, StrokeCap.Round)
        }

        // Corps
        drawLine(bodyColor, hip, shoulder, stroke, StrokeCap.Round)
        drawCircle(bodyColor, 0.2f * u, head)
        drawLine(bodyColor, shoulder, elbow, stroke, StrokeCap.Round)
        drawLine(bodyColor, elbow, wrist, stroke, StrokeCap.Round)
        drawLine(bodyColor, hip, knee, stroke, StrokeCap.Round)
        drawLine(bodyColor, knee, ankle, stroke, StrokeCap.Round)
        drawLine(bodyColor, ankle, Offset(ankle.x + dir * 0.3f * u, ankle.y), stroke, StrokeCap.Round)

        // Articulations suivies par la camera
        val tracked = when (exerciseId) {
            "arm_raise" -> listOf(hip, shoulder, elbow)
            "leg_raise" -> listOf(shoulder, hip, knee)
            else -> listOf(hip, knee, ankle)
        }
        tracked.forEach { drawCircle(accentColor, 0.15f * u, it) }
    }
}

// Boucle depart -> fin -> depart
@Composable
fun AnimatedFigure(
    exerciseId: String,
    side: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "figure")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "figureProgress"
    )
    StickFigure(exerciseId = exerciseId, side = side, progress = progress, modifier = modifier)
}

// Vue du dessus : telephone a gauche, personne a droite
@Composable
fun CameraSetupDiagram(
    profileView: Boolean,
    distanceLabel: String,
    modifier: Modifier = Modifier,
    bodyColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    headColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h * 0.40f

            val phoneW = w * 0.05f
            val phoneH = h * 0.36f
            val phoneX = w * 0.08f
            val personX = w * 0.78f

            // Champ de la camera
            val cone = Path().apply {
                moveTo(phoneX + phoneW, cy)
                lineTo(personX + w * 0.1f, cy - h * 0.36f)
                lineTo(personX + w * 0.1f, cy + h * 0.36f)
                close()
            }
            drawPath(cone, accentColor.copy(alpha = 0.12f))

            // Telephone
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(phoneX, cy - phoneH / 2f),
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(phoneW / 2f)
            )

            // Personne
            val r = h * 0.09f
            val shoulderHalf = h * 0.2f
            val nose = Path()
            if (!profileView) {
                // De face : epaules perpendiculaires a l'axe, nez vers le telephone
                drawLine(
                    bodyColor,
                    Offset(personX, cy - shoulderHalf),
                    Offset(personX, cy + shoulderHalf),
                    h * 0.07f,
                    StrokeCap.Round
                )
                nose.moveTo(personX - r * 1.7f, cy)
                nose.lineTo(personX - r * 0.9f, cy - r * 0.5f)
                nose.lineTo(personX - r * 0.9f, cy + r * 0.5f)
                nose.close()
            } else {
                // De profil : epaules le long de l'axe, nez vers le haut
                drawLine(
                    bodyColor,
                    Offset(personX - shoulderHalf * 0.5f, cy),
                    Offset(personX + shoulderHalf * 0.5f, cy),
                    h * 0.07f,
                    StrokeCap.Round
                )
                nose.moveTo(personX, cy - r * 1.7f)
                nose.lineTo(personX - r * 0.5f, cy - r * 0.9f)
                nose.lineTo(personX + r * 0.5f, cy - r * 0.9f)
                nose.close()
            }
            drawCircle(headColor, r, Offset(personX, cy))
            drawPath(nose, headColor)

            // Distance
            val lineY = h * 0.76f
            val x1 = phoneX + phoneW / 2f
            drawLine(
                color = bodyColor.copy(alpha = 0.7f),
                start = Offset(x1, lineY),
                end = Offset(personX, lineY),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            )
            drawLine(bodyColor, Offset(x1, lineY - 10f), Offset(x1, lineY + 10f), 3f)
            drawLine(bodyColor, Offset(personX, lineY - 10f), Offset(personX, lineY + 10f), 3f)
        }
        Text(
            text = "Environ $distanceLabel du téléphone",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        Text(
            text = "Vue du dessus",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}
