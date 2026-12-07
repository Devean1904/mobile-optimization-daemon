package com.pbl.mobileopt.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pbl.mobileopt.core.model.AvailabilityStatus
import kotlinx.coroutines.delay

/**
 * Refresh cadence while the dashboard is visible. Kept inside the 5 s CPU/GPU freshness
 * window of docs/03 so readings never age out, and stopped entirely when the UI is not
 * STARTED (docs/01 FR-03, docs/02 §5 collection policy).
 */
private const val AUTO_REFRESH_INTERVAL_MS = 2_000L

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(),
) {
    val cards by viewModel.cards.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Bounded auto-refresh only while UI is STARTED/visible (docs/02 §5, FR-03).
    // Replaces the manual Refresh button: readings update themselves at a bounded rate.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refreshVisible()
                delay(AUTO_REFRESH_INTERVAL_MS)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Dashboard",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
        items(cards, key = { it.title }) { card ->
            MetricCard(card)
        }
    }
}

@Composable
private fun MetricCard(card: MetricCardState) {
    val description = "${card.title}: ${card.value}, status ${card.statusLabel}"
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = card.title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                val statusColor =
                    when (card.status) {
                        AvailabilityStatus.AVAILABLE -> MaterialTheme.colorScheme.primary
                        AvailabilityStatus.ESTIMATED -> MaterialTheme.colorScheme.secondary
                        AvailabilityStatus.STALE,
                        AvailabilityStatus.PERMISSION_REQUIRED,
                        -> MaterialTheme.colorScheme.tertiary
                        AvailabilityStatus.INVALID -> MaterialTheme.colorScheme.error
                        AvailabilityStatus.PRIVILEGED,
                        AvailabilityStatus.UNSUPPORTED,
                        -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                Text(
                    text = card.statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                )
                // Estimates must disclose their documented method (docs/03 status -> UI).
                val showQualityNote =
                    card.status == AvailabilityStatus.UNSUPPORTED ||
                        card.status == AvailabilityStatus.ESTIMATED
                if (showQualityNote) {
                    card.qualityNote?.let { note ->
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = card.value,
                style =
                    if (card.isEmpty) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
            )
        }
    }
}
