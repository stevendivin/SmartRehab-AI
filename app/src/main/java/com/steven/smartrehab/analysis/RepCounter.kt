package com.steven.smartrehab.analysis

enum class MovementState {
    EXTENDED,
    DESCENDING,
    FLEXED,
    ASCENDING
}

data class RepResult(
    val repCount: Int,
    val isCorrect: Boolean,
    val minAngleReached: Double,
    val durationMs: Long = 0L,
    val hesitations: Int = 0
)

/** Mesures de temps et de fluidite d'une repetition terminee. */
data class RepMetrics(
    val durationMs: Long,
    val descentMs: Long,
    val ascentMs: Long,
    // Nombre de changements de direction en plus du seul attendu (en bas du mouvement)
    val hesitations: Int
)

class RepCounter(
    private val extendedThreshold: Double = 160.0,
    private val flexedThreshold: Double = 110.0,
    private val goodAmplitudeThreshold: Double = 100.0
) {
    private var state = MovementState.EXTENDED
    private var minAngleInCurrentRep = Double.MAX_VALUE
    private var sumReachedAngles = 0.0

    // Chronometrage de la repetition en cours
    private var repStartMs = 0L
    private var flexedEnterMs = -1L
    private var ascentStartMs = 0L

    // Suivi des changements de direction (hesitations)
    private var direction = -1
    private var runningExtreme = 0.0
    private var reversals = 0

    private val metrics = mutableListOf<RepMetrics>()

    var repCount = 0
        private set
    var correctReps = 0
        private set
    var incorrectReps = 0
        private set

    /** Mesures de chaque repetition terminee, dans l'ordre. */
    val repMetrics: List<RepMetrics>
        get() = metrics.toList()

    /** Moyenne, sur les repetitions terminees, de l'angle extreme atteint (0 si aucune). */
    val averageReachedAngle: Double
        get() = if (repCount > 0) sumReachedAngles / repCount else 0.0

    /**
     * A appeler a chaque nouvel angle mesure.
     * timestampMs : instant de la mesure (par defaut l'heure courante).
     * Retourne un RepResult si une repetition vient d'etre validee, sinon null.
     */
    fun update(angle: Double, timestampMs: Long = System.currentTimeMillis()): RepResult? {
        var result: RepResult? = null

        if (state != MovementState.EXTENDED) trackDirection(angle)

        when (state) {
            MovementState.EXTENDED -> {
                if (angle < extendedThreshold) {
                    state = MovementState.DESCENDING
                    minAngleInCurrentRep = angle
                    repStartMs = timestampMs
                    flexedEnterMs = -1L
                    direction = -1
                    runningExtreme = angle
                    reversals = 0
                }
            }
            MovementState.DESCENDING -> {
                minAngleInCurrentRep = minOf(minAngleInCurrentRep, angle)
                if (angle < flexedThreshold) {
                    state = MovementState.FLEXED
                    if (flexedEnterMs < 0L) flexedEnterMs = timestampMs
                } else if (angle >= extendedThreshold) {
                    state = MovementState.EXTENDED
                    minAngleInCurrentRep = Double.MAX_VALUE
                }
            }
            MovementState.FLEXED -> {
                minAngleInCurrentRep = minOf(minAngleInCurrentRep, angle)
                if (angle > flexedThreshold) {
                    state = MovementState.ASCENDING
                    ascentStartMs = timestampMs
                }
            }
            MovementState.ASCENDING -> {
                if (angle >= extendedThreshold) {
                    state = MovementState.EXTENDED
                    repCount++

                    val isCorrect = minAngleInCurrentRep <= goodAmplitudeThreshold
                    if (isCorrect) correctReps++ else incorrectReps++
                    sumReachedAngles += minAngleInCurrentRep

                    val duration = (timestampMs - repStartMs).coerceAtLeast(0L)
                    val descent = if (flexedEnterMs >= 0L) {
                        (flexedEnterMs - repStartMs).coerceAtLeast(0L)
                    } else {
                        duration / 2
                    }
                    val ascent = (timestampMs - ascentStartMs).coerceAtLeast(0L)
                    val hesitations = (reversals - 1).coerceAtLeast(0)
                    metrics.add(RepMetrics(duration, descent, ascent, hesitations))

                    result = RepResult(
                        repCount = repCount,
                        isCorrect = isCorrect,
                        minAngleReached = minAngleInCurrentRep,
                        durationMs = duration,
                        hesitations = hesitations
                    )
                    minAngleInCurrentRep = Double.MAX_VALUE
                } else if (angle < flexedThreshold) {
                    minAngleInCurrentRep = minOf(minAngleInCurrentRep, angle)
                    state = MovementState.FLEXED
                }
            }
        }

        return result
    }

    // Compte un changement de direction quand l'angle repart en sens inverse de plus de REVERSAL_DEGREES
    private fun trackDirection(angle: Double) {
        if (direction < 0) {
            if (angle < runningExtreme) {
                runningExtreme = angle
            } else if (angle - runningExtreme > REVERSAL_DEGREES) {
                direction = 1
                runningExtreme = angle
                reversals++
            }
        } else {
            if (angle > runningExtreme) {
                runningExtreme = angle
            } else if (runningExtreme - angle > REVERSAL_DEGREES) {
                direction = -1
                runningExtreme = angle
                reversals++
            }
        }
    }

    fun reset() {
        state = MovementState.EXTENDED
        repCount = 0
        correctReps = 0
        incorrectReps = 0
        sumReachedAngles = 0.0
        minAngleInCurrentRep = Double.MAX_VALUE
        repStartMs = 0L
        flexedEnterMs = -1L
        ascentStartMs = 0L
        direction = -1
        runningExtreme = 0.0
        reversals = 0
        metrics.clear()
    }

    private companion object {
        // Variation minimale (en degres) pour considerer un vrai changement de direction
        const val REVERSAL_DEGREES = 8.0
    }
}
