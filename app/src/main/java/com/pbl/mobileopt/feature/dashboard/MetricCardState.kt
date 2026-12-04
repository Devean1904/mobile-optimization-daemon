package com.pbl.mobileopt.feature.dashboard

import com.pbl.mobileopt.core.model.AvailabilityStatus

/**
 * UI representation of a single telemetry card (docs/03 status -> UI rendering table).
 * Never renders UNSUPPORTED, INVALID, PERMISSION_REQUIRED, or PRIVILEGED as "0".
 */
data class MetricCardState(
    val title: String,
    val value: String,
    val statusLabel: String,
    val status: AvailabilityStatus = AvailabilityStatus.UNSUPPORTED,
    val isEmpty: Boolean = true,
    val qualityNote: String? = null,
)
