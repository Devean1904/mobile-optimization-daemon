package com.pbl.mobileopt.data.android.collector

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import com.pbl.mobileopt.core.domain.MetricValidator
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.Capability
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import com.pbl.mobileopt.core.model.TelemetryCollector

/**
 * Thermal status collector using [PowerManager.getCurrentThermalStatus] on API 29+ (ADR-005).
 * Degrades cleanly to UNSUPPORTED on Android 8-9 (API 26-28).
 */
class ThermalTelemetryCollector(
    private val context: Context,
) : TelemetryCollector {
    override val collectorId: String = SOURCE_ID

    override suspend fun collect(request: CollectionRequest): List<MetricSample> {
        if (request.metricIds.isNotEmpty() && MetricIds.THERMAL_STATUS !in request.metricIds) {
            return emptyList()
        }
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val sample =
            when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ->
                    MetricSample(
                        metricId = MetricIds.THERMAL_STATUS,
                        value = null,
                        unit = "level",
                        observedAtEpochMillis = now,
                        elapsedRealtimeMillis = elapsed,
                        source = SOURCE_ID,
                        status = AvailabilityStatus.UNSUPPORTED,
                        qualityNote = "Requires Android 10 (API 29)+",
                    )
                pm == null ->
                    MetricSample(
                        metricId = MetricIds.THERMAL_STATUS,
                        value = null,
                        unit = "level",
                        observedAtEpochMillis = now,
                        elapsedRealtimeMillis = elapsed,
                        source = SOURCE_ID,
                        status = AvailabilityStatus.UNSUPPORTED,
                        qualityNote = "PowerManager unavailable",
                    )
                else ->
                    MetricSample(
                        metricId = MetricIds.THERMAL_STATUS,
                        value = pm.currentThermalStatus.toDouble(),
                        unit = "level",
                        observedAtEpochMillis = now,
                        elapsedRealtimeMillis = elapsed,
                        source = SOURCE_ID,
                        status = AvailabilityStatus.AVAILABLE,
                        qualityNote = thermalLabel(pm.currentThermalStatus),
                    )
            }
        return listOf(MetricValidator.validate(sample, now))
    }

    override suspend fun getCapabilities(): List<Capability> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            listOf(
                Capability(
                    id = MetricIds.THERMAL_STATUS,
                    status = AvailabilityStatus.AVAILABLE,
                    reason = "PowerManager.currentThermalStatus",
                    minimumApiLevel = Build.VERSION_CODES.Q,
                ),
            )
        } else {
            listOf(
                Capability(
                    id = MetricIds.THERMAL_STATUS,
                    status = AvailabilityStatus.UNSUPPORTED,
                    reason = "Requires Android 10 (API 29)+",
                    minimumApiLevel = Build.VERSION_CODES.Q,
                ),
            )
        }

    companion object {
        const val SOURCE_ID = "android.power_manager_thermal"

        fun thermalLabel(status: Int): String =
            when (status) {
                PowerManager.THERMAL_STATUS_NONE -> "NONE"
                PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
                PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
                PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
                PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
                else -> "UNKNOWN($status)"
            }
    }
}
