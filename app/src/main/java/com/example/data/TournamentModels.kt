package com.example.data

object ScoringRules {
    const val TEAM_COUNT = 12

    // Exact placement points from the 7H Point Table spec (index = rank 1..12)
    val PLACEMENT_POINTS = intArrayOf(0, 12, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 0)

    val DEFAULT_TEAMS = listOf(
        "Anhilator",
        "Hawan Krege",
        "Tufan ESPORT",
        "Unbeatable",
        "OLD LEGEND",
        "Maharashtra",
        "ERIX",
        "ICX E-SPORTS ⚡",
        "Fma gods",
        "2 MUTTHAL 💦",
        "PRIMXFF",
        "TOKYO ESPORTS",
    )

    fun placementPoints(rank: Int?): Int {
        if (rank == null || rank !in 1..TEAM_COUNT) return 0
        return PLACEMENT_POINTS[rank]
    }
}

data class MatchEntry(
    val rank: Int? = null,
    val kills: Int = 0,
) {
    val pp: Int get() = ScoringRules.placementPoints(rank)
    val tp: Int get() = pp + kills.coerceAtLeast(0)
    val hasScore: Boolean get() = rank != null && rank in 1..ScoringRules.TEAM_COUNT || kills > 0
}

data class TeamStanding(
    val slotIndex: Int,
    val name: String,
    val booyahs: Int,
    val kp: Int,
    val pp: Int,
    val tp: Int,
)

data class TournamentData(
    val teams: List<String> = ScoringRules.DEFAULT_TEAMS,
    val matches: List<Map<Int, MatchEntry>> = listOf(emptyMap(), emptyMap()),
    val customPosterPath: String? = null,
) {
    val standings: List<TeamStanding>
        get() = computeStandings(teams, matches)

    val totalKills: Int
        get() = matches.sumOf { match -> match.values.sumOf { it.kills.coerceAtLeast(0) } }

    val scoredMatchCount: Int
        get() = matches.count { match -> match.values.any { it.hasScore } }
}

fun computeStandings(
    teams: List<String>,
    matches: List<Map<Int, MatchEntry>>,
): List<TeamStanding> {
    return teams.mapIndexed { index, name ->
        var booyahs = 0
        var kp = 0
        var pp = 0
        for (match in matches) {
            val entry = match[index] ?: continue
            if (entry.rank == 1) booyahs++
            kp += entry.kills.coerceAtLeast(0)
            pp += ScoringRules.placementPoints(entry.rank)
        }
        TeamStanding(
            slotIndex = index,
            name = name,
            booyahs = booyahs,
            kp = kp,
            pp = pp,
            tp = kp + pp,
        )
    }.sortedWith(
        compareByDescending<TeamStanding> { it.tp }
            .thenByDescending { it.booyahs }
            .thenByDescending { it.pp }
    )
}

fun formatWhatsAppStandings(standings: List<TeamStanding>): String {
    val header = "*7HOURS ESP - OVERALL STANDINGS*"
    val lines = standings.mapIndexed { i, t ->
        "${i + 1}. ${t.name} | KP ${t.kp} | PP ${t.pp} | *TP ${t.tp}*"
    }
    return buildString {
        append(header)
        append("\n\n")
        append(lines.joinToString("\n"))
    }
}

data class AiTeamResult(
    val id: Int,
    val slotIndex: Int, // 0..11, or -1 if unmatched
    val detectedName: String,
    val matchedPlayers: List<String>,
    val rank: Int?,
    val kills: Int,
    val confidence: String, // HIGH, MEDIUM, LOW
    val note: String,
) {
    val pp: Int get() = ScoringRules.placementPoints(rank)
    val tp: Int get() = pp + kills.coerceAtLeast(0)
}

data class AiMatchAnalysis(
    val results: List<AiTeamResult>,
    val summary: String,
    val warnings: List<String>,
)
