package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CricketRepository
import com.example.data.MatchFilterState
import com.example.data.MatchRecord
import com.example.data.PitchReport
import com.example.data.PlayerRecord
import com.example.data.UiState
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AdminAccessState {
    data object SignedOut : AdminAccessState
    data object Checking : AdminAccessState
    data class Authorized(val user: FirebaseUser) : AdminAccessState
    data class Unauthorized(val user: FirebaseUser) : AdminAccessState
}

@OptIn(ExperimentalCoroutinesApi::class)
class CricketViewModel(
    private val repository: CricketRepository
) : ViewModel() {

    private val auth = Firebase.auth
    private val _pageLimit = MutableStateFlow(CricketRepository.DEFAULT_LIMIT)

    // Real-time public streams with two-tier CancellationException unwrapping
    val matchesState: StateFlow<UiState<List<MatchRecord>>> = _pageLimit
        .flatMapLatest { limit ->
            repository.observeMatches(limit)
                .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Matches stream error", fsError ?: error)
                    emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Failed to sync matches.")))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val playersState: StateFlow<UiState<List<PlayerRecord>>> = repository.observePlayers()
        .map<List<PlayerRecord>, UiState<List<PlayerRecord>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Players stream error", fsError ?: error)
            emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Failed to sync players.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val pitchReportsState: StateFlow<UiState<List<PitchReport>>> = repository.observePitchReports()
        .map<List<PitchReport>, UiState<List<PitchReport>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "PitchReports stream error", fsError ?: error)
            emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Failed to sync pitch reports.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // Dynamic filter options derived straight from live Firestore data
    val availableLeagues: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.leagueName }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableLeagueTypes: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.leagueType }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableFormats: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.format }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableTeams: StateFlow<List<String>> = matchesState.map { st ->
        val list = (st as? UiState.Success)?.data.orEmpty()
        (list.map { it.team1 } + list.map { it.team2 }).filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableVenues: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.venue }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availablePitches: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.pitchNo }.filter { it.isNotBlank() }.distinct()
            .sortedWith(compareBy<String> { it.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availablePitchTracks: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.pitchTrack }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableTimesOfDay: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.timeOfDay }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableSeasons: StateFlow<List<String>> = matchesState.map { st ->
        (st as? UiState.Success)?.data.orEmpty().map { it.season }.filter { it.isNotBlank() }.distinct().sortedDescending()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _filterState = MutableStateFlow(MatchFilterState())
    val filterState: StateFlow<MatchFilterState> = _filterState.asStateFlow()

    val filteredMatches: StateFlow<List<MatchRecord>> = combine(
        matchesState,
        _filterState
    ) { state, filter ->
        val all = (state as? UiState.Success)?.data ?: return@combine emptyList()
        val q = filter.searchQuery.trim().lowercase()
        all.filter { m ->
            val okSearch = q.isEmpty() ||
                m.team1.lowercase().contains(q) ||
                m.team2.lowercase().contains(q) ||
                m.leagueName.lowercase().contains(q) ||
                m.venue.lowercase().contains(q) ||
                m.matchNo.lowercase().contains(q) ||
                m.pitchTrack.lowercase().contains(q) ||
                m.pitchNo.lowercase().contains(q)

            val okLeague = filter.leagueNames.isEmpty() || m.leagueName in filter.leagueNames
            val okType = filter.leagueType.isNullOrBlank() || m.leagueType.equals(filter.leagueType, ignoreCase = true)
            val okFormat = filter.formats.isEmpty() || filter.formats.any { it.equals(m.format, ignoreCase = true) }
            val okTeam = filter.team.isNullOrBlank() ||
                m.team1.equals(filter.team, ignoreCase = true) ||
                m.team2.equals(filter.team, ignoreCase = true)
            val okVenue = filter.venue.isNullOrBlank() || m.venue.equals(filter.venue, ignoreCase = true)
            val okPitch = filter.pitchNo.isNullOrBlank() || m.pitchNo.equals(filter.pitchNo, ignoreCase = true)
            val okTrack = filter.pitchTrack.isNullOrBlank() || m.pitchTrack.equals(filter.pitchTrack, ignoreCase = true)
            val okTime = filter.timeOfDay.isNullOrBlank() || m.timeOfDay.equals(filter.timeOfDay, ignoreCase = true)
            val okSeason = filter.season.isNullOrBlank() || m.season.equals(filter.season, ignoreCase = true)
            val okStatus = filter.status.isNullOrBlank() || m.inferredStatus.equals(filter.status, ignoreCase = true)
            val okDate = filter.matchDate.isNullOrBlank() || m.matchDate == filter.matchDate

            okSearch && okLeague && okType && okFormat && okTeam && okVenue &&
                okPitch && okTrack && okTime && okSeason && okStatus && okDate
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Admin access & feedback state
    private val _adminAccess = MutableStateFlow<AdminAccessState>(
        if (auth.currentUser == null) AdminAccessState.SignedOut else AdminAccessState.Checking
    )
    val adminAccess: StateFlow<AdminAccessState> = _adminAccess.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        verifyCurrentAdmin(firebaseAuth.currentUser)
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
    }

    private fun verifyCurrentAdmin(user: FirebaseUser?) {
        if (user == null) {
            _adminAccess.value = AdminAccessState.SignedOut
            return
        }
        _adminAccess.value = AdminAccessState.Checking
        viewModelScope.launch {
            val allowed = repository.verifyIsAdmin(user.uid, user.email, user.isEmailVerified)
            if (auth.currentUser?.uid == user.uid) {
                _adminAccess.value = if (allowed) AdminAccessState.Authorized(user) else AdminAccessState.Unauthorized(user)
            }
        }
    }

    fun onAuthStateRefreshRequested() = verifyCurrentAdmin(auth.currentUser)
    fun loadMoreMatches() = _pageLimit.update { it + 150L }

    // --- FILTER ACTIONS ---
    fun updateSearchQuery(query: String) = _filterState.update { it.copy(searchQuery = query) }
    fun updateStatusQuick(status: String?) = _filterState.update { it.copy(status = status) }
    fun applyFilters(next: MatchFilterState) {
        _filterState.value = next.copy(searchQuery = _filterState.value.searchQuery)
    }
    fun removeLeague(name: String) = _filterState.update { it.copy(leagueNames = it.leagueNames - name) }
    fun removeFormat(fmt: String) = _filterState.update { it.copy(formats = it.formats - fmt) }
    fun clearLeagueType() = _filterState.update { it.copy(leagueType = null) }
    fun clearTeam() = _filterState.update { it.copy(team = null) }
    fun clearVenue() = _filterState.update { it.copy(venue = null) }
    fun clearPitch() = _filterState.update { it.copy(pitchNo = null) }
    fun clearPitchTrack() = _filterState.update { it.copy(pitchTrack = null) }
    fun clearTimeOfDay() = _filterState.update { it.copy(timeOfDay = null) }
    fun clearSeason() = _filterState.update { it.copy(season = null) }
    fun clearStatus() = _filterState.update { it.copy(status = null) }
    fun clearDate() = _filterState.update { it.copy(matchDate = null) }
    fun clearAllFilters() { _filterState.value = MatchFilterState() }
    fun clearFeedback() { _feedbackMessage.value = null }
    fun postFeedback(msg: String) { _feedbackMessage.value = msg }

    fun nextPlayerId(): Long {
        val current = (playersState.value as? UiState.Success)?.data.orEmpty()
        return (current.maxOfOrNull { it.playerId } ?: 100L) + 1L
    }

    // --- ADMIN MUTATIONS (ALL MERGE-SAFE) ---
    fun saveMatch(record: MatchRecord, isNew: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveMatch(record, isNew)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (isNew) "Match published live." else "Match updated (existing fields preserved)."
                onDone()
            }.onFailure { _feedbackMessage.value = friendlyFirestoreMessage(it, "Could not save match.") }
        }
    }

    fun deleteMatch(match: MatchRecord) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteMatch(match.id)
            _isBusy.value = false
            res.onSuccess { _feedbackMessage.value = "Match \"${match.displayTitle}\" deleted." }
                .onFailure { _feedbackMessage.value = friendlyFirestoreMessage(it, "Could not delete match.") }
        }
    }

    fun savePlayer(player: PlayerRecord, isNew: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.savePlayer(player, isNew)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (isNew) "Player #${player.playerId} added." else "Player updated (merged)."
                onDone()
            }.onFailure { _feedbackMessage.value = friendlyFirestoreMessage(it, "Could not save player.") }
        }
    }

    fun deletePlayer(player: PlayerRecord) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deletePlayer(player.docId)
            _isBusy.value = false
            res.onSuccess { _feedbackMessage.value = "Player \"${player.name}\" deleted." }
                .onFailure { _feedbackMessage.value = friendlyFirestoreMessage(it, "Could not delete player.") }
        }
    }

    fun savePitchReport(report: PitchReport, isNew: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.savePitchReport(report, isNew)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (isNew) "Pitch report saved." else "Pitch report updated (merged)."
                onDone()
            }.onFailure { _feedbackMessage.value = friendlyFirestoreMessage(it, "Could not save pitch report.") }
        }
    }

    fun deletePitchReport(report: PitchReport) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deletePitchReport(report.id)
            _isBusy.value = false
            res.onSuccess { _feedbackMessage.value = "Pitch report deleted." }
                .onFailure { _feedbackMessage.value = friendlyFirestoreMessage(it, "Could not delete pitch report.") }
        }
    }

    fun seedSampleDataset() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.seedSamplePitchStatsDataset()
            _isBusy.value = false
            res.onSuccess { count ->
                _feedbackMessage.value = "Seeded $count matches, 6 players & 3 pitch reports."
            }.onFailure { _feedbackMessage.value = friendlyFirestoreMessage(it, "Failed to seed sample data.") }
        }
    }

    private companion object {
        const val TAG = "CricketVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
