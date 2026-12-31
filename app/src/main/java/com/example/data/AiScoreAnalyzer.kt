package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiScoreAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiScoreAnalyzer {

    private val systemPrompt = """
        You are an expert esports tournament referee and scorekeeper for mobile battle royale custom rooms (such as Free Fire).
        Your job is to carefully inspect lobby screenshot(s) and end-result screenshot(s) and accurately count each team's final placement rank (1 to 12) and total team kills.

        Rules:
        1. Lobby screenshots show team slots, guild/team names, and the player IGNs (in-game names) in each squad.
        2. End-result screenshots show final placements (#1 Booyah through #12) and individual or team eliminations/kills.
        3. Match players/squads from the end-result screenshots to the lobby squads, and match each squad to the best fitting slotIndex (0 to 11) from the provided registered team list.
        4. Sum all individual player kills within each squad to get that team's total kills. Double-check OCR digits carefully (do not confuse 0/O, 1/7/I, 3/8, 5/S, 6/8).
        5. Never invent ranks or kills for teams that are NOT visible in the screenshots. If a team is missing or ambiguous, set slotIndex = -1 or mark confidence LOW and add a concise warning explaining what needs manual review.
        6. Output valid JSON strictly following the provided schema. Keep notes concise.
    """.trimIndent()

    private val resultSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief 1-sentence summary of what was extracted."),
            "warnings" to Schema.array(
                items = Schema.string(),
                description = "Any OCR ambiguities, missing squads, duplicate ranks, or partial screenshot notes.",
            ),
            "teams" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slotIndex" to Schema.integer(
                            description = "0-based index (0..11) matching the provided registered team list, or -1 if unmatched."
                        ),
                        "detectedName" to Schema.string(
                            description = "Team or squad label observed in the screenshots."
                        ),
                        "matchedPlayers" to Schema.array(
                            items = Schema.string(),
                            description = "Player IGNs matched to this team."
                        ),
                        "rank" to Schema.integer(
                            description = "Final match placement rank from 1 (Booyah) to 12, or null if not clearly visible.",
                            nullable = true,
                        ),
                        "kills" to Schema.integer(
                            description = "Total team eliminations/kills summed across all players in this squad."
                        ),
                        "confidence" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "LOW"),
                            description = "Confidence level of this team's matching and score extraction."
                        ),
                        "note" to Schema.string(
                            description = "Short note such as 'Matched via 3 lobby IGNs' or 'Check kill count OCR'."
                        ),
                    ),
                    optionalProperties = listOf("note", "matchedPlayers"),
                ),
                description = "Extracted per-team match placements and kill counts.",
            ),
        ),
        optionalProperties = listOf("warnings"),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = resultSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPrompt) },
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemPrompt) },
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeMatchScreenshots(
        teamNames: List<String>,
        lobbyBitmaps: List<Bitmap>,
        resultBitmaps: List<Bitmap>,
    ): AiMatchAnalysis {
        require(lobbyBitmaps.isNotEmpty() || resultBitmaps.isNotEmpty()) {
            "Please add at least one screenshot."
        }

        val slotListing = teamNames.mapIndexed { idx, name ->
            "slotIndex=$idx (Slot ${idx + 1}): \"$name\""
        }.joinToString("\n")

        val prompt = content {
            text(
                """
                Here are the 12 registered tournament teams (use slotIndex 0..11 when matching):
                $slotListing

                Cross-reference the lobby screenshot(s) (which show squad names, slot numbers, and player IGNs) with the end-result screenshot(s) (which show placement rank #1..#12 and kills per player/team).
                Calculate each team's rank and summed total kills. Only include teams clearly visible in the screenshots; use slotIndex=-1 if a squad cannot be confidently mapped to one of the 12 slots.
                """.trimIndent()
            )
            if (lobbyBitmaps.isNotEmpty()) {
                lobbyBitmaps.forEachIndexed { idx, bmp ->
                    text("LOBBY SCREENSHOT #${idx + 1}:")
                    image(bmp)
                }
            } else {
                text("No lobby screenshots provided; match directly from end-result team names/tags.")
            }
            if (resultBitmaps.isNotEmpty()) {
                resultBitmaps.forEachIndexed { idx, bmp ->
                    text("END RESULT SCREENSHOT #${idx + 1}:")
                    image(bmp)
                }
            } else {
                text("No end-result screenshots provided; extract whatever squad info is visible and warn the user that ranks/kills are missing.")
            }
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try clearer screenshots.")
        }

        return parseAnalysisJson(jsonText)
    }

    private fun parseAnalysisJson(rawJson: String): AiMatchAnalysis {
        val root = JSONObject(rawJson)
        val summary = root.optString("summary", "Extracted match results from screenshots.")
        val warningsArray = root.optJSONArray("warnings")
        val warnings = buildList {
            if (warningsArray != null) {
                for (i in 0 until warningsArray.length()) {
                    val w = warningsArray.optString(i).trim()
                    if (w.isNotEmpty()) add(w)
                }
            }
        }

        val teamsArray = root.optJSONArray("teams")
        val results = buildList {
            if (teamsArray != null) {
                for (i in 0 until teamsArray.length()) {
                    val obj = teamsArray.optJSONObject(i) ?: continue
                    val rawSlot = obj.optInt("slotIndex", -1)
                    val safeSlot = if (rawSlot in 0 until ScoringRules.TEAM_COUNT) rawSlot else -1
                    val rawRank = if (obj.isNull("rank")) null else obj.optInt("rank", -1)
                    val safeRank = rawRank?.takeIf { it in 1..ScoringRules.TEAM_COUNT }
                    val kills = obj.optInt("kills", 0).coerceAtLeast(0)
                    val detectedName = obj.optString("detectedName", "Unknown Squad").trim()
                        .ifEmpty { "Unknown Squad" }
                    val confidence = obj.optString("confidence", "MEDIUM").uppercase().let {
                        if (it in setOf("HIGH", "MEDIUM", "LOW")) it else "MEDIUM"
                    }
                    val note = obj.optString("note", "").trim()
                    val playersArr = obj.optJSONArray("matchedPlayers")
                    val players = buildList {
                        if (playersArr != null) {
                            for (p in 0 until playersArr.length()) {
                                val ign = playersArr.optString(p).trim()
                                if (ign.isNotEmpty()) add(ign)
                            }
                        }
                    }

                    add(
                        AiTeamResult(
                            id = i,
                            slotIndex = safeSlot,
                            detectedName = detectedName,
                            matchedPlayers = players,
                            rank = safeRank,
                            kills = kills,
                            confidence = confidence,
                            note = note,
                        )
                    )
                }
            }
        }.sortedWith(compareBy({ it.rank ?: 99 }, { -it.kills }))

        return AiMatchAnalysis(
            results = results,
            summary = summary,
            warnings = warnings,
        )
    }
}
