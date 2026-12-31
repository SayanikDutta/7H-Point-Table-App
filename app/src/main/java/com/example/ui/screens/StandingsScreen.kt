package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TeamStanding
import com.example.data.formatWhatsAppStandings
import com.example.ui.MainUiState
import com.example.ui.components.BrandHeader
import com.example.ui.components.EsportsCard
import com.example.ui.components.RankMedalColor
import com.example.ui.theme.BronzeAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberBorder
import com.example.ui.theme.EmberBorderSubtle
import com.example.ui.theme.EmberSurface
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.SilverAccent
import com.example.ui.theme.TekoFontFamily
import com.example.ui.theme.TextMuted

@Composable
fun StandingsScreen(
    uiState: MainUiState,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val standings = uiState.tournament.standings
    val copiedMsg = stringResource(R.string.standings_copied)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        ) {
            item {
                BrandHeader(
                    title = stringResource(R.string.standings_title),
                    subtitle = stringResource(
                        R.string.standings_subtitle,
                        uiState.tournament.scoredMatchCount,
                    ),
                )
            }

            // Top 3 podium cards
            if (standings.size >= 3) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        PodiumCard(
                            rank = 2,
                            standing = standings[1],
                            accent = SilverAccent,
                            modifier = Modifier.weight(1f),
                        )
                        PodiumCard(
                            rank = 1,
                            standing = standings[0],
                            accent = GoldAccent,
                            elevated = true,
                            modifier = Modifier.weight(1.12f),
                        )
                        PodiumCard(
                            rank = 3,
                            standing = standings[2],
                            accent = BronzeAccent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Table header + rows inside a sleek esports card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    color = CrimsonContainer,
                    border = BorderStroke(1.dp, EmberBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderCell(stringResource(R.string.standings_col_rank), Modifier.width(34.dp))
                        HeaderCell(
                            stringResource(R.string.standings_col_team),
                            Modifier.weight(1f),
                            TextAlign.Start,
                        )
                        HeaderCell(stringResource(R.string.standings_col_booyah), Modifier.width(34.dp))
                        HeaderCell(stringResource(R.string.standings_col_kp), Modifier.width(40.dp))
                        HeaderCell(stringResource(R.string.standings_col_pp), Modifier.width(40.dp))
                        HeaderCell(stringResource(R.string.standings_col_tp), Modifier.width(46.dp))
                    }
                }
            }

            itemsIndexed(standings, key = { _, item -> item.slotIndex }) { index, item ->
                val isLast = index == standings.lastIndex
                val rowBg = if (index % 2 == 0) MahoganySurface else EmberSurface
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = if (isLast) {
                        RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                    } else {
                        RoundedCornerShape(0.dp)
                    },
                    color = rowBg,
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val rankColor = RankMedalColor(index + 1)
                            Text(
                                text = (index + 1).toString().padStart(2, '0'),
                                fontFamily = TekoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = rankColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(34.dp),
                            )
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (index < 3) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                            )
                            Text(
                                text = if (item.booyahs > 0) item.booyahs.toString() else "—",
                                fontFamily = TekoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = if (item.booyahs > 0) GoldAccent else TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(34.dp),
                            )
                            Text(
                                text = item.kp.toString().padStart(2, '0'),
                                fontFamily = TekoFontFamily,
                                fontSize = 20.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(40.dp),
                            )
                            Text(
                                text = item.pp.toString().padStart(2, '0'),
                                fontFamily = TekoFontFamily,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(40.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (index == 0 && item.tp > 0) CrimsonPrimary else EmberBorderSubtle,
                                modifier = Modifier.width(46.dp),
                            ) {
                                Text(
                                    text = item.tp.toString().padStart(2, '0'),
                                    fontFamily = TekoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 1.dp),
                                )
                            }
                        }
                        if (!isLast) {
                            HorizontalDivider(color = EmberBorderSubtle, thickness = 1.dp)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val text = formatWhatsAppStandings(standings)
                        clipboard.setText(AnnotatedString(text))
                        onCopiedMessage(copiedMsg)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp)
                        .testTag("standings_copy_whatsapp_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.standings_copy_whatsapp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(
    text: String,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Center,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        modifier = modifier,
    )
}

@Composable
private fun PodiumCard(
    rank: Int,
    standing: TeamStanding,
    accent: Color,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
) {
    EsportsCard(
        modifier = modifier,
        containerColor = if (elevated) GoldContainer else MahoganySurface,
        borderColor = accent.copy(alpha = if (elevated) 0.7f else 0.4f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (elevated) 14.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(if (elevated) 32.dp else 26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                if (rank == 1) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = "#$rank",
                        fontFamily = TekoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = accent,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = standing.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "${standing.tp} TP",
                fontFamily = TekoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (elevated) 28.sp else 23.sp,
                lineHeight = 26.sp,
                color = accent,
            )
            Text(
                text = "KP ${standing.kp} • PP ${standing.pp}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
            )
        }
    }
}
