package com.pbl.mobileopt.core.model

/**
 * Single validated or status-tagged telemetry reading (docs/04 §1).
 * [value] is null when unavailable; never substitute 0.
 */
data class MetricSample(
    val metricId: String,
    val value: Double?,
    val unit: String,
    val observedAtEpochMillis: Long,
    val elapsedRealtimeMillis: Long?,
    val source: String,
    val status: AvailabilityStatus,
    val qualityNote: String? = null,
    val confidence: Float? = null,
    val profileId: String = DEFAULT_PROFILE_ID,
) {
    companion object {
        const val DEFAULT_PROFILE_ID = "standard-default"
    }
}
