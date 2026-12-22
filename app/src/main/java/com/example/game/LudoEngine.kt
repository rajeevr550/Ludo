package com.example.game

import kotlin.random.Random

/**
 * Pure deterministic Ludo rules engine shared by Online, vs AI, and Pass & Play modes.
 */
object LudoEngine {

    fun initialTokens(): List<Int> = List(LudoConstants.TOTAL_TOKENS) { LudoConstants.YARD_PROGRESS }

    fun tokenArrayIndex(color: LudoColor, tokenIndex: Int): Int =
        color.colorIndex * LudoConstants.TOKENS_PER_PLAYER + tokenIndex

    fun getMovableTokenIndices(tokens: List<Int>, color: LudoColor, diceValue: Int): List<Int> {
        if (diceValue !in 1..6) return emptyList()
        val movable = mutableListOf<Int>()
        for (i in 0 until LudoConstants.TOKENS_PER_PLAYER) {
            val progress = tokens[tokenArrayIndex(color, i)]
            when {
                progress == LudoConstants.YARD_PROGRESS && diceValue == 6 -> movable.add(i)
                progress >= 0 && progress + diceValue <= LudoConstants.FINISH_PROGRESS -> movable.add(i)
            }
        }
        return movable
    }

    fun hasPlayerFinished(tokens: List<Int>, color: LudoColor): Boolean {
        for (i in 0 until LudoConstants.TOKENS_PER_PLAYER) {
            if (tokens[tokenArrayIndex(color, i)] != LudoConstants.FINISH_PROGRESS) return false
        }
        return true
    }

    fun nextActiveTurnIndex(
        currentTurnIndex: Int,
        seats: List<PlayerSeat>,
        winnerColors: List<LudoColor>
    ): Int {
        if (seats.isEmpty()) return 0
        for (offset in 1..seats.size) {
            val candidate = (currentTurnIndex + offset) % seats.size
            if (seats[candidate].color !in winnerColors) {
                return candidate
            }
        }
        return currentTurnIndex
    }

    fun applyMove(
        tokens: List<Int>,
        seats: List<PlayerSeat>,
        currentTurnIndex: Int,
        diceValue: Int,
        tokenIndex: Int,
        consecutiveSixes: Int,
        winnerColors: List<LudoColor>
    ): MoveOutcome {
        val seat = seats[currentTurnIndex]
        val color = seat.color
        val mutable = tokens.toMutableList()
        val idx = tokenArrayIndex(color, tokenIndex)
        val oldProgress = mutable[idx]
        val newProgress = if (oldProgress == LudoConstants.YARD_PROGRESS) 0 else oldProgress + diceValue
        mutable[idx] = newProgress

        var capturedColor: LudoColor? = null
        var capturedTokenIdx: Int? = null
        var eventMessage = "${seat.name} moved a ${color.label} token"

        // Check capture if landed on non-safe outer track cell
        val landedGlobal = LudoBoardGeometry.globalTrackIndex(color, newProgress)
        if (landedGlobal != null && landedGlobal !in LudoConstants.SAFE_TRACK_INDICES) {
            for (otherSeat in seats) {
                if (otherSeat.color == color) continue
                for (t in 0 until LudoConstants.TOKENS_PER_PLAYER) {
                    val otherIdx = tokenArrayIndex(otherSeat.color, t)
                    val otherProg = mutable[otherIdx]
                    val otherGlobal = LudoBoardGeometry.globalTrackIndex(otherSeat.color, otherProg)
                    if (otherGlobal == landedGlobal) {
                        mutable[otherIdx] = LudoConstants.YARD_PROGRESS
                        capturedColor = otherSeat.color
                        capturedTokenIdx = t
                        eventMessage = "${seat.name} captured ${otherSeat.name}!"
                        break
                    }
                }
                if (capturedColor != null) break
            }
        }

        val reachedHome = newProgress == LudoConstants.FINISH_PROGRESS
        val updatedWinners = winnerColors.toMutableList()
        if (reachedHome && hasPlayerFinished(mutable, color) && color !in updatedWinners) {
            updatedWinners.add(color)
            eventMessage = "${seat.name} finished all 4 tokens!"
        } else if (reachedHome && capturedColor == null) {
            eventMessage = "${seat.name} brought a token Home!"
        } else if (oldProgress == LudoConstants.YARD_PROGRESS) {
            eventMessage = "${seat.name} entered the board!"
        }

        val finished = updatedWinners.size >= (seats.size - 1).coerceAtLeast(1)
        val rolledSix = diceValue == 6
        val extraTurn = !finished && (color !in updatedWinners) &&
            (rolledSix || capturedColor != null || reachedHome)

        val nextTurnIdx = if (finished) {
            currentTurnIndex
        } else if (extraTurn) {
            currentTurnIndex
        } else {
            nextActiveTurnIndex(currentTurnIndex, seats, updatedWinners)
        }

        val nextSixes = if (extraTurn && rolledSix) consecutiveSixes else 0

        return MoveOutcome(
            updatedTokens = mutable,
            nextTurnIndex = nextTurnIdx,
            nextConsecutiveSixes = nextSixes,
            nextTurnPhase = TurnPhase.ROLL,
            nextDiceValue = 0,
            capturedColor = capturedColor,
            capturedTokenIndex = capturedTokenIdx,
            reachedHome = reachedHome,
            extraTurn = extraTurn,
            winnerColors = updatedWinners,
            finished = finished,
            eventMessage = eventMessage
        )
    }

    /** Smart heuristic bot move selector inspired by classic Ludo strategies. */
    fun chooseBestAiMove(
        tokens: List<Int>,
        seats: List<PlayerSeat>,
        color: LudoColor,
        diceValue: Int
    ): Int {
        val movable = getMovableTokenIndices(tokens, color, diceValue)
        if (movable.isEmpty()) return -1
        if (movable.size == 1) return movable.first()

        var bestToken = movable.first()
        var bestScore = Int.MIN_VALUE

        for (tIdx in movable) {
            val current = tokens[tokenArrayIndex(color, tIdx)]
            val target = if (current == LudoConstants.YARD_PROGRESS) 0 else current + diceValue
            var score = 0

            // Finishing home is top priority
            if (target == LudoConstants.FINISH_PROGRESS) score += 1000

            // Capturing an opponent is huge priority
            val targetGlobal = LudoBoardGeometry.globalTrackIndex(color, target)
            if (targetGlobal != null && targetGlobal !in LudoConstants.SAFE_TRACK_INDICES) {
                val canCapture = seats.any { other ->
                    other.color != color && (0 until LudoConstants.TOKENS_PER_PLAYER).any { oIdx ->
                        LudoBoardGeometry.globalTrackIndex(
                            other.color,
                            tokens[tokenArrayIndex(other.color, oIdx)]
                        ) == targetGlobal
                    }
                }
                if (canCapture) score += 800
            }

            // Leaving the yard gives more tactical options
            if (current == LudoConstants.YARD_PROGRESS) score += 450

            // Entering safe home stretch or landing on star square
            if (target >= LudoConstants.HOME_COLUMN_START && current < LudoConstants.HOME_COLUMN_START) {
                score += 380
            } else if (targetGlobal != null && targetGlobal in LudoConstants.SAFE_TRACK_INDICES) {
                score += 220
            }

            // Slightly avoid leaving a safe square unless moving far/capturing
            if (LudoBoardGeometry.isSafeProgress(color, current) && current >= 0 &&
                (targetGlobal != null && targetGlobal !in LudoConstants.SAFE_TRACK_INDICES)
            ) {
                score -= 60
            }

            // Prefer advancing tokens already closer to home
            score += target * 4
            score += Random.nextInt(0, 12)

            if (score > bestScore) {
                bestScore = score
                bestToken = tIdx
            }
        }
        return bestToken
    }
}
