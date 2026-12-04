package com.pbl.mobileopt.data.local

import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample

/**
 * Pure-Kotlin batching buffer for telemetry writes (docs/04 §8, budget B5).
 * Flushes at most once per [flushIntervalMs] (60 s), on lifecycle stop, or before reports.
 * On storage exhaustion, drops lowest-priority samples first without crashing.
 */
class BatchedSampleBuffer(
    private val flushIntervalMs: Long = DEFAULT_FLUSH_INTERVAL_MS,
    private val maxBufferSize: Int = DEFAULT_MAX_BUFFER_SIZE,
) {
    private val buffer = ArrayList<MetricSample>()
    private var lastFlushAtMs: Long = 0L

    var storageExhausted: Boolean = false
        private set

    var writeBatchCount: Int = 0
        private set

    fun enqueue(sample: MetricSample) {
        if (buffer.size >= maxBufferSize) {
            dropLowestPriorityOne()
        }
        buffer.add(sample)
    }

    fun shouldFlush(nowElapsedMs: Long): Boolean =
        buffer.isNotEmpty() && (lastFlushAtMs == 0L || nowElapsedMs - lastFlushAtMs >= flushIntervalMs)

    fun drainForFlush(nowElapsedMs: Long): List<MetricSample> {
        if (buffer.isEmpty()) return emptyList()
        val batch = buffer.toList()
        buffer.clear()
        lastFlushAtMs = nowElapsedMs
        writeBatchCount += 1
        return batch
    }

    fun onStorageFull(failedBatch: List<MetricSample>) {
        storageExhausted = true
        // Keep only high-priority battery & thermal samples if space is exhausted.
        val kept = failedBatch.filter { priorityOf(it.metricId) >= PRIORITY_HIGH }
        buffer.addAll(0, kept.take(maxBufferSize / 2))
    }

    fun clearStorageExhausted() {
        storageExhausted = false
    }

    fun pendingCount(): Int = buffer.size

    private fun dropLowestPriorityOne() {
        val idx =
            buffer.indices.minByOrNull { i -> priorityOf(buffer[i].metricId) } ?: 0
        buffer.removeAt(idx)
    }

    companion object {
        const val DEFAULT_FLUSH_INTERVAL_MS = 60_000L
        const val DEFAULT_MAX_BUFFER_SIZE = 200
        private const val PRIORITY_LOW = 1
        private const val PRIORITY_MEDIUM = 2
        private const val PRIORITY_HIGH = 3

        fun priorityOf(metricId: String): Int =
            when (metricId) {
                MetricIds.BATTERY_LEVEL,
                MetricIds.BATTERY_CHARGING,
                MetricIds.THERMAL_STATUS,
                -> PRIORITY_HIGH

                MetricIds.MEMORY_AVAILABLE_BYTES,
                MetricIds.MEMORY_TOTAL_BYTES,
                -> PRIORITY_MEDIUM

                else -> PRIORITY_LOW
            }
    }
}
