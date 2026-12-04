package com.pbl.mobileopt.core.model

/**
 * Reason for a bounded telemetry collection pass (docs/04 §3).
 */
enum class CollectionReason {
    VISIBLE_DASHBOARD,
    USER_DIAGNOSTIC,
    SUPPORTED_SYSTEM_EVENT,
    SCHEDULED_CHECKPOINT,
    TEST,
}

/**
 * Bounded collection request passed to [TelemetryCollector.collect].
 */
data class CollectionRequest(
    val metricIds: Set<String>,
    val reason: CollectionReason,
    val requestedAtEpochMillis: Long,
    val maxCollectionMillis: Long,
)

/**
 * Common interface for standard and future privileged telemetry adapters (docs/04 §3, ADR-001).
 */
interface TelemetryCollector {
    val collectorId: String

    suspend fun collect(request: CollectionRequest): List<MetricSample>

    suspend fun getCapabilities(): List<Capability>
}
