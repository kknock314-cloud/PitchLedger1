package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MatchRecord
import com.example.data.PitchReport
import com.example.data.PlayerRecord
import com.example.data.UiState
import com.example.ui.components.EmptyPitchState
import com.example.ui.components.FormatBadge
import com.example.ui.components.MatchCard
import com.example.ui.components.PitchBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.FloodlightAmber
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumObsidian
import com.example.ui.theme.TurfEmerald

@Composable
fun HomeScreen(
    matchesState: UiState<List<MatchRecord>>,
    playersState: UiState<List<PlayerRecord>>,
    pitchReportsState: UiState<List<PitchReport>>,
    onOpenMatch: (MatchRecord) -> Unit,
    onNavigateToMatches: (String?) -> Unit,
    onNavigateToPlayers: () -> Unit,
    onNavigateToPitches: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerCount = (playersState as? UiState.Success)?.data?.size ?: 0
    val pitchCount = (pitchReportsState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            HeroBanner(onExploreClick = { onNavigateToMatches(null) })
        }

        when (matchesState) {
            is UiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Database sync paused", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.height(4.dp))
                        Text(matchesState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            is UiState.Success -> {
                val all = matchesState.data
                val live = all.filter { it.inferredStatus.equals("live", true) }
                val upcoming = all.filter { it.inferredStatus.equals("upcoming", true) }
                val completed = all.filter { it.inferredStatus.equals("completed", true) }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile("MATCHES", "${all.size}", TurfEmerald, { Icon(Icons.Outlined.SportsCricket, null, tint = TurfEmerald, modifier = Modifier.size(16.dp)) }, { onNavigateToMatches(null) }, Modifier.weight(1f))
                        StatTile("LIVE", "${live.size}", LiveCrimson, { Icon(Icons.Outlined.LiveTv, null, tint = LiveCrimson, modifier = Modifier.size(16.dp)) }, { onNavigateToMatches("Live") }, Modifier.weight(1f))
                        StatTile("PLAYERS", "$playerCount", TurfEmerald, { Icon(Icons.Outlined.Groups, null, tint = TurfEmerald, modifier = Modifier.size(16.dp)) }, onNavigateToPlayers, Modifier.weight(1f))
                        StatTile("PITCHES", "$pitchCount", FloodlightAmber, { Icon(Icons.Outlined.Grass, null, tint = FloodlightAmber, modifier = Modifier.size(16.dp)) }, onNavigateToPitches, Modifier.weight(1f))
                    }
                }

                if (all.isEmpty()) {
                    item {
                        EmptyPitchState(
                            title = "PitchLedger Ready",
                            subtitle = "No matches found in Firestore yet. Sign in from the Admin tab to add matches, players, and pitch reports."
                        )
                    }
                } else {
                    if (live.isNotEmpty()) {
                        item { SectionHeader("LIVE NOW", "View All", LiveCrimson) { onNavigateToMatches("Live") } }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(live, key = { it.id }) { m ->
                                    LiveSpotlightCard(m) { onOpenMatch(m) }
                                }
                            }
                        }
                    }

                    if (upcoming.isNotEmpty()) {
                        item { SectionHeader("UPCOMING FIXTURES", "View All", TurfEmerald) { onNavigateToMatches("Upcoming") } }
                        items(upcoming.take(3), key = { "u_${it.id}" }) { m ->
                            MatchCard(m, { onOpenMatch(m) }, Modifier.padding(horizontal = 16.dp))
                        }
                    }

                    if (completed.isNotEmpty()) {
                        item { SectionHeader("RECENT RESULTS", "View All", TurfEmerald) { onNavigateToMatches("Completed") } }
                        items(completed.take(4), key = { "c_${it.id}" }) { m ->
                            MatchCard(m, { onOpenMatch(m) }, Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBanner(onExploreClick: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_stadium) else null
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_stadium,
            contentDescription = "Floodlit cricket stadium at night",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(
                        StadiumObsidian.copy(alpha = 0.25f),
                        StadiumObsidian.copy(alpha = 0.65f),
                        StadiumObsidian.copy(alpha = 0.94f)
                    )
                )
            )
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Surface(
                color = TurfEmerald.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    "REAL-TIME SCORECARDS & PITCH INTEL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TurfEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("PITCHLEDGER", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Live innings, phase splits, players & pitch strips",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onExploreClick,
                    color = TurfEmerald,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("hero_explore_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.FilterList, null, tint = StadiumObsidian, modifier = Modifier.size(16.dp))
                        Text("Explore", style = MaterialTheme.typography.labelLarge, color = StadiumObsidian)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            icon()
            Text(value, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun LiveSpotlightCard(match: MatchRecord, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(294.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(LiveCrimson.copy(alpha = 0.14f), Color.Transparent)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatusPill("Live")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FormatBadge(match.format)
                    PitchBadge(match.pitchNo)
                }
            }
            Text(match.matchCodeLabel.uppercase(), style = MaterialTheme.typography.labelMedium, color = TurfEmerald, maxLines = 1)
            Text(match.team1, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("vs ${match.team2}", style = MaterialTheme.typography.titleLarge, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            match.inn1?.takeIf { it.hasAnyData }?.let {
                Text("1st Inn: ${it.scoreDisplay}", style = MaterialTheme.typography.labelMedium, color = FloodlightAmber)
            }
            Text(match.venue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String, accent: Color, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(4.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(accent))
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        TextButton(onClick = onAction) {
            Text(actionLabel, color = TurfEmerald)
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TurfEmerald, modifier = Modifier.size(16.dp))
        }
    }
}
