package com.pbl.mobileopt.data.android.collector

import android.app.ActivityManager
import android.content.Context
import android.net.TrafficStats
import android.os.Process
import android.os.SystemClock
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import java.io.File

/**
 * Own-process self-overhead hooks for budgets B1 (CPU), B3/B4 (PSS), B7 (network) (docs/06 §4-5).
 */
class SelfMetricsReader(
    private val context: Context,
) {
    fun readSelfSamples(): List<MetricSample> {
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        return listOf(
            readSelfCpu(now, elapsed),
            readSelfPss(now, elapsed),
            readSelfNetwork(now, elapsed),
        )
    }

    private fun readSelfCpu(
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val line =
            try {
                File("/proc/self/stat").readText()
            } catch (_: Exception) {
                null
            }
        val jiffies = line?.let(::parseProcSelfStatJiffies)
        return MetricSample(
            metricId = MetricIds.SELF_CPU_JIFFIES,
            value = jiffies?.toDouble(),
            unit = "jiffies",
            observedAtEpochMillis = now,
            elapsedRealtimeMillis = elapsed,
            source = SOURCE_ID,
            status = if (jiffies != null) AvailabilityStatus.AVAILABLE else AvailabilityStatus.UNSUPPORTED,
            qualityNote = if (jiffies != null) "utime+stime from /proc/self/stat" else "/proc/self/stat unreadable",
        )
    }

    private fun readSelfPss(
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pssKb =
            try {
                am?.getProcessMemoryInfo(intArrayOf(Process.myPid()))?.firstOrNull()?.totalPss
            } catch (_: Exception) {
                null
            }
        return MetricSample(
            metricId = MetricIds.SELF_PSS_KB,
            value = pssKb?.toDouble(),
            unit = "KB",
            observedAtEpochMillis = now,
            elapsedRealtimeMillis = elapsed,
            source = SOURCE_ID,
            status = if (pssKb != null) AvailabilityStatus.AVAILABLE else AvailabilityStatus.UNSUPPORTED,
        )
    }

    private fun readSelfNetwork(
        now: Long,
        elapsed: Long,
    ): MetricSample {
        val uid = Process.myUid()
        val tx = TrafficStats.getUidTxBytes(uid)
        val rx = TrafficStats.getUidRxBytes(uid)
        val total = if (isSupportedBytes(tx) && isSupportedBytes(rx)) (tx + rx).toDouble() else null
        return MetricSample(
            metricId = MetricIds.SELF_NETWORK_BYTES,
            value = total,
            unit = "bytes",
            observedAtEpochMillis = now,
            elapsedRealtimeMillis = elapsed,
            source = SOURCE_ID,
            status = if (total != null) AvailabilityStatus.AVAILABLE else AvailabilityStatus.UNSUPPORTED,
            qualityNote = "TrafficStats UID tx+rx",
        )
    }

    private fun isSupportedBytes(bytes: Long): Boolean = bytes != TrafficStats.UNSUPPORTED.toLong() && bytes >= 0L

    companion object {
        const val SOURCE_ID = "android.self_metrics"
        private const val UTIME_INDEX_AFTER_COMM = 11
        private const val STIME_INDEX_AFTER_COMM = 12

        /**
         * Parses utime + stime (fields 14 & 15 in /proc/self/stat) safely even if comm contains spaces.
         */
        fun parseProcSelfStatJiffies(statLine: String): Long? {
            val closeParen = statLine.lastIndexOf(')')
            val fieldsAfterComm =
                if (closeParen >= 0 && closeParen + 2 < statLine.length) {
                    statLine.substring(closeParen + 2).trim().split(Regex("\\s+"))
                } else {
                    emptyList()
                }
            val utime = fieldsAfterComm.getOrNull(UTIME_INDEX_AFTER_COMM)?.toLongOrNull()
            val stime = fieldsAfterComm.getOrNull(STIME_INDEX_AFTER_COMM)?.toLongOrNull()
            return if (utime != null && stime != null) utime + stime else null
        }
    }
}
