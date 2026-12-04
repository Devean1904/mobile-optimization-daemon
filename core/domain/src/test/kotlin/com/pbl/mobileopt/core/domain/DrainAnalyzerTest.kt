package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.IntervalQuality
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Full edge-case unit test table from docs/04 §6.1.
 */
class DrainAnalyzerTest {
    private fun batterySample(
        value: Double?,
        epochMs: Long,
        elapsedMs: Long?,
        status: AvailabilityStatus = AvailabilityStatus.AVAILABLE,
    ) = MetricSample(
        metricId = MetricIds.BATTERY_LEVEL,
        value = value,
        unit = "%",
        observedAtEpochMillis = epochMs,
        elapsedRealtimeMillis = elapsedMs,
        source = "test",
        status = status,
    )

    @Test
    fun `unchanged level over 4h yields 0_0 rate and OK quality`() {
        val a = batterySample(80.0, 1_000_000L, 100_000L)
        val b = batterySample(80.0, 1_000_000L + 14_400_000L, 100_000L + 14_400_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.OK, result.quality)
        assertEquals(0.0, result.ratePpPerHour!!, 0.0001)
    }

    @Test
    fun `negative delta over 2h yields negative pp per hour`() {
        val a = batterySample(80.0, 1_000_000L, 100_000L)
        val b = batterySample(74.0, 1_000_000L + 7_200_000L, 100_000L + 7_200_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.OK, result.quality)
        assertEquals(-3.0, result.ratePpPerHour!!, 0.0001)
    }

    @Test
    fun `level rose while discharging flag absent yields INSUFFICIENT_DATA`() {
        val a = batterySample(70.0, 1_000_000L, 100_000L)
        val b = batterySample(72.0, 1_000_000L + 7_200_000L, 100_000L + 7_200_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.INSUFFICIENT_DATA, result.quality)
        assertNull(result.ratePpPerHour)
    }

    @Test
    fun `charging interval yields CHARGING and null rate`() {
        val a = batterySample(50.0, 1_000_000L, 100_000L)
        val b = batterySample(80.0, 1_000_000L + 3_600_000L, 100_000L + 3_600_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b, aCharging = true)
        assertEquals(IntervalQuality.CHARGING, result.quality)
        assertNull(result.ratePpPerHour)
    }

    @Test
    fun `zero or negative duration yields INVALID`() {
        val a = batterySample(80.0, 1_000_000L, 100_000L)
        val b = batterySample(79.0, 1_000_000L, 100_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.INVALID, result.quality)
        assertNull(result.ratePpPerHour)
    }

    @Test
    fun `wall clock moved mid-interval yields CLOCK_CHANGE`() {
        val a = batterySample(80.0, 1_000_000L, null)
        val b = batterySample(76.0, 1_000_000L + 7_200_000L, null)
        val result = DrainAnalyzer.computeDrainInterval(a, b, wallClockMoved = true)
        assertEquals(IntervalQuality.CLOCK_CHANGE, result.quality)
        assertNull(result.ratePpPerHour)
    }

    @Test
    fun `reboot mid-interval with elapsed reset yields GAP and null rate`() {
        val a = batterySample(80.0, 1_000_000L, 500_000L)
        val b = batterySample(76.0, 1_000_000L + 7_200_000L, 10_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.GAP, result.quality)
        assertNull(result.ratePpPerHour)
    }

    @Test
    fun `either endpoint null yields INSUFFICIENT_DATA`() {
        val a = batterySample(null, 1_000_000L, 100_000L)
        val b = batterySample(76.0, 1_000_000L + 7_200_000L, 100_000L + 7_200_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.INSUFFICIENT_DATA, result.quality)
        assertNull(result.ratePpPerHour)
    }

    @Test
    fun `interval under 30 min yields LOW_DURATION and is excluded from aggregate`() {
        val a = batterySample(80.0, 1_000_000L, 100_000L)
        val b = batterySample(78.0, 1_000_000L + 600_000L, 100_000L + 600_000L) // 10 min
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.LOW_DURATION, result.quality)
        val summary = DrainAnalyzer.aggregate(listOf(result))
        assertEquals(0, summary.intervalCount)
        assertNull(summary.medianPpPerHour)
    }

    @Test
    fun `app not running gap yields GAP`() {
        val a = batterySample(80.0, 1_000_000L, 100_000L)
        val b = batterySample(74.0, 1_000_000L + 7_200_000L, 100_000L + 7_200_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b, missingSamples = 2, hasAppNotRunningGap = true)
        assertEquals(IntervalQuality.GAP, result.quality)
    }

    @Test
    fun `stale endpoint adds quality note while remaining computable`() {
        val a = batterySample(80.0, 1_000_000L, 100_000L, status = AvailabilityStatus.STALE)
        val b = batterySample(76.0, 1_000_000L + 7_200_000L, 100_000L + 7_200_000L)
        val result = DrainAnalyzer.computeDrainInterval(a, b)
        assertEquals(IntervalQuality.OK, result.quality)
        assertTrue(result.qualityNotes.any { it.contains("STALE") })
    }

    @Test
    fun `aggregate computes median min max over OK intervals of at least 2 hours`() {
        val ok1 =
            DrainAnalyzer.computeDrainInterval(
                batterySample(90.0, 0L, 0L),
                batterySample(86.0, 7_200_000L, 7_200_000L),
            )
        val ok2 =
            DrainAnalyzer.computeDrainInterval(
                batterySample(86.0, 7_200_000L, 7_200_000L),
                batterySample(78.0, 14_400_000L, 14_400_000L),
            )
        val ok3 =
            DrainAnalyzer.computeDrainInterval(
                batterySample(78.0, 14_400_000L, 14_400_000L),
                batterySample(72.0, 21_600_000L, 21_600_000L),
            )
        val summary = DrainAnalyzer.aggregate(listOf(ok1, ok2, ok3))
        assertEquals(3, summary.intervalCount)
        assertEquals(-3.0, summary.medianPpPerHour!!, 0.0001)
        assertEquals(-4.0, summary.minPpPerHour!!, 0.0001)
        assertEquals(-2.0, summary.maxPpPerHour!!, 0.0001)
    }
}
