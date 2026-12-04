package com.pbl.mobileopt.feature.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pbl.mobileopt.core.model.AvailabilityStatus
import com.pbl.mobileopt.core.model.DiagnosticFinding
import com.pbl.mobileopt.data.android.settings.GuidedSettingsLink
import com.pbl.mobileopt.data.android.usage.UsageAccessHelper

@Composable
fun DiagnosticsScreen(
    modifier: Modifier = Modifier,
    viewModel: DiagnosticsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Diagnostics", style = MaterialTheme.typography.headlineSmall)
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text =
                            if (state.usageAccessGranted) {
                                "Usage Access: GRANTED (local correlation only)"
                            } else {
                                "Usage Access: PERMISSION_REQUIRED (optional)"
                            },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text =
                            "Optional permission. Enables correlating screen-off drain with recent app " +
                                "activity. All data stays on this device; dashboard and drain history work without it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            context.startActivity(UsageAccessHelper.buildUsageAccessSettingsIntent())
                        },
                    ) {
                        Text(if (state.usageAccessGranted) "Manage Usage Access" else "Grant Usage Access")
                    }
                }
            }
        }
        if (state.findings.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No sustained anomalies detected. Brief spikes are filtered automatically.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            items(state.findings, key = { it.id }) { finding ->
                FindingCard(finding)
            }
        }
        item {
            Text("Guided System Settings (ADR-021)", style = MaterialTheme.typography.titleMedium)
        }
        items(state.settingsLinks, key = { it.id }) { link ->
            SettingsLinkCard(
                link = link,
                onOpen = { intent -> context.startActivity(intent) },
            )
        }
    }
}

@Composable
private fun FindingCard(finding: DiagnosticFinding) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "${finding.evidenceKind.name} · ${finding.title}",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = finding.summary, style = MaterialTheme.typography.bodyMedium)
            if (finding.alternativeExplanations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Alternatives: ${finding.alternativeExplanations.joinToString("; ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsLinkCard(
    link: GuidedSettingsLink,
    onOpen: (android.content.Intent) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = link.title, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = "Changes: ${link.whatChanges}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Undo: ${link.howToUndo}", style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(8.dp))
            val intent = link.intent
            if (link.status == AvailabilityStatus.AVAILABLE && intent != null) {
                Button(onClick = { onOpen(intent) }) {
                    Text("Open Settings")
                }
            } else {
                Text(
                    text = "UNSUPPORTED on this device",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
