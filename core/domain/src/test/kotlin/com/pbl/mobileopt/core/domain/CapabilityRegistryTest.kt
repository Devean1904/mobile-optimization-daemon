package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.Capability
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricSample
import com.pbl.mobileopt.core.model.TelemetryCollector
import org.junit.Assert.assertEquals
import org.junit.Test

class CapabilityRegistryTest {
    @Test
    fun `unknown capability defaults to UNSUPPORTED`() =
        runBlockingTest {
            val registry = CapabilityRegistry(emptyList())
            assertEquals(AvailabilityStatus.UNSUPPORTED, registry.statusFor("gpu_utilization"))
        }

    @Test
    fun `all seven availability statuses are preserved`() =
        runBlockingTest {
            val statuses = AvailabilityStatus.entries
            val fakeCollector =
                object : TelemetryCollector {
                    override val collectorId: String = "fake"

                    override suspend fun collect(request: CollectionRequest): List<MetricSample> = emptyList()

                    override suspend fun getCapabilities(): List<Capability> =
                        statuses.map { status ->
                            Capability(id = "cap_${status.name}", status = status)
                        }
                }
            val registry = CapabilityRegistry(listOf(fakeCollector))
            val snap = registry.snapshot()
            assertEquals(7, snap.size)
            statuses.forEach { status ->
                assertEquals(status, registry.statusFor("cap_${status.name}"))
            }
        }
}
