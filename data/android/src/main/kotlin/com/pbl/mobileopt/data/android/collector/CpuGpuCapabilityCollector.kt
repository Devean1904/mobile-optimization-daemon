package com.pbl.mobileopt.data.android.collector

import android.os.SystemClock
import com.pbl.mobileopt.core.domain.MetricValidator
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.Capability
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import com.pbl.mobileopt.core.model.TelemetryCollector
import kotlinx.coroutines.delay
import java.io.File

/**
 * Capability-gated optional CPU/GPU collector (docs/02 §6.1, docs/03).
 *
 * CPU: `/proc/stat` busy/idle delta across refreshes (`ESTIMATED`), falling back to a
 * `/proc/loadavg` proxy when `/proc/stat` is blocked by OS/SELinux.
 * GPU: best-effort vendor sysfs counters (Adreno `gpubusy` delta, devfreq clock ratio),
 * otherwise `UNSUPPORTED`. A missing reading is always `value = null` + status, never 0 (B12),
 * and a sample is never published as `ESTIMATED`/`AVAILABLE` with a null value, which
 * validation would coerce to `INVALID`.
 *
 * The first pass captures counter baselines inside a bounded warm-up window so the very
 * first dashboard reading is a real delta instead of a null first sample.
 */
class CpuGpuCapabilityCollector : TelemetryCollector {
    override val collectorId: String = SOURCE_ID

    private var lastCpuSnapshot: ProcStatTimes? = null
    private var lastGpuSnapshot: GpuBusyTimes? = null
    private var baselineCaptured = false

    override suspend fun collect(request: CollectionRequest): List<MetricSample> {
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val wanted = request.metricIds
        val wantsCpu = wanted.isEmpty() || MetricIds.CPU_SYSTEM_LOAD in wanted
        val wantsGpu = wanted.isEmpty() || MetricIds.GPU_UTILIZATION in wanted
        val samples = mutableListOf<MetricSample>()

        if ((wantsCpu || wantsGpu) && !baselineCaptured) {
            baselineCaptured = true
            val cpuBaseline = readFirstLine(PROC_STAT_PATH)?.let(::parseProcStatLine)
            if (cpuBaseline != null) lastCpuSnapshot = cpuBaseline
            val gpuBaseline = readGpuBusyCounters()
            if (gpuBaseline != null) lastGpuSnapshot = gpuBaseline
            if (cpuBaseline != null || gpuBaseline != null) {
                // Bounded warm-up window so the first dashboard reading is a real delta instead
                // of a null first sample that validation would coerce to INVALID.
                delay(WARMUP_SAMPLE_WINDOW_MS)
            }
        }
        if (wantsCpu) samples += readSystemCpu(now, elapsed)
        if (wantsGpu) samples += readGpuUtilization(now, elapsed)
        return samples.map { MetricValidator.validate(it, now) }
    }

    override suspend fun getCapabilities(): List<Capability> {
        val cpuCapability =
            when {
                readFirstLine(PROC_STAT_PATH) != null ->
                    Capability(MetricIds.CPU_SYSTEM_LOAD, AvailabilityStatus.ESTIMATED, "/proc/stat readable")
                readLoadAverageRatio() != null ->
                    Capability(
                        MetricIds.CPU_SYSTEM_LOAD,
                        AvailabilityStatus.ESTIMATED,
                        "/proc/loadavg readable (load-average proxy)",
                    )
                else ->
                    Capability(
                        MetricIds.CPU_SYSTEM_LOAD,
                        AvailabilityStatus.UNSUPPORTED,
                        "/proc/stat and /proc/loadavg restricted by OS/SELinux",
                    )
            }
        val gpuCapability =
            when {
                readGpuBusyCounters() != null ->
                    Capability(
                        MetricIds.GPU_UTILIZATION,
                        AvailabilityStatus.ESTIMATED,
                        "Vendor GPU busy counter exposed (best effort)",
                    )
                gpuClockPaths() != null ->
                    Capability(
                        MetricIds.GPU_UTILIZATION,
                        AvailabilityStatus.ESTIMATED,
                        "Vendor GPU devfreq clock exposed (best effort)",
                    )
                else ->
                    Capability(
                        MetricIds.GPU_UTILIZATION,
                        AvailabilityStatus.UNSUPPORTED,
                        "No public GPU interface in standard mode",
                    )
            }
        return listOf(cpuCapability, gpuCapability)
    }

    private fun readSystemCpu(
        now: Long,
        elapsed: Long,
    ): MetricSample = toSample(MetricIds.CPU_SYSTEM_LOAD, "ratio", computeCpuReading(), now, elapsed)

    private fun readGpuUtilization(
        now: Long,
        elapsed: Long,
    ): MetricSample = toSample(MetricIds.GPU_UTILIZATION, "%", computeGpuReading(), now, elapsed)

    private fun computeCpuReading(): MetricReading {
        val current = readFirstLine(PROC_STAT_PATH)?.let(::parseProcStatLine)
        val previous = lastCpuSnapshot
        if (current != null) lastCpuSnapshot = current
        val deltaLoad =
            if (previous != null && current != null) computeCpuLoad(previous, current) else null
        val loadAverage = if (deltaLoad == null) readLoadAverageRatio() else null
        return when {
            deltaLoad != null ->
                MetricReading(
                    value = deltaLoad,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.ESTIMATED,
                    qualityNote = "/proc/stat delta over the refresh interval",
                )

            loadAverage != null ->
                MetricReading(
                    value = loadAverage,
                    source = LOAD_AVERAGE_SOURCE_ID,
                    status = AvailabilityStatus.ESTIMATED,
                    qualityNote = "/proc/loadavg 1-minute load / cores (proxy)",
                )

            current == null ->
                MetricReading(
                    value = null,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.UNSUPPORTED,
                    qualityNote = "/proc/stat and /proc/loadavg restricted by OS/SELinux",
                )

            else ->
                MetricReading(
                    value = null,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.INVALID,
                    qualityNote = "/proc/stat delta could not be computed",
                )
        }
    }

    private fun computeGpuReading(): MetricReading {
        val current = readGpuBusyCounters()
        val previous = lastGpuSnapshot
        if (current != null) lastGpuSnapshot = current
        val busyRatio =
            if (previous != null && current != null) computeGpuBusyRatio(previous, current) else null
        val clockRatio = if (busyRatio == null) readGpuClockRatio() else null
        return when {
            busyRatio != null ->
                MetricReading(
                    value = busyRatio,
                    source = GPU_BUSY_SOURCE_ID,
                    status = AvailabilityStatus.ESTIMATED,
                    qualityNote = "Adreno gpubusy counter delta over the refresh interval",
                )

            clockRatio != null ->
                MetricReading(
                    value = clockRatio,
                    source = GPU_CLOCK_SOURCE_ID,
                    status = AvailabilityStatus.ESTIMATED,
                    qualityNote = "GPU devfreq clock ratio cur/max (proxy)",
                )

            current == null ->
                MetricReading(
                    value = null,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.UNSUPPORTED,
                    qualityNote = "No vendor GPU sysfs counter exposed in standard mode",
                )

            else ->
                MetricReading(
                    value = null,
                    source = SOURCE_ID,
                    status = AvailabilityStatus.UNSUPPORTED,
                    qualityNote = "GPU counter baseline pending; next refresh computes the delta",
                )
        }
    }

    private fun readLoadAverageRatio(): Double? {
        val load1 = readFirstLine(LOAD_AVERAGE_PATH)?.let(::parseLoadAverage) ?: return null
        return computeLoadAverageRatio(load1, Runtime.getRuntime().availableProcessors())
    }

    private fun readGpuBusyCounters(): GpuBusyTimes? = readFirstLine(GPU_BUSY_PATH)?.let(::parseGpuBusyCounters)

    private fun readGpuClockRatio(): Double? {
        val paths = gpuClockPaths()
        val current = paths?.first?.let(::readFirstLine)?.let(::parseFrequencyKhz)
        val maximum = paths?.second?.let(::readFirstLine)?.let(::parseFrequencyKhz)
        return if (current != null && maximum != null) computeClockRatioPercent(current, maximum) else null
    }

    private fun gpuClockPaths(): Pair<String, String>? {
        val devfreqPair =
            File(DEVFREQ_DIR)
                .listFiles()
                ?.firstOrNull { entry ->
                    entry.name.contains(GPU_NAME_TOKEN, true) || entry.name.contains(MALI_NAME_TOKEN, true)
                }
                ?.let { dir -> File(dir, DEVFREQ_CUR_FREQ).path to File(dir, DEVFREQ_MAX_FREQ).path }
        val candidates = listOf(KGSL_CUR_FREQ to KGSL_MAX_FREQ, devfreqPair)
        return candidates
            .filterNotNull()
            .firstOrNull { (cur, max) -> File(cur).canRead() && File(max).canRead() }
    }

    data class ProcStatTimes(
        val total: Long,
        val idle: Long,
    )

    data class GpuBusyTimes(
        val busy: Long,
        val total: Long,
    )

    companion object {
        const val SOURCE_ID = "android.proc_stat_optional"
        const val LOAD_AVERAGE_SOURCE_ID = "android.proc_loadavg"
        const val GPU_BUSY_SOURCE_ID = "android.gpu_sysfs_gpubusy"
        const val GPU_CLOCK_SOURCE_ID = "android.gpu_devfreq_clock"

        private const val PROC_STAT_PATH = "/proc/stat"
        private const val LOAD_AVERAGE_PATH = "/proc/loadavg"
        private const val GPU_BUSY_PATH = "/sys/class/kgsl/kgsl-3d0/gpubusy"
        private const val KGSL_CUR_FREQ = "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq"
        private const val KGSL_MAX_FREQ = "/sys/class/kgsl/kgsl-3d0/devfreq/max_freq"
        private const val DEVFREQ_DIR = "/sys/class/devfreq"
        private const val DEVFREQ_CUR_FREQ = "cur_freq"
        private const val DEVFREQ_MAX_FREQ = "max_freq"
        private const val GPU_NAME_TOKEN = "gpu"
        private const val MALI_NAME_TOKEN = "mali"
        private const val WARMUP_SAMPLE_WINDOW_MS = 250L
        private const val MIN_CPU_FIELDS = 5
        private const val IDLE_FIELD_INDEX = 3
        private const val IOWAIT_FIELD_INDEX = 4
        private const val LOAD_FIELD_INDEX = 0
        private const val GPU_BUSY_FIELD_INDEX = 0
        private const val GPU_TOTAL_FIELD_INDEX = 1
        private const val PERCENT_SCALE = 100.0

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

        /** First field of `/proc/loadavg` ("0.52 0.58 0.59 2/1234 5678"). */
        fun parseLoadAverage(line: String): Double? =
            line.trim().split(Regex("\\s+")).getOrNull(LOAD_FIELD_INDEX)?.toDoubleOrNull()

        /** Load-1 average normalised to one core and clamped to a busy fraction. */
        fun computeLoadAverageRatio(
            load1: Double,
            cores: Int,
        ): Double? {
            if (!load1.isFinite() || load1 < 0.0 || cores <= 0) return null
            return (load1 / cores).coerceIn(0.0, 1.0)
        }

        /** Adreno `gpubusy` line: two cumulative counters in microseconds. */
        fun parseGpuBusyCounters(line: String): GpuBusyTimes? {
            val parts = line.trim().split(Regex("\\s+"))
            val busy = parts.getOrNull(GPU_BUSY_FIELD_INDEX)?.toLongOrNull()
            val total = parts.getOrNull(GPU_TOTAL_FIELD_INDEX)?.toLongOrNull()
            val counters = if (busy != null && total != null) GpuBusyTimes(busy, total) else null
            return counters?.takeIf { it.busy >= 0L && it.total > 0L }
        }

        /** Busy percentage over the interval between two `gpubusy` snapshots. */
        fun computeGpuBusyRatio(
            prev: GpuBusyTimes,
            curr: GpuBusyTimes,
        ): Double? {
            val busyDelta = curr.busy - prev.busy
            val totalDelta = curr.total - prev.total
            if (totalDelta <= 0L || busyDelta < 0L || busyDelta > totalDelta) return null
            return busyDelta.toDouble() / totalDelta.toDouble() * PERCENT_SCALE
        }

        fun parseFrequencyKhz(line: String): Long? = line.trim().toLongOrNull()?.takeIf { it > 0L }

        /** Clock ratio in percent; a proxy for demand, never a busy counter. */
        fun computeClockRatioPercent(
            currentKhz: Long,
            maximumKhz: Long,
        ): Double? {
            if (maximumKhz <= 0L) return null
            return (currentKhz.toDouble() / maximumKhz.toDouble() * PERCENT_SCALE).coerceIn(0.0, PERCENT_SCALE)
        }
    }
}

/** Resolved reading for one metric: value plus the honest status that must accompany it. */
private data class MetricReading(
    val value: Double?,
    val source: String,
    val status: AvailabilityStatus,
    val qualityNote: String,
)

private fun toSample(
    metricId: String,
    unit: String,
    reading: MetricReading,
    now: Long,
    elapsed: Long,
): MetricSample =
    MetricSample(
        metricId = metricId,
        value = reading.value,
        unit = unit,
        observedAtEpochMillis = now,
        elapsedRealtimeMillis = elapsed,
        source = reading.source,
        status = reading.status,
        qualityNote = reading.qualityNote,
    )

private fun readFirstLine(path: String): String? =
    try {
        val file = File(path)
        if (file.canRead()) {
            file.bufferedReader().use { it.readLine() }
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
