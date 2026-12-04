package com.pbl.mobileopt.feature.dashboard

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Budget B12 verification: unavailable/unsupported/invalid metrics never render as "0".
 */
class DashboardViewModelTest {
    @Test
    fun `non-available statuses never render as zero`() {
        val now = 1_700_000_000_000L
        val nonLive =
            listOf(
                AvailabilityStatus.PERMISSION_REQUIRED,
                AvailabilityStatus.PRIVILEGED,
                AvailabilityStatus.INVALID,
                AvailabilityStatus.UNSUPPORTED,
            )

        nonLive.forEach { status ->
            val sample =
                MetricSample(
                    metricId = MetricIds.GPU_UTILIZATION,
                    value = null,
                    unit = "%",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = 100L,
                    source = "test",
                    status = status,
                )
            val card = DashboardViewModel.toCard("GPU", sample, now)
            assertFalse("Card value must not be 0 for $status", card.value == "0" || card.value == "0.0")
            assertTrue(card.isEmpty)
        }
    }

    @Test
    fun `stale sample renders last value and updated age`() {
        val observed = 1_700_000_000_000L
        val now = observed + 120_000L // 2m ago
        val sample =
            MetricSample(
                metricId = MetricIds.BATTERY_LEVEL,
                value = 82.0,
                unit = "%",
                observedAtEpochMillis = observed,
                elapsedRealtimeMillis = 100L,
                source = "test",
                status = AvailabilityStatus.STALE,
            )
        val card = DashboardViewModel.toCard("Battery", sample, now)
        assertEquals("82%", card.value)
        assertTrue(card.statusLabel.contains("updated 2m ago"))
    }
}
