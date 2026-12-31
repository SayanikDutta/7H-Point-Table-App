package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AiTeamResult
import com.example.data.ScoringRules
import com.example.ui.AiPhase
import com.example.ui.MainUiState
import com.example.ui.PickedImage
import com.example.ui.components.BadgeChip
import com.example.ui.components.BrandHeader
import com.example.ui.components.EsportsCard
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberBorder
import com.example.ui.theme.EmberSurface
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TekoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun AiModeScreen(
    uiState: MainUiState,
    onAddLobbyImages: (List<Uri>) -> Unit,
    onRemoveLobbyImage: (Uri) -> Unit,
    onAddResultImages: (List<Uri>) -> Unit,
    onRemoveResultImage: (Uri) -> Unit,
    onClearScreenshots: () -> Unit,
    onSelectTargetMatch: (Int?) -> Unit,
    onAnalyze: () -> Unit,
    onUpdateReviewSlot: (Int, Int) -> Unit,
    onUpdateReviewRank: (Int, Int?) -> Unit,
    onUpdateReviewKills: (Int, Int) -> Unit,
    onRemoveReviewResult: (Int) -> Unit,
    onDiscardReview: () -> Unit,
    onApplyReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lobbyPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        onAddLobbyImages(uris)
    }

    val resultPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        onAddResultImages(uris)
    }

    val ai = uiState.aiMode
    val matchCount = uiState.tournament.matches.size
    val newMatchNumber = matchCount + 1

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                BrandHeader(
                    title = stringResource(R.string.ai_title),
                    subtitle = stringResource(R.string.ai_subtitle),
                    trailing = {
                        if (ai.hasAnyImages && ai.phase !is AiPhase.Analyzing) {
                            TextButton(
                                onClick = onClearScreenshots,
                                modifier = Modifier.testTag("ai_clear_all_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_clear_all_shots),
                                    color = TextMuted,
                                )
                            }
                        }
                    },
                )
            }

            // Hero explainer banner
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = CrimsonContainer,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(CrimsonBright, GoldAccent.copy(alpha = 0.6f)))
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        CrimsonDeep.copy(alpha = 0.55f),
                                        MahoganySurface.copy(alpha = 0.9f),
                                    )
                                )
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GoldContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            BadgeChip(
                                text = stringResource(R.string.ai_hero_badge),
                                containerColor = GoldAccent,
                                contentColor = Color(0xFF180705),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.ai_hero_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Upload Section 1: Lobby Screenshots
            item {
                ScreenshotUploadCard(
                    title = stringResource(R.string.ai_lobby_title),
                    hint = stringResource(R.string.ai_lobby_hint),
                    icon = Icons.Filled.Groups,
                    images = ai.lobbyImages,
                    thumbDescRes = R.string.ai_lobby_thumb_desc,
                    pickTestTag = "ai_pick_lobby_button",
                    enabled = ai.phase !is AiPhase.Analyzing,
                    onPick = {
                        lobbyPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemove = onRemoveLobbyImage,
                )
            }

            // Upload Section 2: End Result Screenshots
            item {
                ScreenshotUploadCard(
                    title = stringResource(R.string.ai_result_title),
                    hint = stringResource(R.string.ai_result_hint),
                    icon = Icons.Filled.Scoreboard,
                    images = ai.resultImages,
                    thumbDescRes = R.string.ai_result_thumb_desc,
                    pickTestTag = "ai_pick_result_button",
                    enabled = ai.phase !is AiPhase.Analyzing,
                    onPick = {
                        resultPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemove = onRemoveResultImage,
                )
            }

            // Target Match selector
            item {
                EsportsCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.ai_target_match_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = ai.targetMatchIndex == null,
                                onClick = { onSelectTargetMatch(null) },
                                label = {
                                    Text(stringResource(R.string.ai_new_match_option, newMatchNumber))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonPrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = EmberSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = ai.targetMatchIndex == null,
                                    borderColor = EmberBorder,
                                    selectedBorderColor = CrimsonBright,
                                ),
                                modifier = Modifier.testTag("ai_target_new_match_chip"),
                            )
                            for (i in 0 until matchCount) {
                                FilterChip(
                                    selected = ai.targetMatchIndex == i,
                                    onClick = { onSelectTargetMatch(i) },
                                    label = { Text(stringResource(R.string.match_label, i + 1)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonPrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = EmberSurface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = ai.targetMatchIndex == i,
                                        borderColor = EmberBorder,
                                        selectedBorderColor = CrimsonBright,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Analyze button
            if (ai.phase !is AiPhase.Review) {
                item {
                    Button(
                        onClick = onAnalyze,
                        enabled = ai.hasAnyImages && ai.phase !is AiPhase.Analyzing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(54.dp)
                            .testTag("ai_analyze_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPrimary,
                            disabledContainerColor = EmberSurface,
                            disabledContentColor = TextMuted,
                        ),
                    ) {
                        if (ai.phase is AiPhase.Analyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (ai.hasAnyImages) GoldAccent else TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (ai.phase is AiPhase.Analyzing) {
                                stringResource(R.string.ai_analyzing_title)
                            } else {
                                stringResource(R.string.ai_analyze_button)
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }

            // Phase cards
            when (val phase = ai.phase) {
                AiPhase.Idle -> Unit

                AiPhase.Analyzing -> {
                    item {
                        EsportsCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            borderColor = CrimsonPrimary,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(
                                    color = GoldAccent,
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 3.dp,
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.ai_analyzing_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = stringResource(R.string.ai_analyzing_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                is AiPhase.Error -> {
                    item {
                        EsportsCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            containerColor = CrimsonContainer,
                            borderColor = CrimsonBright,
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = CrimsonBright,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.ai_error_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = phase.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = onAnalyze,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("ai_retry_button"),
                                    border = BorderStroke(1.dp, CrimsonBright),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                ) {
                                    Text(stringResource(R.string.ai_retry_button))
                                }
                            }
                        }
                    }
                }

                is AiPhase.Review -> {
                    item {
                        EsportsCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            containerColor = SuccessContainer,
                            borderColor = SuccessGreen.copy(alpha = 0.6f),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.ai_review_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = phase.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (phase.warnings.isNotEmpty()) {
                        item {
                            EsportsCard(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                containerColor = WarningContainer,
                                borderColor = WarningAmber.copy(alpha = 0.6f),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.ai_warnings_title),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = WarningAmber,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    phase.warnings.forEach { warn ->
                                        Text(
                                            text = "• $warn",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(phase.results, key = { it.id }) { item ->
                        AiReviewRowCard(
                            item = item,
                            teamNames = uiState.tournament.teams,
                            onSelectSlot = { slot -> onUpdateReviewSlot(item.id, slot) },
                            onRankChange = { r -> onUpdateReviewRank(item.id, r) },
                            onKillsChange = { k -> onUpdateReviewKills(item.id, k) },
                            onRemove = { onRemoveReviewResult(item.id) },
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onDiscardReview,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("ai_discard_review_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EmberBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            ) {
                                Text(stringResource(R.string.ai_clear_review))
                            }
                            Button(
                                onClick = onApplyReview,
                                enabled = phase.results.any { it.slotIndex in 0 until ScoringRules.TEAM_COUNT },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("ai_apply_results_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val target = ai.targetMatchIndex
                                Text(
                                    text = if (target == null) {
                                        stringResource(R.string.ai_apply_new_button, newMatchNumber)
                                    } else {
                                        stringResource(R.string.ai_apply_button, target + 1)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenshotUploadCard(
    title: String,
    hint: String,
    icon: ImageVector,
    images: List<PickedImage>,
    thumbDescRes: Int,
    pickTestTag: String,
    enabled: Boolean,
    onPick: () -> Unit,
    onRemove: (Uri) -> Unit,
) {
    EsportsCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmberSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = CrimsonBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }

                if (images.isNotEmpty()) {
                    BadgeChip(
                        text = "${images.size}",
                        containerColor = CrimsonPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (images.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(images, key = { _, img -> img.uri.toString() }) { idx, img ->
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmberSurface),
                        ) {
                            val thumb = img.thumbnail
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb.asImageBitmap(),
                                    contentDescription = stringResource(thumbDescRes, idx + 1),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            IconButton(
                                onClick = { onRemove(img.uri) },
                                enabled = enabled,
                                modifier = Modifier.align(Alignment.TopEnd),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.72f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.ai_remove_image_desc),
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedButton(
                onClick = onPick,
                enabled = enabled && images.size < 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(pickTestTag),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmberBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (images.isEmpty()) {
                        stringResource(R.string.ai_add_screenshots)
                    } else {
                        stringResource(R.string.ai_add_more)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun AiReviewRowCard(
    item: AiTeamResult,
    teamNames: List<String>,
    onSelectSlot: (Int) -> Unit,
    onRankChange: (Int?) -> Unit,
    onKillsChange: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var slotMenuExpanded by remember { mutableStateOf(false) }

    val badgeColor = when (item.confidence) {
        "HIGH" -> SuccessGreen
        "LOW" -> CrimsonBright
        else -> WarningAmber
    }
    val badgeBg = when (item.confidence) {
        "HIGH" -> SuccessContainer
        "LOW" -> CrimsonContainer
        else -> WarningContainer
    }
    val assignedLabel = if (item.slotIndex in teamNames.indices) {
        "${item.slotIndex + 1}. ${teamNames[item.slotIndex]}"
    } else {
        stringResource(R.string.ai_unassigned)
    }

    EsportsCard(
        modifier = Modifier.padding(horizontal = 16.dp),
        borderColor = if (item.slotIndex < 0) WarningAmber.copy(alpha = 0.7f) else EmberBorder,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    BadgeChip(
                        text = item.confidence,
                        containerColor = badgeBg,
                        contentColor = badgeColor,
                    )
                    Text(
                        text = stringResource(R.string.ai_detected_prefix, item.detectedName),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Slot assignment dropdown button
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { slotMenuExpanded = true },
                    shape = RoundedCornerShape(10.dp),
                    color = EmberSurface,
                    border = BorderStroke(
                        1.dp,
                        if (item.slotIndex < 0) WarningAmber else EmberBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = assignedLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (item.slotIndex < 0) WarningAmber else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.ai_pick_slot_label),
                            tint = TextMuted,
                        )
                    }
                }
                DropdownMenu(
                    expanded = slotMenuExpanded,
                    onDismissRequest = { slotMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ai_unassigned)) },
                        onClick = {
                            onSelectSlot(-1)
                            slotMenuExpanded = false
                        },
                    )
                    teamNames.forEachIndexed { idx, name ->
                        DropdownMenuItem(
                            text = { Text("${idx + 1}. $name") },
                            onClick = {
                                onSelectSlot(idx)
                                slotMenuExpanded = false
                            },
                        )
                    }
                }
            }

            if (item.matchedPlayers.isNotEmpty() || item.note.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                val metaText = buildString {
                    if (item.matchedPlayers.isNotEmpty()) {
                        append(item.matchedPlayers.joinToString(", "))
                    }
                    if (item.note.isNotEmpty()) {
                        if (isNotEmpty()) append(" • ")
                        append(item.note)
                    }
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Rank & Kills steppers + Live TP
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepperControl(
                    label = stringResource(R.string.rank_label),
                    valueText = item.rank?.let { "#$it" } ?: "—",
                    onDecrement = {
                        val next = when (val r = item.rank) {
                            null -> 12
                            1 -> null
                            else -> r - 1
                        }
                        onRankChange(next)
                    },
                    onIncrement = {
                        val next = when (val r = item.rank) {
                            null -> 1
                            12 -> 12
                            else -> r + 1
                        }
                        onRankChange(next)
                    },
                    modifier = Modifier.weight(1f),
                )

                StepperControl(
                    label = stringResource(R.string.kills_label),
                    valueText = item.kills.toString(),
                    onDecrement = { onKillsChange((item.kills - 1).coerceAtLeast(0)) },
                    onIncrement = { onKillsChange(item.kills + 1) },
                    modifier = Modifier.weight(1f),
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrimsonContainer,
                    border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${item.tp}",
                            fontFamily = TekoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            lineHeight = 24.sp,
                            color = GoldAccent,
                        )
                        Text(
                            text = "PP ${item.pp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperControl(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = EmberSurface,
        border = BorderStroke(1.dp, EmberBorder),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onDecrement) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease $label",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = valueText,
                    fontFamily = TekoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Color.White,
                )
                IconButton(onClick = onIncrement) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase $label",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
