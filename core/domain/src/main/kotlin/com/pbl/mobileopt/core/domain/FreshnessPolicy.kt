package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample

/**
 * Freshness windows per metric family (docs/03).
 * Exceeding the foreground window downgrades AVAILABLE/ESTIMATED samples to STALE.
 */
object FreshnessPolicy {
    const val BATTERY_FRESHNESS_MS = 60_000L
    const val VOLTAGE_TEMP_FRESHNESS_MS = 60_000L
    const val MEMORY_FRESHNESS_MS = 30_000L
    const val THERMAL_FRESHNESS_MS = 300_000L
    const val CPU_GPU_FRESHNESS_MS = 5_000L
    const val DEFAULT_FRESHNESS_MS = 60_000L
    const val MAX_FUTURE_SKEW_MS = 5_000L
    private const val MILLIS_PER_SECOND = 1_000L

    fun windowMillisFor(metricId: String): Long =
        when (metricId) {
            MetricIds.BATTERY_LEVEL,
            MetricIds.BATTERY_CHARGING,
            -> BATTERY_FRESHNESS_MS

            MetricIds.BATTERY_TEMPERATURE_C,
            MetricIds.BATTERY_VOLTAGE_MV,
            -> VOLTAGE_TEMP_FRESHNESS_MS

            MetricIds.MEMORY_AVAILABLE_BYTES,
            MetricIds.MEMORY_TOTAL_BYTES,
            MetricIds.MEMORY_LOW_MEMORY,
            -> MEMORY_FRESHNESS_MS

            MetricIds.THERMAL_STATUS -> THERMAL_FRESHNESS_MS

            MetricIds.CPU_SYSTEM_LOAD,
            MetricIds.GPU_UTILIZATION,
            -> CPU_GPU_FRESHNESS_MS

            else -> DEFAULT_FRESHNESS_MS
        }

    fun applyFreshness(
        sample: MetricSample,
        nowEpochMillis: Long,
    ): MetricSample {
        val isLive =
            sample.status == AvailabilityStatus.AVAILABLE ||
                sample.status == AvailabilityStatus.ESTIMATED
        val ageMillis = nowEpochMillis - sample.observedAtEpochMillis
        val window = windowMillisFor(sample.metricId)
        return when {
            !isLive -> sample
            ageMillis < -MAX_FUTURE_SKEW_MS ->
                sample.copy(
                    value = null,
                    status = AvailabilityStatus.INVALID,
                    qualityNote = "Observation timestamp is in the future",
                )
            ageMillis > window ->
                sample.copy(
                    status = AvailabilityStatus.STALE,
                    qualityNote = "Stale reading (${ageMillis / MILLIS_PER_SECOND}s old)",
                )
            else -> sample
        }
    }
}
