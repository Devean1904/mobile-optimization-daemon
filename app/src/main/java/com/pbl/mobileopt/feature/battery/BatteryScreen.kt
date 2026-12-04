package com.pbl.mobileopt.feature.battery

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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pbl.mobileopt.core.model.DrainInterval
import com.pbl.mobileopt.core.model.DrainSummary
import java.util.Locale

@Composable
fun BatteryScreen(
    modifier: Modifier = Modifier,
    viewModel: BatteryViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadHistory()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Battery History & Drain",
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        item {
            DrainSummaryCard(state.summary)
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Battery Level Trend (7d)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.levelPoints.size < 2) {
                        Text(
                            text = "Insufficient samples for trend chart — not available yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        SparklineChart(values = state.levelPoints)
                    }
                }
            }
        }
        if (state.intervals.isEmpty()) {
            item {
                Text(
                    text = "No tracked screen-off intervals yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(state.intervals) { interval ->
                DrainIntervalCard(interval)
            }
        }
    }
}

@Composable
private fun DrainSummaryCard(summary: DrainSummary) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Screen-Off Drain Summary (>= 2h OK)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            val text =
                if (summary.medianPpPerHour == null) {
                    "insufficient data"
                } else {
                    String.format(
                        Locale.US,
                        "Median %.2f pp/h (range %.2f to %.2f, n=%d)",
                        summary.medianPpPerHour,
                        summary.minPpPerHour ?: 0.0,
                        summary.maxPpPerHour ?: 0.0,
                        summary.intervalCount,
                    )
                }
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = summary.disclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DrainIntervalCard(interval: DrainInterval) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            val rateText =
                interval.ratePpPerHour?.let {
                    String.format(Locale.US, "%.2f pp/h", it)
                } ?: "insufficient data"
            Text(
                text = "${interval.quality.name} · $rateText",
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val durationMin = interval.elapsedMillis / MILLIS_PER_MINUTE
            Text(
                text = "Duration: ${durationMin}m · Missing: ${interval.missingSamples}",
                style = MaterialTheme.typography.bodySmall,
            )
            if (interval.qualityNotes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = interval.qualityNotes.joinToString("; "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val MILLIS_PER_MINUTE = 60_000L
