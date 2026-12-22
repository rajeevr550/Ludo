package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRoom
import com.example.data.LocalStatsStore
import com.example.data.LudoRepository
import com.example.game.ActiveTokenAnim
import com.example.game.BurstEffect
import com.example.game.GameMode
import com.example.game.LudoBoardGeometry
import com.example.game.LudoColor
import com.example.game.LudoConstants
import com.example.game.LudoEngine
import com.example.game.PlayerSeat
import com.example.game.SoundEffects
import com.example.game.TurnPhase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class GameUiState(
    val mode: GameMode = GameMode.VS_AI,
    val roomCode: String? = null,
    val hostId: String = "",
    val status: String = "waiting", // waiting, playing, finished
    val publicRoom: Boolean = true,
    val maxPlayers: Int = 4,
    val seats: List<PlayerSeat> = emptyList(),
    val tokens: List<Int> = LudoEngine.initialTokens(),
    val currentTurnIndex: Int = 0,
    val diceValue: Int = 0,
    val displayDiceFace: Int = 6,
    val isDiceRolling: Boolean = false,
    val rollSequence: Long = 0L,
    val consecutiveSixes: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.ROLL,
    val winnerColors: List<LudoColor> = emptyList(),
    val movableTokens: List<Int> = emptyList(),
    val eventMessage: String = "Roll the dice to begin!",
    val activeEmote: Pair<String, String>? = null,
    val activeAnim: ActiveTokenAnim? = null,
    val burstEffect: BurstEffect? = null,
    val isBusy: Boolean = false,
    val isMuted: Boolean = false,
    val showConfetti: Boolean = false,
    val errorMessage: String? = null,
    val matchRecorded: Boolean = false,
    val localCaptures: Int = 0,
    val localSixes: Int = 0,
    val mySeatIndex: Int = 0
) {
    val activeSeat: PlayerSeat? get() = seats.getOrNull(currentTurnIndex)

    fun isMyTurn(currentUserId: String): Boolean {
        if (status != "playing") return false
        val seat = activeSeat ?: return false
        return when (mode) {
            GameMode.PASS_PLAY -> true
            GameMode.VS_AI -> !seat.isBot
            GameMode.ONLINE -> seat.uid == currentUserId
        }
    }
}

class GameViewModel(
    private val repository: LudoRepository?,
    private val localStatsStore: LocalStatsStore?,
    val currentUserId: String,
    val myDisplayName: String
) : ViewModel() {

    private val _state = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    val soundEffects = SoundEffects()

    private var roomListenerJob: Job? = null
    private var aiJob: Job? = null
    private var emoteJob: Job? = null
    private var animJob: Job? = null
    private var lastObservedRollSeq: Long = -1L
    private var lastObservedEmoteSeq: Long = -1L
    private var lastObservedRoom: GameRoom? = null
    private var burstCounter: Long = 1L

    fun toggleMute() {
        val next = !_state.value.isMuted
        soundEffects.muted = next
        _state.update { it.copy(isMuted = next) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    // --- Setup Modes ---

    fun startLocalMatch(
        mode: GameMode,
        playerCount: Int,
        customNames: List<String> = emptyList(),
        hostName: String? = null
    ) {
        stopRoomListener()
        aiJob?.cancel()
        val safeCount = playerCount.coerceIn(2, 4)
        val colors = LudoColor.defaultOrder(safeCount)
        val playerOneName = (hostName ?: myDisplayName).trim().ifBlank { "Player 1" }.take(16)
        val seats = colors.mapIndexed { idx, color ->
            val isHuman = when (mode) {
                GameMode.PASS_PLAY -> true
                GameMode.VS_AI -> idx == 0
                GameMode.ONLINE -> idx == 0
            }
            val defaultName = when {
                idx == 0 -> playerOneName
                isHuman -> customNames.getOrNull(idx)?.ifBlank { null } ?: "Player ${idx + 1}"
                else -> listOf("Royal Bot", "Jade Bot", "Crown Bot").getOrElse(idx - 1) { "Bot $idx" }
            }
            PlayerSeat(
                uid = if (isHuman) "${currentUserId}_$idx" else "BOT_$idx",
                name = defaultName,
                color = color,
                isBot = !isHuman
            )
        }
        _state.value = GameUiState(
            mode = mode,
            roomCode = null,
            hostId = currentUserId,
            status = "playing",
            maxPlayers = safeCount,
            seats = seats,
            tokens = LudoEngine.initialTokens(),
            currentTurnIndex = 0,
            diceValue = 0,
            displayDiceFace = 6,
            turnPhase = TurnPhase.ROLL,
            eventMessage = "${seats.first().name}, roll the dice!",
            isMuted = soundEffects.muted,
            mySeatIndex = 0
        )
        scheduleAiTurnIfNeeded()
    }

    fun attachOnlineRoom(roomCode: String) {
        val repo = repository ?: return
        stopRoomListener()
        aiJob?.cancel()
        lastObservedRollSeq = -1L
        lastObservedEmoteSeq = -1L
        lastObservedRoom = null
        _state.value = GameUiState(
            mode = GameMode.ONLINE,
            roomCode = roomCode,
            status = "waiting",
            isMuted = soundEffects.muted,
            eventMessage = "Connecting to room $roomCode..."
        )
        roomListenerJob = viewModelScope.launch {
            repo.observeRoom(roomCode)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val root = fe ?: error
                    Log.w("GameVM", "Room observe error", root)
                    _state.update { it.copy(errorMessage = root.message ?: "Lost connection to room") }
                }
                .collect { room ->
                    if (room == null) {
                        _state.update { it.copy(errorMessage = "This room has been closed by the host.") }
                        return@collect
                    }
                    applyRemoteRoomSnapshot(room)
                }
        }
    }

    fun stopRoomListener() {
        roomListenerJob?.cancel()
        roomListenerJob = null
        aiJob?.cancel()
    }

    private fun applyRemoteRoomSnapshot(room: GameRoom) {
        val prevRoom = lastObservedRoom
        lastObservedRoom = room
        val seats = room.toSeats()
        val tokens = room.toIntTokens()
        val phase = room.turnPhaseEnum()
        val winners = room.winnerColorEnums()
        val turnIdx = room.currentTurnIndex.toInt().coerceIn(0, (seats.size - 1).coerceAtLeast(0))
        val dice = room.diceValue.toInt()
        val myIdx = seats.indexOfFirst { it.uid == currentUserId }.coerceAtLeast(0)

        // Detect remote token hop animation
        if (prevRoom != null && prevRoom.status == "playing") {
            val prevTokens = prevRoom.toIntTokens()
            val movedIndices = (0 until LudoConstants.TOTAL_TOKENS).filter { prevTokens[it] != tokens[it] }
            if (movedIndices.isNotEmpty() && _state.value.activeAnim == null) {
                val movedIdx = movedIndices.firstOrNull { tokens[it] > prevTokens[it] } ?: movedIndices.first()
                val color = LudoColor.entries[movedIdx / 4]
                val tIdx = movedIdx % 4
                triggerTokenHopAnimation(color, tIdx, prevTokens[movedIdx], tokens[movedIdx], isCapture = tokens[movedIdx] == -1)
            }
        }

        // Detect remote dice roll animation
        val shouldRollAnim = lastObservedRollSeq != -1L && room.rollSequence > lastObservedRollSeq && dice in 1..6
        lastObservedRollSeq = room.rollSequence

        // Detect emote popup
        if (lastObservedEmoteSeq != -1L && room.emoteSequence > lastObservedEmoteSeq && room.lastEmote.isNotBlank()) {
            showEmotePopup(room.lastEmoteSender, room.lastEmote)
        }
        lastObservedEmoteSeq = room.emoteSequence

        val movable = if (room.status == "playing" && phase == TurnPhase.MOVE && dice in 1..6) {
            seats.getOrNull(turnIdx)?.let { seat ->
                if (seat.uid == currentUserId) LudoEngine.getMovableTokenIndices(tokens, seat.color, dice) else emptyList()
            } ?: emptyList()
        } else emptyList()

        _state.update { curr ->
            curr.copy(
                mode = GameMode.ONLINE,
                roomCode = room.roomCode,
                hostId = room.hostId,
                status = room.status,
                publicRoom = room.publicRoom,
                maxPlayers = room.maxPlayers.toInt(),
                seats = seats,
                tokens = tokens,
                currentTurnIndex = turnIdx,
                diceValue = dice,
                displayDiceFace = if (dice in 1..6 && !shouldRollAnim) dice else curr.displayDiceFace,
                rollSequence = room.rollSequence,
                consecutiveSixes = room.consecutiveSixes.toInt(),
                turnPhase = phase,
                winnerColors = winners,
                movableTokens = movable,
                eventMessage = room.lastEvent.ifBlank { curr.eventMessage },
                showConfetti = room.status == "finished",
                mySeatIndex = myIdx
            )
        }

        if (shouldRollAnim) {
            runDiceTumbleVisual(dice)
        }

        if (room.status == "finished" && !_state.value.matchRecorded) {
            recordCurrentMatchResult()
        }

        // Host drives AI seats in online rooms
        if (room.status == "playing" && room.hostId == currentUserId) {
            scheduleAiTurnIfNeeded()
        }
    }

    // --- Waiting Room Host Actions ---

    fun addBotToOnlineRoom() {
        val repo = repository ?: return
        val code = _state.value.roomCode ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            repo.addBotToRoom(code).onFailure { err ->
                _state.update { it.copy(errorMessage = err.message ?: "Failed to add bot") }
            }
            _state.update { it.copy(isBusy = false) }
        }
    }

    fun startOnlineMatch() {
        val repo = repository ?: return
        val code = _state.value.roomCode ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            repo.startRoomMatch(code).onFailure { err ->
                _state.update { it.copy(errorMessage = err.message ?: "Could not start match") }
            }
            _state.update { it.copy(isBusy = false) }
        }
    }

    fun leaveOnlineRoom(onDone: () -> Unit) {
        val repo = repository
        val room = lastObservedRoom
        stopRoomListener()
        if (repo != null && room != null && room.status == "waiting") {
            viewModelScope.launch {
                repo.leaveOrDeleteWaitingRoom(room)
                onDone()
            }
        } else {
            onDone()
        }
    }

    fun sendQuickEmote(emote: String) {
        val curr = _state.value
        val repo = repository
        if (repo != null && curr.mode == GameMode.ONLINE && curr.roomCode != null) {
            val nextSeq = (lastObservedRoom?.emoteSequence ?: 0L) + 1L
            viewModelScope.launch {
                repo.sendEmote(curr.roomCode, myDisplayName, emote, nextSeq)
            }
        } else {
            showEmotePopup(myDisplayName, emote)
        }
    }

    private fun showEmotePopup(sender: String, emote: String) {
        emoteJob?.cancel()
        _state.update { it.copy(activeEmote = sender to emote) }
        emoteJob = viewModelScope.launch {
            delay(2800L)
            _state.update { it.copy(activeEmote = null) }
        }
    }

    // --- Core Dice Roll & Pawn Move ---

    fun rollDice(triggeredByAi: Boolean = false) {
        val curr = _state.value
        if (curr.status != "playing" || curr.turnPhase != TurnPhase.ROLL || curr.isDiceRolling || curr.activeAnim != null) return
        val seat = curr.activeSeat ?: return

        if (!triggeredByAi) {
            if (!curr.isMyTurn(currentUserId)) return
        } else {
            if (!seat.isBot) return
        }

        val rolled = Random.nextInt(1, 7)
        val isLocalPlayerSeat = curr.mode != GameMode.ONLINE && !seat.isBot || seat.uid == currentUserId

        viewModelScope.launch {
            soundEffects.playDiceRoll()
            _state.update {
                it.copy(
                    isDiceRolling = true,
                    localSixes = if (rolled == 6 && isLocalPlayerSeat) it.localSixes + 1 else it.localSixes
                )
            }

            // Smooth tumbling die frames
            repeat(8) {
                _state.update { it.copy(displayDiceFace = Random.nextInt(1, 7)) }
                delay(55L)
            }

            val newConsecutiveSixes = if (rolled == 6) curr.consecutiveSixes + 1 else 0
            val nextSeq = curr.rollSequence + 1L

            // Authentic Ludo King triple-6 penalty!
            if (newConsecutiveSixes >= 3) {
                val nextIdx = LudoEngine.nextActiveTurnIndex(curr.currentTurnIndex, curr.seats, curr.winnerColors)
                val msg = "${seat.name} rolled 3 sixes! Turn forfeited."
                _state.update {
                    it.copy(
                        displayDiceFace = 6,
                        isDiceRolling = false,
                        diceValue = 0,
                        rollSequence = nextSeq,
                        consecutiveSixes = 0,
                        turnPhase = TurnPhase.ROLL,
                        currentTurnIndex = nextIdx,
                        movableTokens = emptyList(),
                        eventMessage = msg
                    )
                }
                syncOnlineGameplay(nextTokens = curr.tokens, nextTurn = nextIdx, dice = 0, seq = nextSeq, sixes = 0, phase = TurnPhase.ROLL, winners = curr.winnerColors, status = "playing", msg = msg)
                delay(650L)
                scheduleAiTurnIfNeeded()
                return@launch
            }

            val movable = LudoEngine.getMovableTokenIndices(curr.tokens, seat.color, rolled)

            if (movable.isEmpty()) {
                val nextIdx = if (rolled == 6) curr.currentTurnIndex else LudoEngine.nextActiveTurnIndex(curr.currentTurnIndex, curr.seats, curr.winnerColors)
                val msg = if (rolled == 6) "${seat.name} rolled 6, no moves—roll again!" else "${seat.name} rolled $rolled — no moves."
                _state.update {
                    it.copy(
                        displayDiceFace = rolled,
                        isDiceRolling = false,
                        diceValue = rolled,
                        rollSequence = nextSeq,
                        consecutiveSixes = if (rolled == 6) newConsecutiveSixes else 0,
                        turnPhase = TurnPhase.ROLL,
                        movableTokens = emptyList(),
                        eventMessage = msg
                    )
                }
                delay(550L)
                _state.update { it.copy(currentTurnIndex = nextIdx, diceValue = 0) }
                syncOnlineGameplay(nextTokens = curr.tokens, nextTurn = nextIdx, dice = 0, seq = nextSeq, sixes = if (rolled == 6) newConsecutiveSixes else 0, phase = TurnPhase.ROLL, winners = curr.winnerColors, status = "playing", msg = msg)
                scheduleAiTurnIfNeeded()
            } else {
                val msg = if (rolled == 6) "${seat.name} rolled a 6! Choose a pawn." else "${seat.name} rolled $rolled! Move a pawn."
                _state.update {
                    it.copy(
                        displayDiceFace = rolled,
                        isDiceRolling = false,
                        diceValue = rolled,
                        rollSequence = nextSeq,
                        consecutiveSixes = newConsecutiveSixes,
                        turnPhase = TurnPhase.MOVE,
                        movableTokens = if (triggeredByAi) emptyList() else movable,
                        eventMessage = msg
                    )
                }
                syncOnlineGameplay(nextTokens = curr.tokens, nextTurn = curr.currentTurnIndex, dice = rolled, seq = nextSeq, sixes = newConsecutiveSixes, phase = TurnPhase.MOVE, winners = curr.winnerColors, status = "playing", msg = msg)

                // If AI rolled, automatically pick best strategic move after brief pause
                if (triggeredByAi) {
                    delay(500L)
                    val best = LudoEngine.chooseBestAiMove(curr.tokens, curr.seats, seat.color, rolled)
                    if (best >= 0) moveToken(best, triggeredByAi = true)
                } else if (movable.size == 1 && !triggeredByAi) {
                    // Auto-move when only one token can legally move (feels super snappy like Ludo King!)
                    delay(380L)
                    val stillWaiting = _state.value.turnPhase == TurnPhase.MOVE &&
                        _state.value.currentTurnIndex == curr.currentTurnIndex &&
                        _state.value.diceValue == rolled
                    if (stillWaiting) {
                        moveToken(movable.first(), triggeredByAi = false)
                    }
                }
            }
        }
    }

    fun moveToken(tokenIndex: Int, triggeredByAi: Boolean = false) {
        val curr = _state.value
        if (curr.status != "playing" || curr.turnPhase != TurnPhase.MOVE || curr.activeAnim != null) return
        val seat = curr.activeSeat ?: return
        if (!triggeredByAi && !curr.isMyTurn(currentUserId)) return
        if (triggeredByAi && !seat.isBot) return

        val movable = LudoEngine.getMovableTokenIndices(curr.tokens, seat.color, curr.diceValue)
        if (tokenIndex !in movable) return

        val arrIdx = LudoEngine.tokenArrayIndex(seat.color, tokenIndex)
        val oldProgress = curr.tokens[arrIdx]
        val outcome = LudoEngine.applyMove(
            tokens = curr.tokens,
            seats = curr.seats,
            currentTurnIndex = curr.currentTurnIndex,
            diceValue = curr.diceValue,
            tokenIndex = tokenIndex,
            consecutiveSixes = curr.consecutiveSixes,
            winnerColors = curr.winnerColors
        )
        val newProgress = outcome.updatedTokens[arrIdx]
        val isLocalPlayer = curr.mode != GameMode.ONLINE && !seat.isBot || seat.uid == currentUserId

        _state.update { it.copy(movableTokens = emptyList(), eventMessage = outcome.eventMessage) }

        animJob?.cancel()
        animJob = viewModelScope.launch {
            // Smooth cell-by-cell parabolic hop animation
            val path = LudoBoardGeometry.buildHopPath(seat.color, tokenIndex, oldProgress, newProgress)
            if (path.size >= 2) {
                val steps = path.size - 1
                val stepMs = if (steps <= 2) 150L else 120L
                val totalMs = steps * stepMs
                val startTime = System.currentTimeMillis()
                var lastStepPlayed = -1
                while (true) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val t = (elapsed.toFloat() / totalMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    val currStep = (t * steps).toInt()
                    if (currStep != lastStepPlayed && currStep < steps) {
                        soundEffects.playHop()
                        lastStepPlayed = currStep
                    }
                    _state.update {
                        it.copy(
                            activeAnim = ActiveTokenAnim(
                                color = seat.color,
                                tokenIndex = tokenIndex,
                                path = path,
                                progress = t,
                                isCaptureReturn = false
                            )
                        )
                    }
                    if (t >= 1f) break
                    delay(16L)
                }
            }

            // Capture effect & return glide
            if (outcome.capturedColor != null && outcome.capturedTokenIndex != null) {
                soundEffects.playCapture()
                val captureCoord = LudoBoardGeometry.cellCoordFor(seat.color, tokenIndex, newProgress)
                emitBurst(captureCoord, outcome.capturedColor.main, isHome = false)
                val capOld = curr.tokens[LudoEngine.tokenArrayIndex(outcome.capturedColor, outcome.capturedTokenIndex)]
                val returnPath = LudoBoardGeometry.buildHopPath(outcome.capturedColor, outcome.capturedTokenIndex, capOld, LudoConstants.YARD_PROGRESS)
                val startCap = System.currentTimeMillis()
                val capDur = 360L
                while (true) {
                    val t = ((System.currentTimeMillis() - startCap).toFloat() / capDur).coerceIn(0f, 1f)
                    _state.update {
                        it.copy(
                            activeAnim = ActiveTokenAnim(
                                color = outcome.capturedColor,
                                tokenIndex = outcome.capturedTokenIndex,
                                path = returnPath,
                                progress = t,
                                isCaptureReturn = true
                            )
                        )
                    }
                    if (t >= 1f) break
                    delay(16L)
                }
            }

            if (outcome.reachedHome) {
                soundEffects.playHome()
                val homeCoord = LudoBoardGeometry.cellCoordFor(seat.color, tokenIndex, LudoConstants.FINISH_PROGRESS)
                emitBurst(homeCoord, seat.color.light, isHome = true)
            }

            val nextStatus = if (outcome.finished) "finished" else "playing"
            if (outcome.finished) {
                soundEffects.playWin()
            }

            _state.update {
                it.copy(
                    activeAnim = null,
                    tokens = outcome.updatedTokens,
                    currentTurnIndex = outcome.nextTurnIndex,
                    diceValue = outcome.nextDiceValue,
                    consecutiveSixes = outcome.nextConsecutiveSixes,
                    turnPhase = outcome.nextTurnPhase,
                    winnerColors = outcome.winnerColors,
                    status = nextStatus,
                    showConfetti = outcome.finished,
                    eventMessage = outcome.eventMessage,
                    localCaptures = if (outcome.capturedColor != null && isLocalPlayer) it.localCaptures + 1 else it.localCaptures
                )
            }

            syncOnlineGameplay(
                nextTokens = outcome.updatedTokens,
                nextTurn = outcome.nextTurnIndex,
                dice = outcome.nextDiceValue,
                seq = curr.rollSequence,
                sixes = outcome.nextConsecutiveSixes,
                phase = outcome.nextTurnPhase,
                winners = outcome.winnerColors,
                status = nextStatus,
                msg = outcome.eventMessage
            )

            if (outcome.finished) {
                recordCurrentMatchResult()
            } else {
                scheduleAiTurnIfNeeded()
            }
        }
    }

    private fun triggerTokenHopAnimation(
        color: LudoColor,
        tokenIndex: Int,
        from: Int,
        to: Int,
        isCapture: Boolean
    ) {
        animJob?.cancel()
        animJob = viewModelScope.launch {
            val path = LudoBoardGeometry.buildHopPath(color, tokenIndex, from, to)
            if (path.size < 2) return@launch
            val duration = if (isCapture) 320L else ((path.size - 1) * 100L).coerceIn(140L, 650L)
            val start = System.currentTimeMillis()
            while (true) {
                val t = ((System.currentTimeMillis() - start).toFloat() / duration).coerceIn(0f, 1f)
                _state.update {
                    it.copy(
                        activeAnim = ActiveTokenAnim(
                            color = color,
                            tokenIndex = tokenIndex,
                            path = path,
                            progress = t,
                            isCaptureReturn = isCapture
                        )
                    )
                }
                if (t >= 1f) break
                delay(16L)
            }
            _state.update { it.copy(activeAnim = null) }
        }
    }

    private fun runDiceTumbleVisual(finalFace: Int) {
        viewModelScope.launch {
            soundEffects.playDiceRoll()
            _state.update { it.copy(isDiceRolling = true) }
            repeat(6) {
                _state.update { it.copy(displayDiceFace = Random.nextInt(1, 7)) }
                delay(50L)
            }
            _state.update { it.copy(isDiceRolling = false, displayDiceFace = finalFace) }
        }
    }

    private fun emitBurst(coord: com.example.game.TokenCoord, color: androidx.compose.ui.graphics.Color, isHome: Boolean) {
        val id = burstCounter++
        _state.update { it.copy(burstEffect = BurstEffect(id, coord, color, isHome)) }
        viewModelScope.launch {
            delay(850L)
            _state.update { if (it.burstEffect?.id == id) it.copy(burstEffect = null) else it }
        }
    }

    private fun scheduleAiTurnIfNeeded() {
        val curr = _state.value
        if (curr.status != "playing") return
        val seat = curr.activeSeat ?: return
        if (!seat.isBot) return
        if (curr.mode == GameMode.ONLINE && curr.hostId != currentUserId) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            delay(620L)
            val latest = _state.value
            if (latest.status == "playing" && latest.activeSeat?.isBot == true && latest.turnPhase == TurnPhase.ROLL) {
                rollDice(triggeredByAi = true)
            }
        }
    }

    private suspend fun syncOnlineGameplay(
        nextTokens: List<Int>,
        nextTurn: Int,
        dice: Int,
        seq: Long,
        sixes: Int,
        phase: TurnPhase,
        winners: List<LudoColor>,
        status: String,
        msg: String
    ) {
        val curr = _state.value
        val repo = repository ?: return
        if (curr.mode != GameMode.ONLINE || curr.roomCode == null) return
        repo.updateGameplayState(
            roomCode = curr.roomCode,
            tokens = nextTokens,
            currentTurnIndex = nextTurn,
            diceValue = dice,
            rollSequence = seq,
            consecutiveSixes = sixes,
            turnPhase = phase.name.lowercase(),
            winnerColors = winners,
            status = status,
            lastEvent = msg
        ).onFailure { err ->
            _state.update { it.copy(errorMessage = err.message ?: "Sync error") }
        }
    }

    private fun recordCurrentMatchResult() {
        val curr = _state.value
        if (curr.matchRecorded) return
        _state.update { it.copy(matchRecorded = true) }
        val myColor = curr.seats.getOrNull(curr.mySeatIndex)?.color ?: LudoColor.RED
        val winnerIdx = curr.winnerColors.indexOf(myColor)
        val rank = if (winnerIdx >= 0) winnerIdx + 1 else curr.seats.size
        val won = winnerIdx == 0
        val repo = repository
        if (repo != null) {
            viewModelScope.launch {
                repo.recordMatchResult(
                    mode = curr.mode.name,
                    won = won,
                    rank = rank,
                    playerCount = curr.seats.size,
                    captures = curr.localCaptures,
                    sixes = curr.localSixes,
                    roomCode = curr.roomCode
                )
            }
        } else {
            localStatsStore?.recordMatch(
                mode = curr.mode.name,
                won = won,
                rank = rank,
                playerCount = curr.seats.size,
                captures = curr.localCaptures,
                sixes = curr.localSixes,
                roomCode = curr.roomCode
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopRoomListener()
        animJob?.cancel()
        emoteJob?.cancel()
    }
}
