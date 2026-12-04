package com.pbl.mobileopt.feature.battery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pbl.mobileopt.core.domain.DrainAnalyzer
import com.pbl.mobileopt.core.model.DrainInterval
import com.pbl.mobileopt.core.model.DrainSummary
import com.pbl.mobileopt.core.model.MetricIds
import com.pbl.mobileopt.data.local.LocalTelemetryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BatteryHistoryUiState(
    val levelPoints: List<Double> = emptyList(),
    val intervals: List<DrainInterval> = emptyList(),
    val summary: DrainSummary = DrainSummary(null, null, null, 0),
)

/**
 * Loads persisted battery samples and screen-off drain intervals from [LocalTelemetryStore].
 */
class BatteryViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val store = LocalTelemetryStore(application)
    private val _state = MutableStateFlow(BatteryHistoryUiState())
    val state: StateFlow<BatteryHistoryUiState> = _state.asStateFlow()

    fun loadHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val since = System.currentTimeMillis() - SEVEN_DAYS_MS
            val samples = store.querySamples(MetricIds.BATTERY_LEVEL, since)
            val intervals = store.queryDrainIntervals(since)
            val summary = DrainAnalyzer.aggregate(intervals)
            _state.value =
                BatteryHistoryUiState(
                    levelPoints = samples.mapNotNull { it.value },
                    intervals = intervals,
                    summary = summary,
                )
        }
    }

    companion object {
        private const val SEVEN_DAYS_MS = 7L * 86_400_000L
    }
}
