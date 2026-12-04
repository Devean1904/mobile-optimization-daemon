package com.pbl.mobileopt.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/** Five feature surfaces fixed by docs/02 §3 package structure. */
enum class AppScreen(
    val label: String,
    val contentDescription: String,
    val icon: ImageVector,
) {
    DASHBOARD("Dashboard", "Device dashboard", Icons.Filled.Home),
    BATTERY("Battery", "Battery history", Icons.Filled.DateRange),
    DIAGNOSTICS("Diagnostics", "Resource diagnostics", Icons.Filled.Search),
    OPTIMIZATION("Optimize", "Optimization profiles", Icons.Filled.Build),
    SETTINGS("Settings", "App settings", Icons.Filled.Settings),
}
