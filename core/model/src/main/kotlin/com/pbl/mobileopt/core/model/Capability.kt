package com.pbl.mobileopt.core.model

/**
 * Device capability descriptor (docs/04 §2).
 */
data class Capability(
    val id: String,
    val status: AvailabilityStatus,
    val reason: String? = null,
    val requiredPermission: String? = null,
    val minimumApiLevel: Int? = null,
)
