package com.pbl.mobileopt.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }

    state.exportPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissExportPreview() },
            title = { Text("Local Export Preview") },
            text = { Text(preview) },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissExportPreview() }) {
                    Text("Close")
                }
            },
        )
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            onConfirm = {
                confirmDelete = false
                viewModel.deleteAllData()
            },
            onDismiss = { confirmDelete = false },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Settings & Privacy", style = MaterialTheme.typography.headlineSmall) }
        state.statusMessage?.let { msg ->
            item {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item { SafeModeCard(state.safeModeActive) { viewModel.toggleSafeMode(it) } }
        item { RetentionCard(state.retentionDays) { viewModel.setRetentionDays(it) } }
        item {
            DataControlsCard(
                onPreviewExport = { viewModel.loadExportPreview() },
                onRequestDelete = { confirmDelete = true },
            )
        }
        item { DeploymentScopeCard() }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete all local data?") },
        text = {
            Text(
                "This immediately truncates metric samples, drain intervals, diagnostic findings, " +
                    "and action records. This cannot be undone.",
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete All") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SafeModeCard(
    safeModeActive: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Safe Mode (ADR-023)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Suspends automatic/profile interventions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = safeModeActive, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun RetentionCard(
    retentionDays: Int,
    onSelectDays: (Int) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Raw Telemetry Retention (ADR-010)", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Current: $retentionDays days (rollups 90d, aggregates 365d)",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(RETENTION_7_DAYS, RETENTION_30_DAYS, RETENTION_90_DAYS).forEach { days ->
                    if (retentionDays == days) {
                        Button(onClick = { onSelectDays(days) }) { Text("${days}d") }
                    } else {
                        OutlinedButton(onClick = { onSelectDays(days) }) { Text("${days}d") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataControlsCard(
    onPreviewExport: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Data Controls (docs/05 §7)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPreviewExport) { Text("Preview Export") }
                Button(
                    onClick = onRequestDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete All Data")
                }
            }
        }
    }
}

@Composable
private fun DeploymentScopeCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Deployment Scope", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text =
                    "Standard no-root APK (sideload, ADR-008). All telemetry remains local; " +
                        "zero third-party SDKs (ADR-020). " +
                        "Privileged mode: design only, not implemented (ADR-009).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val RETENTION_7_DAYS = 7
private const val RETENTION_30_DAYS = 30
private const val RETENTION_90_DAYS = 90
