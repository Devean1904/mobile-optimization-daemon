package com.pbl.mobileopt.data.local

import android.database.sqlite.SQLiteDatabase

/**
 * Bounded chunked retention pruning (ADR-010: raw 30d default, intervals/findings/actions 365d).
 */
object RetentionManager {
    const val DEFAULT_RAW_RETENTION_DAYS = 30
    const val LONG_RETENTION_DAYS = 365L
    private const val MILLIS_PER_DAY = 86_400_000L
    private const val PRUNE_CHUNK_SIZE = 500

    fun pruneExpired(
        db: SQLiteDatabase,
        nowEpochMillis: Long,
        rawRetentionDays: Int = DEFAULT_RAW_RETENTION_DAYS,
    ): Int {
        val rawCutoff = nowEpochMillis - rawRetentionDays.toLong() * MILLIS_PER_DAY
        val longCutoff = nowEpochMillis - LONG_RETENTION_DAYS * MILLIS_PER_DAY
        var deleted = 0
        deleted += deleteChunked(db, "metric_sample", "observed_at", rawCutoff)
        deleted += deleteChunked(db, "drain_interval", "start_at", longCutoff)
        deleted += deleteChunked(db, "diagnostic_finding", "created_at", longCutoff)
        deleted += deleteChunked(db, "action_record", "executed_at", longCutoff)
        return deleted
    }

    private fun deleteChunked(
        db: SQLiteDatabase,
        table: String,
        column: String,
        cutoff: Long,
    ): Int {
        var total = 0
        while (true) {
            db.beginTransaction()
            val count =
                try {
                    val deletedNow =
                        db.delete(
                            table,
                            "rowid IN (SELECT rowid FROM $table WHERE $column < ? LIMIT $PRUNE_CHUNK_SIZE)",
                            arrayOf(cutoff.toString()),
                        )
                    db.setTransactionSuccessful()
                    deletedNow
                } finally {
                    db.endTransaction()
                }
            total += count
            if (count < PRUNE_CHUNK_SIZE) break
        }
        return total
    }
}
