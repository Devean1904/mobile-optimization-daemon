package com.pbl.mobileopt.data.android.scheduler

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import com.pbl.mobileopt.core.domain.AnalysisThresholds
import com.pbl.mobileopt.core.model.CollectionReason
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.data.android.collector.BatteryTelemetryCollector
import com.pbl.mobileopt.data.android.collector.MemoryTelemetryCollector
import com.pbl.mobileopt.data.local.LocalTelemetryStore
import java.util.concurrent.Executors
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/**
 * Sparse deferrable checkpoint job (docs/02 §5, FR-03).
 * Uses Android JobScheduler with no permanent wake lock and no restart loop.
 * Also runs bounded retention pruning at most once per 24 h (ADR-010).
 */
class CheckpointJobService : JobService() {
    private val executor = Executors.newSingleThreadExecutor()

    override fun onStartJob(params: JobParameters?): Boolean {
        executor.execute {
            try {
                runSuspend {
                    val now = System.currentTimeMillis()
                    val request =
                        CollectionRequest(
                            metricIds =
                                setOf(
                                    MetricIds.BATTERY_LEVEL,
                                    MetricIds.BATTERY_CHARGING,
                                    MetricIds.MEMORY_AVAILABLE_BYTES,
                                ),
                            reason = CollectionReason.SCHEDULED_CHECKPOINT,
                            requestedAtEpochMillis = now,
                            maxCollectionMillis = MAX_JOB_COLLECTION_MS,
                        )
                    val samples =
                        BatteryTelemetryCollector(applicationContext).collect(request) +
                            MemoryTelemetryCollector(applicationContext).collect(request)

                    val store = LocalTelemetryStore(applicationContext)
                    store.enqueueAndMaybeFlush(samples, SystemClock.elapsedRealtime(), forceFlush = true)

                    val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val lastPrune = prefs.getLong(KEY_LAST_PRUNE_MS, 0L)
                    if (now - lastPrune >= AnalysisThresholds.RETENTION_PRUNE_INTERVAL_MS) {
                        val retentionDays =
                            prefs.getInt(KEY_RETENTION_DAYS, LocalTelemetryStore.DEFAULT_RAW_RETENTION_DAYS)
                        store.pruneExpired(now, retentionDays)
                        prefs.edit().putLong(KEY_LAST_PRUNE_MS, now).apply()
                    }
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        executor.shutdownNow()
        return false
    }

    private fun runSuspend(block: suspend () -> Unit) {
        var error: Throwable? = null
        block.startCoroutine(
            object : Continuation<Unit> {
                override val context = EmptyCoroutineContext

                override fun resumeWith(result: Result<Unit>) {
                    error = result.exceptionOrNull()
                }
            },
        )
        error?.let { throw it }
    }

    companion object {
        const val JOB_ID = 4001
        const val PREFS_NAME = "mobile_opt_prefs"
        const val KEY_LAST_PRUNE_MS = "last_prune_epoch_ms"
        const val KEY_RETENTION_DAYS = "raw_retention_days"
        private const val MAX_JOB_COLLECTION_MS = 2_000L

        fun scheduleSparseCheckpoint(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val component = ComponentName(context, CheckpointJobService::class.java)
            val info =
                JobInfo
                    .Builder(JOB_ID, component)
                    .setPeriodic(AnalysisThresholds.CHECKPOINT_INTERVAL_MS)
                    .setRequiresBatteryNotLow(true)
                    .build()
            scheduler.schedule(info)
        }
    }
}
