package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoBlueTint
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoGreenTint
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoRedTint
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.LudoYellowTint

enum class LudoColor(
    val colorIndex: Int,
    val label: String,
    val startTrackOffset: Int,
    val main: Color,
    val light: Color,
    val dark: Color,
    val tint: Color
) {
    RED(0, "Red", 0, LudoRed, LudoRedLight, LudoRedDark, LudoRedTint),
    GREEN(1, "Green", 13, LudoGreen, LudoGreenLight, LudoGreenDark, LudoGreenTint),
    YELLOW(2, "Yellow", 26, LudoYellow, LudoYellowLight, LudoYellowDark, LudoYellowTint),
    BLUE(3, "Blue", 39, LudoBlue, LudoBlueLight, LudoBlueDark, LudoBlueTint);

    companion object {
        fun fromNameSafe(raw: String): LudoColor =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RED

        fun defaultOrder(maxPlayers: Int): List<LudoColor> = when (maxPlayers) {
            2 -> listOf(BLUE, GREEN)
            3 -> listOf(BLUE, RED, GREEN)
            else -> listOf(BLUE, RED, GREEN, YELLOW)
        }
    }
}

enum class GameMode {
    ONLINE,
    VS_AI,
    PASS_PLAY
}

enum class TurnPhase {
    ROLL,
    MOVE;

    companion object {
        fun fromNameSafe(raw: String): TurnPhase =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ROLL
    }
}

data class PlayerSeat(
    val uid: String,
    val name: String,
    val color: LudoColor,
    val isBot: Boolean
)

data class TokenCoord(
    val row: Float,
    val col: Float
)

data class ActiveTokenAnim(
    val color: LudoColor,
    val tokenIndex: Int,
    val path: List<TokenCoord>,
    val progress: Float = 0f,
    val isCaptureReturn: Boolean = false
)

data class BurstEffect(
    val id: Long,
    val coord: TokenCoord,
    val color: Color,
    val isHomeCelebration: Boolean = false
)

data class MoveOutcome(
    val updatedTokens: List<Int>,
    val nextTurnIndex: Int,
    val nextConsecutiveSixes: Int,
    val nextTurnPhase: TurnPhase,
    val nextDiceValue: Int,
    val capturedColor: LudoColor?,
    val capturedTokenIndex: Int?,
    val reachedHome: Boolean,
    val extraTurn: Boolean,
    val winnerColors: List<LudoColor>,
    val finished: Boolean,
    val eventMessage: String
)

object LudoConstants {
    const val TOKENS_PER_PLAYER = 4
    const val TOTAL_TOKENS = 16
    const val YARD_PROGRESS = -1
    const val HOME_COLUMN_START = 51
    const val FINISH_PROGRESS = 56
    const val MAIN_TRACK_LENGTH = 52

    /** Safe track indices: 4 starting squares + 4 star squares. */
    val SAFE_TRACK_INDICES = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val QUICK_EMOTES = listOf(
        "Nice Roll!",
        "Oops!",
        "Watch Out!",
        "Good Game!",
        "Six Please!",
        "Well Played!"
    )
}
