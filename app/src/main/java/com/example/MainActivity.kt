package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.LocalStatsStore
import com.example.data.LudoRepository
import com.example.data.UserProfile
import com.example.game.GameMode
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WaitingRoomScreen
import com.example.ui.theme.LudoRoyaleTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.LobbyViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface LudoRoute {
    data object Lobby : LudoRoute
    data object WaitingRoom : LudoRoute
    data object Game : LudoRoute
    data object Profile : LudoRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoRoyaleTheme {
                LudoAppRoot()
            }
        }
    }
}

@Composable
private fun LudoAppRoot() {
    val context = LocalContext.current
    val localStatsStore = remember(context) { LocalStatsStore(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        key("guest") {
            GuestLudoApp(localStatsStore = localStatsStore)
        }
    } else {
        key(user.uid) {
            AuthenticatedLudoApp(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Royal Player",
                email = user.email,
                photoUrl = user.photoUrl?.toString(),
                localStatsStore = localStatsStore
            )
        }
    }
}

/**
 * Instant play without sign-in: vs Smart AI and Pass & Play work 100% locally.
 * No Firestore listeners or queries run in Guest mode.
 */
@Composable
private fun GuestLudoApp(localStatsStore: LocalStatsStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localSnapshot by localStatsStore.snapshot.collectAsStateWithLifecycle()

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var route by remember { mutableStateOf<LudoRoute>(LudoRoute.Lobby) }

    val gameViewModel: GameViewModel = viewModel(
        key = "game_guest",
        factory = viewModelFactory {
            initializer {
                GameViewModel(
                    repository = null,
                    localStatsStore = localStatsStore,
                    currentUserId = "guest",
                    myDisplayName = localSnapshot.displayName
                )
            }
        }
    )
    val gameState by gameViewModel.state.collectAsStateWithLifecycle()

    val guestProfileState = remember(localSnapshot) {
        UiState.Success<UserProfile?>(
            UserProfile(
                userId = "guest",
                displayName = localSnapshot.displayName,
                gamesPlayed = localSnapshot.gamesPlayed,
                wins = localSnapshot.wins,
                captures = localSnapshot.captures,
                sixesRolled = localSnapshot.sixesRolled
            )
        )
    }
    val guestMatchesState = remember(localSnapshot.matches) {
        UiState.Success(localSnapshot.matches)
    }

    val startGoogleSignIn: () -> Unit = {
        isSigningIn = true
        authError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { isSigningIn = false },
            onAuthError = { msg ->
                isSigningIn = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = { isSigningIn = false }
        )
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "guest_screen_transition"
    ) { target ->
        when (target) {
            is LudoRoute.Lobby, is LudoRoute.WaitingRoom -> HomeLobbyScreen(
                displayName = localSnapshot.displayName,
                isSignedIn = false,
                isSigningIn = isSigningIn,
                profileState = guestProfileState,
                openRoomsState = UiState.Success(emptyList()),
                myActiveRoomsState = UiState.Success(emptyList()),
                isBusy = isSigningIn,
                isMuted = gameState.isMuted,
                statusMessage = authError,
                onClearStatusMessage = { authError = null },
                onToggleMute = { gameViewModel.toggleMute() },
                onOpenProfile = { route = LudoRoute.Profile },
                onGoogleSignInClick = startGoogleSignIn,
                onCreateOnlineRoom = { _, _ -> startGoogleSignIn() },
                onJoinOnlineRoom = { _ -> startGoogleSignIn() },
                onResumeOnlineRoom = { _ -> startGoogleSignIn() },
                onStartAiMatch = { count ->
                    gameViewModel.startLocalMatch(GameMode.VS_AI, count, hostName = localSnapshot.displayName)
                    route = LudoRoute.Game
                },
                onStartPassPlayMatch = { count ->
                    gameViewModel.startLocalMatch(GameMode.PASS_PLAY, count, hostName = localSnapshot.displayName)
                    route = LudoRoute.Game
                }
            )

            is LudoRoute.Game -> GameScreen(
                state = gameState,
                currentUserId = "guest",
                onRollDice = { gameViewModel.rollDice() },
                onMoveToken = { idx -> gameViewModel.moveToken(idx) },
                onSendEmote = { emote -> gameViewModel.sendQuickEmote(emote) },
                onToggleMute = { gameViewModel.toggleMute() },
                onRematch = {
                    gameViewModel.startLocalMatch(gameState.mode, gameState.seats.size, hostName = localSnapshot.displayName)
                },
                onExitToLobby = {
                    gameViewModel.stopRoomListener()
                    route = LudoRoute.Lobby
                }
            )

            is LudoRoute.Profile -> ProfileScreen(
                fallbackName = localSnapshot.displayName,
                userEmail = null,
                isSignedIn = false,
                isSigningIn = isSigningIn,
                profileState = guestProfileState,
                matchesState = guestMatchesState,
                onEditGuestName = { newName -> localStatsStore.updateDisplayName(newName) },
                onGoogleSignInClick = startGoogleSignIn,
                onBack = { route = LudoRoute.Lobby },
                onSignOut = {}
            )
        }
    }
}

@Composable
private fun AuthenticatedLudoApp(
    currentUserId: String,
    displayName: String,
    email: String?,
    photoUrl: String?,
    localStatsStore: LocalStatsStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val lobbyViewModel: LobbyViewModel = viewModel(
        key = "lobby_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                LobbyViewModel(
                    repository = LudoRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialPhotoUrl = photoUrl
                )
            }
        }
    )

    val gameViewModel: GameViewModel = viewModel(
        key = "game_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                GameViewModel(
                    repository = LudoRepository(db),
                    localStatsStore = localStatsStore,
                    currentUserId = currentUserId,
                    myDisplayName = displayName
                )
            }
        }
    )

    val profileState by lobbyViewModel.profileState.collectAsStateWithLifecycle()
    val matchesState by lobbyViewModel.matchesState.collectAsStateWithLifecycle()
    val openRoomsState by lobbyViewModel.openRoomsState.collectAsStateWithLifecycle()
    val myActiveRoomsState by lobbyViewModel.myActiveRoomsState.collectAsStateWithLifecycle()
    val lobbyBusy by lobbyViewModel.isBusy.collectAsStateWithLifecycle()
    val lobbyMessage by lobbyViewModel.statusMessage.collectAsStateWithLifecycle()
    val gameState by gameViewModel.state.collectAsStateWithLifecycle()

    var route by remember { mutableStateOf<LudoRoute>(LudoRoute.Lobby) }

    // Automatically jump into GameScreen when online room transitions from waiting -> playing
    val effectiveRoute = when {
        route is LudoRoute.WaitingRoom && gameState.status == "playing" -> LudoRoute.Game
        route is LudoRoute.WaitingRoom && gameState.status == "finished" -> LudoRoute.Game
        else -> route
    }

    AnimatedContent(
        targetState = effectiveRoute,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "screen_transition"
    ) { target ->
        when (target) {
            is LudoRoute.Lobby -> HomeLobbyScreen(
                displayName = displayName,
                isSignedIn = true,
                isSigningIn = false,
                profileState = profileState,
                openRoomsState = openRoomsState,
                myActiveRoomsState = myActiveRoomsState,
                isBusy = lobbyBusy,
                isMuted = gameState.isMuted,
                statusMessage = lobbyMessage,
                onClearStatusMessage = { lobbyViewModel.clearMessage() },
                onToggleMute = { gameViewModel.toggleMute() },
                onOpenProfile = { route = LudoRoute.Profile },
                onGoogleSignInClick = {},
                onCreateOnlineRoom = { maxP, isPublic ->
                    lobbyViewModel.createRoom(maxP, isPublic) { code ->
                        gameViewModel.attachOnlineRoom(code)
                        route = LudoRoute.WaitingRoom
                    }
                },
                onJoinOnlineRoom = { code ->
                    lobbyViewModel.joinRoom(code) { joinedCode ->
                        gameViewModel.attachOnlineRoom(joinedCode)
                        route = LudoRoute.WaitingRoom
                    }
                },
                onResumeOnlineRoom = { code ->
                    gameViewModel.attachOnlineRoom(code)
                    route = LudoRoute.WaitingRoom
                },
                onStartAiMatch = { count ->
                    gameViewModel.startLocalMatch(GameMode.VS_AI, count)
                    route = LudoRoute.Game
                },
                onStartPassPlayMatch = { count ->
                    gameViewModel.startLocalMatch(GameMode.PASS_PLAY, count)
                    route = LudoRoute.Game
                }
            )

            is LudoRoute.WaitingRoom -> WaitingRoomScreen(
                state = gameState,
                currentUserId = currentUserId,
                onAddBot = { gameViewModel.addBotToOnlineRoom() },
                onStartMatch = { gameViewModel.startOnlineMatch() },
                onLeave = {
                    gameViewModel.leaveOnlineRoom {
                        route = LudoRoute.Lobby
                    }
                }
            )

            is LudoRoute.Game -> GameScreen(
                state = gameState,
                currentUserId = currentUserId,
                onRollDice = { gameViewModel.rollDice() },
                onMoveToken = { idx -> gameViewModel.moveToken(idx) },
                onSendEmote = { emote -> gameViewModel.sendQuickEmote(emote) },
                onToggleMute = { gameViewModel.toggleMute() },
                onRematch = {
                    gameViewModel.startLocalMatch(gameState.mode, gameState.seats.size)
                },
                onExitToLobby = {
                    gameViewModel.stopRoomListener()
                    route = LudoRoute.Lobby
                }
            )

            is LudoRoute.Profile -> ProfileScreen(
                fallbackName = displayName,
                userEmail = email,
                isSignedIn = true,
                isSigningIn = false,
                profileState = profileState,
                matchesState = matchesState,
                onEditGuestName = {},
                onGoogleSignInClick = {},
                onBack = { route = LudoRoute.Lobby },
                onSignOut = {
                    gameViewModel.stopRoomListener()
                    signOut(credentialManager, scope)
                }
            )
        }
    }
}
