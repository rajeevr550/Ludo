package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LocalStatsSnapshot(
    val displayName: String = "Royal Guest",
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val captures: Long = 0L,
    val sixesRolled: Long = 0L,
    val matches: List<MatchRecord> = emptyList()
)

/**
 * Lightweight on-device stats and player name store so users can play
 * immediately without signing in.
 */
class LocalStatsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _snapshot = MutableStateFlow(load())
    val snapshot: StateFlow<LocalStatsSnapshot> = _snapshot.asStateFlow()

    fun updateDisplayName(name: String) {
        val clean = name.trim().ifBlank { "Royal Guest" }.take(30)
        prefs.edit().putString(KEY_NAME, clean).apply()
        _snapshot.value = load()
    }

    fun recordMatch(
        mode: String,
        won: Boolean,
        rank: Int,
        playerCount: Int,
        captures: Int,
        sixes: Int,
        roomCode: String? = null
    ) {
        val curr = load()
        val resultStr = when {
            mode == "PASS_PLAY" -> "COMPLETED"
            won -> "WIN"
            else -> "LOSS"
        }
        val array = try {
            JSONArray(prefs.getString(KEY_MATCHES, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        val entry = JSONObject().apply {
            put("id", "local_${System.currentTimeMillis()}")
            put("mode", mode)
            put("result", resultStr)
            put("rank", rank.coerceIn(1, 4))
            put("playerCount", playerCount.coerceIn(2, 4))
            put("captures", captures.coerceAtLeast(0))
            put("sixes", sixes.coerceAtLeast(0))
            if (!roomCode.isNullOrBlank()) put("roomCode", roomCode)
            put("epochSec", System.currentTimeMillis() / 1000L)
        }
        val updated = JSONArray().apply {
            put(entry)
            val maxItems = 25
            for (i in 0 until minOf(array.length(), maxItems - 1)) {
                put(array.get(i))
            }
        }
        prefs.edit()
            .putLong(KEY_GAMES, curr.gamesPlayed + 1L)
            .putLong(KEY_WINS, curr.wins + if (won) 1L else 0L)
            .putLong(KEY_CAPTURES, curr.captures + captures.coerceAtLeast(0))
            .putLong(KEY_SIXES, curr.sixesRolled + sixes.coerceAtLeast(0))
            .putString(KEY_MATCHES, updated.toString())
            .apply()
        _snapshot.value = load()
    }

    private fun load(): LocalStatsSnapshot {
        val matches = mutableListOf<MatchRecord>()
        try {
            val arr = JSONArray(prefs.getString(KEY_MATCHES, "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                matches.add(
                    MatchRecord(
                        id = obj.optString("id", "local_$i"),
                        mode = obj.optString("mode", "VS_AI"),
                        result = obj.optString("result", "COMPLETED"),
                        rank = obj.optLong("rank", 1L),
                        playerCount = obj.optLong("playerCount", 2L),
                        captures = obj.optLong("captures", 0L),
                        sixes = obj.optLong("sixes", 0L),
                        roomCode = if (obj.has("roomCode")) obj.optString("roomCode") else null,
                        createdAt = Timestamp(obj.optLong("epochSec", 0L), 0)
                    )
                )
            }
        } catch (_: Exception) {
            // Return empty list if corrupted
        }
        return LocalStatsSnapshot(
            displayName = prefs.getString(KEY_NAME, "Royal Guest") ?: "Royal Guest",
            gamesPlayed = prefs.getLong(KEY_GAMES, 0L),
            wins = prefs.getLong(KEY_WINS, 0L),
            captures = prefs.getLong(KEY_CAPTURES, 0L),
            sixesRolled = prefs.getLong(KEY_SIXES, 0L),
            matches = matches
        )
    }

    private companion object {
        const val PREFS_NAME = "ludo_royale_guest_stats"
        const val KEY_NAME = "display_name"
        const val KEY_GAMES = "games_played"
        const val KEY_WINS = "wins"
        const val KEY_CAPTURES = "captures"
        const val KEY_SIXES = "sixes_rolled"
        const val KEY_MATCHES = "recent_matches"
    }
}
