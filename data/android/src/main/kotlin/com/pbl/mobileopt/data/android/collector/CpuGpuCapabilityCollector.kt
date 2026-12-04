package com.pbl.mobileopt.data.android.collector

import android.os.SystemClock
import com.pbl.mobileopt.core.domain.MetricValidator
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.Capability
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import com.pbl.mobileopt.core.model.TelemetryCollector
import java.io.File

/**
 * Capability-gated optional CPU/GPU collector (docs/02 §6.1, docs/03).
 * On Android 8+ SELinux typically blocks /proc/stat; when unreadable, emits UNSUPPORTED.
 * GPU utilization has no universal public Android API and is UNSUPPORTED in standard mode.
 */
class CpuGpuCapabilityCollector : TelemetryCollector {
    override val collectorId: String = SOURCE_ID

    private var lastCpuSnapshot: ProcStatTimes? = null

    override suspend fun collect(request: CollectionRequest): List<MetricSample> {
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val wanted = request.metricIds
        val samples = mutableListOf<MetricSample>()

        if (wanted.isEmpty() || MetricIds.CPU_SYSTEM_LOAD in wanted) {
            samples += readSystemCpu(now, elapsed)
        }
        if (wanted.isEmpty() || MetricIds.GPU_UTILIZATION in wanted) {
            samples +=
                MetricSample(
                    metricId = MetricIds.GPU_UTILIZATION,
                    value = null,
                    unit = "%",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.UNSUPPORTED,
                    qualityNote = "No universal public GPU API in standard mode",
                )
        }
        return samples.map { MetricValidator.validate(it, now) }
    }

    override suspend fun getCapabilities(): List<Capability> {
        val cpuReadable = readProcStatFirstLine() != null
        return listOf(
            Capability(
                id = MetricIds.CPU_SYSTEM_LOAD,
                status = if (cpuReadable) AvailabilityStatus.ESTIMATED else AvailabilityStatus.UNSUPPORTED,
                reason = if (cpuReadable) "/proc/stat readable" else "/proc/stat restricted by SELinux",
            ),
            Capability(
                id = MetricIds.GPU_UTILIZATION,
                status = AvailabilityStatus.UNSUPPORTED,
                reason = "No universal public GPU API in standard mode",
            ),
        )
    }

    private fun readSystemCpu(
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val current = readProcStatFirstLine()?.let(::parseProcStatLine)
        val prev = lastCpuSnapshot
        if (current != null) lastCpuSnapshot = current

        return when {
            current == null ->
                MetricSample(
                    metricId = MetricIds.CPU_SYSTEM_LOAD,
                    value = null,
                    unit = "ratio",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.UNSUPPORTED,
                    qualityNote = "/proc/stat restricted by OS/SELinux",
                )
            prev == null ->
                MetricSample(
                    metricId = MetricIds.CPU_SYSTEM_LOAD,
                    value = null,
                    unit = "ratio",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.ESTIMATED,
                    qualityNote = "Baseline /proc/stat snapshot captured; awaiting next delta",
                )
            else -> {
                val load = computeCpuLoad(prev, current)
                MetricSample(
                    metricId = MetricIds.CPU_SYSTEM_LOAD,
                    value = load,
                    unit = "ratio",
                    observedAtEpochMillis = now,
                    elapsedRealtimeMillis = elapsed,
                    source = SOURCE_ID,
                    status = if (load != null) AvailabilityStatus.ESTIMATED else AvailabilityStatus.INVALID,
                    qualityNote = "Computed from /proc/stat delta",
                )
            }
        }
    }

    private fun readProcStatFirstLine(): String? =
        try {
            val file = File("/proc/stat")
            if (file.canRead()) {
                file.bufferedReader().use { it.readLine() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }

    data class ProcStatTimes(
        val total: Long,
        val idle: Long,
    )

    companion object {
        const val SOURCE_ID = "android.proc_stat_optional"
        private const val MIN_CPU_FIELDS = 5
        private const val IDLE_FIELD_INDEX = 3
        private const val IOWAIT_FIELD_INDEX = 4

        fun parseProcStatLine(line: String): ProcStatTimes? {
            val parts = line.trim().split(Regex("\\s+"))
            val values =
                if (parts.size >= MIN_CPU_FIELDS && parts[0] == "cpu") {
                    parts.drop(1).mapNotNull { it.toLongOrNull() }
                } else {
                    emptyList()
                }
            return if (values.size >= MIN_CPU_FIELDS - 1) {
                val total = values.sum()
                val idle = values[IDLE_FIELD_INDEX] + values.getOrElse(IOWAIT_FIELD_INDEX) { 0L }
                ProcStatTimes(total = total, idle = idle)
            } else {
                null
            }
        }

        fun computeCpuLoad(
            prev: ProcStatTimes,
            curr: ProcStatTimes,
        ): Double? {
            val totalDelta = curr.total - prev.total
            val idleDelta = curr.idle - prev.idle
            if (totalDelta <= 0L || idleDelta < 0L || idleDelta > totalDelta) return null
            return (totalDelta - idleDelta).toDouble() / totalDelta.toDouble()
        }
    }
}
