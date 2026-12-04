package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample

/**
 * Validates telemetry samples for NaN/Infinity, timestamps, and physical ranges (docs/04, docs/06 §1).
 * Invalid readings are coerced to value = null and status = INVALID — never 0.
 */
object MetricValidator {
    private const val MIN_BATTERY_PCT = 0.0
    private const val MAX_BATTERY_PCT = 100.0
    private const val MIN_BATTERY_TEMP_C = -40.0
    private const val MAX_BATTERY_TEMP_C = 120.0
    private const val MIN_BATTERY_VOLTAGE_MV = 1000.0
    private const val MAX_BATTERY_VOLTAGE_MV = 10000.0
    private const val MIN_THERMAL_STATUS = 0.0
    private const val MAX_THERMAL_STATUS = 6.0
    private const val MIN_CPU_LOAD = 0.0
    private const val MAX_CPU_LOAD = 1.0
    private const val MIN_GPU_UTIL = 0.0
    private const val MAX_GPU_UTIL = 100.0

    private val boundedRanges: Map<String, ClosedFloatingPointRange<Double>> =
        mapOf(
            MetricIds.BATTERY_LEVEL to MIN_BATTERY_PCT..MAX_BATTERY_PCT,
            MetricIds.BATTERY_TEMPERATURE_C to MIN_BATTERY_TEMP_C..MAX_BATTERY_TEMP_C,
            MetricIds.BATTERY_VOLTAGE_MV to MIN_BATTERY_VOLTAGE_MV..MAX_BATTERY_VOLTAGE_MV,
            MetricIds.THERMAL_STATUS to MIN_THERMAL_STATUS..MAX_THERMAL_STATUS,
            MetricIds.CPU_SYSTEM_LOAD to MIN_CPU_LOAD..MAX_CPU_LOAD,
            MetricIds.GPU_UTILIZATION to MIN_GPU_UTIL..MAX_GPU_UTIL,
        )

    private val nonNegativeMetrics: Set<String> =
        setOf(
            MetricIds.MEMORY_AVAILABLE_BYTES,
            MetricIds.SELF_CPU_JIFFIES,
            MetricIds.SELF_PSS_KB,
            MetricIds.SELF_NETWORK_BYTES,
        )

    fun validate(
        sample: MetricSample,
        nowEpochMillis: Long? = null,
    ): MetricSample {
        val value = sample.value
        val result =
            when {
                sample.observedAtEpochMillis <= 0L -> invalid(sample, "Invalid observation timestamp")
                value == null -> handleNullValue(sample)
                value.isNaN() || value.isInfinite() -> invalid(sample, "Non-finite numeric value")
                else -> validateNumeric(sample, value, nowEpochMillis)
            }
        return result
    }

    private fun handleNullValue(sample: MetricSample): MetricSample {
        val normalizedStatus =
            if (sample.status == AvailabilityStatus.AVAILABLE ||
                sample.status == AvailabilityStatus.ESTIMATED
            ) {
                AvailabilityStatus.INVALID
            } else {
                sample.status
            }
        return sample.copy(
            status = normalizedStatus,
            qualityNote = sample.qualityNote ?: "Missing value",
        )
    }

    private fun validateNumeric(
        sample: MetricSample,
        value: Double,
        nowEpochMillis: Long?,
    ): MetricSample {
        val rangeError = validateRange(sample.metricId, value)
        return when {
            rangeError != null -> invalid(sample, rangeError)
            nowEpochMillis != null -> FreshnessPolicy.applyFreshness(sample, nowEpochMillis)
            else -> sample
        }
    }

    private fun validateRange(
        metricId: String,
        value: Double,
    ): String? {
        val bounds = boundedRanges[metricId]
        return when {
            bounds != null && value !in bounds -> "$metricId out of range $bounds"
            metricId == MetricIds.BATTERY_CHARGING && value != 0.0 && value != 1.0 ->
                "Charging flag must be 0.0 or 1.0"
            metricId in nonNegativeMetrics && value < 0.0 -> "Metric $metricId cannot be negative"
            metricId == MetricIds.MEMORY_TOTAL_BYTES && value <= 0.0 -> "Total memory must be positive"
            else -> null
        }
    }

    private fun invalid(
        sample: MetricSample,
        reason: String,
    ): MetricSample =
        sample.copy(
            value = null,
            status = AvailabilityStatus.INVALID,
            qualityNote = reason,
        )
}
