package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedFilterSheet(
    currentFilter: MatchFilterState,
    leagues: List<String>,
    leagueTypes: List<String>,
    formats: List<String>,
    teams: List<String>,
    venues: List<String>,
    pitches: List<String>,
    tracks: List<String>,
    timesOfDay: List<String>,
    seasons: List<String>,
    onApply: (MatchFilterState) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(currentFilter) { mutableStateOf(currentFilter) }
    var dateInput by remember(currentFilter.matchDate) { mutableStateOf(currentFilter.matchDate.orEmpty()) }
    val statusOptions = listOf("Upcoming", "Live", "Completed", "Abandoned")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Advanced Match Filters", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }
            Text(
                text = "Combines every selected category using AND logic. Options are live from Firestore.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FilterSection("Match Status")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    statusOptions.forEach { st ->
                        val selected = draft.status.equals(st, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { draft = draft.copy(status = if (selected) null else st) },
                            label = { Text(st) }
                        )
                    }
                }

                if (formats.isNotEmpty()) {
                    FilterSection("Format")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        formats.forEach { fmt ->
                            val selected = fmt in draft.formats
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(formats = if (selected) draft.formats - fmt else draft.formats + fmt)
                                },
                                label = { Text(fmt) }
                            )
                        }
                    }
                }

                if (leagues.isNotEmpty()) {
                    FilterSection("League / Tournament")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        leagues.forEach { lg ->
                            val selected = lg in draft.leagueNames
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(leagueNames = if (selected) draft.leagueNames - lg else draft.leagueNames + lg)
                                },
                                label = { Text(lg) }
                            )
                        }
                    }
                }

                if (leagueTypes.isNotEmpty()) {
                    FilterSection("League Type")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        leagueTypes.forEach { lt ->
                            val selected = draft.leagueType == lt
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(leagueType = if (selected) null else lt) },
                                label = { Text(lt) }
                            )
                        }
                    }
                }

                if (teams.isNotEmpty()) {
                    FilterSection("Team (Team 1 or Team 2)")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        teams.forEach { team ->
                            val selected = draft.team == team
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(team = if (selected) null else team) },
                                label = { Text(team) }
                            )
                        }
                    }
                }

                if (venues.isNotEmpty()) {
                    FilterSection("Venue / Stadium")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        venues.forEach { venue ->
                            val selected = draft.venue == venue
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(venue = if (selected) null else venue) },
                                label = { Text(venue) }
                            )
                        }
                    }
                }

                if (pitches.isNotEmpty()) {
                    FilterSection("Pitch Number")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pitches.forEach { p ->
                            val selected = draft.pitchNo == p
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(pitchNo = if (selected) null else p) },
                                label = { Text("Pitch #$p") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }
                }

                if (tracks.isNotEmpty()) {
                    FilterSection("Pitch Track / Soil")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tracks.forEach { tr ->
                            val selected = draft.pitchTrack == tr
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(pitchTrack = if (selected) null else tr) },
                                label = { Text(tr) }
                            )
                        }
                    }
                }

                if (timesOfDay.isNotEmpty()) {
                    FilterSection("Time of Day")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        timesOfDay.forEach { tod ->
                            val selected = draft.timeOfDay == tod
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(timeOfDay = if (selected) null else tod) },
                                label = { Text(tod) }
                            )
                        }
                    }
                }

                if (seasons.isNotEmpty()) {
                    FilterSection("Season / Year")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        seasons.forEach { s ->
                            val selected = draft.season == s
                            FilterChip(
                                selected = selected,
                                onClick = { draft = draft.copy(season = if (selected) null else s) },
                                label = { Text(s) }
                            )
                        }
                    }
                }

                FilterSection("Match Date")
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it.take(10) },
                    label = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                    trailingIcon = {
                        if (dateInput.isNotEmpty()) {
                            IconButton(onClick = { dateInput = "" }) { Icon(Icons.Default.Close, contentDescription = "Clear") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        draft = MatchFilterState()
                        dateInput = ""
                        onClearAll()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).testTag("clear_all_filters_button")
                ) {
                    Icon(Icons.Outlined.FilterAltOff, contentDescription = null)
                    Text(" Clear All")
                }
                Button(
                    onClick = {
                        onApply(draft.copy(matchDate = dateInput.trim().takeIf { it.isNotEmpty() }))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).testTag("apply_filters_button")
                ) {
                    Text("Apply Filters")
                }
            }
        }
    }
}

@Composable
private fun FilterSection(title: String) {
    Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun ActiveFilterChipsRow(
    filter: MatchFilterState,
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
    modifier: Modifier = Modifier
) {
    if (filter.activeCategoryCount == 0) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filter.status?.let { Chip(it, onClearStatus) }
        filter.leagueNames.forEach { Chip(it) { onRemoveLeague(it) } }
        filter.leagueType?.let { Chip(it, onClearLeagueType) }
        filter.formats.forEach { Chip(it) { onRemoveFormat(it) } }
        filter.team?.let { Chip(it, onClearTeam) }
        filter.venue?.let { Chip(it, onClearVenue) }
        filter.pitchNo?.let { Chip("Pitch #$it", onClearPitch) }
        filter.pitchTrack?.let { Chip(it, onClearTrack) }
        filter.timeOfDay?.let { Chip(it, onClearTime) }
        filter.season?.let { Chip(it, onClearSeason) }
        filter.matchDate?.let { Chip(it, onClearDate) }
    }
}

@Composable
private fun Chip(label: String, onRemove: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove $label") }
    )
}
