package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CricketRepository
import com.example.data.UiState
import com.example.ui.CricketViewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.PitchReportsScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.theme.PitchLedgerTheme
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    MATCHES("Matches", Icons.Filled.SportsCricket, Icons.Outlined.SportsCricket),
    PLAYERS("Players", Icons.Filled.Groups, Icons.Outlined.Groups),
    PITCHES("Pitches", Icons.Filled.Grass, Icons.Outlined.Grass),
    ADMIN("Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PitchLedgerTheme {
                PitchLedgerApp()
            }
        }
    }
}

@Composable
fun PitchLedgerApp() {
    val viewModel: CricketViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                CricketViewModel(CricketRepository(db))
            }
        }
    )

    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val playersState by viewModel.playersState.collectAsStateWithLifecycle()
    val pitchReportsState by viewModel.pitchReportsState.collectAsStateWithLifecycle()
    val filteredMatches by viewModel.filteredMatches.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()

    val leagues by viewModel.availableLeagues.collectAsStateWithLifecycle()
    val leagueTypes by viewModel.availableLeagueTypes.collectAsStateWithLifecycle()
    val formats by viewModel.availableFormats.collectAsStateWithLifecycle()
    val teams by viewModel.availableTeams.collectAsStateWithLifecycle()
    val venues by viewModel.availableVenues.collectAsStateWithLifecycle()
    val pitches by viewModel.availablePitches.collectAsStateWithLifecycle()
    val tracks by viewModel.availablePitchTracks.collectAsStateWithLifecycle()
    val timesOfDay by viewModel.availableTimesOfDay.collectAsStateWithLifecycle()
    val seasons by viewModel.availableSeasons.collectAsStateWithLifecycle()

    val adminAccess by viewModel.adminAccess.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var currentTabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    val currentTab = AppTab.entries.firstOrNull { it.name == currentTabName } ?: AppTab.HOME
    var selectedMatchId by rememberSaveable { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Live-updating match detail lookup
    val selectedMatch = remember(selectedMatchId, matchesState) {
        val id = selectedMatchId ?: return@remember null
        (matchesState as? UiState.Success)?.data?.firstOrNull { it.id == id }
    }

    if (selectedMatch != null) {
        MatchDetailScreen(
            match = selectedMatch,
            onBack = { selectedMatchId = null }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTabName = tab.name },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTabName = tab.name },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                when (currentTab) {
                    AppTab.HOME -> HomeScreen(
                        matchesState = matchesState,
                        playersState = playersState,
                        pitchReportsState = pitchReportsState,
                        onOpenMatch = { selectedMatchId = it.id },
                        onNavigateToMatches = { st ->
                            viewModel.updateStatusQuick(st)
                            currentTabName = AppTab.MATCHES.name
                        },
                        onNavigateToPlayers = { currentTabName = AppTab.PLAYERS.name },
                        onNavigateToPitches = { currentTabName = AppTab.PITCHES.name },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.MATCHES -> MatchesScreen(
                        matchesState = matchesState,
                        filteredMatches = filteredMatches,
                        filterState = filterState,
                        leagues = leagues,
                        leagueTypes = leagueTypes,
                        formats = formats,
                        teams = teams,
                        venues = venues,
                        pitches = pitches,
                        tracks = tracks,
                        timesOfDay = timesOfDay,
                        seasons = seasons,
                        onSearchChange = viewModel::updateSearchQuery,
                        onStatusQuickSelect = viewModel::updateStatusQuick,
                        onApplyFilters = viewModel::applyFilters,
                        onRemoveLeague = viewModel::removeLeague,
                        onRemoveFormat = viewModel::removeFormat,
                        onClearLeagueType = viewModel::clearLeagueType,
                        onClearTeam = viewModel::clearTeam,
                        onClearVenue = viewModel::clearVenue,
                        onClearPitch = viewModel::clearPitch,
                        onClearTrack = viewModel::clearPitchTrack,
                        onClearTime = viewModel::clearTimeOfDay,
                        onClearSeason = viewModel::clearSeason,
                        onClearStatus = viewModel::clearStatus,
                        onClearDate = viewModel::clearDate,
                        onClearAll = viewModel::clearAllFilters,
                        onLoadMore = viewModel::loadMoreMatches,
                        onOpenMatch = { selectedMatchId = it.id },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.PLAYERS -> PlayersScreen(
                        playersState = playersState,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.PITCHES -> PitchReportsScreen(
                        reportsState = pitchReportsState,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.ADMIN -> AdminScreen(
                        adminAccess = adminAccess,
                        matchesState = matchesState,
                        playersState = playersState,
                        pitchReportsState = pitchReportsState,
                        isBusy = isBusy,
                        nextPlayerId = viewModel.nextPlayerId(),
                        onAuthSuccess = viewModel::onAuthStateRefreshRequested,
                        onAuthError = viewModel::postFeedback,
                        onSaveMatch = viewModel::saveMatch,
                        onDeleteMatch = viewModel::deleteMatch,
                        onSavePlayer = viewModel::savePlayer,
                        onDeletePlayer = viewModel::deletePlayer,
                        onSavePitchReport = viewModel::savePitchReport,
                        onDeletePitchReport = viewModel::deletePitchReport,
                        onSeedSampleData = viewModel::seedSampleDataset,
                        onOpenMatch = { selectedMatchId = it.id },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
