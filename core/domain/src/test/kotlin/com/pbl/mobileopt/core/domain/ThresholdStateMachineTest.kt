package com.pbl.mobileopt.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThresholdStateMachineTest {
    @Test
    fun `memory pressure ignores single spike and enters only after sustained 3 samples`() {
        val sm = MemoryPressureStateMachine()
        // Single spike below 20%
        assertFalse(sm.observe(0.15, 0L))
        // Recovers immediately -> resets
        assertFalse(sm.observe(0.30, 60_000L))

        // Sustained pressure: 3 samples >= 90s apart, spanning >= 5 min (300s)
        assertFalse(sm.observe(0.18, 100_000L))
        assertFalse(sm.observe(0.18, 200_000L))
        assertFalse(sm.observe(0.18, 300_000L)) // span = 200s < 300s
        assertTrue(sm.observe(0.18, 400_000L)) // span = 300s -> enters!

        // Hysteresis band (0.22 is between 0.20 and 0.25) -> stays in pressure
        assertTrue(sm.observe(0.22, 500_000L))

        // Above 0.25 sustained for 5 min -> exits
        assertTrue(sm.observe(0.28, 600_000L))
        assertFalse(sm.observe(0.28, 900_000L))
    }

    @Test
    fun `thermal stress requires 3 min moderate or higher`() {
        val sm = ThermalStressStateMachine()
        assertFalse(sm.observe(2, 0L))
        assertFalse(sm.observe(2, 120_000L))
        assertTrue(sm.observe(2, 180_000L))

        // Exit requires NONE (0) sustained 3 min
        assertTrue(sm.observe(0, 200_000L))
        assertFalse(sm.observe(0, 380_000L))
    }

    @Test
    fun `retry backoff follows 1m 5m 15m then suspend`() {
        val controller = RetryBackoffController()
        assertEquals(60_000L, controller.recordFailure())
        assertEquals(300_000L, controller.recordFailure())
        assertEquals(900_000L, controller.recordFailure())
        assertNull(controller.recordFailure())
        assertTrue(controller.suspended)

        controller.recordSuccess()
        assertFalse(controller.suspended)
        assertEquals(0, controller.failureCount)
    }

    @Test
    fun `adaptive sampling stops when UI hidden and backs off under stress`() {
        val hidden = AdaptiveSamplingPolicy.plan(false, false, 80.0, false, false)
        assertFalse(hidden.shouldPoll)
        assertNull(hidden.intervalMs)

        val stressed = AdaptiveSamplingPolicy.plan(true, false, 10.0, false, false)
        assertTrue(stressed.shouldPoll)
        assertEquals(AnalysisThresholds.VISIBLE_BACKOFF_INTERVAL_MS, stressed.intervalMs)
        assertFalse(stressed.collectOptionalCpuGpu)
    }
}
