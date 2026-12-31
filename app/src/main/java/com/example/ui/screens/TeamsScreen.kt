package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.components.BrandHeader
import com.example.ui.components.EsportsCard
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberBorder
import com.example.ui.theme.EmberSurface
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.TekoFontFamily
import com.example.ui.theme.TextMuted

@Composable
fun TeamsScreen(
    uiState: MainUiState,
    onUpdateTeamName: (Int, String) -> Unit,
    onResetDefaultTeams: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MahoganySurface,
            title = { Text(stringResource(R.string.teams_reset_title), color = Color.White) },
            text = {
                Text(
                    stringResource(R.string.teams_reset_message),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetDefaultTeams()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    modifier = Modifier.testTag("teams_confirm_reset_button"),
                ) {
                    Text(stringResource(R.string.action_reset))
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
                    title = stringResource(R.string.teams_title),
                    subtitle = stringResource(R.string.teams_subtitle),
                    trailing = {
                        IconButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.testTag("teams_reset_defaults_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = stringResource(R.string.teams_reset_defaults),
                                tint = GoldAccent,
                            )
                        }
                    },
                )
            }

            itemsIndexed(uiState.tournament.teams, key = { idx, _ -> idx }) { idx, teamName ->
                TeamSlotEditorRow(
                    slotIndex = idx,
                    savedName = teamName,
                    onSave = { newName -> onUpdateTeamName(idx, newName) },
                )
            }
        }
    }
}

@Composable
private fun TeamSlotEditorRow(
    slotIndex: Int,
    savedName: String,
    onSave: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var draft by remember(savedName) { mutableStateOf(savedName) }
    val isDirty = draft.trim() != savedName

    EsportsCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmberSurface,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = (slotIndex + 1).toString().padStart(2, '0'),
                        fontFamily = TekoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = GoldAccent,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.teams_slot_hint, slotIndex + 1)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onSave(draft)
                        focusManager.clearFocus()
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CrimsonPrimary,
                    unfocusedBorderColor = EmberBorder,
                    focusedContainerColor = EmberSurface,
                    unfocusedContainerColor = EmberSurface,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("team_name_input_$slotIndex"),
            )
            if (isDirty) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        onSave(draft)
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.testTag("team_save_button_$slotIndex"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.action_save),
                        tint = GoldAccent,
                    )
                }
            }
        }
    }
}
