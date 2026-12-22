package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameRoom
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
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.SageMuted
import com.example.viewmodel.UiState

@Composable
fun HomeLobbyScreen(
    displayName: String,
    isSignedIn: Boolean,
    isSigningIn: Boolean,
    profileState: UiState<UserProfile?>,
    openRoomsState: UiState<List<GameRoom>>,
    myActiveRoomsState: UiState<List<GameRoom>>,
    isBusy: Boolean,
    isMuted: Boolean,
    statusMessage: String?,
    onClearStatusMessage: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenProfile: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onCreateOnlineRoom: (maxPlayers: Int, publicRoom: Boolean) -> Unit,
    onJoinOnlineRoom: (code: String) -> Unit,
    onResumeOnlineRoom: (code: String) -> Unit,
    onStartAiMatch: (playerCount: Int) -> Unit,
    onStartPassPlayMatch: (playerCount: Int) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showLocalDialog by remember { mutableStateOf<Boolean?>(null) } // true = AI, false = Pass&Play

    val profile = (profileState as? UiState.Success)?.data
    val wins = profile?.wins ?: 0L
    val played = profile?.gamesPlayed ?: 0L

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
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = GoldBright
                            )
                            Text(
                                text = "Welcome, ${profile?.displayName ?: displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("mute_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute sound" else "Mute sound",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenProfile)
                                    .padding(4.dp)
                                    .testTag("open_profile_button")
                            ) {
                                InitialAvatar(
                                    name = profile?.displayName ?: displayName,
                                    accentColor = AntiqueGold,
                                    size = 42.dp
                                )
                            }
                        }
                    }
                }

                // Hero Card with quick stats
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.65f)),
                        shadowElevation = 10.dp,
                        color = EmeraldCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.8f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_ludo_hero_1797969449068),
                                contentDescription = "Ludo Royale tabletop hero art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                EmeraldDeep.copy(alpha = 0.9f),
                                                EmeraldDeep.copy(alpha = 0.5f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge(
                                    text = "ONLINE & LOCAL",
                                    backgroundColor = AntiqueGold,
                                    textColor = EmeraldDeep
                                )
                                Text(
                                    text = "Roll. Race.\nRule the Board.",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CreamText
                                )
                                Text(
                                    text = "$wins Wins  •  $played Matches",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                }

                // Status Feedback Banner
                if (statusMessage != null) {
                    item {
                        Surface(
                            color = LudoRed.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, LudoRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = statusMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreamText,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearStatusMessage) {
                                    Text("OK", color = GoldBright)
                                }
                            }
                        }
                    }
                }

                // Local Modes Grid (Instant play — no sign-in required!)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ModeTileCard(
                            title = stringResource(R.string.mode_ai),
                            subtitle = stringResource(R.string.mode_ai_sub),
                            icon = Icons.Rounded.SmartToy,
                            accent = LudoGreen,
                            tag = "mode_ai_card",
                            onClick = { showLocalDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        ModeTileCard(
                            title = stringResource(R.string.mode_pass_play),
                            subtitle = stringResource(R.string.mode_pass_play_sub),
                            icon = Icons.Rounded.Groups,
                            accent = LudoBlue,
                            tag = "mode_pass_play_card",
                            onClick = { showLocalDialog = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Online Multiplayer Actions
                item {
                    GoldTrimCard(
                        borderColor = AntiqueGold.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(AntiqueGold.copy(alpha = 0.18f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.mode_online),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = GoldBright
                                    )
                                    Text(
                                        text = if (isSignedIn) {
                                            "Real-time rooms with friends & players worldwide"
                                        } else {
                                            "Optional Google Sign-In to play live online rooms"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SageMuted
                                    )
                                }
                            }
                            if (isSignedIn) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { showCreateDialog = true },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AntiqueGold,
                                            contentColor = EmeraldDeep
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("create_room_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.create_room), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { showJoinDialog = true },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("join_room_button")
                                    ) {
                                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.join_room), maxLines = 1)
                                    }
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
                                        .height(48.dp)
                                        .testTag("online_google_sign_in_button")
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
                                        Text(stringResource(R.string.sign_in_google), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Resume Active Rooms (only when signed in)
                if (isSignedIn) {
                    val myRooms = (myActiveRoomsState as? UiState.Success)?.data.orEmpty()
                    if (myRooms.isNotEmpty()) {
                        item {
                            Text(
                                text = "Your Active Tables",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(myRooms, key = { "my_${it.roomCode}" }) { room ->
                            RoomRowCard(
                                room = room,
                                actionLabel = if (room.status == "playing") "Resume" else "Enter",
                                accent = LudoYellow,
                                onAction = { onResumeOnlineRoom(room.roomCode) }
                            )
                        }
                    }

                    // Live Open Public Rooms
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = LudoGreenLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.open_rooms),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamText
                                )
                            }
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = AntiqueGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    when (openRoomsState) {
                        is UiState.Loading -> {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = AntiqueGold)
                                }
                            }
                        }
                        is UiState.Error -> {
                            item {
                                GoldTrimCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = openRoomsState.message,
                                        color = SageMuted,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            val openRooms = openRoomsState.data
                            if (openRooms.isEmpty()) {
                                item {
                                    GoldTrimCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.SportsEsports,
                                                contentDescription = null,
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                text = stringResource(R.string.no_open_rooms),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SageMuted
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(openRooms, key = { it.roomCode }) { room ->
                                    RoomRowCard(
                                        room = room,
                                        actionLabel = "Join",
                                        accent = LudoGreenLight,
                                        onAction = { onJoinOnlineRoom(room.roomCode) }
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    // --- Create Room Dialog ---
    if (showCreateDialog) {
        var maxP by remember { mutableIntStateOf(4) }
        var isPublic by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = EmeraldCard,
            titleContentColor = GoldBright,
            textContentColor = CreamText,
            title = { Text("Create Online Room", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Players at the table:", style = MaterialTheme.typography.labelLarge, color = SageMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(2, 4).forEach { count ->
                            FilterChip(
                                selected = maxP == count,
                                onClick = { maxP = count },
                                label = { Text("$count Players") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AntiqueGold,
                                    selectedLabelColor = EmeraldDeep,
                                    containerColor = EmeraldElevated,
                                    labelColor = CreamText
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Public Lobby", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Allow anyone to join from Live Open Rooms",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageMuted
                            )
                        }
                        Switch(
                            checked = isPublic,
                            onCheckedChange = { isPublic = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EmeraldDeep,
                                checkedTrackColor = AntiqueGold
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateDialog = false
                        onCreateOnlineRoom(maxP, isPublic)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = EmeraldDeep)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = SageMuted)
                }
            }
        )
    }

    // --- Join Room Code Dialog ---
    if (showJoinDialog) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = EmeraldCard,
            titleContentColor = GoldBright,
            textContentColor = CreamText,
            title = { Text("Join Room Code", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the 6-character code shared by your friend (e.g. LR4K92):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageMuted
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(10) },
                        singleLine = true,
                        placeholder = { Text("LR4K92", color = SageMuted.copy(alpha = 0.6f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = EmeraldElevated,
                            focusedTextColor = CreamText,
                            unfocusedTextColor = CreamText,
                            cursorColor = GoldBright
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (code.trim().length >= 4) {
                            showJoinDialog = false
                            onJoinOnlineRoom(code.trim())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = EmeraldDeep)
                ) {
                    Text("Join")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text("Cancel", color = SageMuted)
                }
            }
        )
    }

    // --- Local Mode Player Count Dialog ---
    showLocalDialog?.let { isAi ->
        var count by remember { mutableIntStateOf(4) }
        AlertDialog(
            onDismissRequest = { showLocalDialog = null },
            containerColor = EmeraldCard,
            titleContentColor = GoldBright,
            textContentColor = CreamText,
            title = {
                Text(
                    if (isAi) "Play vs Smart AI" else "Pass & Play",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Choose match size:", style = MaterialTheme.typography.bodyMedium, color = SageMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { c ->
                            FilterChip(
                                selected = count == c,
                                onClick = { count = c },
                                label = { Text("${c}P") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AntiqueGold,
                                    selectedLabelColor = EmeraldDeep,
                                    containerColor = EmeraldElevated,
                                    labelColor = CreamText
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLocalDialog = null
                        if (isAi) onStartAiMatch(count) else onStartPassPlayMatch(count)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = EmeraldDeep)
                ) {
                    Text("Start Game")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocalDialog = null }) {
                    Text("Cancel", color = SageMuted)
                }
            }
        )
    }
}

@Composable
private fun ModeTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(20.dp),
        color = EmeraldCard.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CreamText,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SageMuted,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun RoomRowCard(
    room: GameRoom,
    actionLabel: String,
    accent: Color,
    onAction: () -> Unit
) {
    GoldTrimCard(
        borderColor = accent.copy(alpha = 0.4f),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(
                        text = "${room.playerUids.size}/${room.maxPlayers}",
                        backgroundColor = accent.copy(alpha = 0.2f),
                        textColor = accent
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = SageMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = room.playerNames.firstOrNull() ?: "Host",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = EmeraldDeep),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
