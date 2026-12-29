package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerRecord
import com.example.data.UiState
import com.example.ui.components.EmptyPitchState
import com.example.ui.theme.FloodlightAmber
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.TurfEmerald

@Composable
fun PlayersScreen(
    playersState: UiState<List<PlayerRecord>>,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf<String?>(null) }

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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, ID, team, alias…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear") }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("players_search_input")
            )
            val roles = remember(playersState) {
                (playersState as? UiState.Success)?.data.orEmpty()
                    .map { it.role }.filter { it.isNotBlank() }.distinct().sorted()
            }
            if (roles.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedRole == null,
                        onClick = { selectedRole = null },
                        label = { Text("All Roles") }
                    )
                    roles.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = if (selectedRole == role) null else role },
                            label = { Text(role) }
                        )
                    }
                }
            }
        }

        when (playersState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(playersState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = playersState.data.filter { p ->
                    val okRole = selectedRole == null || p.role.equals(selectedRole, true)
                    val okQuery = q.isEmpty() ||
                        p.name.lowercase().contains(q) ||
                        p.playerId.toString().contains(q) ||
                        p.team.lowercase().contains(q) ||
                        p.country.lowercase().contains(q) ||
                        p.aliases.any { it.lowercase().contains(q) }
                    okRole && okQuery
                }

                if (filtered.isEmpty()) {
                    EmptyPitchState(
                        title = "No players found",
                        subtitle = "The Master Player Database updates live as admins add player profiles."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.docId }) { player ->
                            PlayerCard(player)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerCard(
    player: PlayerRecord,
    modifier: Modifier = Modifier,
    trailingActions: @Composable (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(color = TurfEmerald.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            "#${player.playerId}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TurfEmerald,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(player.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (player.role.isNotBlank()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(6.dp)) {
                        Text(player.role.uppercase(), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                }
            }
            val meta = listOf(player.team, player.country, player.batPos).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (player.batStyle.isNotBlank()) {
                    Text("Bat: ${player.batStyle}", style = MaterialTheme.typography.labelSmall, color = FloodlightAmber)
                }
                if (player.bowlStyle.isNotBlank() || player.bowlType.isNotBlank()) {
                    Text(
                        "Bowl: ${listOf(player.bowlType, player.bowlStyle).filter { it.isNotBlank() }.joinToString(" · ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyInfo
                    )
                }
            }
            if (player.aliases.isNotEmpty()) {
                Text(
                    "Aliases: ${player.aliases.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (trailingActions != null) {
                Spacer(Modifier.height(2.dp))
                trailingActions()
            }
        }
    }
}
