package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.DiagnosticFinding
import com.pbl.mobileopt.core.model.DrainInterval
import com.pbl.mobileopt.core.model.EvidenceKind
import com.pbl.mobileopt.core.model.IntervalQuality
import com.pbl.mobileopt.core.model.UsageSummaryEntry
import kotlin.math.abs

data class DiagnosticInput(
    val drainIntervals: List<DrainInterval>,
    val memoryPressureActive: Boolean,
    val thermalStressActive: Boolean,
    val cpuLoadSustained: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val usageEntries: List<UsageSummaryEntry> = emptyList(),
    val evidenceSampleIds: List<String> = emptyList(),
)

/**
 * Deterministic rule-based diagnostic engine (ADR-019).
 * Validated against the labeled test set D1-D10 (docs/06 §6).
 */
object DiagnosticEngine {
    private const val MAX_CORRELATED_CONFIDENCE = 0.70f
    private const val OBSERVED_CONFIDENCE = 0.90f
    private const val MIN_SUSPICIOUS_WAKEUPS = 5

    fun evaluate(input: DiagnosticInput): List<DiagnosticFinding> {
        val findings = mutableListOf<DiagnosticFinding>()
        evaluateThermal(input)?.let { findings += it }
        evaluateMemory(input)?.let { findings += it }
        evaluateDrain(input)?.let { findings += it }
        return findings
    }

    private fun evaluateThermal(input: DiagnosticInput): DiagnosticFinding? =
        if (!input.thermalStressActive) {
            null
        } else {
            DiagnosticFinding(
                id = "finding_thermal_stress",
                title = "Sustained thermal stress",
                summary =
                    "Device thermal status remained MODERATE or higher for >= 3 minutes. " +
                        "Reduce workload or allow cooling; thermal protections must remain active.",
                evidenceKind = EvidenceKind.OBSERVED,
                confidence = OBSERVED_CONFIDENCE,
                evidenceSampleIds = input.evidenceSampleIds,
                alternativeExplanations =
                    listOf("High ambient temperature", "Charging heat", "Active foreground gaming/camera"),
                suggestedActionIds = listOf("profile_overnight", "open_battery_saver"),
            )
        }

    private fun evaluateMemory(input: DiagnosticInput): DiagnosticFinding? =
        if (!input.memoryPressureActive) {
            null
        } else {
            DiagnosticFinding(
                id = "finding_memory_pressure",
                title = "Sustained memory pressure",
                summary =
                    "Available RAM stayed below 20% across >= 3 samples over >= 5 minutes. " +
                        "In standard mode, review background settings rather than killing cached apps.",
                evidenceKind = EvidenceKind.OBSERVED,
                confidence = OBSERVED_CONFIDENCE,
                evidenceSampleIds = input.evidenceSampleIds,
                alternativeExplanations =
                    listOf("Large foreground app", "OS file cache growth (normal on Linux/Android)"),
                suggestedActionIds = listOf("profile_old_phone", "open_battery_saver", "open_app_battery"),
            )
        }

    private fun evaluateDrain(input: DiagnosticInput): DiagnosticFinding? {
        val abnormalDrain =
            input.drainIntervals.filter { interval ->
                interval.quality == IntervalQuality.OK &&
                    interval.elapsedMillis >= AnalysisThresholds.DRAIN_MIN_INTERVAL_MS &&
                    interval.ratePpPerHour != null &&
                    abs(interval.ratePpPerHour!!) >= AnalysisThresholds.ABNORMAL_DRAIN_ENTER_PP_PER_HOUR &&
                    interval.ratePpPerHour!! < 0.0
            }
        if (abnormalDrain.isEmpty()) return null

        val worstRate = abnormalDrain.minOf { it.ratePpPerHour!! }
        val candidate =
            if (input.usageAccessGranted) {
                input.usageEntries
                    .filter { !it.isForegroundActive && it.wakeupCount >= MIN_SUSPICIOUS_WAKEUPS }
                    .maxByOrNull { it.wakeupCount }
            } else {
                null
            }

        return if (candidate != null) {
            DiagnosticFinding(
                id = "finding_correlated_drain",
                title = "Elevated screen-off drain with background activity",
                summary =
                    "Observed screen-off drain of ${"%.1f".format(worstRate)} pp/h. " +
                        "${candidate.packageName} had ${candidate.wakeupCount} wake/activity events " +
                        "in the window (correlation only, not proven causation).",
                evidenceKind = EvidenceKind.CORRELATED,
                confidence = MAX_CORRELATED_CONFIDENCE,
                evidenceSampleIds = input.evidenceSampleIds,
                alternativeExplanations =
                    listOf(
                        "Weak cellular/Wi-Fi signal",
                        "OS background sync or Play updates",
                        "Coarse battery fuel-gauge step",
                    ),
                suggestedActionIds = listOf("open_app_battery", "open_battery_saver"),
            )
        } else {
            val suffix =
                if (input.usageAccessGranted) {
                    "No single background app stood out."
                } else {
                    "Grant optional Usage Access to correlate app activity."
                }
            DiagnosticFinding(
                id = "finding_observed_drain",
                title = "Elevated screen-off battery drain",
                summary = "Observed screen-off drain of ${"%.1f".format(worstRate)} pp/h over >= 2 hours. $suffix",
                evidenceKind = EvidenceKind.OBSERVED,
                confidence = OBSERVED_CONFIDENCE,
                evidenceSampleIds = input.evidenceSampleIds,
                alternativeExplanations =
                    listOf("Cellular radio search", "Coarse battery gauge", "OS maintenance jobs"),
                suggestedActionIds = listOf("open_battery_saver", "profile_overnight"),
            )
        }
    }
}
