package com.steven.smartrehab.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepMetricsTest {

    @Test
    fun cleanRep_hasExpectedTimingsAndNoHesitation() {
        val counter = RepCounter()
        counter.update(170.0, 0L)
        counter.update(150.0, 0L)    // debut de la descente
        counter.update(100.0, 500L)  // position fléchie atteinte
        counter.update(90.0, 1000L)
        counter.update(120.0, 1500L) // debut de la remontée
        val result = counter.update(165.0, 2000L)

        assertNotNull(result)
        assertEquals(2000L, result!!.durationMs)
        val metrics = counter.repMetrics.single()
        assertEquals(500L, metrics.descentMs)
        assertEquals(500L, metrics.ascentMs)
        assertEquals(0, metrics.hesitations)
    }

    @Test
    fun repWithExtraDip_countsHesitations() {
        val counter = RepCounter()
        counter.update(150.0, 0L)
        counter.update(100.0, 500L)
        counter.update(90.0, 800L)
        counter.update(120.0, 1100L)  // remontée
        counter.update(105.0, 1300L)  // redescend : changement de direction en trop
        counter.update(80.0, 1500L)
        counter.update(130.0, 1900L)  // remonte de nouveau
        val result = counter.update(165.0, 2300L)

        assertNotNull(result)
        assertEquals(2, counter.repMetrics.single().hesitations)
    }

    @Test
    fun summarizeQuality_countsTooFastReps() {
        val metrics = listOf(
            RepMetrics(durationMs = 1000L, descentMs = 500L, ascentMs = 500L, hesitations = 0),
            RepMetrics(durationMs = 2000L, descentMs = 1000L, ascentMs = 1000L, hesitations = 1)
        )
        val quality = summarizeQuality(metrics, leanReps = 1, trunkLeanEvaluated = true)

        assertEquals(2, quality.totalReps)
        assertEquals(1.5, quality.averageDurationSeconds, 0.001)
        assertEquals(1, quality.tooFastReps)
        assertEquals(1, quality.jerkyReps)
        assertEquals(1, quality.leanReps)
        assertTrue(quality.trunkLeanEvaluated)
    }

    @Test
    fun reset_clearsMetrics() {
        val counter = RepCounter()
        counter.update(150.0, 0L)
        counter.update(100.0, 500L)
        counter.update(120.0, 1000L)
        counter.update(165.0, 1500L)
        assertEquals(1, counter.repMetrics.size)

        counter.reset()
        assertTrue(counter.repMetrics.isEmpty())
    }
}
