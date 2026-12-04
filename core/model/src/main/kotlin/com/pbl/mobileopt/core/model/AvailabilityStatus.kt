package com.pbl.mobileopt.core.model

/**
 * Normative seven-state availability classification (docs/03, docs/04 §1).
 * Never collapse subsets or add new statuses; missing data is null + status, never 0.
 */
enum class AvailabilityStatus {
    AVAILABLE,
    ESTIMATED,
    PERMISSION_REQUIRED,
    PRIVILEGED,
    STALE,
    INVALID,
    UNSUPPORTED,
}
