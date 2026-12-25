package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueTeam
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.RedTeam
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TacticalWhite
import com.example.ui.viewmodel.MultiplayerUiState

@Composable
fun MultiplayerLobbyScreen(
    profile: UserProfile,
    mpState: MultiplayerUiState,
    currentUserId: String?,
    defaultSimulatedArena: Boolean,
    initialJoinTab: Boolean = false,
    onBack: () -> Unit,
    onCreateRoom: (mode: String, simulated: Boolean, durationSec: Int) -> Unit,
    onJoinRoom: (code: String) -> Unit,
    onSetMode: (String) -> Unit,
    onToggleReady: () -> Unit,
    onSwitchTeam: (String) -> Unit,
    onStartMatch: () -> Unit,
    onLeaveRoom: () -> Unit,
    onCopyCodeToast: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var showJoinTab by remember(initialJoinTab) { mutableStateOf(initialJoinTab) }
    var roomCodeInput by remember { mutableStateOf("") }
    var createMode by remember { mutableStateOf("FFA") }
    var simulatedArena by remember(defaultSimulatedArena) { mutableStateOf(defaultSimulatedArena) }
    var durationSec by remember { mutableIntStateOf(180) }

    val activeRoom = mpState.room

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (activeRoom != null) onLeaveRoom() else onBack() },
                modifier = Modifier.testTag("lobby_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TacticalWhite)
            }
            Text(
                if (activeRoom != null) "MATCH LOBBY" else "MULTIPLAYER",
                style = MaterialTheme.typography.headlineLarge,
                color = TacticalWhite
            )
        }
        Spacer(Modifier.height(8.dp))

        if (currentUserId.isNullOrBlank()) {
            TacticalCard(borderColor = AmberWarning.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SIGN IN REQUIRED FOR MULTIPLAYER", style = MaterialTheme.typography.titleLarge, color = AmberWarning)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Connect your Google account to create or join 2–5 player AR match rooms and sync real-time combat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onRequestSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = OnElectricBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("SIGN IN WITH GOOGLE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            return@Column
        }

        if (mpState.errorMessage != null) {
            Surface(
                color = CrimsonAlert.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Text(
                    mpState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (mpState.reconnecting) {
            Surface(
                color = AmberWarning.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reconnecting to room stream...", style = MaterialTheme.typography.labelMedium, color = AmberWarning)
                }
            }
        }

        if (activeRoom == null) {
            // Create vs Join Room Selector
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !showJoinTab,
                    onClick = { showJoinTab = false },
                    label = { Text("CREATE ROOM") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue),
                    modifier = Modifier.testTag("lobby_tab_create")
                )
                FilterChip(
                    selected = showJoinTab,
                    onClick = { showJoinTab = true },
                    label = { Text("JOIN BY CODE") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue),
                    modifier = Modifier.testTag("lobby_tab_join")
                )
            }
            Spacer(Modifier.height(12.dp))

            if (!showJoinTab) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("GAME MODE", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = createMode == "FFA",
                                onClick = { createMode = "FFA" },
                                label = { Text("Free For All") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue)
                            )
                            FilterChip(
                                selected = createMode == "TDM",
                                onClick = { createMode = "TDM" },
                                label = { Text("Team Deathmatch") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue)
                            )
                        }
                        Text("MATCH DURATION", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(120 to "2 MIN", 180 to "3 MIN", 300 to "5 MIN").forEach { (sec, lbl) ->
                                FilterChip(
                                    selected = durationSec == sec,
                                    onClick = { durationSec = sec },
                                    label = { Text(lbl) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Simulated Arena (No GPS)", style = MaterialTheme.typography.titleSmall, color = TacticalWhite)
                                Text("Play indoors without outdoor GPS tracking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = simulatedArena,
                                onCheckedChange = { simulatedArena = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = OnElectricBlue, checkedTrackColor = ElectricBlue)
                            )
                        }
                        Button(
                            onClick = { onCreateRoom(createMode, simulatedArena, durationSec) },
                            enabled = !mpState.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = OnElectricBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("confirm_create_room_button")
                        ) {
                            if (mpState.isLoading) {
                                CircularProgressIndicator(Modifier.size(22.dp), color = OnElectricBlue, strokeWidth = 2.dp)
                            } else {
                                Text("GENERATE ROOM CODE (MAX 5)", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("ENTER 6-CHARACTER ROOM CODE", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = { input ->
                                roomCodeInput = input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
                            },
                            placeholder = { Text("e.g. VN7K2P") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_code_input")
                        )
                        Button(
                            onClick = { onJoinRoom(roomCodeInput) },
                            enabled = roomCodeInput.length == 6 && !mpState.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = OnElectricBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("confirm_join_room_button")
                        ) {
                            if (mpState.isLoading) {
                                CircularProgressIndicator(Modifier.size(22.dp), color = OnElectricBlue, strokeWidth = 2.dp)
                            } else {
                                Text("JOIN LOBBY", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        } else {
            // Active Room Lobby
            val isHost = activeRoom.hostUid == currentUserId
            TacticalCard(borderColor = ElectricBlue.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("ROOM CODE", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        Text(activeRoom.roomCode, style = MaterialTheme.typography.displayMedium, color = TacticalWhite, fontWeight = FontWeight.Bold)
                        Text(
                            "${activeRoom.mode} • ${if (activeRoom.simulatedArena) "Simulated Arena" else "GPS Arena"} • ${mpState.players.size}/${activeRoom.maxPlayers} Players",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(activeRoom.roomCode))
                            onCopyCodeToast()
                        },
                        modifier = Modifier.testTag("copy_room_code_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy room code", tint = ElectricBlue)
                    }
                }
            }

            if (isHost) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeRoom.mode == "FFA",
                        onClick = { onSetMode("FFA") },
                        label = { Text("FFA") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue)
                    )
                    FilterChip(
                        selected = activeRoom.mode == "TDM",
                        onClick = { onSetMode("TDM") },
                        label = { Text("TDM") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue)
                    )
                }
            }

            if (activeRoom.mode == "TDM") {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSwitchTeam("BLUE") }, border = BorderStroke(1.dp, BlueTeam)) {
                        Text("JOIN BLUE", color = BlueTeam)
                    }
                    OutlinedButton(onClick = { onSwitchTeam("RED") }, border = BorderStroke(1.dp, RedTeam)) {
                        Text("JOIN RED", color = RedTeam)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionHeader("Squad Roster (${mpState.players.size}/${activeRoom.maxPlayers})")
            mpState.players.forEach { p ->
                val teamColor = when (p.team) {
                    "BLUE" -> BlueTeam
                    "RED" -> RedTeam
                    else -> ElectricBlue
                }
                val w = GameCatalog.weaponById(p.weaponId)
                val sk = GameCatalog.skinById(p.skinId)
                TacticalCard(
                    borderColor = if (p.uid == currentUserId) ElectricBlue else HairlineBorder,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (p.connected) EmeraldSafe else AmberWarning)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "${p.callsign}${if (p.uid == activeRoom.hostUid) " • HOST" else ""}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TacticalWhite
                                )
                                Text(
                                    "${w.name} • ${sk.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = teamColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "${p.team} • ${if (p.ready) "READY" else "WAIT"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = teamColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onToggleReady,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("TOGGLE READY", style = MaterialTheme.typography.labelLarge, color = TacticalWhite)
                }
                if (isHost) {
                    Button(
                        onClick = onStartMatch,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = OnElectricBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("start_match_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("START MATCH", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onLeaveRoom,
                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("LEAVE ROOM", color = CrimsonAlert, style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
