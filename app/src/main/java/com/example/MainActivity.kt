package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.configureAppCheck
import com.example.ui.AppTab
import com.example.ui.TournamentViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.AiModeScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.PosterScreen
import com.example.ui.screens.StandingsScreen
import com.example.ui.screens.TeamsScreen
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberBorder
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MahoganySurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SevenHTheme
import com.example.ui.theme.TextMuted

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(AppTab.POSTER, R.string.nav_poster, Icons.Filled.Image, Icons.Outlined.Image, "nav_poster"),
    NavDestination(AppTab.AI_MODE, R.string.nav_ai_mode, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_mode"),
    NavDestination(AppTab.STANDINGS, R.string.nav_standings, Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard, "nav_standings"),
    NavDestination(AppTab.MATCHES, R.string.nav_matches, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_matches"),
    NavDestination(AppTab.TEAMS, R.string.nav_teams, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_teams"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SevenHTheme {
                SevenHApp()
            }
        }
    }
}

@Composable
private fun SevenHApp(
    viewModel: TournamentViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.SharePoster -> {
                    val chooser = Intent.createChooser(event.intent, context.getString(R.string.poster_share))
                    context.startActivity(chooser)
                }
            }
        }
    }

    // Support system back from secondary tabs back to the Poster home screen.
    if (uiState.activeTab != AppTab.POSTER) {
        BackHandler {
            viewModel.selectTab(AppTab.POSTER)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MahoganySurface,
                        contentColor = Color.White,
                        actionColor = GoldAccent,
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MahoganySurface,
                        tonalElevation = 0.dp,
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (dest.tab == AppTab.AI_MODE) GoldAccent else Color.White,
                                    selectedTextColor = if (dest.tab == AppTab.AI_MODE) GoldAccent else Color.White,
                                    indicatorColor = CrimsonContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MahoganySurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (dest.tab == AppTab.AI_MODE) GoldAccent else Color.White,
                                    selectedTextColor = if (dest.tab == AppTab.AI_MODE) GoldAccent else Color.White,
                                    indicatorColor = CrimsonPrimary.copy(alpha = 0.25f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.activeTab) {
                        AppTab.POSTER -> PosterScreen(
                            uiState = uiState,
                            onSavePoster = viewModel::savePoster,
                            onSharePoster = viewModel::sharePoster,
                            onOpenAiMode = { viewModel.selectTab(AppTab.AI_MODE) },
                        )

                        AppTab.AI_MODE -> AiModeScreen(
                            uiState = uiState,
                            onAddLobbyImages = viewModel::addLobbyImages,
                            onRemoveLobbyImage = viewModel::removeLobbyImage,
                            onAddResultImages = viewModel::addResultImages,
                            onRemoveResultImage = viewModel::removeResultImage,
                            onClearScreenshots = viewModel::clearAiScreenshots,
                            onSelectTargetMatch = viewModel::setAiTargetMatch,
                            onAnalyze = viewModel::analyzeScreenshots,
                            onUpdateReviewSlot = { id, slot ->
                                viewModel.updateReviewResult(resultId = id, slotIndex = slot)
                            },
                            onUpdateReviewRank = { id, rank ->
                                viewModel.updateReviewResult(
                                    resultId = id,
                                    rank = rank,
                                    updateRank = true,
                                )
                            },
                            onUpdateReviewKills = { id, kills ->
                                viewModel.updateReviewResult(resultId = id, kills = kills)
                            },
                            onRemoveReviewResult = viewModel::removeReviewResult,
                            onDiscardReview = viewModel::discardAiReview,
                            onApplyReview = viewModel::applyAiReviewToMatch,
                        )

                        AppTab.STANDINGS -> StandingsScreen(
                            uiState = uiState,
                            onCopiedMessage = { msg ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                        )

                        AppTab.MATCHES -> MatchesScreen(
                            uiState = uiState,
                            onSelectMatch = viewModel::selectMatch,
                            onAddMatch = viewModel::addMatch,
                            onUpdateEntry = viewModel::updateMatchEntry,
                            onResetAllResults = viewModel::resetAllResults,
                        )

                        AppTab.TEAMS -> TeamsScreen(
                            uiState = uiState,
                            onUpdateTeamName = viewModel::updateTeamName,
                            onResetDefaultTeams = viewModel::resetDefaultTeams,
                        )
                    }
                }
            }
        }
    }
}
