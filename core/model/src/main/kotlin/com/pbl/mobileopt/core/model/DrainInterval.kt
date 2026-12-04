package com.pbl.mobileopt.core.model

/**
 * Screen-off battery-level interval (docs/04 §6).
 * Reports approximate percentage points per hour; never equates % directly to watt-hours.
 */
data class DrainInterval(
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long,
    val startBatteryPercent: Int?,
    val endBatteryPercent: Int?,
    val elapsedMillis: Long,
    val ratePpPerHour: Double?,
    val chargingObserved: Boolean?,
    val missingSamples: Int,
    val quality: IntervalQuality,
    val qualityNotes: List<String>,
)

/**
 * Aggregated screen-off drain summary over valid OK intervals >= 2 hours (docs/04 §6.1).
 */
data class DrainSummary(
    val medianPpPerHour: Double?,
    val minPpPerHour: Double?,
    val maxPpPerHour: Double?,
    val intervalCount: Int,
    val disclaimer: String = DISCLAIMER,
) {
    companion object {
        const val DISCLAIMER = "Approximate percentage points per hour, not watt-hours"
    }
}
