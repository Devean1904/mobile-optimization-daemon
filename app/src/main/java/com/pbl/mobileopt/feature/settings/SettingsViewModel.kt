package com.pbl.mobileopt.feature.settings

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pbl.mobileopt.data.android.scheduler.CheckpointJobService
import com.pbl.mobileopt.data.local.LocalTelemetryStore
import com.pbl.mobileopt.feature.optimization.OptimizationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val retentionDays: Int = LocalTelemetryStore.DEFAULT_RAW_RETENTION_DAYS,
    val safeModeActive: Boolean = false,
    val exportPreview: String? = null,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val prefs =
        application.getSharedPreferences(CheckpointJobService.PREFS_NAME, Context.MODE_PRIVATE)
    private val store = LocalTelemetryStore(application)

    private val _state =
        MutableStateFlow(
            SettingsUiState(
                retentionDays =
                    prefs.getInt(
                        CheckpointJobService.KEY_RETENTION_DAYS,
                        LocalTelemetryStore.DEFAULT_RAW_RETENTION_DAYS,
                    ),
                safeModeActive = prefs.getBoolean(OptimizationViewModel.KEY_SAFE_MODE, false),
            ),
        )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    fun setRetentionDays(days: Int) {
        prefs.edit().putInt(CheckpointJobService.KEY_RETENTION_DAYS, days).apply()
        _state.value =
            _state.value.copy(
                retentionDays = days,
                statusMessage = "Raw sample retention set to $days days",
            )
    }

    fun toggleSafeMode(enabled: Boolean) {
        prefs.edit().putBoolean(OptimizationViewModel.KEY_SAFE_MODE, enabled).apply()
        _state.value =
            _state.value.copy(
                safeModeActive = enabled,
                statusMessage = if (enabled) "Safe Mode enabled" else "Safe Mode disabled",
            )
    }

    fun loadExportPreview() {
        viewModelScope.launch(Dispatchers.IO) {
            val preview = store.buildExportPreview()
            _state.value = _state.value.copy(exportPreview = preview)
        }
    }

    fun dismissExportPreview() {
        _state.value = _state.value.copy(exportPreview = null)
    }

    fun deleteAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            store.deleteAllData()
            _state.value =
                _state.value.copy(
                    exportPreview = null,
                    statusMessage = "All local telemetry, intervals, findings, and action records deleted.",
                )
        }
    }
}
