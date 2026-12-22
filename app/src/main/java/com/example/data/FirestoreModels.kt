package com.example.data

import androidx.annotation.Keep
import com.example.game.LudoColor
import com.example.game.PlayerSeat
import com.example.game.TurnPhase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val photoUrl: String? = null,
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val captures: Long = 0L,
    val sixesRolled: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val mode: String = "ONLINE",
    val result: String = "COMPLETED",
    val rank: Long = 1L,
    val playerCount: Long = 2L,
    val captures: Long = 0L,
    val sixes: Long = 0L,
    val roomCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val status: String = "waiting",
    val maxPlayers: Long = 2L,
    val publicRoom: Boolean = true,
    val playerUids: List<String> = emptyList(),
    val playerNames: List<String> = emptyList(),
    val playerColors: List<String> = emptyList(),
    val playerIsBot: List<Boolean> = emptyList(),
    val tokens: List<Long> = emptyList(),
    val currentTurnIndex: Long = 0L,
    val diceValue: Long = 0L,
    val rollSequence: Long = 0L,
    val consecutiveSixes: Long = 0L,
    val turnPhase: String = "roll",
    val winnerColors: List<String> = emptyList(),
    val lastEvent: String = "",
    val lastEmote: String = "",
    val lastEmoteSender: String = "",
    val emoteSequence: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toSeats(): List<PlayerSeat> {
        val count = listOf(
            playerUids.size,
            playerNames.size,
            playerColors.size,
            playerIsBot.size
        ).minOrNull() ?: 0
        return (0 until count).map { i ->
            PlayerSeat(
                uid = playerUids[i],
                name = playerNames[i],
                color = LudoColor.fromNameSafe(playerColors[i]),
                isBot = playerIsBot[i]
            )
        }
    }

    fun toIntTokens(): List<Int> {
        if (tokens.size != 16) return List(16) { -1 }
        return tokens.map { it.toInt() }
    }

    fun turnPhaseEnum(): TurnPhase = TurnPhase.fromNameSafe(turnPhase)

    fun winnerColorEnums(): List<LudoColor> = winnerColors.map { LudoColor.fromNameSafe(it) }
}
