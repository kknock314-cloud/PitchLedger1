package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InningsData
import com.example.data.MatchRecord
import com.example.ui.components.FormatBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.FloodlightAmber
import com.example.ui.theme.FloodlightAmberContainer
import com.example.ui.theme.FloodlightAmberOnContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.TurfEmeraldContainer
import com.example.ui.theme.TurfEmeraldOnContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailScreen(
    match: MatchRecord,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "1st Inn", "2nd Inn")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Match Scorecard", style = MaterialTheme.typography.titleLarge)
                        Text(match.matchCodeLabel, style = MaterialTheme.typography.labelSmall, color = TurfEmerald)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> MatchOverviewTab(match)
                    1 -> InningsScorecardTab(teamLabel = match.team1, innings = match.inn1)
                    2 -> InningsScorecardTab(teamLabel = match.team2, innings = match.inn2)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MatchOverviewTab(match: MatchRecord) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(TurfEmerald.copy(alpha = 0.14f), Color.Transparent)))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormatBadge(match.format)
                    if (match.leagueType.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(6.dp)) {
                            Text(match.leagueType.uppercase(), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                        }
                    }
                }
                StatusPill(match.inferredStatus)
            }
            Text(match.leagueName.ifBlank { "Match" }.uppercase(), style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(match.team1, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    match.inn1?.takeIf { it.hasAnyData }?.let {
                        Text(it.scoreDisplay, style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
                    }
                }
                Text("VS", style = MaterialTheme.typography.titleLarge, color = FloodlightAmber, modifier = Modifier.padding(horizontal = 10.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(match.team2, style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.End)
                    match.inn2?.takeIf { it.hasAnyData }?.let {
                        Text(it.scoreDisplay, style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
                    }
                }
            }
        }
    }

    if (match.winner.isNotBlank() || match.matchResultMeta.isNotBlank()) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = TurfEmeraldContainer,
            border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.EmojiEvents, null, tint = TurfEmerald, modifier = Modifier.size(28.dp))
                Column {
                    if (match.winner.isNotBlank()) {
                        Text("WINNER · ${match.winner.uppercase()}", style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
                    }
                    if (match.matchResultMeta.isNotBlank()) {
                        Text(match.matchResultMeta, style = MaterialTheme.typography.titleMedium, color = TurfEmeraldOnContainer)
                    }
                }
            }
        }
    }

    // Dedicated Pitch Strip Banner
    Surface(
        shape = MaterialTheme.shapes.large,
        color = FloodlightAmberContainer,
        border = BorderStroke(1.dp, FloodlightAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Grass, null, tint = FloodlightAmber, modifier = Modifier.size(26.dp))
                Column {
                    Text(
                        text = match.pitchTrack.ifBlank { "PITCH INTELLIGENCE" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = FloodlightAmberOnContainer
                    )
                    Text(
                        text = match.pitchCondition.ifBlank { "Condition report pending" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FloodlightAmberOnContainer
                    )
                }
            }
            if (match.pitchNo.isNotBlank()) {
                Box(Modifier.background(FloodlightAmber, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("#${match.pitchNo}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSecondary)
                }
            }
        }
    }

    // Venue & Schedule Card
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoRow(Icons.Outlined.LocationOn, "Venue", match.venue)
            if (match.timeOfDay.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(Icons.Outlined.WbTwilight, "Time of Day", match.timeOfDay)
            }
            if (match.matchDate.isNotBlank() || match.season.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(Icons.Outlined.CalendarToday, "Date / Season", listOf(match.matchDate, match.season).filter { it.isNotBlank() }.joinToString(" · "))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InningsScorecardTab(teamLabel: String, innings: InningsData?) {
    if (innings == null || !innings.hasAnyData) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No innings data recorded yet", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("Updates appear live as soon as the admin saves $teamLabel's scorecard.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        return
    }

    // Total Score Banner
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(teamLabel.uppercase(), style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(innings.scoreDisplay, style = MaterialTheme.typography.displaySmall, color = Color.White)
                Column(horizontalAlignment = Alignment.End) {
                    Text("EXTRAS: ${innings.extras}", style = MaterialTheme.typography.labelMedium, color = FloodlightAmberOnContainer)
                    if (innings.extrasDetail.isNotBlank()) {
                        Text(innings.extrasDetail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PhasePill("PACERS: ${innings.pacers}", SkyInfo)
                PhasePill("SPINNERS: ${innings.spinners}", FloodlightAmber)
            }
        }
    }

    // Over Milestones (ov6, ov10, ov15, ov20 + wickets)
    val phases = listOfNotNull(
        innings.ov6?.let { Triple("OV 6", it, innings.ov6Wkt) },
        innings.ov10?.let { Triple("OV 10", it, innings.ov10Wkt) },
        innings.ov15?.let { Triple("OV 15", it, innings.ov15Wkt) },
        innings.ov20?.let { Triple("OV 20", it, innings.ov20Wkt) }
    )
    if (phases.isNotEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PHASE PROGRESSION", style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    phases.forEach { (label, runs, wkts) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (wkts != null) "$runs/$wkts" else "$runs",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Batters Scorecard Table
    if (innings.batters.isNotEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BATTING SCORECARD", style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("BATTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("R", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                    Text("B", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                    Text("4s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 5.dp))
                    Text("6s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 5.dp))
                    Text("SR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                innings.batters.forEach { b ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(b.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${b.r}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp))
                            Text("${b.b}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                            Text("${b.fours}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 5.dp))
                            Text("${b.sixes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 5.dp))
                            Text("%.1f".format(b.strikeRate), style = MaterialTheme.typography.labelSmall, color = TurfEmerald, modifier = Modifier.padding(start = 6.dp))
                        }
                        if (b.dismissalText.isNotBlank() || b.status.isNotBlank()) {
                            Text(
                                text = b.dismissalText.ifBlank { b.status },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (b.status.equals("not out", true)) TurfEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    // Bowlers Figures Table
    if (innings.bowlers.isNotEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BOWLING FIGURES", style = MaterialTheme.typography.labelMedium, color = SkyInfo)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("BOWLER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("O", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                    Text("M", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                    Text("R", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                    Text("W", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                    Text("ECO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                innings.bowlers.forEach { bw ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(bw.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(InningsData.formatOvers(bw.o), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                            Text("${bw.m}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                            Text("${bw.r}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                            Text("${bw.w}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TurfEmerald, modifier = Modifier.padding(horizontal = 6.dp))
                            Text("%.1f".format(bw.economy), style = MaterialTheme.typography.labelSmall, color = FloodlightAmberOnContainer, modifier = Modifier.padding(start = 6.dp))
                        }
                        if (bw.bowlType.isNotBlank() || bw.dismissals.isNotEmpty()) {
                            Text(
                                text = listOfNotNull(
                                    bw.bowlType.takeIf { it.isNotBlank() },
                                    bw.dismissals.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { "Wkts: $it" }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    // Fall of Wickets & Partial Sessions
    if (innings.fallOfWickets.isNotEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("FALL OF WICKETS", style = MaterialTheme.typography.labelMedium, color = FloodlightAmber)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    innings.fallOfWickets.forEach { fow ->
                        val text = listOf(fow.label, fow.score, fow.over.takeIf { it.isNotBlank() }?.let { "($it)" }, fow.batter)
                            .filterNotNull()
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(8.dp)) {
                            Text(text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                    }
                }
            }
        }
    }

    if (innings.partialSessions.isNotEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("PARTIAL SESSIONS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                innings.partialSessions.forEach { s ->
                    Text("• $s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun PhasePill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp).size(18.dp))
        Column {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
