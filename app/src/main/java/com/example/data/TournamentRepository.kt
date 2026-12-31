package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File

class TournamentRepository(
    private val dao: TournamentDao,
) {
    val tournamentData: Flow<TournamentData> = combine(
        dao.observeMeta(),
        dao.observeTeams(),
        dao.observeAllResults(),
    ) { meta, teams, results ->
        val resolvedTeams = if (teams.size == ScoringRules.TEAM_COUNT) {
            teams.sortedBy { it.slotIndex }.map { it.name }
        } else {
            val map = teams.associate { it.slotIndex to it.name }
            List(ScoringRules.TEAM_COUNT) { index ->
                map[index] ?: ScoringRules.DEFAULT_TEAMS[index]
            }
        }

        val matchCount = (meta?.matchCount ?: 2).coerceAtLeast(1)
        val grouped = results.groupBy { it.matchIndex }
        val matches = List(matchCount) { matchIdx ->
            grouped[matchIdx].orEmpty().associate { entity ->
                entity.slotIndex to MatchEntry(
                    rank = entity.rank,
                    kills = entity.kills.coerceAtLeast(0),
                )
            }
        }

        val posterPath = meta?.customPosterPath?.takeIf { File(it).exists() }

        TournamentData(
            teams = resolvedTeams,
            matches = matches,
            customPosterPath = posterPath,
        )
    }

    suspend fun ensureSeeded() {
        if (dao.getMetaOnce() == null) {
            dao.upsertMeta(TournamentMetaEntity(id = 1, matchCount = 2, customPosterPath = null))
        }
        if (dao.getTeamCount() == 0) {
            val defaults = ScoringRules.DEFAULT_TEAMS.mapIndexed { index, name ->
                TeamSlotEntity(slotIndex = index, name = name)
            }
            dao.upsertTeams(defaults)
        }
    }

    suspend fun updateTeamName(slotIndex: Int, rawName: String) {
        if (slotIndex !in 0 until ScoringRules.TEAM_COUNT) return
        val clean = rawName.trim().ifEmpty { "Slot ${slotIndex + 1}" }
        dao.upsertTeam(TeamSlotEntity(slotIndex = slotIndex, name = clean))
    }

    suspend fun resetDefaultTeams() {
        val defaults = ScoringRules.DEFAULT_TEAMS.mapIndexed { index, name ->
            TeamSlotEntity(slotIndex = index, name = name)
        }
        dao.upsertTeams(defaults)
    }

    suspend fun updateMatchEntry(
        matchIndex: Int,
        slotIndex: Int,
        rank: Int?,
        kills: Int,
    ) {
        val safeRank = rank?.takeIf { it in 1..ScoringRules.TEAM_COUNT }
        val safeKills = kills.coerceAtLeast(0)
        dao.upsertResult(
            MatchResultEntity(
                matchIndex = matchIndex,
                slotIndex = slotIndex,
                rank = safeRank,
                kills = safeKills,
            )
        )
    }

    suspend fun addMatch(): Int {
        val current = dao.getMetaOnce() ?: TournamentMetaEntity(id = 1, matchCount = 2)
        val newCount = current.matchCount + 1
        dao.upsertMeta(current.copy(matchCount = newCount))
        return newCount - 1
    }

    suspend fun applyAiResults(
        targetMatchIndex: Int?,
        results: List<AiTeamResult>,
    ): Pair<Int, Int> {
        val currentMeta = dao.getMetaOnce() ?: TournamentMetaEntity(id = 1, matchCount = 2)
        val matchIdx = if (targetMatchIndex == null) {
            val newCount = currentMeta.matchCount + 1
            dao.upsertMeta(currentMeta.copy(matchCount = newCount))
            newCount - 1
        } else {
            targetMatchIndex.coerceIn(0, currentMeta.matchCount - 1)
        }

        val validEntities = results
            .filter { it.slotIndex in 0 until ScoringRules.TEAM_COUNT }
            .distinctBy { it.slotIndex }
            .map { result ->
                MatchResultEntity(
                    matchIndex = matchIdx,
                    slotIndex = result.slotIndex,
                    rank = result.rank?.takeIf { it in 1..ScoringRules.TEAM_COUNT },
                    kills = result.kills.coerceAtLeast(0),
                )
            }

        dao.deleteResultsForMatch(matchIdx)
        if (validEntities.isNotEmpty()) {
            dao.upsertResults(validEntities)
        }
        return matchIdx to validEntities.size
    }

    suspend fun resetAllResults() {
        dao.deleteAllResults()
        val current = dao.getMetaOnce() ?: TournamentMetaEntity(id = 1, matchCount = 1)
        dao.upsertMeta(current.copy(matchCount = 1))
    }

    suspend fun setCustomPosterPath(path: String?) {
        val current = dao.getMetaOnce() ?: TournamentMetaEntity(id = 1, matchCount = 2)
        dao.upsertMeta(current.copy(customPosterPath = path))
    }
}
