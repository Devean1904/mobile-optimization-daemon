package com.pbl.mobileopt.core.domain

/**
 * Pure-Kotlin hysteresis state machines enforcing docs/02 §6.1 spike filtering.
 * A single observation never enters any pressure state.
 */
class MemoryPressureStateMachine {
    var inPressure: Boolean = false
        private set

    private val enterTimestamps = mutableListOf<Long>()
    private var exitStartMs: Long? = null

    fun observe(
        availableRatio: Double,
        elapsedMs: Long,
    ): Boolean {
        if (!inPressure) {
            if (availableRatio < AnalysisThresholds.MEMORY_PRESSURE_ENTER_RATIO) {
                val last = enterTimestamps.lastOrNull()
                if (last == null || elapsedMs - last >= AnalysisThresholds.MEMORY_MIN_SAMPLE_SPACING_MS) {
                    enterTimestamps.add(elapsedMs)
                }
                val span =
                    if (enterTimestamps.size >= 2) {
                        enterTimestamps.last() - enterTimestamps.first()
                    } else {
                        0L
                    }
                if (enterTimestamps.size >= AnalysisThresholds.MEMORY_MIN_SAMPLES &&
                    span >= AnalysisThresholds.MEMORY_SUSTAINED_MS
                ) {
                    inPressure = true
                    enterTimestamps.clear()
                    exitStartMs = null
                }
            } else {
                enterTimestamps.clear()
            }
        } else {
            if (availableRatio > AnalysisThresholds.MEMORY_PRESSURE_EXIT_RATIO) {
                val start = exitStartMs
                if (start == null) {
                    exitStartMs = elapsedMs
                } else if (elapsedMs - start >= AnalysisThresholds.MEMORY_SUSTAINED_MS) {
                    inPressure = false
                    exitStartMs = null
                }
            } else {
                exitStartMs = null
            }
        }
        return inPressure
    }
}

class ThermalStressStateMachine {
    var inStress: Boolean = false
        private set

    private var enterStartMs: Long? = null
    private var exitStartMs: Long? = null

    fun observe(
        thermalStatus: Int,
        elapsedMs: Long,
    ): Boolean {
        if (!inStress) {
            if (thermalStatus >= AnalysisThresholds.THERMAL_STATUS_MODERATE) {
                val start = enterStartMs
                if (start == null) {
                    enterStartMs = elapsedMs
                } else if (elapsedMs - start >= AnalysisThresholds.THERMAL_SUSTAINED_MS) {
                    inStress = true
                    enterStartMs = null
                    exitStartMs = null
                }
            } else {
                enterStartMs = null
            }
        } else {
            if (thermalStatus <= AnalysisThresholds.THERMAL_STATUS_NONE) {
                val start = exitStartMs
                if (start == null) {
                    exitStartMs = elapsedMs
                } else if (elapsedMs - start >= AnalysisThresholds.THERMAL_SUSTAINED_MS) {
                    inStress = false
                    exitStartMs = null
                }
            } else {
                exitStartMs = null
            }
        }
        return inStress
    }
}

/**
 * Retry backoff and circuit breaker (ADR-023): 1 min -> 5 min -> 15 min -> suspend.
 */
class RetryBackoffController {
    var failureCount: Int = 0
        private set

    var suspended: Boolean = false
        private set

    fun recordFailure(): Long? {
        failureCount += 1
        return if (failureCount > AnalysisThresholds.MAX_TRANSIENT_FAILURES) {
            suspended = true
            null
        } else {
            val idx = (failureCount - 1).coerceIn(0, AnalysisThresholds.RETRY_BACKOFF_MS.lastIndex)
            AnalysisThresholds.RETRY_BACKOFF_MS[idx]
        }
    }

    fun recordSuccess() {
        failureCount = 0
        suspended = false
    }
}

data class SamplingPlan(
    val shouldPoll: Boolean,
    val intervalMs: Long?,
    val collectOptionalCpuGpu: Boolean,
    val reason: String,
)

object AdaptiveSamplingPolicy {
    fun plan(
        isUiVisible: Boolean,
        isUserDiagnosticActive: Boolean,
        batteryPercent: Double?,
        thermalStressActive: Boolean,
        memoryPressureActive: Boolean,
    ): SamplingPlan {
        if (!isUiVisible && !isUserDiagnosticActive) {
            return SamplingPlan(
                shouldPoll = false,
                intervalMs = null,
                collectOptionalCpuGpu = false,
                reason = "UI hidden; stopped polling (sparse checkpoints only)",
            )
        }
        val lowBattery =
            batteryPercent != null && batteryPercent <= AnalysisThresholds.LOW_BATTERY_THRESHOLD_PCT
        val stressed = lowBattery || thermalStressActive || memoryPressureActive
        return if (stressed) {
            SamplingPlan(
                shouldPoll = true,
                intervalMs = AnalysisThresholds.VISIBLE_BACKOFF_INTERVAL_MS,
                collectOptionalCpuGpu = false,
                reason = "Backoff active (low battery / thermal / memory pressure)",
            )
        } else {
            SamplingPlan(
                shouldPoll = true,
                intervalMs = AnalysisThresholds.VISIBLE_NORMAL_INTERVAL_MS,
                collectOptionalCpuGpu = isUiVisible,
                reason = "Normal visible-dashboard collection",
            )
        }
    }
}
