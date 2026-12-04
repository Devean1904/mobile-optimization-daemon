package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.Capability
import com.pbl.mobileopt.core.model.TelemetryCollector

/**
 * Pure-domain capability registry aggregating registered [TelemetryCollector]s.
 */
class CapabilityRegistry(
    private val collectors: List<TelemetryCollector>,
) {
    suspend fun snapshot(): Map<String, Capability> {
        val result = linkedMapOf<String, Capability>()
        for (collector in collectors) {
            for (capability in collector.getCapabilities()) {
                result[capability.id] = capability
            }
        }
        return result
    }

    suspend fun statusFor(capabilityId: String): AvailabilityStatus =
        snapshot()[capabilityId]?.status ?: AvailabilityStatus.UNSUPPORTED
}
