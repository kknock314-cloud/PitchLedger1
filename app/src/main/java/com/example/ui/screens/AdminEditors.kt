package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InningsData
import com.example.data.MatchRecord
import com.example.data.PitchReport
import com.example.data.PlayerRecord

@Composable
fun MatchEditorDialog(
    existing: MatchRecord?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (MatchRecord) -> Unit
) {
    var leagueType by remember { mutableStateOf(existing?.leagueType ?: "Franchise") }
    var leagueName by remember { mutableStateOf(existing?.leagueName ?: "") }
    var format by remember { mutableStateOf(existing?.format ?: "T20") }
    var matchNo by remember { mutableStateOf(existing?.matchNo ?: "") }
    var season by remember { mutableStateOf(existing?.season ?: "2026") }
    var matchDate by remember { mutableStateOf(existing?.matchDate ?: "") }
    var status by remember { mutableStateOf(existing?.status?.ifBlank { existing.inferredStatus } ?: "Upcoming") }
    var team1 by remember { mutableStateOf(existing?.team1 ?: "") }
    var team2 by remember { mutableStateOf(existing?.team2 ?: "") }
    var venue by remember { mutableStateOf(existing?.venue ?: "") }
    var pitchNo by remember { mutableStateOf(existing?.pitchNo ?: "") }
    var pitchTrack by remember { mutableStateOf(existing?.pitchTrack ?: "") }
    var timeOfDay by remember { mutableStateOf(existing?.timeOfDay ?: "Night") }
    var pitchCondition by remember { mutableStateOf(existing?.pitchCondition ?: "") }
    var winner by remember { mutableStateOf(existing?.winner ?: "") }
    var matchResultMeta by remember { mutableStateOf(existing?.matchResultMeta ?: "") }

    // Optional quick innings summary edits (preserves batters/bowlers/rawExtra on merge!)
    var inn1Runs by remember { mutableStateOf(existing?.inn1?.runs?.takeIf { it > 0 }?.toString() ?: "") }
    var inn1Wkts by remember { mutableStateOf(existing?.inn1?.wkts?.toString() ?: "") }
    var inn1Overs by remember { mutableStateOf(existing?.inn1?.overs?.takeIf { it > 0 }?.toString() ?: "") }
    var inn2Runs by remember { mutableStateOf(existing?.inn2?.runs?.takeIf { it > 0 }?.toString() ?: "") }
    var inn2Wkts by remember { mutableStateOf(existing?.inn2?.wkts?.toString() ?: "") }
    var inn2Overs by remember { mutableStateOf(existing?.inn2?.overs?.takeIf { it > 0 }?.toString() ?: "") }

    val canSave = team1.isNotBlank() && team2.isNotBlank() && venue.isNotBlank() && !isBusy

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Match" else "Edit Match (Merge-Safe)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Preserves all existing nested innings, batters, bowlers & extra fields.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(leagueName, { leagueName = it }, label = { Text("League Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(matchNo, { matchNo = it }, label = { Text("Match No") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(leagueType, { leagueType = it }, label = { Text("League Type") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(format, { format = it }, label = { Text("Format") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(team1, { team1 = it }, label = { Text("Team 1 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(team2, { team2 = it }, label = { Text("Team 2 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(venue, { venue = it }, label = { Text("Venue / Stadium *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pitchNo, { pitchNo = it }, label = { Text("Pitch No") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(pitchTrack, { pitchTrack = it }, label = { Text("Pitch Track") }, singleLine = true, modifier = Modifier.weight(1.3f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(timeOfDay, { timeOfDay = it }, label = { Text("Time of Day") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(status, { status = it }, label = { Text("Status") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(pitchCondition, { pitchCondition = it }, label = { Text("Pitch Condition") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(season, { season = it }, label = { Text("Season") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(matchDate, { matchDate = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1.2f))
                }
                OutlinedTextField(winner, { winner = it }, label = { Text("Winner") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(matchResultMeta, { matchResultMeta = it }, label = { Text("Result Meta") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("1st Innings Summary (Optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(inn1Runs, { inn1Runs = it }, label = { Text("Runs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(inn1Wkts, { inn1Wkts = it }, label = { Text("Wkts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(inn1Overs, { inn1Overs = it }, label = { Text("Overs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("2nd Innings Summary (Optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(inn2Runs, { inn2Runs = it }, label = { Text("Runs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(inn2Wkts, { inn2Wkts = it }, label = { Text("Wkts") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(inn2Overs, { inn2Overs = it }, label = { Text("Overs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    val i1 = if (inn1Runs.isNotBlank() || existing?.inn1?.hasAnyData == true) {
                        (existing?.inn1 ?: InningsData()).copy(
                            runs = inn1Runs.toIntOrNull() ?: existing?.inn1?.runs ?: 0,
                            wkts = inn1Wkts.toIntOrNull() ?: existing?.inn1?.wkts ?: 0,
                            overs = inn1Overs.toDoubleOrNull() ?: existing?.inn1?.overs ?: 0.0
                        )
                    } else existing?.inn1

                    val i2 = if (inn2Runs.isNotBlank() || existing?.inn2?.hasAnyData == true) {
                        (existing?.inn2 ?: InningsData()).copy(
                            runs = inn2Runs.toIntOrNull() ?: existing?.inn2?.runs ?: 0,
                            wkts = inn2Wkts.toIntOrNull() ?: existing?.inn2?.wkts ?: 0,
                            overs = inn2Overs.toDoubleOrNull() ?: existing?.inn2?.overs ?: 0.0
                        )
                    } else existing?.inn2

                    onSave(
                        MatchRecord(
                            id = existing?.id.orEmpty(),
                            leagueType = leagueType,
                            format = format,
                            leagueName = leagueName,
                            matchNo = matchNo,
                            team1 = team1,
                            team2 = team2,
                            venue = venue,
                            pitchNo = pitchNo,
                            pitchTrack = pitchTrack,
                            timeOfDay = timeOfDay,
                            pitchCondition = pitchCondition,
                            winner = winner,
                            matchResultMeta = matchResultMeta,
                            matchDate = matchDate,
                            season = season,
                            status = status,
                            inn1 = i1,
                            inn2 = i2
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PlayerEditorDialog(
    existing: PlayerRecord?,
    suggestedPlayerId: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (PlayerRecord) -> Unit
) {
    var playerIdText by remember { mutableStateOf((existing?.playerId ?: suggestedPlayerId).toString()) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var role by remember { mutableStateOf(existing?.role ?: "Batter") }
    var batStyle by remember { mutableStateOf(existing?.batStyle ?: "") }
    var batPos by remember { mutableStateOf(existing?.batPos ?: "") }
    var bowlType by remember { mutableStateOf(existing?.bowlType ?: "") }
    var bowlStyle by remember { mutableStateOf(existing?.bowlStyle ?: "") }
    var team by remember { mutableStateOf(existing?.team ?: "") }
    var country by remember { mutableStateOf(existing?.country ?: "") }
    var aliasesText by remember { mutableStateOf(existing?.aliases?.joinToString(", ") ?: "") }

    val parsedId = playerIdText.toLongOrNull() ?: 0L
    val canSave = parsedId >= 1L && name.isNotBlank() && !isBusy

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Player" else "Edit Player") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        playerIdText, { playerIdText = it },
                        label = { Text("Player ID *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                    OutlinedTextField(role, { role = it }, label = { Text("Role") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(name, { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(team, { team = it }, label = { Text("Team") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(country, { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(batStyle, { batStyle = it }, label = { Text("Bat Style") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(batPos, { batPos = it }, label = { Text("Bat Pos") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(bowlType, { bowlType = it }, label = { Text("Bowl Type") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(bowlStyle, { bowlStyle = it }, label = { Text("Bowl Style") }, singleLine = true, modifier = Modifier.weight(1.2f))
                }
                OutlinedTextField(aliasesText, { aliasesText = it }, label = { Text("Aliases (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        PlayerRecord(
                            docId = existing?.docId.orEmpty(),
                            playerId = parsedId,
                            name = name,
                            role = role,
                            batStyle = batStyle,
                            batPos = batPos,
                            bowlType = bowlType,
                            bowlStyle = bowlStyle,
                            team = team,
                            country = country,
                            aliases = aliasesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PitchReportEditorDialog(
    existing: PitchReport?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (PitchReport) -> Unit
) {
    var venue by remember { mutableStateOf(existing?.venue ?: "") }
    var pitchNo by remember { mutableStateOf(existing?.pitchNo ?: "") }
    var pitchTrack by remember { mutableStateOf(existing?.pitchTrack ?: "") }
    var pitchCondition by remember { mutableStateOf(existing?.pitchCondition ?: "") }
    var avg1 by remember { mutableStateOf(existing?.avgFirstInn?.toString() ?: "") }
    var avg2 by remember { mutableStateOf(existing?.avgSecondInn?.toString() ?: "") }
    var pacePct by remember { mutableStateOf(existing?.paceWktPct?.toString() ?: "") }
    var spinPct by remember { mutableStateOf(existing?.spinWktPct?.toString() ?: "") }
    var tossTrend by remember { mutableStateOf(existing?.tossTrend ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    val canSave = venue.isNotBlank() && pitchNo.isNotBlank() && !isBusy

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Pitch Report" else "Edit Pitch Report") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(venue, { venue = it }, label = { Text("Venue *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pitchNo, { pitchNo = it }, label = { Text("Pitch No *") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(pitchTrack, { pitchTrack = it }, label = { Text("Track / Soil") }, singleLine = true, modifier = Modifier.weight(1.3f))
                }
                OutlinedTextField(pitchCondition, { pitchCondition = it }, label = { Text("Condition Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(avg1, { avg1 = it }, label = { Text("Avg 1st Inn") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(avg2, { avg2 = it }, label = { Text("Avg 2nd Inn") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pacePct, { pacePct = it }, label = { Text("Pace Wkt %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(spinPct, { spinPct = it }, label = { Text("Spin Wkt %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(tossTrend, { tossTrend = it }, label = { Text("Toss Trend") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Analyst Notes") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        PitchReport(
                            id = existing?.id.orEmpty(),
                            venue = venue,
                            pitchNo = pitchNo,
                            pitchTrack = pitchTrack,
                            pitchCondition = pitchCondition,
                            avgFirstInn = avg1.toDoubleOrNull(),
                            avgSecondInn = avg2.toDoubleOrNull(),
                            paceWktPct = pacePct.toDoubleOrNull(),
                            spinWktPct = spinPct.toDoubleOrNull(),
                            tossTrend = tossTrend,
                            notes = notes
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
