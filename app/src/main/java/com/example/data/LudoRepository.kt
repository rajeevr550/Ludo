package com.example.data

import android.content.Context
import com.example.R
import com.example.game.LudoColor
import com.example.game.LudoEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class LudoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- Profile & Match History ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val ex = fe ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String, photoUrl: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            val safeName = displayName.trim().ifBlank { "Royal Player" }.take(50)
            val safePhoto = photoUrl?.take(500)
            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "gamesPlayed" to 0L,
                    "wins" to 0L,
                    "captures" to 0L,
                    "sixesRolled" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mapOf<String, Any?>(
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMatches(userId: String): Flow<List<MatchRecord>> = flow {
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val ex = fe ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordMatchResult(
        mode: String,
        won: Boolean,
        rank: Int,
        playerCount: Int,
        captures: Int,
        sixes: Int,
        roomCode: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val matchPath = "users/$uid/matches"
        return try {
            val userRef = db.collection("users").document(uid)
            val matchRef = userRef.collection("matches").document()
            val resultStr = when {
                mode == "PASS_PLAY" -> "COMPLETED"
                won -> "WIN"
                else -> "LOSS"
            }
            val matchPayload = mapOf<String, Any?>(
                "mode" to mode.take(20),
                "result" to resultStr,
                "rank" to rank.coerceIn(1, 4).toLong(),
                "playerCount" to playerCount.coerceIn(2, 4).toLong(),
                "captures" to captures.coerceIn(0, 200).toLong(),
                "sixes" to sixes.coerceIn(0, 500).toLong(),
                "roomCode" to roomCode?.take(16),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val profileSnap = userRef.get().await()
            val batch = db.batch()
            batch.set(matchRef, matchPayload)
            if (profileSnap.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "gamesPlayed" to FieldValue.increment(1L),
                        "wins" to FieldValue.increment(if (won) 1L else 0L),
                        "captures" to FieldValue.increment(captures.coerceAtLeast(0).toLong()),
                        "sixesRolled" to FieldValue.increment(sixes.coerceAtLeast(0).toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, matchPath)
            Result.failure(e)
        }
    }

    // --- Online Multiplayer Rooms ---

    /** Exact rule-aligned query for public waiting rooms. */
    fun observePublicWaitingRooms(userId: String): Flow<List<GameRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicRoom", true)
                .whereEqualTo("status", "waiting")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val ex = fe ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /** Exact rule-aligned query for rooms containing the signed-in user. */
    fun observeMyActiveRooms(userId: String): Flow<List<GameRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("playerUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "finished" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val ex = fe ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val ex = fe ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        hostName: String,
        maxPlayers: Int,
        publicRoom: Boolean
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val safeMax = if (maxPlayers == 2) 2 else 4
            val code = generateRoomCode()
            path = "rooms/$code"
            val safeName = hostName.trim().ifBlank { "Host" }.take(30)

            val payload = mapOf(
                "roomCode" to code,
                "hostId" to uid,
                "status" to "waiting",
                "maxPlayers" to safeMax.toLong(),
                "publicRoom" to publicRoom,
                "playerUids" to listOf(uid),
                "playerNames" to listOf(safeName),
                "playerColors" to listOf(LudoColor.BLUE.name),
                "playerIsBot" to listOf(false),
                "tokens" to LudoEngine.initialTokens().map { it.toLong() },
                "currentTurnIndex" to 0L,
                "diceValue" to 0L,
                "rollSequence" to 0L,
                "consecutiveSixes" to 0L,
                "turnPhase" to "roll",
                "winnerColors" to emptyList<String>(),
                "lastEvent" to "$safeName created the room".take(120),
                "lastEmote" to "",
                "lastEmoteSender" to "",
                "emoteSequence" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(roomCodeInput: String, playerName: String): Result<String> {
        val code = roomCodeInput.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (code.length !in 4..12) {
            return Result.failure(IllegalArgumentException("Enter a valid 4–12 character room code"))
        }
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val safeName = playerName.trim().ifBlank { "Player" }.take(30)
            val ref = db.collection("rooms").document(code)

            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    throw IllegalStateException("Room $code not found")
                }
                val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Unable to read room")

                if (uid in room.playerUids) {
                    return@runTransaction
                }
                if (room.status != "waiting") {
                    throw IllegalStateException("Match has already started")
                }
                val maxP = room.maxPlayers.toInt()
                if (room.playerUids.size >= maxP) {
                    throw IllegalStateException("Room is already full")
                }

                val order = LudoColor.defaultOrder(maxP)
                val nextColor = order.firstOrNull { it.name !in room.playerColors }
                    ?: order[room.playerUids.size.coerceAtMost(order.lastIndex)]

                val newUids = room.playerUids + uid
                val newNames = room.playerNames + safeName
                val newColors = room.playerColors + nextColor.name
                val newBots = room.playerIsBot + false
                val autoStart = newUids.size >= maxP

                tx.update(
                    ref,
                    mapOf(
                        "playerUids" to newUids,
                        "playerNames" to newNames,
                        "playerColors" to newColors,
                        "playerIsBot" to newBots,
                        "status" to if (autoStart) "playing" else "waiting",
                        "lastEvent" to (if (autoStart) "$safeName joined! Match started!" else "$safeName joined the table").take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBotToRoom(roomCode: String): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(roomCode)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Room missing")
                if (room.hostId != uid || room.status != "waiting") return@runTransaction
                val maxP = room.maxPlayers.toInt()
                if (room.playerUids.size >= maxP) return@runTransaction
                val botNum = room.playerIsBot.count { it } + 1
                val order = LudoColor.defaultOrder(maxP)
                val nextColor = order.firstOrNull { it.name !in room.playerColors }
                    ?: order[room.playerUids.size.coerceAtMost(order.lastIndex)]
                val botName = listOf("Royal Bot", "Jade Bot", "Crown Bot").getOrElse(botNum - 1) { "Bot $botNum" }
                val newUids = room.playerUids + "BOT_$botNum"
                val newNames = room.playerNames + botName
                val newColors = room.playerColors + nextColor.name
                val newBots = room.playerIsBot + true
                tx.update(
                    ref,
                    mapOf(
                        "playerUids" to newUids,
                        "playerNames" to newNames,
                        "playerColors" to newColors,
                        "playerIsBot" to newBots,
                        "lastEvent" to "$botName took a seat".take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(roomCode: String): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(roomCode)
            db.runTransaction { tx ->
                val room = tx.get(ref).toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Room missing")
                if (room.hostId != uid || room.status != "waiting") return@runTransaction
                if (room.playerUids.size < 2) throw IllegalStateException("Need at least 2 players to start")
                tx.update(
                    ref,
                    mapOf(
                        "status" to "playing",
                        "currentTurnIndex" to 0L,
                        "diceValue" to 0L,
                        "turnPhase" to "roll",
                        "lastEvent" to "Match started! ${room.playerNames.first()} rolls first.".take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGameplayState(
        roomCode: String,
        tokens: List<Int>,
        currentTurnIndex: Int,
        diceValue: Int,
        rollSequence: Long,
        consecutiveSixes: Int,
        turnPhase: String,
        winnerColors: List<LudoColor>,
        status: String,
        lastEvent: String
    ): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "tokens" to tokens.map { it.toLong() },
                    "currentTurnIndex" to currentTurnIndex.toLong(),
                    "diceValue" to diceValue.coerceIn(0, 6).toLong(),
                    "rollSequence" to rollSequence.coerceAtLeast(0L),
                    "consecutiveSixes" to consecutiveSixes.coerceIn(0, 3).toLong(),
                    "turnPhase" to turnPhase,
                    "winnerColors" to winnerColors.map { it.name },
                    "status" to status,
                    "lastEvent" to lastEvent.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendEmote(
        roomCode: String,
        senderName: String,
        emote: String,
        nextSequence: Long
    ): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "lastEmote" to emote.take(40),
                    "lastEmoteSender" to senderName.take(50),
                    "emoteSequence" to nextSequence.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveOrDeleteWaitingRoom(room: GameRoom): Result<Unit> {
        val code = room.roomCode
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(code)
            if (room.status == "waiting" && room.hostId == uid) {
                ref.delete().await()
            } else if (room.status == "waiting" && uid in room.playerUids) {
                val idx = room.playerUids.indexOf(uid)
                val newUids = room.playerUids.filterIndexed { i, _ -> i != idx }
                val newNames = room.playerNames.filterIndexed { i, _ -> i != idx }
                val newColors = room.playerColors.filterIndexed { i, _ -> i != idx }
                val newBots = room.playerIsBot.filterIndexed { i, _ -> i != idx }
                if (newUids.isNotEmpty()) {
                    ref.update(
                        mapOf(
                            "playerUids" to newUids,
                            "playerNames" to newNames,
                            "playerColors" to newColors,
                            "playerIsBot" to newBots,
                            "lastEvent" to "${room.playerNames.getOrNull(idx) ?: "A player"} left".take(120),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            append("LR")
            repeat(4) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }
}
