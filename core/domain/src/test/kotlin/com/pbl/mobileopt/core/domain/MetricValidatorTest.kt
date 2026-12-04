package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetricValidatorTest {
    private fun sample(
        metricId: String = MetricIds.BATTERY_LEVEL,
        value: Double? = 75.0,
        observedAt: Long = 1_700_000_000_000L,
        status: AvailabilityStatus = AvailabilityStatus.AVAILABLE,
    ) = MetricSample(
        metricId = metricId,
        value = value,
        unit = "%",
        observedAtEpochMillis = observedAt,
        elapsedRealtimeMillis = 123_456L,
        source = "test",
        status = status,
    )

    @Test
    fun `valid battery sample passes unchanged within freshness window`() {
        val now = 1_700_000_030_000L // 30s later (< 60s)
        val result = MetricValidator.validate(sample(), now)
        assertEquals(AvailabilityStatus.AVAILABLE, result.status)
        assertEquals(75.0, result.value!!, 0.0)
    }

    @Test
    fun `nan and infinite values become INVALID with null value`() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { bad ->
            val result = MetricValidator.validate(sample(value = bad))
            assertEquals(AvailabilityStatus.INVALID, result.status)
            assertNull(result.value)
        }
    }

    @Test
    fun `out of range battery level becomes INVALID`() {
        val over = MetricValidator.validate(sample(value = 105.0))
        assertEquals(AvailabilityStatus.INVALID, over.status)
        assertNull(over.value)

        val under = MetricValidator.validate(sample(value = -1.0))
        assertEquals(AvailabilityStatus.INVALID, under.status)
        assertNull(under.value)
    }

    @Test
    fun `out of range temperature and voltage become INVALID`() {
        val hot = MetricValidator.validate(sample(metricId = MetricIds.BATTERY_TEMPERATURE_C, value = 200.0))
        assertEquals(AvailabilityStatus.INVALID, hot.status)
        assertNull(hot.value)

        val lowV = MetricValidator.validate(sample(metricId = MetricIds.BATTERY_VOLTAGE_MV, value = 100.0))
        assertEquals(AvailabilityStatus.INVALID, lowV.status)
        assertNull(lowV.value)
    }

    @Test
    fun `null value with AVAILABLE status is downgraded to INVALID`() {
        val result = MetricValidator.validate(sample(value = null, status = AvailabilityStatus.AVAILABLE))
        assertEquals(AvailabilityStatus.INVALID, result.status)
        assertNull(result.value)
    }

    @Test
    fun `null value with UNSUPPORTED status preserves UNSUPPORTED`() {
        val result = MetricValidator.validate(sample(value = null, status = AvailabilityStatus.UNSUPPORTED))
        assertEquals(AvailabilityStatus.UNSUPPORTED, result.status)
        assertNull(result.value)
    }

    @Test
    fun `non-positive timestamp becomes INVALID`() {
        val result = MetricValidator.validate(sample(observedAt = 0L))
        assertEquals(AvailabilityStatus.INVALID, result.status)
        assertNull(result.value)
    }

    @Test
    fun `small collection skew within 5s does not mark sample INVALID`() {
        val observed = 1_700_000_000_010L
        val validatedAt = 1_700_000_000_000L // 10ms earlier
        val result = MetricValidator.validate(sample(observedAt = observed), validatedAt)
        assertEquals(AvailabilityStatus.AVAILABLE, result.status)
        assertEquals(75.0, result.value!!, 0.0)
    }

    @Test
    fun `sample older than freshness window becomes STALE`() {
        val now = 1_700_000_065_000L // 65s > 60s battery window
        val result = MetricValidator.validate(sample(), now)
        assertEquals(AvailabilityStatus.STALE, result.status)
        assertEquals(75.0, result.value!!, 0.0)
        assertTrue(result.qualityNote?.contains("Stale") == true)
    }

    @Test
    fun `memory sample uses 30s freshness window`() {
        val mem = sample(metricId = MetricIds.MEMORY_AVAILABLE_BYTES, value = 1_000_000.0)
        val fresh = MetricValidator.validate(mem, 1_700_000_020_000L)
        assertEquals(AvailabilityStatus.AVAILABLE, fresh.status)

        val stale = MetricValidator.validate(mem, 1_700_000_035_000L)
        assertEquals(AvailabilityStatus.STALE, stale.status)
    }
}
