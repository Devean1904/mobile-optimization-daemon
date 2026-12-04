package com.pbl.mobileopt.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local SQLite persistence implementing the exact version 1 DDL from docs/04 §8.
 * WAL mode + foreign keys enabled; zero third-party database SDKs (ADR-020).
 */
class MobileOptDatabaseHelper(
    context: Context,
    dbName: String = DATABASE_NAME,
) : SQLiteOpenHelper(context, dbName, null, DATABASE_VERSION) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        CREATE_STATEMENTS.forEach { sql -> db.execSQL(sql) }
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) {
        // Version 1 baseline; future schema bumps add explicit ALTER/migration steps here.
    }

    companion object {
        const val DATABASE_NAME = "mobile_opt.db"
        const val DATABASE_VERSION = 1

        val TABLE_NAMES =
            listOf(
                "metric_sample",
                "drain_interval",
                "diagnostic_finding",
                "action_record",
            )

        val CREATE_STATEMENTS =
            listOf(
                """
                CREATE TABLE metric_sample (
                  id               INTEGER PRIMARY KEY AUTOINCREMENT,
                  metric_id        TEXT    NOT NULL,
                  value            REAL,
                  unit             TEXT    NOT NULL,
                  observed_at      INTEGER NOT NULL,
                  elapsed_realtime INTEGER,
                  source           TEXT    NOT NULL,
                  status           TEXT    NOT NULL,
                  quality_note     TEXT,
                  confidence       REAL,
                  profile_id       TEXT    NOT NULL
                )
                """.trimIndent(),
                "CREATE INDEX idx_metric_sample_time ON metric_sample(metric_id, observed_at)",
                "CREATE INDEX idx_metric_sample_clean ON metric_sample(observed_at)",
                """
                CREATE TABLE drain_interval (
                  id                INTEGER PRIMARY KEY AUTOINCREMENT,
                  start_at          INTEGER NOT NULL,
                  end_at            INTEGER NOT NULL,
                  elapsed_millis    INTEGER NOT NULL,
                  start_battery_pct INTEGER,
                  end_battery_pct   INTEGER,
                  rate_pp_per_hour  REAL,
                  charging_observed INTEGER,
                  missing_samples   INTEGER NOT NULL DEFAULT 0,
                  quality           TEXT    NOT NULL,
                  quality_notes     TEXT    NOT NULL DEFAULT ''
                )
                """.trimIndent(),
                "CREATE INDEX idx_drain_interval_time ON drain_interval(start_at)",
                """
                CREATE TABLE diagnostic_finding (
                  id            TEXT PRIMARY KEY,
                  title         TEXT NOT NULL,
                  summary       TEXT NOT NULL,
                  evidence_kind TEXT NOT NULL,
                  confidence    REAL,
                  evidence_ids  TEXT NOT NULL DEFAULT '',
                  alternatives  TEXT NOT NULL DEFAULT '',
                  action_ids    TEXT NOT NULL DEFAULT '',
                  created_at    INTEGER NOT NULL
                )
                """.trimIndent(),
                """
                CREATE TABLE action_record (
                  id           TEXT PRIMARY KEY,
                  action_id    TEXT NOT NULL,
                  risk_level   TEXT NOT NULL,
                  deployment   TEXT NOT NULL,
                  approved_by  TEXT NOT NULL,
                  precondition TEXT NOT NULL,
                  result       TEXT NOT NULL,
                  pre_measure  TEXT,
                  post_measure TEXT,
                  rolled_back  INTEGER NOT NULL DEFAULT 0,
                  executed_at  INTEGER NOT NULL
                )
                """.trimIndent(),
                "CREATE INDEX idx_action_record_time ON action_record(executed_at)",
            )
    }
}
