package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.components.BrandHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberBorder
import com.example.ui.theme.EmberSurface
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MahoganySurface

@Composable
fun PosterScreen(
    uiState: MainUiState,
    onSavePoster: () -> Unit,
    onSharePoster: () -> Unit,
    onOpenAiMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val standings = uiState.tournament.standings
    val leader = standings.firstOrNull()
    val leaderName = if (leader != null && leader.tp > 0) leader.name else "—"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            BrandHeader(
                title = stringResource(R.string.poster_title),
                subtitle = stringResource(R.string.poster_subtitle),
                trailing = {
                    Surface(
                        onClick = onOpenAiMode,
                        modifier = Modifier.testTag("poster_ai_shortcut_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = CrimsonContainer,
                        border = BorderStroke(1.dp, CrimsonPrimary),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = stringResource(R.string.nav_ai_mode),
                                tint = GoldAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.nav_ai_mode),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }
                }
            )

            // Quick tournament snapshot strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile(
                    label = stringResource(R.string.poster_stat_matches),
                    value = uiState.tournament.scoredMatchCount.toString(),
                    modifier = Modifier.weight(0.85f),
                )
                StatTile(
                    label = stringResource(R.string.poster_stat_leader),
                    value = leaderName,
                    valueColor = GoldAccent,
                    modifier = Modifier.weight(1.4f),
                )
                StatTile(
                    label = stringResource(R.string.poster_stat_kills),
                    value = uiState.tournament.totalKills.toString(),
                    valueColor = CrimsonBright,
                    modifier = Modifier.weight(0.85f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Poster preview card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MahoganySurface,
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(CrimsonPrimary, EmberBorder, GoldAccent.copy(alpha = 0.5f)))
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(19.dp))
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    val bitmap = uiState.posterBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.poster_preview_desc),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CircularProgressIndicator(color = CrimsonPrimary)
                    }
                    if (uiState.isRenderingPoster && bitmap != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = GoldAccent,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Export Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onSavePoster,
                    enabled = uiState.posterBitmap != null && !uiState.isSavingPoster,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("poster_save_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                ) {
                    if (uiState.isSavingPoster) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.poster_download),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Button(
                    onClick = onSharePoster,
                    enabled = uiState.posterBitmap != null,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("poster_share_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberSurface,
                        contentColor = Color.White,
                    ),
                    border = BorderStroke(1.dp, EmberBorder),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.poster_share),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.poster_share),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
