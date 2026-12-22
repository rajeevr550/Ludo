package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MatchRecord
import com.example.data.UserProfile
import com.example.ui.components.GoldTrimCard
import com.example.ui.components.InitialAvatar
import com.example.ui.components.RoyalBackground
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CreamText
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldElevated
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.SageMuted
import com.example.ui.theme.StatusError
import com.example.viewmodel.UiState

@Composable
fun ProfileScreen(
    fallbackName: String,
    userEmail: String?,
    isSignedIn: Boolean,
    isSigningIn: Boolean,
    profileState: UiState<UserProfile?>,
    matchesState: UiState<List<MatchRecord>>,
    onEditGuestName: (String) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showEditNameDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName ?: fallbackName
    val wins = profile?.wins ?: 0L
    val played = profile?.gamesPlayed ?: 0L
    val captures = profile?.captures ?: 0L
    val sixes = profile?.sixesRolled ?: 0L
    val winRate = if (played > 0) ((wins * 100) / played).toInt() else 0

    RoyalBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = GoldBright
                            )
                        }
                        Text(
                            text = stringResource(R.string.profile_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldBright,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Identity Header
                item {
                    GoldTrimCard(
                        borderColor = AntiqueGold.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialAvatar(
                                name = displayName,
                                accentColor = GoldBright,
                                size = 60.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CreamText
                                    )
                                    if (!isSignedIn) {
                                        IconButton(
                                            onClick = { showEditNameDialog = true },
                                            modifier = Modifier.testTag("edit_guest_name_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Edit player name",
                                                tint = GoldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isSignedIn && !userEmail.isNullOrBlank()) userEmail else "Guest Mode • Saved on device",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SageMuted
                                )
                                Spacer(Modifier.height(6.dp))
                                StatusBadge(
                                    text = "$winRate% WIN RATE",
                                    backgroundColor = AntiqueGold.copy(alpha = 0.2f),
                                    textColor = GoldBright
                                )
                            }
                        }
                    }
                }

                // Stats 2x2 Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile("Wins", wins.toString(), Icons.Rounded.EmojiEvents, GoldBright, Modifier.weight(1f))
                            StatTile("Matches", played.toString(), Icons.Rounded.SportsEsports, LudoBlueLight, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile("Captures", captures.toString(), Icons.Rounded.Whatshot, LudoRedLight, Modifier.weight(1f))
                            StatTile("Sixes Rolled", sixes.toString(), Icons.Rounded.Casino, LudoGreenLight, Modifier.weight(1f))
                        }
                    }
                }

                // Match History Title
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Recent Matches",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreamText
                        )
                    }
                }

                when (matchesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AntiqueGold)
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Text(
                                text = matchesState.message,
                                color = StatusError,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    is UiState.Success -> {
                        val list = matchesState.data
                        if (list.isEmpty()) {
                            item {
                                GoldTrimCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.no_matches),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SageMuted,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(list, key = { it.id }) { record ->
                                MatchHistoryRow(record)
                            }
                        }
                    }
                }

                // Optional Google Sign-In or Sign-Out
                item {
                    Spacer(Modifier.height(8.dp))
                    if (isSignedIn) {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, StatusError.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.sign_out), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onGoogleSignInClick,
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AntiqueGold,
                                contentColor = EmeraldDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("profile_google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    color = EmeraldDeep,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Connecting...")
                            } else {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sign in with Google for Online", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showEditNameDialog) {
        var newName by remember { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = EmeraldCard,
            titleContentColor = GoldBright,
            textContentColor = CreamText,
            title = { Text("Player Name", style = MaterialTheme.typography.headlineMedium) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(24) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = EmeraldElevated,
                        focusedTextColor = CreamText,
                        unfocusedTextColor = CreamText,
                        cursorColor = GoldBright
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditGuestName(newName)
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = EmeraldDeep)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel", color = SageMuted)
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GoldTrimCard(
        borderColor = accent.copy(alpha = 0.4f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = CreamText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = SageMuted
            )
        }
    }
}

@Composable
private fun MatchHistoryRow(record: MatchRecord) {
    val badgeColor = when (record.result) {
        "WIN" -> LudoGreenLight
        "LOSS" -> LudoRedLight
        else -> LudoYellowLight
    }
    GoldTrimCard(
        borderColor = badgeColor.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (record.mode) {
                        "ONLINE" -> "Online • ${record.roomCode ?: "Room"}"
                        "VS_AI" -> "vs Smart AI (${record.playerCount}P)"
                        else -> "Pass & Play (${record.playerCount}P)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = CreamText
                )
                Text(
                    text = "Rank #${record.rank} • ${record.captures} captures • ${record.sixes} sixes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SageMuted
                )
            }
            StatusBadge(
                text = record.result,
                backgroundColor = badgeColor.copy(alpha = 0.18f),
                textColor = badgeColor
            )
        }
    }
}
