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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.MatchRecord
import com.example.data.PitchReport
import com.example.data.PlayerRecord
import com.example.data.UiState
import com.example.data.launchInteractiveGoogleSignIn
import com.example.data.signOutAdmin
import com.example.ui.AdminAccessState
import com.example.ui.components.MatchCard
import com.example.ui.theme.FloodlightAmber
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.TurfEmerald

@Composable
fun AdminScreen(
    adminAccess: AdminAccessState,
    matchesState: UiState<List<MatchRecord>>,
    playersState: UiState<List<PlayerRecord>>,
    pitchReportsState: UiState<List<PitchReport>>,
    isBusy: Boolean,
    nextPlayerId: Long,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSaveMatch: (MatchRecord, Boolean, () -> Unit) -> Unit,
    onDeleteMatch: (MatchRecord) -> Unit,
    onSavePlayer: (PlayerRecord, Boolean, () -> Unit) -> Unit,
    onDeletePlayer: (PlayerRecord) -> Unit,
    onSavePitchReport: (PitchReport, Boolean, () -> Unit) -> Unit,
    onDeletePitchReport: (PitchReport) -> Unit,
    onSeedSampleData: () -> Unit,
    onOpenMatch: (MatchRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    when (adminAccess) {
        is AdminAccessState.SignedOut -> {
            AdminSignInView(
                onSignInClick = { setLoading ->
                    setLoading(true)
                    launchInteractiveGoogleSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = { setLoading(false); onAuthSuccess() },
                        onAuthError = { msg -> setLoading(false); onAuthError(msg) },
                        onAuthCancelled = { setLoading(false) }
                    )
                },
                modifier = modifier
            )
        }

        is AdminAccessState.Checking -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = TurfEmerald)
                    Text("Verifying admin role…", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        is AdminAccessState.Unauthorized -> {
            Box(
                modifier = modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, null, tint = LiveCrimson, modifier = Modifier.size(44.dp))
                        Text("Access Restricted", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Signed in as ${adminAccess.user.email ?: "Unknown"}. This account is not registered as an administrator; write operations are blocked by Firestore Security Rules.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { signOutAdmin(credentialManager, scope) { onAuthSuccess() } },
                            modifier = Modifier.testTag("unauthorized_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        is AdminAccessState.Authorized -> {
            AuthorizedAdminDashboard(
                adminEmail = adminAccess.user.email ?: "Admin",
                matches = (matchesState as? UiState.Success)?.data.orEmpty(),
                players = (playersState as? UiState.Success)?.data.orEmpty(),
                reports = (pitchReportsState as? UiState.Success)?.data.orEmpty(),
                isBusy = isBusy,
                nextPlayerId = nextPlayerId,
                onSignOut = { signOutAdmin(credentialManager, scope) { onAuthSuccess() } },
                onSaveMatch = onSaveMatch,
                onDeleteMatch = onDeleteMatch,
                onSavePlayer = onSavePlayer,
                onDeletePlayer = onDeletePlayer,
                onSavePitchReport = onSavePitchReport,
                onDeletePitchReport = onDeletePitchReport,
                onSeedSampleData = onSeedSampleData,
                onOpenMatch = onOpenMatch,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AdminSignInView(
    onSignInClick: ((Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    color = TurfEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.AdminPanelSettings, null, tint = TurfEmerald, modifier = Modifier.size(34.dp))
                    }
                }
                Text("ADMIN CONTROL CENTER", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Authorized admins sign in with Google to add, edit, or remove matches, players, and pitch reports. Public registration is disabled and every write is protected by Firestore Security Rules.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { onSignInClick { isLoading = it } },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorizedAdminDashboard(
    adminEmail: String,
    matches: List<MatchRecord>,
    players: List<PlayerRecord>,
    reports: List<PitchReport>,
    isBusy: Boolean,
    nextPlayerId: Long,
    onSignOut: () -> Unit,
    onSaveMatch: (MatchRecord, Boolean, () -> Unit) -> Unit,
    onDeleteMatch: (MatchRecord) -> Unit,
    onSavePlayer: (PlayerRecord, Boolean, () -> Unit) -> Unit,
    onDeletePlayer: (PlayerRecord) -> Unit,
    onSavePitchReport: (PitchReport, Boolean, () -> Unit) -> Unit,
    onDeletePitchReport: (PitchReport) -> Unit,
    onSeedSampleData: () -> Unit,
    onOpenMatch: (MatchRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Matches", "Players", "Pitch Reports")

    var editingMatch by remember { mutableStateOf<Pair<MatchRecord?, Boolean>?>(null) }
    var editingPlayer by remember { mutableStateOf<Pair<PlayerRecord?, Boolean>?>(null) }
    var editingReport by remember { mutableStateOf<Pair<PitchReport?, Boolean>?>(null) }

    var pendingDeleteMatch by remember { mutableStateOf<MatchRecord?>(null) }
    var pendingDeletePlayer by remember { mutableStateOf<PlayerRecord?>(null) }
    var pendingDeleteReport by remember { mutableStateOf<PitchReport?>(null) }

    val uniqueVenues = remember(matches, reports) {
        (matches.map { it.venue } + reports.map { it.venue }).filter { it.isNotBlank() }.distinct().size
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> editingMatch = null to true
                        1 -> editingPlayer = null to true
                        else -> editingReport = null to true
                    }
                },
                icon = { Icon(Icons.Default.Add, null) },
                text = {
                    Text(
                        when (selectedTab) {
                            0 -> "Add Match"
                            1 -> "Add Player"
                            else -> "Add Report"
                        }
                    )
                },
                containerColor = TurfEmerald,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("admin_fab_add")
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Admin Header + KPI Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Admin Control Center", style = MaterialTheme.typography.headlineMedium)
                        Text(adminEmail, style = MaterialTheme.typography.labelSmall, color = TurfEmerald)
                    }
                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_sign_out_button")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, "Sign Out")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiChip("MATCHES", "${matches.size}", TurfEmerald, Modifier.weight(1f))
                    KpiChip("PLAYERS", "${players.size}", TurfEmerald, Modifier.weight(1f))
                    KpiChip("REPORTS", "${reports.size}", FloodlightAmber, Modifier.weight(1f))
                    KpiChip("VENUES", "$uniqueVenues", FloodlightAmber, Modifier.weight(1f))
                }
                if (matches.isEmpty() && players.isEmpty() && reports.isEmpty()) {
                    OutlinedButton(
                        onClick = onSeedSampleData,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("seed_dataset_button")
                    ) {
                        Icon(Icons.Outlined.Storage, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Load Sample PitchStats Dataset")
                    }
                }
            }

            SecondaryTabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
                }
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(matches, key = { it.id }) { m ->
                        MatchCard(
                            match = m,
                            onClick = { onOpenMatch(m) },
                            trailingActions = {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editingMatch = m to false }) {
                                        Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    TextButton(
                                        onClick = { pendingDeleteMatch = m },
                                        colors = ButtonDefaults.textButtonColors(contentColor = LiveCrimson)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete")
                                    }
                                }
                            }
                        )
                    }
                }

                1 -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(players, key = { it.docId }) { p ->
                        PlayerCard(
                            player = p,
                            trailingActions = {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editingPlayer = p to false }) {
                                        Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    TextButton(
                                        onClick = { pendingDeletePlayer = p },
                                        colors = ButtonDefaults.textButtonColors(contentColor = LiveCrimson)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete")
                                    }
                                }
                            }
                        )
                    }
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(reports, key = { it.id }) { r ->
                        PitchReportCard(
                            report = r,
                            trailingActions = {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editingReport = r to false }) {
                                        Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    TextButton(
                                        onClick = { pendingDeleteReport = r },
                                        colors = ButtonDefaults.textButtonColors(contentColor = LiveCrimson)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete")
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal Editors
    editingMatch?.let { (existing, isNew) ->
        MatchEditorDialog(
            existing = existing,
            isBusy = isBusy,
            onDismiss = { editingMatch = null },
            onSave = { updated -> onSaveMatch(updated, isNew) { editingMatch = null } }
        )
    }
    editingPlayer?.let { (existing, isNew) ->
        PlayerEditorDialog(
            existing = existing,
            suggestedPlayerId = nextPlayerId,
            isBusy = isBusy,
            onDismiss = { editingPlayer = null },
            onSave = { updated -> onSavePlayer(updated, isNew) { editingPlayer = null } }
        )
    }
    editingReport?.let { (existing, isNew) ->
        PitchReportEditorDialog(
            existing = existing,
            isBusy = isBusy,
            onDismiss = { editingReport = null },
            onSave = { updated -> onSavePitchReport(updated, isNew) { editingReport = null } }
        )
    }

    // Delete Confirmations
    pendingDeleteMatch?.let { m ->
        ConfirmDeleteDialog(
            title = "Delete Match?",
            body = "Permanently remove \"${m.displayTitle}\" from Firestore for all viewers?",
            onCancel = { pendingDeleteMatch = null },
            onConfirm = { onDeleteMatch(m); pendingDeleteMatch = null }
        )
    }
    pendingDeletePlayer?.let { p ->
        ConfirmDeleteDialog(
            title = "Delete Player?",
            body = "Permanently remove ${p.name} (#${p.playerId}) from the Master Player Database?",
            onCancel = { pendingDeletePlayer = null },
            onConfirm = { onDeletePlayer(p); pendingDeletePlayer = null }
        )
    }
    pendingDeleteReport?.let { r ->
        ConfirmDeleteDialog(
            title = "Delete Pitch Report?",
            body = "Permanently remove ${r.venue} (Pitch #${r.pitchNo}) report?",
            onCancel = { pendingDeleteReport = null },
            onConfirm = { onDeletePitchReport(r); pendingDeleteReport = null }
        )
    }
}

@Composable
private fun KpiChip(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(title: String, body: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson)) {
                Text("Delete")
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } }
    )
}
