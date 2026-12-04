package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.ActionContext
import com.pbl.mobileopt.core.model.ActionValidation
import com.pbl.mobileopt.core.model.ConfirmationType
import com.pbl.mobileopt.core.model.OptimizationAction
import com.pbl.mobileopt.core.model.OptimizationProfile
import com.pbl.mobileopt.core.model.ProtectedCategory
import com.pbl.mobileopt.core.model.RiskLevel

/**
 * Pure-domain optimization policy engine (ADR-014, ADR-016, ADR-022, ADR-023).
 * Standard mode acts only on the app's own workload and guided settings; never kills other apps.
 */
object OptimizationPolicy {
    fun confirmationFor(riskLevel: RiskLevel): ConfirmationType =
        when (riskLevel) {
            RiskLevel.LOW -> ConfirmationType.TOGGLE
            RiskLevel.MEDIUM -> ConfirmationType.ONE_TAP_DIALOG
            RiskLevel.HIGH,
            RiskLevel.UNKNOWN,
            -> ConfirmationType.TYPED_CONFIRMATION
        }

    fun isCategoryAllowed(category: ProtectedCategory): Boolean = category == ProtectedCategory.STANDARD_NON_PROTECTED

    @Suppress("ReturnCount")
    fun evaluate(
        action: OptimizationAction,
        context: ActionContext,
    ): ActionValidation {
        val confirmation = confirmationFor(action.riskLevel)

        if (action.isThermalOverride) {
            return ActionValidation(
                allowed = false,
                reason = "DENIED: overriding Android thermal protection is prohibited",
                requiredConfirmation = confirmation,
            )
        }

        if (!isCategoryAllowed(context.targetCategory)) {
            return ActionValidation(
                allowed = false,
                reason = "DENIED: target category ${context.targetCategory.name} is protected (ADR-022)",
                requiredConfirmation = confirmation,
            )
        }

        if (context.safeModeActive) {
            return ActionValidation(
                allowed = false,
                reason = "DENIED: Safe mode is active; interventions suspended (ADR-023)",
                requiredConfirmation = confirmation,
            )
        }

        val last = context.lastExecutedAtMs
        if (last != null && context.nowMs - last < AnalysisThresholds.ACTION_COOLDOWN_MS) {
            return ActionValidation(
                allowed = false,
                reason = "DENIED: 15-minute cooldown active for ${action.id}",
                requiredConfirmation = confirmation,
            )
        }

        if (context.recentHourlyCount >= AnalysisThresholds.MAX_INTERVENTIONS_PER_ACTION_PER_HOUR) {
            val limit = AnalysisThresholds.MAX_INTERVENTIONS_PER_ACTION_PER_HOUR
            return ActionValidation(
                allowed = false,
                reason = "DENIED: hourly intervention limit ($limit) reached",
                requiredConfirmation = confirmation,
            )
        }

        return ActionValidation(
            allowed = true,
            reason = "ALLOWED",
            requiredConfirmation = confirmation,
        )
    }

    /**
     * ADR-023 post-check: if no improvement or any regression occurs, enter Safe mode.
     */
    fun shouldEnterSafeMode(
        preMeasurement: Double,
        postMeasurement: Double,
        lowerIsBetter: Boolean,
    ): Boolean =
        if (lowerIsBetter) {
            postMeasurement >= preMeasurement
        } else {
            postMeasurement <= preMeasurement
        }
}

object OptimizationProfiles {
    val ALL: List<OptimizationProfile> =
        listOf(
            OptimizationProfile(
                id = "profile_balanced",
                name = "Balanced",
                whatChanges = "Visible-only 30s dashboard refresh + 6h sparse background checkpoint.",
                permissionsRequired = "None (standard mode).",
                tradeOffs = "No continuous background polling; gaps appear if Android defers jobs.",
                rollbackText = "Switch to any other profile or disable checkpoints in Settings.",
            ),
            OptimizationProfile(
                id = "profile_battery_guidance",
                name = "Battery Saver Guidance",
                whatChanges = "Extends dashboard refresh to 60s and highlights Battery Saver & Data Saver links.",
                permissionsRequired = "None; user manually toggles system settings.",
                tradeOffs = "Slower live dashboard updates.",
                rollbackText = "Select Balanced profile and undo system toggles in Settings.",
            ),
            OptimizationProfile(
                id = "profile_overnight",
                name = "Overnight Low-Overhead",
                whatChanges = "Disables optional CPU/GPU sampling and relies solely on sparse checkpoints.",
                permissionsRequired = "None.",
                tradeOffs = "Fewer intermediate samples overnight; coarse drain estimate only.",
                rollbackText = "Select Balanced profile at any time.",
            ),
            OptimizationProfile(
                id = "profile_old_phone",
                name = "Old-Phone Responsiveness",
                whatChanges = "Backs off sampling to 120s under memory pressure and prioritizes low PSS.",
                permissionsRequired = "None.",
                tradeOffs = "Reduced telemetry granularity during heavy multitasking.",
                rollbackText = "Select Balanced profile at any time.",
            ),
        )
}
