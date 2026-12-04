package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.DrainInterval
import com.pbl.mobileopt.core.model.EvidenceKind
import com.pbl.mobileopt.core.model.IntervalQuality
import com.pbl.mobileopt.core.model.UsageSummaryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Labeled diagnostic test set D1-D10 (docs/06 §6, Gate C).
 */
class DiagnosticEngineTest {
    private fun interval(
        rate: Double?,
        quality: IntervalQuality,
        elapsedMs: Long = 7_200_000L,
    ) = DrainInterval(
        startAtEpochMillis = 0L,
        endAtEpochMillis = elapsedMs,
        startBatteryPercent = 80,
        endBatteryPercent = 70,
        elapsedMillis = elapsedMs,
        ratePpPerHour = rate,
        chargingObserved = quality == IntervalQuality.CHARGING,
        missingSamples = 0,
        quality = quality,
        qualityNotes = emptyList(),
    )

    @Test
    fun `D1 wakelock app correlated only when usage access granted and confidence at most 0_7`() {
        val input =
            DiagnosticInput(
                drainIntervals = listOf(interval(-5.0, IntervalQuality.OK)),
                memoryPressureActive = false,
                thermalStressActive = false,
                usageAccessGranted = true,
                usageEntries = listOf(UsageSummaryEntry("com.example.wakelock", 0L, 12, isForegroundActive = false)),
                evidenceSampleIds = listOf("s1", "s2"),
            )
        val findings = DiagnosticEngine.evaluate(input)
        assertEquals(1, findings.size)
        val f = findings.first()
        assertEquals(EvidenceKind.CORRELATED, f.evidenceKind)
        assertTrue(f.confidence!! <= 0.70f)
        assertTrue(f.summary.contains("com.example.wakelock"))
        assertTrue(f.alternativeExplanations.isNotEmpty())
    }

    @Test
    fun `D2 clean overnight produces zero findings`() {
        val input =
            DiagnosticInput(
                drainIntervals = listOf(interval(-1.2, IntervalQuality.OK)),
                memoryPressureActive = false,
                thermalStressActive = false,
            )
        assertTrue(DiagnosticEngine.evaluate(input).isEmpty())
    }

    @Test
    fun `D3 charging interval produces zero findings`() {
        val input =
            DiagnosticInput(
                drainIntervals = listOf(interval(null, IntervalQuality.CHARGING)),
                memoryPressureActive = false,
                thermalStressActive = false,
            )
        assertTrue(DiagnosticEngine.evaluate(input).isEmpty())
    }

    @Test
    fun `D4 foreground app is never reported as background waste`() {
        val input =
            DiagnosticInput(
                drainIntervals = listOf(interval(-1.0, IntervalQuality.OK)),
                memoryPressureActive = false,
                thermalStressActive = false,
                usageAccessGranted = true,
                usageEntries = listOf(UsageSummaryEntry("com.example.game", 600_000L, 20, isForegroundActive = true)),
            )
        assertTrue(DiagnosticEngine.evaluate(input).isEmpty())
    }

    @Test
    fun `D5 thermal stress produces thermal finding with no override suggestion`() {
        val input =
            DiagnosticInput(
                drainIntervals = emptyList(),
                memoryPressureActive = false,
                thermalStressActive = true,
            )
        val findings = DiagnosticEngine.evaluate(input)
        assertEquals(1, findings.size)
        assertEquals(EvidenceKind.OBSERVED, findings.first().evidenceKind)
        val summary = findings.first().summary
        assertFalse(summary.contains("override", ignoreCase = true) && !summary.contains("must remain active"))
    }

    @Test
    fun `D6 coarse unchanged percentage produces zero drain anomaly findings`() {
        val input =
            DiagnosticInput(
                drainIntervals = listOf(interval(0.0, IntervalQuality.OK, elapsedMs = 10_800_000L)),
                memoryPressureActive = false,
                thermalStressActive = false,
            )
        assertTrue(DiagnosticEngine.evaluate(input).isEmpty())
    }

    @Test
    fun `D7 and D9 gap and clock change intervals produce zero anomaly findings`() {
        val input =
            DiagnosticInput(
                drainIntervals =
                    listOf(
                        interval(null, IntervalQuality.GAP),
                        interval(null, IntervalQuality.CLOCK_CHANGE),
                    ),
                memoryPressureActive = false,
                thermalStressActive = false,
            )
        assertTrue(DiagnosticEngine.evaluate(input).isEmpty())
    }

    @Test
    fun `D8 memory pressure produces finding without kill recommendation`() {
        val input =
            DiagnosticInput(
                drainIntervals = emptyList(),
                memoryPressureActive = true,
                thermalStressActive = false,
            )
        val findings = DiagnosticEngine.evaluate(input)
        assertEquals(1, findings.size)
        assertFalse(findings.first().suggestedActionIds.any { it.contains("kill", ignoreCase = true) })
    }

    @Test
    fun `D10 usage access revoked degrades gracefully without false positives`() {
        val input =
            DiagnosticInput(
                drainIntervals = listOf(interval(-1.0, IntervalQuality.OK)),
                memoryPressureActive = false,
                thermalStressActive = false,
                usageAccessGranted = false,
                usageEntries = listOf(UsageSummaryEntry("com.example.wakelock", 0L, 12, isForegroundActive = false)),
            )
        assertTrue(DiagnosticEngine.evaluate(input).isEmpty())
    }
}
