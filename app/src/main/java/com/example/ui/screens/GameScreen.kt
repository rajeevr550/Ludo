package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameMode
import com.example.game.LudoColor
import com.example.game.LudoConstants
import com.example.game.TurnPhase
import com.example.ui.components.ColorTokenBadge
import com.example.ui.components.DicePod
import com.example.ui.components.GoldTrimCard
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.RoyalBackground
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CreamText
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldElevated
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.SageMuted
import com.example.viewmodel.GameUiState

@Composable
fun GameScreen(
    state: GameUiState,
    currentUserId: String,
    onRollDice: () -> Unit,
    onMoveToken: (Int) -> Unit,
    onSendEmote: (String) -> Unit,
    onToggleMute: () -> Unit,
    onRematch: () -> Unit,
    onExitToLobby: () -> Unit
) {
    var showMenuDialog by remember { mutableStateOf(false) }
    var showEmoteBar by remember { mutableStateOf(false) }

    BackHandler {
        if (state.status == "finished") onExitToLobby() else showMenuDialog = true
    }

    val activeSeat = state.activeSeat
    val canIRoll = state.isMyTurn(currentUserId) && state.turnPhase == TurnPhase.ROLL && state.activeAnim == null

    val redSeat = state.seats.firstOrNull { it.color == LudoColor.RED }
    val greenSeat = state.seats.firstOrNull { it.color == LudoColor.GREEN }
    val blueSeat = state.seats.firstOrNull { it.color == LudoColor.BLUE }
    val yellowSeat = state.seats.firstOrNull { it.color == LudoColor.YELLOW }

    RoyalBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Subtle Mode & Event Pill (Zero Ads!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge(
                        text = when (state.mode) {
                            GameMode.ONLINE -> "ROOM • ${state.roomCode ?: "ONLINE"}"
                            GameMode.VS_AI -> "LUDO ROYALE • VS SMART AI"
                            GameMode.PASS_PLAY -> "LUDO ROYALE • PASS & PLAY"
                        },
                        backgroundColor = EmeraldDeep.copy(alpha = 0.72f),
                        textColor = GoldBright
                    )
                    Surface(
                        color = EmeraldCard.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            activeSeat?.color?.main?.copy(alpha = 0.75f) ?: AntiqueGold.copy(alpha = 0.4f)
                        )
                    ) {
                        Text(
                            text = state.eventMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                // Centered Iconic Board + 4 Corner Dice Pods!
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // TOP DICE PODS ROW: RED (Left) & GREEN (Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DicePod(
                            color = LudoColor.RED,
                            isLeftSide = true,
                            isSeatOccupied = redSeat != null,
                            isActiveTurn = activeSeat?.color == LudoColor.RED && state.status == "playing",
                            face = state.displayDiceFace,
                            isRolling = state.isDiceRolling && activeSeat?.color == LudoColor.RED,
                            canTapToRoll = canIRoll && activeSeat?.color == LudoColor.RED,
                            onRoll = onRollDice
                        )
                        DicePod(
                            color = LudoColor.GREEN,
                            isLeftSide = false,
                            isSeatOccupied = greenSeat != null,
                            isActiveTurn = activeSeat?.color == LudoColor.GREEN && state.status == "playing",
                            face = state.displayDiceFace,
                            isRolling = state.isDiceRolling && activeSeat?.color == LudoColor.GREEN,
                            canTapToRoll = canIRoll && activeSeat?.color == LudoColor.GREEN,
                            onRoll = onRollDice
                        )
                    }

                    // FULL-WIDTH 15x15 ROYAL LUDO BOARD
                    LudoBoardCanvas(
                        tokens = state.tokens,
                        seats = state.seats,
                        activeColor = activeSeat?.color,
                        movableTokens = state.movableTokens,
                        activeAnim = state.activeAnim,
                        burstEffect = state.burstEffect,
                        showConfetti = state.showConfetti,
                        onTokenTapped = onMoveToken,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                    )

                    // BOTTOM DICE PODS ROW: BLUE (Left) & YELLOW (Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DicePod(
                            color = LudoColor.BLUE,
                            isLeftSide = true,
                            isSeatOccupied = blueSeat != null,
                            isActiveTurn = activeSeat?.color == LudoColor.BLUE && state.status == "playing",
                            face = state.displayDiceFace,
                            isRolling = state.isDiceRolling && activeSeat?.color == LudoColor.BLUE,
                            canTapToRoll = canIRoll && activeSeat?.color == LudoColor.BLUE,
                            onRoll = onRollDice
                        )
                        DicePod(
                            color = LudoColor.YELLOW,
                            isLeftSide = false,
                            isSeatOccupied = yellowSeat != null,
                            isActiveTurn = activeSeat?.color == LudoColor.YELLOW && state.status == "playing",
                            face = state.displayDiceFace,
                            isRolling = state.isDiceRolling && activeSeat?.color == LudoColor.YELLOW,
                            canTapToRoll = canIRoll && activeSeat?.color == LudoColor.YELLOW,
                            onRoll = onRollDice
                        )
                        }
                    }

                    // Floating Emote Toast centered between top dice pods so board never shifts
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.activeEmote != null,
                        enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                    ) {
                        state.activeEmote?.let { (sender, msg) ->
                            Surface(
                                color = AntiqueGold,
                                shape = RoundedCornerShape(50),
                                shadowElevation = 6.dp
                            ) {
                                Text(
                                    text = "$sender: $msg",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Floating Quick Emote Bar + Iconic Corner Menu/Chat Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(visible = showEmoteBar) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(LudoConstants.QUICK_EMOTES) { emote ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldElevated,
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                    onClick = {
                                        onSendEmote(emote)
                                        showEmoteBar = false
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = emote,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldBright
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Gold-rimmed floating Menu Button (bottom-left like screenshot!)
                        Surface(
                            shape = CircleShape,
                            shadowElevation = 8.dp,
                            border = BorderStroke(2.dp, Brush.linearGradient(listOf(GoldBright, GoldDark))),
                            color = Color(0xFF14428A),
                            modifier = Modifier.size(50.dp)
                        ) {
                            IconButton(
                                onClick = { showMenuDialog = true },
                                modifier = Modifier.testTag("game_menu_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Menu,
                                    contentDescription = "Game menu",
                                    tint = GoldBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Compact Sound Status / Hint Pill
                        Text(
                            text = when {
                                state.movableTokens.isNotEmpty() -> "Tap a glowing pawn"
                                canIRoll -> "Tap your glowing die"
                                activeSeat?.isBot == true -> "${activeSeat.name} thinking..."
                                else -> ""
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldBright.copy(alpha = 0.9f),
                            maxLines = 1
                        )

                        // Floating Quick Emote Button (bottom-right)
                        Surface(
                            shape = CircleShape,
                            shadowElevation = 8.dp,
                            border = BorderStroke(2.dp, Brush.linearGradient(listOf(GoldBright, GoldDark))),
                            color = Color(0xFF14428A),
                            modifier = Modifier.size(50.dp)
                        ) {
                            IconButton(
                                onClick = { showEmoteBar = !showEmoteBar },
                                modifier = Modifier.testTag("toggle_emotes_button")
                            ) {
                                Icon(
                                    Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = "Quick emotes",
                                    tint = if (showEmoteBar) Color.White else GoldBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Victory Celebration Overlay
            AnimatedVisibility(
                visible = state.status == "finished",
                enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(EmeraldDeep.copy(alpha = 0.74f)),
                    contentAlignment = Alignment.Center
                ) {
                    GoldTrimCard(
                        borderColor = GoldBright,
                        containerColor = EmeraldCard,
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 380.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(AntiqueGold.copy(alpha = 0.22f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = "Trophy",
                                    tint = GoldBright,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Text(
                                text = "Royal Victory!",
                                style = MaterialTheme.typography.displayMedium,
                                color = GoldBright,
                                textAlign = TextAlign.Center
                            )
                            val winColor = state.winnerColors.firstOrNull()
                            val winnerSeat = state.seats.firstOrNull { it.color == winColor }
                            if (winnerSeat != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ColorTokenBadge(color = winnerSeat.color, size = 28.dp)
                                    Text(
                                        text = "${winnerSeat.name} takes 1st Place!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CreamText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onExitToLobby,
                                    border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("victory_lobby_button")
                                ) {
                                    Text(stringResource(R.string.back_to_lobby))
                                }
                                if (state.mode != GameMode.ONLINE) {
                                    Button(
                                        onClick = onRematch,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AntiqueGold,
                                            contentColor = EmeraldDeep
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("victory_rematch_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.rematch))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sleek Game Menu Dialog (Sound, Restart, Exit)
    if (showMenuDialog) {
        AlertDialog(
            onDismissRequest = { showMenuDialog = false },
            containerColor = EmeraldCard,
            titleContentColor = GoldBright,
            textContentColor = CreamText,
            title = { Text("Game Menu", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onToggleMute,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CreamText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("game_mute_button")
                    ) {
                        Icon(
                            if (state.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = GoldBright
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(if (state.isMuted) "Sound: Off" else "Sound: On")
                    }
                    if (state.mode != GameMode.ONLINE) {
                        OutlinedButton(
                            onClick = {
                                showMenuDialog = false
                                onRematch()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CreamText),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = GoldBright)
                            Spacer(Modifier.width(10.dp))
                            Text("Restart Match")
                        }
                    }
                    Button(
                        onClick = {
                            showMenuDialog = false
                            onExitToLobby()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = EmeraldDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("Return to Lobby", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMenuDialog = false }) {
                    Text("Resume", color = GoldBright)
                }
            }
        )
    }
}
