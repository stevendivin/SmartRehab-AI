package com.steven.smartrehab.analysis

// Seuils de qualite du mouvement. Valeurs raisonnables choisies pour ce projet,
// pas des normes cliniques : a ajuster apres essais.
object QualityThresholds {
    // En dessous de cette duree, une repetition est jugee trop rapide
    const val MIN_REP_DURATION_MS = 1500L

    // Au-dela de cette inclinaison du tronc par rapport a la verticale, le tronc est juge penche
    const val MAX_TRUNK_LEAN_DEGREES = 15.0

    // Nombre de changements de direction en trop a partir duquel la repetition est jugee saccadee
    const val HESITATIONS_FOR_JERKY = 1
}

/** Resume de la qualite du mouvement sur une seance. */
data class SessionQuality(
    val totalReps: Int,
    val averageDurationSeconds: Double,
    val tooFastReps: Int,
    val jerkyReps: Int,
    // Inclinaison du tronc : mesuree seulement pour certains exercices
    val trunkLeanEvaluated: Boolean,
    val leanReps: Int
)

fun summarizeQuality(
    metrics: List<RepMetrics>,
    leanReps: Int,
    trunkLeanEvaluated: Boolean
): SessionQuality {
    val average = if (metrics.isEmpty()) 0.0 else metrics.sumOf { it.durationMs } / metrics.size / 1000.0
    return SessionQuality(
        totalReps = metrics.size,
        averageDurationSeconds = average,
        tooFastReps = metrics.count { it.durationMs < QualityThresholds.MIN_REP_DURATION_MS },
        jerkyReps = metrics.count { it.hesitations >= QualityThresholds.HESITATIONS_FOR_JERKY },
        trunkLeanEvaluated = trunkLeanEvaluated,
        leanReps = leanReps
    )
}
