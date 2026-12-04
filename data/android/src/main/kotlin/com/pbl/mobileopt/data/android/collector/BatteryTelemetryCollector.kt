package com.pbl.mobileopt.data.android.collector

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import com.pbl.mobileopt.core.domain.MetricValidator
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.Capability
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import com.pbl.mobileopt.core.model.TelemetryCollector

/**
 * Standard Android battery collector using sticky [Intent.ACTION_BATTERY_CHANGED].
 * Compatible with minSdk 26+. Missing extras yield null + UNSUPPORTED, never 0.
 */
class BatteryTelemetryCollector(
    private val context: Context,
) : TelemetryCollector {
    override val collectorId: String = SOURCE_ID

    override suspend fun collect(request: CollectionRequest): List<MetricSample> {
        val intent =
            try {
                context.applicationContext.registerReceiver(
                    null,
                    IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                )
            } catch (_: SecurityException) {
                null
            }
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val wanted = request.metricIds

        if (intent == null) {
            return wanted.filter { it in SUPPORTED_METRICS }.map { metricId ->
                unsupportedSample(metricId, unitFor(metricId), now, elapsed, "Battery broadcast unavailable")
            }
        }

        val samples = mutableListOf<MetricSample>()
        if (wanted.isEmpty() || MetricIds.BATTERY_LEVEL in wanted) {
            samples += readBatteryLevel(intent, now, elapsed)
        }
        if (wanted.isEmpty() || MetricIds.BATTERY_CHARGING in wanted) {
            samples += readCharging(intent, now, elapsed)
        }
        if (wanted.isEmpty() || MetricIds.BATTERY_TEMPERATURE_C in wanted) {
            samples += readTemperature(intent, now, elapsed)
        }
        if (wanted.isEmpty() || MetricIds.BATTERY_VOLTAGE_MV in wanted) {
            samples += readVoltage(intent, now, elapsed)
        }
        return samples.map { MetricValidator.validate(it, now) }
    }

    override suspend fun getCapabilities(): List<Capability> =
        listOf(
            Capability(MetricIds.BATTERY_LEVEL, AvailabilityStatus.AVAILABLE, "Intent.ACTION_BATTERY_CHANGED"),
            Capability(MetricIds.BATTERY_CHARGING, AvailabilityStatus.AVAILABLE, "Intent.ACTION_BATTERY_CHANGED"),
            Capability(
                MetricIds.BATTERY_TEMPERATURE_C,
                AvailabilityStatus.AVAILABLE,
                "BatteryManager.EXTRA_TEMPERATURE",
            ),
            Capability(MetricIds.BATTERY_VOLTAGE_MV, AvailabilityStatus.AVAILABLE, "BatteryManager.EXTRA_VOLTAGE"),
        )

    private fun readBatteryLevel(
        intent: Intent,
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, MISSING_INT)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, MISSING_INT)
        return if (level >= 0 && scale > 0) {
            val pct = (level.toDouble() * PERCENT_SCALE) / scale.toDouble()
            MetricSample(
                metricId = MetricIds.BATTERY_LEVEL,
                value = pct,
                unit = "%",
                observedAtEpochMillis = now,
                elapsedRealtimeMillis = elapsed,
                source = SOURCE_ID,
                status = AvailabilityStatus.AVAILABLE,
                qualityNote = "Coarse OS battery percentage",
            )
        } else {
            unsupportedSample(MetricIds.BATTERY_LEVEL, "%", now, elapsed, "Battery level extra missing")
        }
    }

    private fun readCharging(
        intent: Intent,
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, MISSING_INT)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, MISSING_INT)
        return if (status == MISSING_INT && plugged == MISSING_INT) {
            unsupportedSample(MetricIds.BATTERY_CHARGING, "flag", now, elapsed, "Charging extra missing")
        } else {
            val isCharging =
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL ||
                    plugged > 0
            MetricSample(
                metricId = MetricIds.BATTERY_CHARGING,
                value = if (isCharging) 1.0 else 0.0,
                unit = "flag",
                observedAtEpochMillis = now,
                elapsedRealtimeMillis = elapsed,
                source = SOURCE_ID,
                status = AvailabilityStatus.AVAILABLE,
            )
        }
    }

    private fun readTemperature(
        intent: Intent,
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val tenthsC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, MISSING_INT)
        return if (tenthsC == MISSING_INT) {
            unsupportedSample(MetricIds.BATTERY_TEMPERATURE_C, "°C", now, elapsed, "Temperature sensor not exposed")
        } else {
            MetricSample(
                metricId = MetricIds.BATTERY_TEMPERATURE_C,
                value = tenthsC.toDouble() / TENTHS_PER_DEGREE,
                unit = "°C",
                observedAtEpochMillis = now,
                elapsedRealtimeMillis = elapsed,
                source = SOURCE_ID,
                status = AvailabilityStatus.AVAILABLE,
            )
        }
    }

    private fun readVoltage(
        intent: Intent,
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val mv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, MISSING_INT)
        return if (mv == MISSING_INT || mv <= 0) {
            unsupportedSample(MetricIds.BATTERY_VOLTAGE_MV, "mV", now, elapsed, "Voltage sensor not exposed")
        } else {
            MetricSample(
                metricId = MetricIds.BATTERY_VOLTAGE_MV,
                value = mv.toDouble(),
                unit = "mV",
                observedAtEpochMillis = now,
                elapsedRealtimeMillis = elapsed,
                source = SOURCE_ID,
                status = AvailabilityStatus.AVAILABLE,
            )
        }
    }

    private fun unsupportedSample(
        metricId: String,
        unit: String,
        now: Long,
        elapsed: Long,
        reason: String,
    ) = MetricSample(
        metricId = metricId,
        value = null,
        unit = unit,
        observedAtEpochMillis = now,
        elapsedRealtimeMillis = elapsed,
        source = SOURCE_ID,
        status = AvailabilityStatus.UNSUPPORTED,
        qualityNote = reason,
    )

    private fun unitFor(metricId: String): String =
        when (metricId) {
            MetricIds.BATTERY_LEVEL -> "%"
            MetricIds.BATTERY_TEMPERATURE_C -> "°C"
            MetricIds.BATTERY_VOLTAGE_MV -> "mV"
            else -> "flag"
        }

    companion object {
        const val SOURCE_ID = "android.battery_manager_intent"
        private const val MISSING_INT = Int.MIN_VALUE
        private const val PERCENT_SCALE = 100.0
        private const val TENTHS_PER_DEGREE = 10.0
        private val SUPPORTED_METRICS =
            setOf(
                MetricIds.BATTERY_LEVEL,
                MetricIds.BATTERY_CHARGING,
                MetricIds.BATTERY_TEMPERATURE_C,
                MetricIds.BATTERY_VOLTAGE_MV,
            )
    }
}
