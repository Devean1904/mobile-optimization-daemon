package com.pbl.mobileopt.core.model

enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    UNKNOWN,
}

enum class ConfirmationType {
    TOGGLE,
    ONE_TAP_DIALOG,
    TYPED_CONFIRMATION,
}

/**
 * Protected categories from ADR-022.
 * Every category except STANDARD_NON_PROTECTED (including UNKNOWN) must evaluate to DENY.
 */
enum class ProtectedCategory {
    FOREGROUND_APP,
    PHONE_DIALER,
    SMS_MMS,
    EMERGENCY_MEDICAL,
    ALARM_CLOCK,
    CALENDAR_REMINDER,
    ACCESSIBILITY_SERVICE,
    INPUT_METHOD,
    LAUNCHER,
    LIVE_WALLPAPER,
    DEVICE_ADMIN_MDM,
    VPN,
    CORPORATE_PROFILE,
    SECURITY_ANTITHEFT,
    NAVIGATION,
    ACTIVE_MEDIA,
    SCREEN_RECORDING,
    TETHERING_HOTSPOT,
    ACTIVE_CALL,
    USER_VISIBLE_FGS,
    SCHEDULED_ALARM_SOON,
    UNKNOWN,
    STANDARD_NON_PROTECTED,
}

data class OptimizationAction(
    val id: String,
    val title: String,
    val explanation: String,
    val riskLevel: RiskLevel,
    val reversible: Boolean,
    val requiredCapability: String,
    val requiresUserApproval: Boolean,
    val isThermalOverride: Boolean = false,
)

data class OptimizationProfile(
    val id: String,
    val name: String,
    val whatChanges: String,
    val permissionsRequired: String,
    val tradeOffs: String,
    val rollbackText: String,
)

data class ActionContext(
    val targetCategory: ProtectedCategory = ProtectedCategory.STANDARD_NON_PROTECTED,
    val safeModeActive: Boolean = false,
    val lastExecutedAtMs: Long? = null,
    val recentHourlyCount: Int = 0,
    val nowMs: Long = 0L,
)

data class ActionValidation(
    val allowed: Boolean,
    val reason: String,
    val requiredConfirmation: ConfirmationType,
)

data class ActionResult(
    val success: Boolean,
    val status: String,
    val message: String,
)

interface OptimizationActionExecutor {
    suspend fun isAvailable(actionId: String): Boolean

    suspend fun validate(
        actionId: String,
        context: ActionContext,
    ): ActionValidation

    suspend fun execute(
        actionId: String,
        context: ActionContext,
    ): ActionResult

    suspend fun rollback(
        actionId: String,
        context: ActionContext,
    ): ActionResult
}
