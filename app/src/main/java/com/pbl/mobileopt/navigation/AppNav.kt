package com.pbl.mobileopt.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.pbl.mobileopt.feature.battery.BatteryScreen
import com.pbl.mobileopt.feature.dashboard.DashboardScreen
import com.pbl.mobileopt.feature.diagnostics.DiagnosticsScreen
import com.pbl.mobileopt.feature.optimization.OptimizationScreen
import com.pbl.mobileopt.feature.settings.SettingsScreen

/**
 * Single-activity navigation shell: state-based tab navigation keeps the MVP
 * dependency-light (ADR-020: no third-party navigation SDK).
 */
@Composable
fun AppNav() {
    var current by remember { mutableStateOf(AppScreen.DASHBOARD) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppScreen.entries.forEach { screen ->
                    NavigationBarItem(
                        selected = current == screen,
                        onClick = { current = screen },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = null,
                                modifier =
                                    Modifier.semantics {
                                        contentDescription = screen.contentDescription
                                    },
                            )
                        },
                        label = {
                            Text(
                                text = screen.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when (current) {
            AppScreen.DASHBOARD -> DashboardScreen(modifier)
            AppScreen.BATTERY -> BatteryScreen(modifier)
            AppScreen.DIAGNOSTICS -> DiagnosticsScreen(modifier)
            AppScreen.OPTIMIZATION -> OptimizationScreen(modifier)
            AppScreen.SETTINGS -> SettingsScreen(modifier)
        }
    }
}
