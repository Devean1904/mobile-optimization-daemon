package com.pbl.mobileopt.data.android.usage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.pbl.mobileopt.core.model.UsageSummaryEntry

/**
 * Optional user-granted Usage Access helper (docs/03, docs/05 §5).
 * Never requests permission automatically; handles denial and revocation gracefully.
 */
object UsageAccessHelper {
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun buildUsageAccessSettingsIntent(): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    fun queryRecentUsage(
        context: Context,
        startMillis: Long,
        endMillis: Long,
    ): List<UsageSummaryEntry> {
        val usm =
            if (hasUsageAccess(context)) {
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            } else {
                null
            }
        val stats = usm?.queryUsageStats(UsageStatsManager.INTERVAL_BEST, startMillis, endMillis).orEmpty()
        val recentThresholdMs = endMillis - RECENT_FOREGROUND_WINDOW_MS
        return stats
            .filter { it.packageName != context.packageName && it.totalTimeInForeground > 0L }
            .map { stat ->
                UsageSummaryEntry(
                    packageName = stat.packageName,
                    foregroundMillis = stat.totalTimeInForeground,
                    wakeupCount = 0,
                    isForegroundActive = stat.lastTimeUsed >= recentThresholdMs,
                )
            }
    }

    private const val RECENT_FOREGROUND_WINDOW_MS = 300_000L
}
