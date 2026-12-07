package com.pbl.mobileopt.feature.dashboard

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pbl.mobileopt.core.domain.MetricValidator
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.CollectionReason
import com.pbl.mobileopt.core.model.CollectionRequest
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.core.model.MetricSample
import com.pbl.mobileopt.core.model.TelemetryCollector
import com.pbl.mobileopt.data.android.collector.BatteryTelemetryCollector
import com.pbl.mobileopt.data.android.collector.CpuGpuCapabilityCollector
import com.pbl.mobileopt.data.android.collector.MemoryTelemetryCollector
import com.pbl.mobileopt.data.android.collector.SelfMetricsReader
import com.pbl.mobileopt.data.android.collector.ThermalTelemetryCollector
import com.pbl.mobileopt.data.local.LocalTelemetryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Dashboard presentation state (docs/02 §2 MVVM boundary).
 * Maps every [MetricSample] through docs/03 status -> UI rendering rules (budget B12: zero fake zeros).
 */
class DashboardViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val store = LocalTelemetryStore(application)
    private val selfMetricsReader = SelfMetricsReader(application)
    private val collectors: List<TelemetryCollector> =
        listOf(
            BatteryTelemetryCollector(application),
            MemoryTelemetryCollector(application),
            ThermalTelemetryCollector(application),
            CpuGpuCapabilityCollector(),
        )

    private val _cards = MutableStateFlow(initialPlaceholderCards())
    val cards: StateFlow<List<MetricCardState>> = _cards.asStateFlow()

    fun refreshVisible() {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val request =
                CollectionRequest(
                    metricIds = emptySet(),
                    reason = CollectionReason.VISIBLE_DASHBOARD,
                    requestedAtEpochMillis = now,
                    maxCollectionMillis = MAX_COLLECTION_MS,
                )
            val collected =
                collectors.flatMap { collector ->
                    collector.collect(request)
                } + selfMetricsReader.readSelfSamples()
            val validatedAt = System.currentTimeMillis()
            val allSamples = collected.map { MetricValidator.validate(it, validatedAt) }
            // Auto-refresh may overlap a slow pass; the batched buffer is not thread-safe (docs/04 A8).
            synchronized(store) {
                store.enqueueAndMaybeFlush(allSamples, SystemClock.elapsedRealtime())
            }
            _cards.value = mapSamplesToCards(allSamples, validatedAt)
        }
    }

    override fun onCleared() {
        synchronized(store) {
            store.flushNow(SystemClock.elapsedRealtime())
        }
        super.onCleared()
    }

    companion object {
        private const val MAX_COLLECTION_MS = 2_000L
        private const val BYTES_PER_MIB = 1024.0 * 1024.0
        private const val KIB_PER_MIB = 1024.0
        private const val MILLIS_PER_MINUTE = 60_000L
        private const val MILLIS_PER_SECOND = 1_000L
        private const val PERCENT_SCALE = 100.0

        fun initialPlaceholderCards(): List<MetricCardState> =
            listOf(
                MetricCardState("Battery", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
                MetricCardState("Charging", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
                MetricCardState("Temperature", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
                MetricCardState("Voltage", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
                MetricCardState("Memory", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
                MetricCardState("Thermal status", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
                MetricCardState("System CPU", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
                MetricCardState("GPU", "—", "NO DATA YET", AvailabilityStatus.UNSUPPORTED, isEmpty = true),
            )

        fun mapSamplesToCards(
            samples: List<MetricSample>,
            nowEpochMillis: Long,
        ): List<MetricCardState> {
            val byId = samples.associateBy { it.metricId }
            val memAvail = byId[MetricIds.MEMORY_AVAILABLE_BYTES]
            val memTotal = byId[MetricIds.MEMORY_TOTAL_BYTES]

            return listOfNotNull(
                byId[MetricIds.BATTERY_LEVEL]?.let { toCard("Battery", it, nowEpochMillis) },
                byId[MetricIds.BATTERY_CHARGING]?.let { toCard("Charging", it, nowEpochMillis) },
                byId[MetricIds.BATTERY_TEMPERATURE_C]?.let { toCard("Temperature", it, nowEpochMillis) },
                byId[MetricIds.BATTERY_VOLTAGE_MV]?.let { toCard("Voltage", it, nowEpochMillis) },
                buildMemoryCard(memAvail, memTotal, nowEpochMillis),
                byId[MetricIds.THERMAL_STATUS]?.let { toCard("Thermal status", it, nowEpochMillis) },
                byId[MetricIds.SELF_CPU_JIFFIES]?.let { toCard("App CPU (self)", it, nowEpochMillis) },
                byId[MetricIds.SELF_PSS_KB]?.let { toCard("App Memory (PSS)", it, nowEpochMillis) },
                byId[MetricIds.SELF_NETWORK_BYTES]?.let { toCard("App Network (self)", it, nowEpochMillis) },
                byId[MetricIds.CPU_SYSTEM_LOAD]?.let { toCard("System CPU", it, nowEpochMillis) },
                byId[MetricIds.GPU_UTILIZATION]?.let { toCard("GPU", it, nowEpochMillis) },
            )
        }

        private fun buildMemoryCard(
            avail: MetricSample?,
            total: MetricSample?,
            nowEpochMillis: Long,
        ): MetricCardState? {
            if (avail == null) return null
            val isNumeric =
                avail.status == AvailabilityStatus.AVAILABLE ||
                    avail.status == AvailabilityStatus.ESTIMATED ||
                    avail.status == AvailabilityStatus.STALE
            return if (!isNumeric) {
                toCard("Memory", avail, nowEpochMillis)
            } else {
                val availMb = avail.value?.let { it / BYTES_PER_MIB }
                val totalMb = total?.value?.let { it / BYTES_PER_MIB }
                val formatted =
                    when {
                        availMb != null && totalMb != null ->
                            String.format(Locale.US, "%.0f / %.0f MB free", availMb, totalMb)
                        availMb != null -> String.format(Locale.US, "%.0f MB free", availMb)
                        else -> "—"
                    }
                MetricCardState(
                    title = "Memory",
                    value = if (avail.status == AvailabilityStatus.INVALID) "invalid reading" else formatted,
                    statusLabel = statusLabelFor(avail, nowEpochMillis),
                    status = avail.status,
                    isEmpty = avail.value == null,
                    qualityNote = avail.qualityNote,
                )
            }
        }

        fun toCard(
            title: String,
            sample: MetricSample,
            nowEpochMillis: Long,
        ): MetricCardState {
            val renderedValue =
                when (sample.status) {
                    AvailabilityStatus.AVAILABLE,
                    AvailabilityStatus.ESTIMATED,
                    AvailabilityStatus.STALE,
                    -> formatSampleValue(sample)

                    AvailabilityStatus.PERMISSION_REQUIRED -> "Locked"
                    AvailabilityStatus.PRIVILEGED -> "Requires privileged build"
                    AvailabilityStatus.INVALID -> "invalid reading"
                    AvailabilityStatus.UNSUPPORTED -> "not available on this device"
                }

            val isEmpty =
                sample.status != AvailabilityStatus.AVAILABLE &&
                    sample.status != AvailabilityStatus.ESTIMATED &&
                    sample.status != AvailabilityStatus.STALE

            return MetricCardState(
                title = title,
                value = renderedValue,
                statusLabel = statusLabelFor(sample, nowEpochMillis),
                status = sample.status,
                isEmpty = isEmpty,
                qualityNote = sample.qualityNote,
            )
        }

        private fun formatSampleValue(sample: MetricSample): String {
            val v = sample.value ?: return "not available on this device"
            return when (sample.metricId) {
                MetricIds.BATTERY_LEVEL -> String.format(Locale.US, "%.0f%%", v)
                MetricIds.BATTERY_CHARGING -> if (v >= 1.0) "Charging" else "Discharging"
                MetricIds.BATTERY_TEMPERATURE_C -> String.format(Locale.US, "%.1f °C", v)
                MetricIds.BATTERY_VOLTAGE_MV -> String.format(Locale.US, "%.0f mV", v)
                MetricIds.THERMAL_STATUS -> sample.qualityNote ?: String.format(Locale.US, "Level %.0f", v)
                MetricIds.CPU_SYSTEM_LOAD -> String.format(Locale.US, "%.0f%%", v * PERCENT_SCALE)
                MetricIds.SELF_CPU_JIFFIES -> String.format(Locale.US, "%.0f jiffies", v)
                MetricIds.SELF_PSS_KB -> String.format(Locale.US, "%.1f MB", v / KIB_PER_MIB)
                MetricIds.SELF_NETWORK_BYTES -> String.format(Locale.US, "%.0f B", v)
                else -> String.format(Locale.US, "%.1f %s", v, sample.unit)
            }
        }

        private fun statusLabelFor(
            sample: MetricSample,
            nowEpochMillis: Long,
        ): String =
            when (sample.status) {
                AvailabilityStatus.AVAILABLE -> "AVAILABLE · ${sample.source}"
                AvailabilityStatus.ESTIMATED -> "ESTIMATE · ${sample.source}"
                AvailabilityStatus.PERMISSION_REQUIRED -> "PERMISSION REQUIRED"
                AvailabilityStatus.PRIVILEGED -> "PRIVILEGED ONLY"
                AvailabilityStatus.STALE -> {
                    val ageMs = (nowEpochMillis - sample.observedAtEpochMillis).coerceAtLeast(0L)
                    val ageText =
                        if (ageMs >= MILLIS_PER_MINUTE) {
                            "${ageMs / MILLIS_PER_MINUTE}m ago"
                        } else {
                            "${ageMs / MILLIS_PER_SECOND}s ago"
                        }
                    "STALE · updated $ageText"
                }
                AvailabilityStatus.INVALID -> "INVALID READING"
                AvailabilityStatus.UNSUPPORTED -> "UNSUPPORTED"
            }
    }
}
