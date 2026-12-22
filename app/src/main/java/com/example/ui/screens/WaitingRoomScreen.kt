package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.LudoColor
import com.example.ui.components.ColorTokenBadge
import com.example.ui.components.GoldTrimCard
import com.example.ui.components.RoyalBackground
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CreamText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldElevated
import com.example.ui.theme.GoldBright
import com.example.ui.theme.SageMuted
import com.example.ui.theme.StatusError
import com.example.viewmodel.GameUiState

@Composable
fun WaitingRoomScreen(
    state: GameUiState,
    currentUserId: String,
    onAddBot: () -> Unit,
    onStartMatch: () -> Unit,
    onLeave: () -> Unit
) {
    BackHandler(onBack = onLeave)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val roomCode = state.roomCode.orEmpty()
    val isHost = state.hostId == currentUserId
    val colorOrder = LudoColor.defaultOrder(state.maxPlayers)

    RoyalBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onLeave, modifier = Modifier.testTag("waiting_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Leave room",
                            tint = GoldBright
                        )
                    }
                    Text(
                        text = "Multiplayer Lobby",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldBright,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(
                        text = if (state.publicRoom) "PUBLIC" else "PRIVATE",
                        backgroundColor = AntiqueGold.copy(alpha = 0.2f),
                        textColor = AntiqueGold
                    )
                }

                // Room Code Card
                GoldTrimCard(
                    borderColor = AntiqueGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "SHARE ROOM CODE",
                            style = MaterialTheme.typography.labelMedium,
                            color = SageMuted,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = roomCode.ifBlank { "------" },
                            style = MaterialTheme.typography.displayMedium,
                            color = GoldBright,
                            letterSpacing = 4.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(roomCode))
                                    Toast.makeText(context, "Room code copied!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("copy_room_code_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.copy_code))
                            }
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my Ludo Royale match! Use room code: $roomCode"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Room Code"))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AntiqueGold,
                                    contentColor = EmeraldDeep
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_room_code_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.share_code))
                            }
                        }
                    }
                }

                // Seats Grid
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Table Seats (${state.seats.size}/${state.maxPlayers})",
                        style = MaterialTheme.typography.titleMedium,
                        color = CreamText
                    )
                    colorOrder.forEach { slotColor ->
                        val seat = state.seats.firstOrNull { it.color == slotColor }
                        GoldTrimCard(
                            borderColor = if (seat != null) slotColor.main.copy(alpha = 0.7f) else AntiqueGold.copy(alpha = 0.2f),
                            containerColor = if (seat != null) EmeraldElevated.copy(alpha = 0.7f) else EmeraldDeep.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ColorTokenBadge(color = slotColor, size = 34.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = seat?.name ?: "Waiting for player...",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (seat != null) CreamText else SageMuted,
                                            fontWeight = if (seat != null) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = when {
                                                seat == null -> "${slotColor.label} Seat Open"
                                                seat.uid == state.hostId -> "${slotColor.label} • Host"
                                                seat.isBot -> "${slotColor.label} • Smart AI"
                                                else -> "${slotColor.label} • Ready"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SageMuted
                                        )
                                    }
                                }
                                if (seat == null) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(AntiqueGold.copy(alpha = 0.12f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.HourglassTop,
                                            contentDescription = "Open seat",
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else if (seat.isBot) {
                                    Icon(Icons.Rounded.SmartToy, contentDescription = "Bot", tint = GoldBright)
                                }
                            }
                        }
                    }
                }

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        color = StatusError,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Host controls vs Guest waiting status
                if (isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.seats.size < state.maxPlayers) {
                            OutlinedButton(
                                onClick = onAddBot,
                                enabled = !state.isBusy,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("add_bot_button")
                            ) {
                                Icon(Icons.Rounded.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.add_bot))
                            }
                        }
                        Button(
                            onClick = onStartMatch,
                            enabled = state.seats.size >= 2 && !state.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AntiqueGold,
                                contentColor = EmeraldDeep
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("start_match_button")
                        ) {
                            if (state.isBusy) {
                                CircularProgressIndicator(color = EmeraldDeep, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.start_match), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    GoldTrimCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = AntiqueGold,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Waiting for host to start the match...",
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamText
                            )
                        }
                    }
                }
            }
        }
    }
}
