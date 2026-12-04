package com.pbl.mobileopt.data.android.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.pbl.mobileopt.core.model.AvailabilityStatus

/**
 * Guided settings deep links fixed by ADR-021.
 * Every link verifies resolution via PackageManager; unresolved links are labeled UNSUPPORTED.
 */
data class GuidedSettingsLink(
    val id: String,
    val title: String,
    val whatChanges: String,
    val howToUndo: String,
    val status: AvailabilityStatus,
    val intent: Intent?,
)

private data class LinkSpec(
    val id: String,
    val title: String,
    val whatChanges: String,
    val howToUndo: String,
    val intent: Intent,
)

object SettingsDeepLinkAdapter {
    const val LINK_BATTERY_SAVER = "open_battery_saver"
    const val LINK_APP_BATTERY = "open_app_battery"
    const val LINK_ADAPTIVE_BATTERY = "open_adaptive_battery"
    const val LINK_IGNORE_BATTERY_OPT = "open_ignore_battery_opt"
    const val LINK_DATA_SAVER = "open_data_saver"

    fun resolveAll(
        context: Context,
        targetPackage: String = context.packageName,
    ): List<GuidedSettingsLink> {
        val specs =
            listOf(
                LinkSpec(
                    id = LINK_BATTERY_SAVER,
                    title = "Battery Saver Settings",
                    whatChanges = "Opens system Battery Saver toggle and schedule.",
                    howToUndo = "Turn Battery Saver off in the same screen or Quick Settings.",
                    intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                ),
                LinkSpec(
                    id = LINK_APP_BATTERY,
                    title = "App Battery & Background Details",
                    whatChanges = "Opens per-app battery/background restriction settings.",
                    howToUndo = "Restore battery setting to Optimized in App Info.",
                    intent =
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", targetPackage, null)
                        },
                ),
                LinkSpec(
                    id = LINK_ADAPTIVE_BATTERY,
                    title = "Adaptive Battery / Standby",
                    whatChanges = "Opens OEM/Android Battery Saver & Adaptive Battery controls.",
                    howToUndo = "Toggle Adaptive Battery back to its previous state.",
                    intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                ),
                LinkSpec(
                    id = LINK_IGNORE_BATTERY_OPT,
                    title = "Battery Optimization Allowlist",
                    whatChanges = "Opens system battery optimization list (user-initiated only).",
                    howToUndo = "Re-enable battery optimization for the app in the same list.",
                    intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                ),
                LinkSpec(
                    id = LINK_DATA_SAVER,
                    title = "Data Saver Settings",
                    whatChanges = "Opens system Data Saver / background data restriction settings.",
                    howToUndo = "Turn Data Saver off in Network & Internet settings.",
                    intent = Intent(Settings.ACTION_DATA_USAGE_SETTINGS),
                ),
            )
        return specs.map { spec -> buildLink(context, spec) }
    }

    private fun buildLink(
        context: Context,
        spec: LinkSpec,
    ): GuidedSettingsLink {
        val resolved = context.packageManager.resolveActivity(spec.intent, 0) != null
        return GuidedSettingsLink(
            id = spec.id,
            title = spec.title,
            whatChanges = spec.whatChanges,
            howToUndo = spec.howToUndo,
            status = if (resolved) AvailabilityStatus.AVAILABLE else AvailabilityStatus.UNSUPPORTED,
            intent = if (resolved) spec.intent else null,
        )
    }
}
