package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.DrainInterval
import com.pbl.mobileopt.core.model.DrainSummary
import com.pbl.mobileopt.core.model.IntervalQuality
import com.pbl.mobileopt.core.model.MetricSample
import kotlin.math.roundToInt

/**
 * Normative screen-off drain-interval algorithm (docs/04 §6.1).
 * Pure Kotlin, unit-testable without Android framework dependencies.
 */
object DrainAnalyzer {
    const val MILLIS_PER_HOUR = 3_600_000.0
    const val MIN_VALID_DURATION_MS = 1_800_000L // 30 minutes
    const val MIN_AGGREGATE_DURATION_MS = 7_200_000L // 2 hours
    private const val HALF_DIVISOR = 2

    private data class ElapsedCheck(
        val elapsedMillis: Long,
        val failureQuality: IntervalQuality? = null,
        val failureNote: String? = null,
    )

    @Suppress("LongParameterList")
    fun computeDrainInterval(
        a: MetricSample,
        b: MetricSample,
        aCharging: Boolean = false,
        bCharging: Boolean = false,
        chargingObservedInWindow: Boolean = false,
        wallClockMoved: Boolean = false,
        rebootObserved: Boolean = false,
        missingSamples: Int = 0,
        hasAppNotRunningGap: Boolean = false,
    ): DrainInterval {
        val notes = mutableListOf<String>()
        val chargingFlag = aCharging || bCharging || chargingObservedInWindow
        val elapsedCheck = resolveElapsed(a, b, wallClockMoved, rebootObserved)

        return if (elapsedCheck.failureQuality != null) {
            notes += elapsedCheck.failureNote.orEmpty()
            buildInterval(
                a = a,
                b = b,
                elapsedMillis = elapsedCheck.elapsedMillis,
                rate = null,
                chargingObserved = chargingFlag,
                missingSamples = missingSamples,
                quality = elapsedCheck.failureQuality,
                notes = notes,
            )
        } else {
            evaluateValues(
                a = a,
                b = b,
                elapsed = elapsedCheck.elapsedMillis,
                chargingFlag = chargingFlag,
                missingSamples = missingSamples,
                hasAppNotRunningGap = hasAppNotRunningGap,
                notes = notes,
            )
        }
    }

    private fun resolveElapsed(
        a: MetricSample,
        b: MetricSample,
        wallClockMoved: Boolean,
        rebootObserved: Boolean,
    ): ElapsedCheck {
        val wallDelta = (b.observedAtEpochMillis - a.observedAtEpochMillis).coerceAtLeast(0L)
        val aEl = a.elapsedRealtimeMillis
        val bEl = b.elapsedRealtimeMillis
        val monotonicDelta = if (aEl != null && bEl != null) bEl - aEl else null

        return when {
            rebootObserved ->
                ElapsedCheck(wallDelta, IntervalQuality.GAP, "Reboot mid-interval (elapsed realtime reset)")
            monotonicDelta != null && monotonicDelta < 0L ->
                ElapsedCheck(0L, IntervalQuality.GAP, "Elapsed realtime reset (reboot mid-interval)")
            else -> {
                val elapsed = monotonicDelta ?: (b.observedAtEpochMillis - a.observedAtEpochMillis)
                when {
                    wallClockMoved ->
                        ElapsedCheck(
                            elapsed.coerceAtLeast(0L),
                            IntervalQuality.CLOCK_CHANGE,
                            "Wall clock moved mid-interval",
                        )
                    elapsed <= 0L ->
                        ElapsedCheck(elapsed, IntervalQuality.INVALID, "zero or negative duration")
                    else -> ElapsedCheck(elapsed)
                }
            }
        }
    }

    @Suppress("LongParameterList")
    private fun evaluateValues(
        a: MetricSample,
        b: MetricSample,
        elapsed: Long,
        chargingFlag: Boolean,
        missingSamples: Int,
        hasAppNotRunningGap: Boolean,
        notes: MutableList<String>,
    ): DrainInterval {
        val aVal = a.value
        val bVal = b.value
        val result: DrainInterval
        when {
            aVal == null || bVal == null -> {
                notes += "missing battery level"
                result =
                    buildInterval(
                        a,
                        b,
                        elapsed,
                        null,
                        chargingFlag,
                        missingSamples,
                        IntervalQuality.INSUFFICIENT_DATA,
                        notes,
                    )
            }
            chargingFlag -> {
                appendEndpointNotes(a, b, notes)
                notes += "charging interval excluded"
                result = buildInterval(a, b, elapsed, null, true, missingSamples, IntervalQuality.CHARGING, notes)
            }
            bVal - aVal > 0.0 -> {
                appendEndpointNotes(a, b, notes)
                notes += "level rose without observed charging (gauge/coarse)"
                result =
                    buildInterval(
                        a,
                        b,
                        elapsed,
                        null,
                        false,
                        missingSamples,
                        IntervalQuality.INSUFFICIENT_DATA,
                        notes,
                    )
            }
            else -> {
                appendEndpointNotes(a, b, notes)
                val rate = (bVal - aVal) * MILLIS_PER_HOUR / elapsed.toDouble()
                val quality =
                    when {
                        elapsed < MIN_VALID_DURATION_MS -> {
                            notes += "duration < 30 min; excluded from aggregates"
                            IntervalQuality.LOW_DURATION
                        }
                        missingSamples > 0 || hasAppNotRunningGap -> {
                            notes += "missing samples or app-not-running gap"
                            IntervalQuality.GAP
                        }
                        else -> IntervalQuality.OK
                    }
                result = buildInterval(a, b, elapsed, rate, false, missingSamples, quality, notes)
            }
        }
        return result
    }

    private fun appendEndpointNotes(
        a: MetricSample,
        b: MetricSample,
        notes: MutableList<String>,
    ) {
        if (a.status != AvailabilityStatus.AVAILABLE) notes += "endpoint status = ${a.status.name}"
        if (b.status != AvailabilityStatus.AVAILABLE) notes += "endpoint status = ${b.status.name}"
    }

    @Suppress("LongParameterList")
    private fun buildInterval(
        a: MetricSample,
        b: MetricSample,
        elapsedMillis: Long,
        rate: Double?,
        chargingObserved: Boolean,
        missingSamples: Int,
        quality: IntervalQuality,
        notes: List<String>,
    ) = DrainInterval(
        startAtEpochMillis = a.observedAtEpochMillis,
        endAtEpochMillis = b.observedAtEpochMillis,
        startBatteryPercent = a.value?.roundToInt(),
        endBatteryPercent = b.value?.roundToInt(),
        elapsedMillis = elapsedMillis,
        ratePpPerHour = rate,
        chargingObserved = chargingObserved,
        missingSamples = missingSamples,
        quality = quality,
        qualityNotes = notes,
    )

    /**
     * Aggregates only OK intervals of >= 2 hours (docs/04 §6.1).
     */
    fun aggregate(intervals: List<DrainInterval>): DrainSummary {
        val eligible =
            intervals
                .filter {
                    it.quality == IntervalQuality.OK &&
                        it.elapsedMillis >= MIN_AGGREGATE_DURATION_MS &&
                        it.ratePpPerHour != null
                }
                .mapNotNull { it.ratePpPerHour }
                .sorted()

        if (eligible.isEmpty()) {
            return DrainSummary(null, null, null, 0)
        }

        val mid = eligible.size / HALF_DIVISOR
        val median =
            if (eligible.size % HALF_DIVISOR == 1) {
                eligible[mid]
            } else {
                (eligible[mid - 1] + eligible[mid]) / HALF_DIVISOR.toDouble()
            }

        return DrainSummary(
            medianPpPerHour = median,
            minPpPerHour = eligible.first(),
            maxPpPerHour = eligible.last(),
            intervalCount = eligible.size,
        )
    }
}
