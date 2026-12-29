package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MatchFilterState
import com.example.data.MatchRecord
import com.example.data.UiState
import com.example.ui.components.ActiveFilterChipsRow
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.EmptyPitchState
import com.example.ui.components.MatchCard

@Composable
fun MatchesScreen(
    matchesState: UiState<List<MatchRecord>>,
    filteredMatches: List<MatchRecord>,
    filterState: MatchFilterState,
    leagues: List<String>,
    leagueTypes: List<String>,
    formats: List<String>,
    teams: List<String>,
    venues: List<String>,
    pitches: List<String>,
    tracks: List<String>,
    timesOfDay: List<String>,
    seasons: List<String>,
    onSearchChange: (String) -> Unit,
    onStatusQuickSelect: (String?) -> Unit,
    onApplyFilters: (MatchFilterState) -> Unit,
    onRemoveLeague: (String) -> Unit,
    onRemoveFormat: (String) -> Unit,
    onClearLeagueType: () -> Unit,
    onClearTeam: () -> Unit,
    onClearVenue: () -> Unit,
    onClearPitch: () -> Unit,
    onClearTrack: () -> Unit,
    onClearTime: () -> Unit,
    onClearSeason: () -> Unit,
    onClearStatus: () -> Unit,
    onClearDate: () -> Unit,
    onClearAll: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenMatch: (MatchRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search teams, leagues, venues, pitch…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("matches_search_input")
                )
                FilledTonalButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.height(54.dp).testTag("open_filters_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (filterState.activeCategoryCount > 0) {
                                Badge { Text("${filterState.activeCategoryCount}") }
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.FilterList, contentDescription = "Advanced filters")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterState.status == null,
                    onClick = { onStatusQuickSelect(null) },
                    label = { Text("All") }
                )
                listOf("Live", "Upcoming", "Completed", "Abandoned").forEach { st ->
                    val selected = filterState.status.equals(st, true)
                    FilterChip(
                        selected = selected,
                        onClick = { onStatusQuickSelect(if (selected) null else st) },
                        label = { Text(st) }
                    )
                }
            }

            ActiveFilterChipsRow(
                filter = filterState,
                onRemoveLeague = onRemoveLeague,
                onRemoveFormat = onRemoveFormat,
                onClearLeagueType = onClearLeagueType,
                onClearTeam = onClearTeam,
                onClearVenue = onClearVenue,
                onClearPitch = onClearPitch,
                onClearTrack = onClearTrack,
                onClearTime = onClearTime,
                onClearSeason = onClearSeason,
                onClearStatus = onClearStatus,
                onClearDate = onClearDate
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredMatches.size} matches found",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("results_count_text")
                )
                if (filterState.hasActiveFilters) {
                    TextButton(onClick = onClearAll) { Text("Clear All") }
                }
            }
        }

        when (matchesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(matchesState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                if (filteredMatches.isEmpty()) {
                    EmptyPitchState(
                        title = "No matching fixtures",
                        subtitle = "Adjust or clear your active filter chips to widen the search.",
                        action = if (filterState.hasActiveFilters) {
                            { Button(onClick = onClearAll) { Text("Clear All Filters") } }
                        } else null
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredMatches, key = { it.id }) { m ->
                            MatchCard(m, onClick = { onOpenMatch(m) })
                        }
                        if (matchesState.data.size >= 200) {
                            item {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                ) { Text("Load more matches") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        AdvancedFilterSheet(
            currentFilter = filterState,
            leagues = leagues,
            leagueTypes = leagueTypes,
            formats = formats,
            teams = teams,
            venues = venues,
            pitches = pitches,
            tracks = tracks,
            timesOfDay = timesOfDay,
            seasons = seasons,
            onApply = onApplyFilters,
            onClearAll = onClearAll,
            onDismiss = { showFilterSheet = false }
        )
    }
}
