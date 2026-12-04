package com.pbl.mobileopt.feature.diagnostics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pbl.mobileopt.core.domain.DiagnosticEngine
import com.pbl.mobileopt.core.domain.DiagnosticInput
import com.pbl.mobileopt.core.model.DiagnosticFinding
import com.pbl.mobileopt.data.android.settings.GuidedSettingsLink
import com.pbl.mobileopt.data.android.settings.SettingsDeepLinkAdapter
import com.pbl.mobileopt.data.android.usage.UsageAccessHelper
import com.pbl.mobileopt.data.local.LocalTelemetryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DiagnosticsUiState(
    val usageAccessGranted: Boolean = false,
    val findings: List<DiagnosticFinding> = emptyList(),
    val settingsLinks: List<GuidedSettingsLink> = emptyList(),
)

class DiagnosticsViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val store = LocalTelemetryStore(application)
    private val _state = MutableStateFlow(DiagnosticsUiState())
    val state: StateFlow<DiagnosticsUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val now = System.currentTimeMillis()
            val hasUsage = UsageAccessHelper.hasUsageAccess(ctx)
            val usageEntries =
                if (hasUsage) {
                    UsageAccessHelper.queryRecentUsage(ctx, now - ONE_DAY_MS, now)
                } else {
                    emptyList()
                }
            val intervals = store.queryDrainIntervals(now - SEVEN_DAYS_MS)
            val findings =
                DiagnosticEngine.evaluate(
                    DiagnosticInput(
                        drainIntervals = intervals,
                        memoryPressureActive = false,
                        thermalStressActive = false,
                        usageAccessGranted = hasUsage,
                        usageEntries = usageEntries,
                    ),
                )
            val links = SettingsDeepLinkAdapter.resolveAll(ctx)
            _state.value =
                DiagnosticsUiState(
                    usageAccessGranted = hasUsage,
                    findings = findings,
                    settingsLinks = links,
                )
        }
    }

    companion object {
        private const val ONE_DAY_MS = 86_400_000L
        private const val SEVEN_DAYS_MS = 7L * ONE_DAY_MS
    }
}
