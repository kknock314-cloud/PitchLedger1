package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PitchReport
import com.example.data.UiState
import com.example.ui.components.EmptyPitchState
import com.example.ui.components.PitchBadge
import com.example.ui.theme.FloodlightAmber
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.TurfEmerald

@Composable
fun PitchReportsScreen(
    reportsState: UiState<List<PitchReport>>,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search venue, pitch #, soil track…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear") }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (reportsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(reportsState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = reportsState.data.filter { r ->
                    q.isEmpty() ||
                        r.venue.lowercase().contains(q) ||
                        r.pitchNo.lowercase().contains(q) ||
                        r.pitchTrack.lowercase().contains(q) ||
                        r.pitchCondition.lowercase().contains(q)
                }

                if (filtered.isEmpty()) {
                    EmptyPitchState(
                        title = "No pitch reports yet",
                        subtitle = "Admins can publish venue and pitch-strip intelligence reports in real time."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { report ->
                            PitchReportCard(report)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PitchReportCard(
    report: PitchReport,
    modifier: Modifier = Modifier,
    trailingActions: @Composable (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(report.venue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (report.pitchTrack.isNotBlank()) {
                        Text(report.pitchTrack.uppercase(), style = MaterialTheme.typography.labelSmall, color = TurfEmerald)
                    }
                }
                PitchBadge(report.pitchNo)
            }

            if (report.pitchCondition.isNotBlank()) {
                Text(report.pitchCondition, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }

            if (report.avgFirstInn != null || report.avgSecondInn != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.avgFirstInn?.let {
                        MiniMetric("AVG 1ST INN", "%.1f".format(it), TurfEmerald, Modifier.weight(1f))
                    }
                    report.avgSecondInn?.let {
                        MiniMetric("AVG 2ND INN", "%.1f".format(it), SkyInfo, Modifier.weight(1f))
                    }
                }
            }

            // Pace vs Spin Split Bar
            val pace = report.paceWktPct
            val spin = report.spinWktPct
            if (pace != null && spin != null && (pace + spin) > 0) {
                val total = (pace + spin).toFloat()
                val paceFrac = (pace.toFloat() / total).coerceIn(0.05f, 0.95f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("PACE ${pace.toInt()}%", style = MaterialTheme.typography.labelSmall, color = SkyInfo)
                        Text("SPIN ${spin.toInt()}%", style = MaterialTheme.typography.labelSmall, color = FloodlightAmber)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    ) {
                        Box(Modifier.weight(paceFrac).height(8.dp).background(SkyInfo))
                        Box(Modifier.weight(1f - paceFrac).height(8.dp).background(FloodlightAmber))
                    }
                }
            }

            if (report.tossTrend.isNotBlank()) {
                Text("Toss trend: ${report.tossTrend}", style = MaterialTheme.typography.bodySmall, color = FloodlightAmber)
            }
            if (report.notes.isNotBlank()) {
                Text(report.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (trailingActions != null) {
                Spacer(Modifier.height(2.dp))
                trailingActions()
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        }
    }
}
