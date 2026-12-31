package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AiScoreAnalyzer
import com.example.data.AiTeamResult
import com.example.data.ScoringRules
import com.example.data.TournamentData
import com.example.data.TournamentDatabase
import com.example.data.TournamentRepository
import com.example.poster.PosterRenderer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "TournamentViewModel"
private const val MAX_SCREENSHOTS_PER_BUCKET = 6

enum class AppTab {
    POSTER,
    AI_MODE,
    STANDINGS,
    MATCHES,
    TEAMS,
}

data class PickedImage(
    val uri: Uri,
    val thumbnail: Bitmap?,
)

sealed interface AiPhase {
    data object Idle : AiPhase
    data object Analyzing : AiPhase
    data class Review(
        val results: List<AiTeamResult>,
        val summary: String,
        val warnings: List<String>,
    ) : AiPhase
    data class Error(val message: String) : AiPhase
}

data class AiModeUiState(
    val lobbyImages: List<PickedImage> = emptyList(),
    val resultImages: List<PickedImage> = emptyList(),
    val targetMatchIndex: Int? = null, // null = create new match
    val phase: AiPhase = AiPhase.Idle,
) {
    val hasAnyImages: Boolean get() = lobbyImages.isNotEmpty() || resultImages.isNotEmpty()
}

data class MainUiState(
    val activeTab: AppTab = AppTab.POSTER,
    val tournament: TournamentData = TournamentData(),
    val selectedMatchIndex: Int = 0,
    val posterBitmap: Bitmap? = null,
    val isRenderingPoster: Boolean = false,
    val isSavingPoster: Boolean = false,
    val aiMode: AiModeUiState = AiModeUiState(),
)

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class SharePoster(val intent: Intent) : UiEvent
}

class TournamentViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TournamentRepository(
        TournamentDatabase.getInstance(application).tournamentDao()
    )
    private val aiAnalyzer = AiScoreAnalyzer()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var lastPosterSignature: String = ""

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            repository.tournamentData.collect { data ->
                val clampedMatch = _uiState.value.selectedMatchIndex
                    .coerceIn(0, (data.matches.size - 1).coerceAtLeast(0))
                val currentTarget = _uiState.value.aiMode.targetMatchIndex
                val safeTarget = currentTarget?.takeIf { it in 0 until data.matches.size }

                _uiState.update { state ->
                    state.copy(
                        tournament = data,
                        selectedMatchIndex = clampedMatch,
                        aiMode = state.aiMode.copy(targetMatchIndex = safeTarget),
                    )
                }
                refreshPosterIfNeeded(data)
            }
        }
    }

    private fun refreshPosterIfNeeded(data: TournamentData) {
        val signature = buildString {
            data.standings.forEach {
                append("${it.name}:${it.booyahs}:${it.kp}:${it.pp}:${it.tp};")
            }
        }
        if (signature == lastPosterSignature && _uiState.value.posterBitmap != null) return
        lastPosterSignature = signature

        viewModelScope.launch {
            _uiState.update { it.copy(isRenderingPoster = true) }
            try {
                val bmp = PosterRenderer.renderPoster(
                    context = getApplication(),
                    standings = data.standings,
                    customPosterPath = null,
                )
                _uiState.update { it.copy(posterBitmap = bmp, isRenderingPoster = false) }
            } catch (e: Exception) {
                Log.e(TAG, "Poster render failed", e)
                _uiState.update { it.copy(isRenderingPoster = false) }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    // --- Teams ---
    fun updateTeamName(slotIndex: Int, name: String) {
        viewModelScope.launch {
            repository.updateTeamName(slotIndex, name)
        }
    }

    fun resetDefaultTeams() {
        viewModelScope.launch {
            repository.resetDefaultTeams()
            _events.emit(UiEvent.Message(getString(R.string.teams_reset_snackbar)))
        }
    }

    // --- Matches ---
    fun selectMatch(index: Int) {
        val max = (_uiState.value.tournament.matches.size - 1).coerceAtLeast(0)
        _uiState.update { it.copy(selectedMatchIndex = index.coerceIn(0, max)) }
    }

    fun addMatch() {
        viewModelScope.launch {
            val newIndex = repository.addMatch()
            _uiState.update { it.copy(selectedMatchIndex = newIndex) }
            _events.emit(UiEvent.Message(getString(R.string.match_added_snackbar, newIndex + 1)))
        }
    }

    fun updateMatchEntry(slotIndex: Int, rank: Int?, kills: Int) {
        val matchIdx = _uiState.value.selectedMatchIndex
        viewModelScope.launch {
            repository.updateMatchEntry(matchIdx, slotIndex, rank, kills)
        }
    }

    fun resetAllResults() {
        viewModelScope.launch {
            repository.resetAllResults()
            _uiState.update {
                it.copy(
                    selectedMatchIndex = 0,
                    aiMode = it.aiMode.copy(targetMatchIndex = null),
                )
            }
            _events.emit(UiEvent.Message(getString(R.string.match_cleared_snackbar)))
        }
    }

    // --- Poster ---
    fun savePoster() {
        val bmp = _uiState.value.posterBitmap ?: return
        if (_uiState.value.isSavingPoster) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPoster = true) }
            val result = PosterRenderer.savePosterToGallery(getApplication(), bmp)
            _uiState.update { it.copy(isSavingPoster = false) }
            result.onSuccess {
                _events.emit(UiEvent.Message(getString(R.string.poster_saved_success)))
            }.onFailure { err ->
                Log.e(TAG, "Poster save failed", err)
                _events.emit(
                    UiEvent.Message(
                        getString(R.string.poster_saved_error, err.localizedMessage ?: "error")
                    )
                )
            }
        }
    }

    fun sharePoster() {
        val bmp = _uiState.value.posterBitmap ?: return
        viewModelScope.launch {
            val intent = PosterRenderer.createShareIntent(getApplication(), bmp)
            if (intent != null) {
                _events.emit(UiEvent.SharePoster(intent))
            } else {
                _events.emit(UiEvent.Message(getString(R.string.poster_saved_error, "share")))
            }
        }
    }

    // --- AI Mode ---
    fun addLobbyImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val existing = _uiState.value.aiMode.lobbyImages
            val existingSet = existing.map { it.uri }.toSet()
            val fresh = uris.filterNot { it in existingSet }
                .take((MAX_SCREENSHOTS_PER_BUCKET - existing.size).coerceAtLeast(0))
            val decoded = fresh.map { uri ->
                PickedImage(
                    uri = uri,
                    thumbnail = PosterRenderer.decodeBitmapForAi(getApplication(), uri, maxDim = 420),
                )
            }
            _uiState.update { state ->
                state.copy(
                    aiMode = state.aiMode.copy(
                        lobbyImages = state.aiMode.lobbyImages + decoded,
                    )
                )
            }
        }
    }

    fun removeLobbyImage(uri: Uri) {
        _uiState.update { state ->
            state.copy(
                aiMode = state.aiMode.copy(
                    lobbyImages = state.aiMode.lobbyImages.filterNot { it.uri == uri },
                )
            )
        }
    }

    fun addResultImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val existing = _uiState.value.aiMode.resultImages
            val existingSet = existing.map { it.uri }.toSet()
            val fresh = uris.filterNot { it in existingSet }
                .take((MAX_SCREENSHOTS_PER_BUCKET - existing.size).coerceAtLeast(0))
            val decoded = fresh.map { uri ->
                PickedImage(
                    uri = uri,
                    thumbnail = PosterRenderer.decodeBitmapForAi(getApplication(), uri, maxDim = 420),
                )
            }
            _uiState.update { state ->
                state.copy(
                    aiMode = state.aiMode.copy(
                        resultImages = state.aiMode.resultImages + decoded,
                    )
                )
            }
        }
    }

    fun removeResultImage(uri: Uri) {
        _uiState.update { state ->
            state.copy(
                aiMode = state.aiMode.copy(
                    resultImages = state.aiMode.resultImages.filterNot { it.uri == uri },
                )
            )
        }
    }

    fun clearAiScreenshots() {
        _uiState.update { state ->
            state.copy(
                aiMode = state.aiMode.copy(
                    lobbyImages = emptyList(),
                    resultImages = emptyList(),
                    phase = AiPhase.Idle,
                )
            )
        }
    }

    fun setAiTargetMatch(matchIndex: Int?) {
        _uiState.update { state ->
            state.copy(aiMode = state.aiMode.copy(targetMatchIndex = matchIndex))
        }
    }

    fun analyzeScreenshots() {
        val ai = _uiState.value.aiMode
        if (!ai.hasAnyImages) {
            viewModelScope.launch {
                _events.emit(UiEvent.Message(getString(R.string.ai_need_screenshots)))
            }
            return
        }
        if (ai.phase is AiPhase.Analyzing) return

        val teamNames = _uiState.value.tournament.teams
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(aiMode = state.aiMode.copy(phase = AiPhase.Analyzing))
            }
            val lobbyBitmaps = mutableListOf<Bitmap>()
            val resultBitmaps = mutableListOf<Bitmap>()
            try {
                for (img in ai.lobbyImages) {
                    PosterRenderer.decodeBitmapForAi(getApplication(), img.uri, maxDim = 1600)
                        ?.let { lobbyBitmaps.add(it) }
                }
                for (img in ai.resultImages) {
                    PosterRenderer.decodeBitmapForAi(getApplication(), img.uri, maxDim = 1600)
                        ?.let { resultBitmaps.add(it) }
                }
                if (lobbyBitmaps.isEmpty() && resultBitmaps.isEmpty()) {
                    _uiState.update { state ->
                        state.copy(
                            aiMode = state.aiMode.copy(
                                phase = AiPhase.Error("Could not decode the selected screenshots. Please pick standard PNG/JPG images."),
                            )
                        )
                    }
                    return@launch
                }

                val analysis = aiAnalyzer.analyzeMatchScreenshots(
                    teamNames = teamNames,
                    lobbyBitmaps = lobbyBitmaps,
                    resultBitmaps = resultBitmaps,
                )

                val extraWarnings = buildList {
                    addAll(analysis.warnings)
                    if (lobbyBitmaps.isEmpty() || resultBitmaps.isEmpty()) {
                        add(getString(R.string.ai_missing_both_tip))
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        aiMode = state.aiMode.copy(
                            phase = AiPhase.Review(
                                results = analysis.results,
                                summary = analysis.summary,
                                warnings = extraWarnings,
                            )
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI screenshot analysis timed out", e)
                _uiState.update { state ->
                    state.copy(
                        aiMode = state.aiMode.copy(
                            phase = AiPhase.Error("Analysis timed out. Please try with fewer or clearer screenshots."),
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI screenshot analysis failed", e)
                _uiState.update { state ->
                    state.copy(
                        aiMode = state.aiMode.copy(
                            phase = AiPhase.Error(
                                e.localizedMessage ?: "Failed to analyze screenshots."
                            )
                        )
                    )
                }
            } finally {
                lobbyBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                resultBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun updateReviewResult(
        resultId: Int,
        slotIndex: Int? = null,
        rank: Int? = null,
        updateRank: Boolean = false,
        kills: Int? = null,
    ) {
        val current = _uiState.value.aiMode.phase as? AiPhase.Review ?: return
        val updated = current.results.map { item ->
            if (item.id == resultId) {
                item.copy(
                    slotIndex = slotIndex ?: item.slotIndex,
                    rank = if (updateRank) rank?.takeIf { it in 1..ScoringRules.TEAM_COUNT } else item.rank,
                    kills = kills?.coerceAtLeast(0) ?: item.kills,
                )
            } else {
                item
            }
        }
        _uiState.update { state ->
            state.copy(aiMode = state.aiMode.copy(phase = current.copy(results = updated)))
        }
    }

    fun removeReviewResult(resultId: Int) {
        val current = _uiState.value.aiMode.phase as? AiPhase.Review ?: return
        val updated = current.results.filterNot { it.id == resultId }
        _uiState.update { state ->
            state.copy(aiMode = state.aiMode.copy(phase = current.copy(results = updated)))
        }
    }

    fun discardAiReview() {
        _uiState.update { state ->
            state.copy(aiMode = state.aiMode.copy(phase = AiPhase.Idle))
        }
    }

    fun applyAiReviewToMatch() {
        val ai = _uiState.value.aiMode
        val review = ai.phase as? AiPhase.Review ?: return
        viewModelScope.launch {
            val (matchIdx, savedCount) = repository.applyAiResults(
                targetMatchIndex = ai.targetMatchIndex,
                results = review.results,
            )
            _uiState.update { state ->
                state.copy(
                    selectedMatchIndex = matchIdx,
                    activeTab = AppTab.STANDINGS,
                    aiMode = state.aiMode.copy(phase = AiPhase.Idle),
                )
            }
            _events.emit(
                UiEvent.Message(
                    getString(R.string.ai_applied_success, savedCount, matchIdx + 1)
                )
            )
        }
    }

    private fun getString(resId: Int, vararg args: Any): String {
        return getApplication<Application>().getString(resId, *args)
    }
}
