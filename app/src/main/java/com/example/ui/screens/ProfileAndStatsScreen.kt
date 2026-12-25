package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.MatchRecord
import com.example.data.model.UserProfile
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TacticalWhite
import java.util.Locale

@Composable
fun ProfileAndStatsScreen(
    profile: UserProfile,
    history: List<MatchRecord>,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onSaveCallsign: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var editingCallsign by remember { mutableStateOf(false) }
    var callsignDraft by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    val nameTag = GameCatalog.cosmeticById(profile.nameTagStyle)
    val xpIntoLevel = profile.xp % 500
    val winRate = if (profile.matchesPlayed <= 0) 0 else (profile.matchesWon * 100) / profile.matchesPlayed

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TacticalWhite)
            }
            Text("PROFILE & STATS", style = MaterialTheme.typography.headlineLarge, color = TacticalWhite)
        }
        Spacer(Modifier.height(10.dp))

        // Identity Card
        TacticalCard(borderColor = nameTag.accentColor.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Surface(
                    color = nameTag.secondaryColor,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, nameTag.accentColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = nameTag.accentColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(nameTag.name.uppercase(), style = MaterialTheme.typography.labelSmall, color = nameTag.accentColor)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (editingCallsign) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = callsignDraft,
                            onValueChange = { callsignDraft = it.take(20) },
                            singleLine = true,
                            label = { Text("Callsign") },
                            modifier = Modifier.weight(1f).testTag("callsign_input")
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onSaveCallsign(callsignDraft)
                                editingCallsign = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = OnElectricBlue),
                            modifier = Modifier.testTag("save_callsign_button")
                        ) {
                            Text("SAVE")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(profile.callsign.uppercase(), style = MaterialTheme.typography.displayMedium, color = TacticalWhite)
                            Text("Level ${profile.level} • ${profile.xp} Total XP", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                        }
                        IconButton(onClick = { editingCallsign = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit callsign", tint = TacticalWhite)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { xpIntoLevel / 500f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = ElectricBlue,
                    trackColor = SlateCard
                )
                Spacer(Modifier.height(4.dp))
                Text("$xpIntoLevel / 500 XP to Level ${profile.level + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader("Career Combat Statistics")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("MATCHES", "${profile.matchesPlayed}", Modifier.weight(1f))
            StatTile("WIN RATE", "$winRate%", Modifier.weight(1f))
            StatTile("K/D RATIO", String.format(Locale.US, "%.2f", profile.kdRatio), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("ELIMS", "${profile.totalEliminations}", Modifier.weight(1f))
            StatTile("ACCURACY", "${profile.accuracyPercent}%", Modifier.weight(1f))
            StatTile("BEST DRONE", "${profile.bestPracticeScore}", Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        SectionHeader("Recent Matches")
        if (history.isEmpty()) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No matches recorded yet. Try Practice Mode or a Multiplayer room!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            history.forEach { rec ->
                TacticalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "${rec.mode} • ${if (rec.won) "VICTORY" else "COMPLETE"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (rec.won) EmeraldSafe else TacticalWhite
                            )
                            Text(
                                "${rec.eliminations} Elims • ${rec.accuracyPercent}% Acc • ${rec.durationSeconds}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${rec.score} PTS", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                            Text("+${rec.creditsEarned} CR", style = MaterialTheme.typography.labelSmall, color = GoldLegendary)
                        }
                    }
                }
            }
        }

        if (isSignedIn) {
            Spacer(Modifier.height(18.dp))
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("SIGN OUT", style = MaterialTheme.typography.labelLarge, color = CrimsonAlert)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    TacticalCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = ElectricBlue)
        }
    }
}
