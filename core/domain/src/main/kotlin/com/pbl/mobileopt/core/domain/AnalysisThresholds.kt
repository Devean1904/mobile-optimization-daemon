package com.pbl.mobileopt.core.domain

/**
 * Normative thresholds, hysteresis bands, cooldowns, and backoff constants (docs/02 §6.1, ADR-014, ADR-023).
 * Re-tuned only via a new ADR after Phase 7 physical measurement.
 */
object AnalysisThresholds {
    // Memory pressure (ActivityManager.MemoryInfo)
    const val MEMORY_PRESSURE_ENTER_RATIO = 0.20
    const val MEMORY_PRESSURE_EXIT_RATIO = 0.25
    const val MEMORY_MIN_SAMPLES = 3
    const val MEMORY_MIN_SAMPLE_SPACING_MS = 90_000L
    const val MEMORY_SUSTAINED_MS = 300_000L // 5 min

    // Thermal stress (PowerManager thermal status, API 29+)
    const val THERMAL_STATUS_NONE = 0
    const val THERMAL_STATUS_MODERATE = 2
    const val THERMAL_SUSTAINED_MS = 180_000L // 3 min

    // Abnormal idle drain (screen-off, non-charging, OK quality, >= 2h)
    const val ABNORMAL_DRAIN_ENTER_PP_PER_HOUR = 4.0
    const val ABNORMAL_DRAIN_EXIT_PP_PER_HOUR = 3.0
    const val DRAIN_MIN_INTERVAL_MS = 7_200_000L // 2 h
    const val DRAIN_MIN_SAMPLES = 3

    // Optional system CPU load (/proc/stat)
    const val CPU_LOAD_ENTER = 0.85
    const val CPU_LOAD_EXIT = 0.70
    const val CPU_MIN_SAMPLES = 3
    const val CPU_MIN_SAMPLE_SPACING_MS = 60_000L
    const val CPU_SUSTAINED_MS = 300_000L // 5 min

    // Intervention cooldowns & rate limits
    const val ACTION_COOLDOWN_MS = 900_000L // 15 min
    const val MAX_INTERVENTIONS_PER_ACTION_PER_HOUR = 3
    const val MAX_AUTO_ACTIONS_PER_EPISODE = 1

    // Retry backoff (ADR-023): 1 min -> 5 min -> 15 min -> suspend
    val RETRY_BACKOFF_MS = longArrayOf(60_000L, 300_000L, 900_000L)
    const val MAX_TRANSIENT_FAILURES = 3

    // Adaptive sampling
    const val LOW_BATTERY_THRESHOLD_PCT = 15.0
    const val VISIBLE_NORMAL_INTERVAL_MS = 30_000L
    const val VISIBLE_BACKOFF_INTERVAL_MS = 120_000L
    const val CHECKPOINT_INTERVAL_MS = 6L * 3_600_000L // 6 h sparse checkpoint
    const val RETENTION_PRUNE_INTERVAL_MS = 24L * 3_600_000L // 24 h
}
