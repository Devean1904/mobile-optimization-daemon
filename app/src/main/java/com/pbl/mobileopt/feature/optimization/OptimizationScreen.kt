package com.pbl.mobileopt.feature.optimization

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pbl.mobileopt.core.model.OptimizationProfile

@Composable
fun OptimizationScreen(
    modifier: Modifier = Modifier,
    viewModel: OptimizationViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Optimization Profiles", style = MaterialTheme.typography.headlineSmall)
        }
        if (state.safeModeActive) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text =
                            "Safe Mode is ACTIVE (ADR-023): profile changes and interventions are suspended. " +
                                "Disable Safe Mode in Settings to resume.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        state.lastStatusMessage?.let { msg ->
            item {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        items(state.profiles, key = { it.id }) { profile ->
            ProfileCard(
                profile = profile,
                isActive = profile.id == state.activeProfileId,
                onActivate = { viewModel.selectProfile(profile) },
            )
        }
        item {
            Text(
                text =
                    "Standard mode never kills other apps or modifies kernel tunables (ADR-002, ADR-009).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProfileCard(
    profile: OptimizationProfile,
    isActive: Boolean,
    onActivate: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isActive) "${profile.name} (Active)" else profile.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Changes: ${profile.whatChanges}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Permissions: ${profile.permissionsRequired}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Trade-offs: ${profile.tradeOffs}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Rollback: ${profile.rollbackText}", style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(8.dp))
            if (isActive) {
                OutlinedButton(onClick = {}, enabled = false) {
                    Text("Active")
                }
            } else {
                Button(onClick = onActivate) {
                    Text("Activate")
                }
            }
        }
    }
}
