package com.pbl.mobileopt.data.local

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchedSampleBufferTest {
    private fun sample(metricId: String) =
        MetricSample(
            metricId = metricId,
            value = 50.0,
            unit = "%",
            observedAtEpochMillis = 1_700_000_000_000L,
            elapsedRealtimeMillis = 1_000L,
            source = "test",
            status = AvailabilityStatus.AVAILABLE,
        )

    @Test
    fun `buffer respects 60s flush interval`() {
        val buffer = BatchedSampleBuffer(flushIntervalMs = 60_000L)
        buffer.enqueue(sample(MetricIds.BATTERY_LEVEL))
        assertTrue(buffer.shouldFlush(1_000L))
        val batch1 = buffer.drainForFlush(1_000L)
        assertEquals(1, batch1.size)

        buffer.enqueue(sample(MetricIds.BATTERY_LEVEL))
        assertFalse(buffer.shouldFlush(30_000L))
        assertTrue(buffer.shouldFlush(61_000L))
    }

    @Test
    fun `storage full keeps high priority battery samples and flags exhaustion`() {
        val buffer = BatchedSampleBuffer(maxBufferSize = 10)
        val batch =
            listOf(
                sample(MetricIds.CPU_SYSTEM_LOAD),
                sample(MetricIds.BATTERY_LEVEL),
                sample(MetricIds.THERMAL_STATUS),
            )
        buffer.onStorageFull(batch)
        assertTrue(buffer.storageExhausted)
        assertEquals(2, buffer.pendingCount())
    }
}
