package com.pbl.mobileopt.feature.optimization

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pbl.mobileopt.core.domain.OptimizationPolicy
import com.pbl.mobileopt.core.domain.OptimizationProfiles
import com.pbl.mobileopt.core.model.ActionContext
import com.pbl.mobileopt.core.model.OptimizationAction
import com.pbl.mobileopt.core.model.OptimizationProfile
import com.pbl.mobileopt.core.model.RiskLevel
import com.pbl.mobileopt.data.android.scheduler.CheckpointJobService
import com.pbl.mobileopt.data.local.ActionRecordEntry
import com.pbl.mobileopt.data.local.LocalTelemetryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OptimizationUiState(
    val activeProfileId: String = "profile_balanced",
    val safeModeActive: Boolean = false,
    val profiles: List<OptimizationProfile> = OptimizationProfiles.ALL,
    val lastStatusMessage: String? = null,
)

class OptimizationViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val prefs =
        application.getSharedPreferences(CheckpointJobService.PREFS_NAME, Context.MODE_PRIVATE)
    private val store = LocalTelemetryStore(application)

    private val _state = MutableStateFlow(loadInitial())
    val state: StateFlow<OptimizationUiState> = _state.asStateFlow()

    private fun loadInitial(): OptimizationUiState =
        OptimizationUiState(
            activeProfileId = prefs.getString(KEY_ACTIVE_PROFILE, "profile_balanced") ?: "profile_balanced",
            safeModeActive = prefs.getBoolean(KEY_SAFE_MODE, false),
        )

    fun refresh() {
        _state.value = loadInitial()
    }

    fun selectProfile(profile: OptimizationProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            val safeMode = prefs.getBoolean(KEY_SAFE_MODE, false)
            val now = System.currentTimeMillis()
            val action =
                OptimizationAction(
                    id = profile.id,
                    title = profile.name,
                    explanation = profile.whatChanges,
                    riskLevel = RiskLevel.LOW,
                    reversible = true,
                    requiredCapability = "standard",
                    requiresUserApproval = true,
                )
            val validation =
                OptimizationPolicy.evaluate(
                    action = action,
                    context = ActionContext(safeModeActive = safeMode, nowMs = now),
                )
            if (!validation.allowed) {
                store.insertActionRecord(
                    ActionRecordEntry(
                        id = UUID.randomUUID().toString(),
                        actionId = profile.id,
                        riskLevel = RiskLevel.LOW.name,
                        deployment = "standard",
                        approvedBy = "user_tap",
                        precondition = validation.reason,
                        result = "DENIED",
                        preMeasure = null,
                        postMeasure = null,
                        rolledBack = false,
                        executedAt = now,
                    ),
                )
                _state.value = _state.value.copy(lastStatusMessage = validation.reason)
                return@launch
            }

            prefs.edit().putString(KEY_ACTIVE_PROFILE, profile.id).apply()
            store.insertActionRecord(
                ActionRecordEntry(
                    id = UUID.randomUUID().toString(),
                    actionId = profile.id,
                    riskLevel = RiskLevel.LOW.name,
                    deployment = "standard",
                    approvedBy = "user_tap",
                    precondition = "Standard mode profile switch",
                    result = "OK",
                    preMeasure = null,
                    postMeasure = null,
                    rolledBack = false,
                    executedAt = now,
                ),
            )
            _state.value =
                _state.value.copy(
                    activeProfileId = profile.id,
                    lastStatusMessage = "Activated ${profile.name} (logged locally)",
                )
        }
    }

    companion object {
        const val KEY_ACTIVE_PROFILE = "active_profile_id"
        const val KEY_SAFE_MODE = "safe_mode_active"
    }
}
