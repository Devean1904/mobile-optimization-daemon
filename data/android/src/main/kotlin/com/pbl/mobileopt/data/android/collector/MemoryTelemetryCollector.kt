package com.pbl.mobileopt.data.android.collector

import android.app.ActivityManager
import android.content.Context
import android.os.SystemClock
import com.pbl.mobileopt.core.domain.MetricValidator
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.Capability
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import com.pbl.mobileopt.core.model.TelemetryCollector

/**
 * Standard Android memory collector using [ActivityManager.getMemoryInfo] (minSdk 26+).
 * Cached RAM is not treated as waste (ADR-002).
 */
class MemoryTelemetryCollector(
    private val context: Context,
) : TelemetryCollector {
    override val collectorId: String = SOURCE_ID

    override suspend fun collect(request: CollectionRequest): List<MetricSample> {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val wanted = request.metricIds

        if (am == null) {
            return SUPPORTED_METRICS
                .filter { wanted.isEmpty() || it in wanted }
                .map { metricId ->
                    MetricSample(
                        metricId = metricId,
                        value = null,
                        unit = if (metricId == MetricIds.MEMORY_LOW_MEMORY) "flag" else "bytes",
                        observedAtEpochMillis = now,
                        elapsedRealtimeMillis = elapsed,
                        source = SOURCE_ID,
                        status = AvailabilityStatus.UNSUPPORTED,
                        qualityNote = "ActivityManager unavailable",
                    )
                }
        }

        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val samples = mutableListOf<MetricSample>()
        if (wanted.isEmpty() || MetricIds.MEMORY_AVAILABLE_BYTES in wanted) {
            samples +=
                MetricSample(
                    metricId = MetricIds.MEMORY_AVAILABLE_BYTES,
                    value = memInfo.availMem.toDouble(),
                    unit = "bytes",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.AVAILABLE,
                )
        }
        if (wanted.isEmpty() || MetricIds.MEMORY_TOTAL_BYTES in wanted) {
            samples +=
                MetricSample(
                    metricId = MetricIds.MEMORY_TOTAL_BYTES,
                    value = memInfo.totalMem.toDouble(),
                    unit = "bytes",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.AVAILABLE,
                )
        }
        if (wanted.isEmpty() || MetricIds.MEMORY_LOW_MEMORY in wanted) {
            samples +=
                MetricSample(
                    metricId = MetricIds.MEMORY_LOW_MEMORY,
                    value = if (memInfo.lowMemory) 1.0 else 0.0,
                    unit = "flag",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.AVAILABLE,
                )
        }
        return samples.map { MetricValidator.validate(it, now) }
    }

    override suspend fun getCapabilities(): List<Capability> =
        listOf(
            Capability(MetricIds.MEMORY_AVAILABLE_BYTES, AvailabilityStatus.AVAILABLE, "ActivityManager.MemoryInfo"),
            Capability(MetricIds.MEMORY_TOTAL_BYTES, AvailabilityStatus.AVAILABLE, "ActivityManager.MemoryInfo"),
            Capability(MetricIds.MEMORY_LOW_MEMORY, AvailabilityStatus.AVAILABLE, "ActivityManager.MemoryInfo"),
        )

    companion object {
        const val SOURCE_ID = "android.activity_manager_meminfo"
        private val SUPPORTED_METRICS =
            setOf(
                MetricIds.MEMORY_AVAILABLE_BYTES,
                MetricIds.MEMORY_TOTAL_BYTES,
                MetricIds.MEMORY_LOW_MEMORY,
            )
    }
}
