package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MatchEntry
import com.example.data.ScoringRules
import com.example.ui.MainUiState
import com.example.ui.components.BadgeChip
import com.example.ui.components.BrandHeader
import com.example.ui.components.EsportsCard
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberBorder
import com.example.ui.theme.EmberSurface
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.TekoFontFamily
import com.example.ui.theme.TextMuted

@Composable
fun MatchesScreen(
    uiState: MainUiState,
    onSelectMatch: (Int) -> Unit,
    onAddMatch: () -> Unit,
    onUpdateEntry: (slotIndex: Int, rank: Int?, kills: Int) -> Unit,
    onResetAllResults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showResetDialog by remember { mutableStateOf(false) }

    val matches = uiState.tournament.matches
    val currentIdx = uiState.selectedMatchIndex.coerceIn(0, (matches.size - 1).coerceAtLeast(0))
    val currentMatch = matches.getOrNull(currentIdx).orEmpty()
    val scoredCount = currentMatch.values.count { it.hasScore }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MahoganySurface,
            title = { Text(stringResource(R.string.match_reset_title), color = Color.White) },
            text = {
                Text(
                    stringResource(R.string.match_reset_message),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetAllResults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    modifier = Modifier.testTag("matches_confirm_reset_button"),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextMuted)
                }
            },
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                BrandHeader(
                    title = stringResource(R.string.matches_title),
                    subtitle = stringResource(R.string.matches_subtitle),
                    trailing = {
                        IconButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.testTag("matches_reset_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = stringResource(R.string.match_reset_all),
                                tint = CrimsonBright,
                            )
                        }
                    },
                )
            }

            // Match Selector Bar + Add Match
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    matches.forEachIndexed { idx, _ ->
                        FilterChip(
                            selected = idx == currentIdx,
                            onClick = { onSelectMatch(idx) },
                            label = { Text(stringResource(R.string.match_label, idx + 1)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = EmberSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = idx == currentIdx,
                                borderColor = EmberBorder,
                                selectedBorderColor = CrimsonBright,
                            ),
                            modifier = Modifier.testTag("match_chip_$idx"),
                        )
                    }

                    OutlinedButton(
                        onClick = onAddMatch,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("matches_add_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmberBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.match_add))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BadgeChip(
                        text = stringResource(R.string.match_scored_summary, scoredCount),
                        containerColor = CrimsonContainer,
                        contentColor = Color.White,
                    )
                    Text(
                        text = "BOOYAH #1 = 12 PP",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                    )
                }
            }

            itemsIndexed(
                items = uiState.tournament.teams,
                key = { idx, _ -> "m${currentIdx}_s$idx" },
            ) { slotIdx, teamName ->
                val entry = currentMatch[slotIdx] ?: MatchEntry()
                MatchTeamRow(
                    slotIndex = slotIdx,
                    teamName = teamName,
                    entry = entry,
                    onUpdate = { rank, kills -> onUpdateEntry(slotIdx, rank, kills) },
                )
            }
        }
    }
}

@Composable
private fun MatchTeamRow(
    slotIndex: Int,
    teamName: String,
    entry: MatchEntry,
    onUpdate: (rank: Int?, kills: Int) -> Unit,
) {
    val rankText = entry.rank?.toString().orEmpty()
    val killsText = if (entry.kills == 0 && !entry.hasScore) "" else entry.kills.toString()

    EsportsCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (entry.rank == 1) GoldAccent else EmberSurface,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = (slotIndex + 1).toString().padStart(2, '0'),
                        fontFamily = TekoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = if (entry.rank == 1) Color(0xFF180705) else Color.White,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = teamName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.match_points_chip, entry.pp, entry.tp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.hasScore) GoldAccent else TextMuted,
                )
            }

            OutlinedTextField(
                value = rankText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(2)
                    val parsed = digits.toIntOrNull()?.coerceIn(1, ScoringRules.TEAM_COUNT)
                    onUpdate(parsed, entry.kills)
                },
                label = { Text(stringResource(R.string.match_col_rank), fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    textAlign = TextAlign.Center,
                    color = Color.White,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CrimsonPrimary,
                    unfocusedBorderColor = EmberBorder,
                    focusedContainerColor = EmberSurface,
                    unfocusedContainerColor = EmberSurface,
                    focusedLabelColor = GoldAccent,
                    unfocusedLabelColor = TextMuted,
                ),
                modifier = Modifier
                    .width(68.dp)
                    .testTag("match_rank_input_$slotIndex"),
            )

            OutlinedTextField(
                value = killsText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(3)
                    val parsed = digits.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    onUpdate(entry.rank, parsed)
                },
                label = { Text(stringResource(R.string.match_col_kills), fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    textAlign = TextAlign.Center,
                    color = Color.White,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CrimsonPrimary,
                    unfocusedBorderColor = EmberBorder,
                    focusedContainerColor = EmberSurface,
                    unfocusedContainerColor = EmberSurface,
                    focusedLabelColor = GoldAccent,
                    unfocusedLabelColor = TextMuted,
                ),
                modifier = Modifier
                    .width(68.dp)
                    .testTag("match_kills_input_$slotIndex"),
            )
        }
    }
}
