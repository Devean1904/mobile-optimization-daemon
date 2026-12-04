package com.pbl.mobileopt.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteFullException
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.DrainInterval
import com.pbl.mobileopt.core.model.IntervalQuality
import com.pbl.mobileopt.core.model.MetricSample

data class ActionRecordEntry(
    val id: String,
    val actionId: String,
    val riskLevel: String,
    val deployment: String,
    val approvedBy: String,
    val precondition: String,
    val result: String,
    val preMeasure: String?,
    val postMeasure: String?,
    val rolledBack: Boolean,
    val executedAt: Long,
)

/**
 * Transactional local store backed by [MobileOptDatabaseHelper] (docs/04 §7-9).
 * Handles batched writes, retention pruning (ADR-010), "Delete all data", and export previews.
 */
class LocalTelemetryStore(
    private val context: Context,
    private val dbHelper: MobileOptDatabaseHelper = MobileOptDatabaseHelper(context),
) {
    val buffer = BatchedSampleBuffer()

    fun enqueueAndMaybeFlush(
        samples: List<MetricSample>,
        nowElapsedMs: Long,
        forceFlush: Boolean = false,
    ) {
        samples.forEach { buffer.enqueue(it) }
        if (forceFlush || buffer.shouldFlush(nowElapsedMs)) {
            flushNow(nowElapsedMs)
        }
    }

    fun flushNow(nowElapsedMs: Long) {
        val batch = buffer.drainForFlush(nowElapsedMs)
        if (batch.isEmpty()) return
        try {
            insertSamplesTransactional(batch)
            buffer.clearStorageExhausted()
        } catch (_: SQLiteFullException) {
            buffer.onStorageFull(batch)
        }
    }

    fun insertSamplesTransactional(samples: List<MetricSample>) {
        if (samples.isEmpty()) return
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            for (sample in samples) {
                db.insertOrThrow("metric_sample", null, sampleToContentValues(sample))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun querySamples(
        metricId: String,
        sinceEpochMillis: Long,
        limit: Int = DEFAULT_QUERY_LIMIT,
    ): List<MetricSample> {
        val db = dbHelper.readableDatabase
        val cursor =
            db.rawQuery(
                """
                SELECT metric_id, value, unit, observed_at, elapsed_realtime, source, status,
                       quality_note, confidence, profile_id
                FROM metric_sample
                WHERE metric_id = ? AND observed_at >= ?
                ORDER BY observed_at ASC
                LIMIT ?
                """.trimIndent(),
                arrayOf(metricId, sinceEpochMillis.toString(), limit.toString()),
            )
        return cursor.use { c ->
            val list = mutableListOf<MetricSample>()
            while (c.moveToNext()) {
                list += cursorToSample(c)
            }
            list
        }
    }

    fun queryDrainIntervals(sinceEpochMillis: Long): List<DrainInterval> {
        val db = dbHelper.readableDatabase
        val cursor =
            db.rawQuery(
                """
                SELECT start_at, end_at, elapsed_millis, start_battery_pct, end_battery_pct,
                       rate_pp_per_hour, charging_observed, missing_samples, quality, quality_notes
                FROM drain_interval
                WHERE start_at >= ?
                ORDER BY start_at DESC
                """.trimIndent(),
                arrayOf(sinceEpochMillis.toString()),
            )
        return cursor.use { c ->
            val list = mutableListOf<DrainInterval>()
            while (c.moveToNext()) {
                list += cursorToInterval(c)
            }
            list
        }
    }

    fun insertActionRecord(entry: ActionRecordEntry) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cv =
                ContentValues().apply {
                    put("id", entry.id)
                    put("action_id", entry.actionId)
                    put("risk_level", entry.riskLevel)
                    put("deployment", entry.deployment)
                    put("approved_by", entry.approvedBy)
                    put("precondition", entry.precondition)
                    put("result", entry.result)
                    if (entry.preMeasure != null) put("pre_measure", entry.preMeasure) else putNull("pre_measure")
                    if (entry.postMeasure != null) put("post_measure", entry.postMeasure) else putNull("post_measure")
                    put("rolled_back", if (entry.rolledBack) 1 else 0)
                    put("executed_at", entry.executedAt)
                }
            db.insertWithOnConflict("action_record", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun pruneExpired(
        nowEpochMillis: Long,
        rawRetentionDays: Int = DEFAULT_RAW_RETENTION_DAYS,
    ): Int = RetentionManager.pruneExpired(dbHelper.writableDatabase, nowEpochMillis, rawRetentionDays)

    fun deleteAllData() {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            MobileOptDatabaseHelper.TABLE_NAMES.forEach { table ->
                db.delete(table, null, null)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun buildExportPreview(): String {
        val db = dbHelper.readableDatabase
        val counts =
            MobileOptDatabaseHelper.TABLE_NAMES.associateWith { table ->
                db.rawQuery("SELECT COUNT(*) FROM $table", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
            }
        val sizeKb =
            context.getDatabasePath(MobileOptDatabaseHelper.DATABASE_NAME).length() / BYTES_PER_KIB
        return buildString {
            appendLine("Mobile Optimization Daemon — Local Export Preview")
            appendLine("Database size: $sizeKb KB (budget: <= 5120 KB / 30 days)")
            appendLine("Included tables (other-app package lists excluded by default):")
            counts.forEach { (table, count) ->
                appendLine("- $table: $count rows")
            }
        }
    }

    companion object {
        const val DEFAULT_RAW_RETENTION_DAYS = RetentionManager.DEFAULT_RAW_RETENTION_DAYS
        private const val DEFAULT_QUERY_LIMIT = 500
        private const val BYTES_PER_KIB = 1024L
    }
}

private const val COL_SAMPLE_METRIC_ID = 0
private const val COL_SAMPLE_VALUE = 1
private const val COL_SAMPLE_UNIT = 2
private const val COL_SAMPLE_OBSERVED_AT = 3
private const val COL_SAMPLE_ELAPSED = 4
private const val COL_SAMPLE_SOURCE = 5
private const val COL_SAMPLE_STATUS = 6
private const val COL_SAMPLE_NOTE = 7
private const val COL_SAMPLE_CONFIDENCE = 8
private const val COL_SAMPLE_PROFILE = 9

private const val COL_INT_START = 0
private const val COL_INT_END = 1
private const val COL_INT_ELAPSED = 2
private const val COL_INT_START_PCT = 3
private const val COL_INT_END_PCT = 4
private const val COL_INT_RATE = 5
private const val COL_INT_CHARGING = 6
private const val COL_INT_MISSING = 7
private const val COL_INT_QUALITY = 8
private const val COL_INT_NOTES = 9

private fun sampleToContentValues(sample: MetricSample): ContentValues =
    ContentValues().apply {
        put("metric_id", sample.metricId)
        if (sample.value != null) put("value", sample.value) else putNull("value")
        put("unit", sample.unit)
        put("observed_at", sample.observedAtEpochMillis)
        if (sample.elapsedRealtimeMillis != null) {
            put("elapsed_realtime", sample.elapsedRealtimeMillis)
        } else {
            putNull("elapsed_realtime")
        }
        put("source", sample.source)
        put("status", sample.status.name)
        if (sample.qualityNote != null) {
            put("quality_note", sample.qualityNote)
        } else {
            putNull("quality_note")
        }
        if (sample.confidence != null) put("confidence", sample.confidence) else putNull("confidence")
        put("profile_id", sample.profileId)
    }

private fun cursorToSample(c: Cursor): MetricSample {
    val status =
        runCatching { AvailabilityStatus.valueOf(c.getString(COL_SAMPLE_STATUS)) }
            .getOrDefault(AvailabilityStatus.INVALID)
    return MetricSample(
        metricId = c.getString(COL_SAMPLE_METRIC_ID),
        value = if (c.isNull(COL_SAMPLE_VALUE)) null else c.getDouble(COL_SAMPLE_VALUE),
        unit = c.getString(COL_SAMPLE_UNIT),
        observedAtEpochMillis = c.getLong(COL_SAMPLE_OBSERVED_AT),
        elapsedRealtimeMillis = if (c.isNull(COL_SAMPLE_ELAPSED)) null else c.getLong(COL_SAMPLE_ELAPSED),
        source = c.getString(COL_SAMPLE_SOURCE),
        status = status,
        qualityNote = if (c.isNull(COL_SAMPLE_NOTE)) null else c.getString(COL_SAMPLE_NOTE),
        confidence = if (c.isNull(COL_SAMPLE_CONFIDENCE)) null else c.getFloat(COL_SAMPLE_CONFIDENCE),
        profileId = c.getString(COL_SAMPLE_PROFILE),
    )
}

private fun cursorToInterval(c: Cursor): DrainInterval {
    val quality =
        runCatching { IntervalQuality.valueOf(c.getString(COL_INT_QUALITY)) }
            .getOrDefault(IntervalQuality.INVALID)
    val notesRaw = c.getString(COL_INT_NOTES)
    return DrainInterval(
        startAtEpochMillis = c.getLong(COL_INT_START),
        endAtEpochMillis = c.getLong(COL_INT_END),
        elapsedMillis = c.getLong(COL_INT_ELAPSED),
        startBatteryPercent = if (c.isNull(COL_INT_START_PCT)) null else c.getInt(COL_INT_START_PCT),
        endBatteryPercent = if (c.isNull(COL_INT_END_PCT)) null else c.getInt(COL_INT_END_PCT),
        ratePpPerHour = if (c.isNull(COL_INT_RATE)) null else c.getDouble(COL_INT_RATE),
        chargingObserved = if (c.isNull(COL_INT_CHARGING)) null else c.getInt(COL_INT_CHARGING) == 1,
        missingSamples = c.getInt(COL_INT_MISSING),
        quality = quality,
        qualityNotes = if (notesRaw.isBlank()) emptyList() else notesRaw.split("\n"),
    )
}
