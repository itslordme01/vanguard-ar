package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.TacticalWhite
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TacticalWhite)
            }
            Text("SETTINGS & SAFETY", style = MaterialTheme.typography.headlineLarge, color = TacticalWhite)
        }
        Spacer(Modifier.height(10.dp))

        SectionHeader("Camera-Based Aiming (No Gyroscope)")
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Optical Flow Sensitivity", style = MaterialTheme.typography.titleSmall, color = TacticalWhite)
                    Text(
                        String.format(Locale.US, "%.2fx", settings.aimSensitivity),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue
                    )
                }
                Slider(
                    value = settings.aimSensitivity,
                    onValueChange = { v -> onUpdateSettings { it.copy(aimSensitivity = v) } },
                    valueRange = 0.4f..2.6f,
                    colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue),
                    modifier = Modifier.testTag("sensitivity_slider")
                )
                Text(
                    "Tracks visual motion directly from the rear camera stream. Gyroscope & accelerometer are never required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader("Audio & Haptics")
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SettingToggle("Weapon & UI SFX", "Synthesized fire, reload, hit & elim audio", settings.sfxEnabled) { v ->
                    onUpdateSettings { it.copy(sfxEnabled = v) }
                }
                SettingToggle("Ambient Menu Pulse", "Subtle tactical synth soundtrack in lobby", settings.musicEnabled) { v ->
                    onUpdateSettings { it.copy(musicEnabled = v) }
                }
                SettingToggle("Haptic Feedback", "Crisp vibration on firing and hits", settings.hapticsEnabled) { v ->
                    onUpdateSettings { it.copy(hapticsEnabled = v) }
                }
                SettingToggle("Practice Timer (90s)", "Disable for endless drone aim drills", settings.practiceTimerEnabled) { v ->
                    onUpdateSettings { it.copy(practiceTimerEnabled = v) }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader("GPS, Privacy & Safe Area")
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SettingToggle(
                    "Simulated Arena (No GPS)",
                    "Play indoors or without GPS hardware",
                    settings.simulatedArenaPreferred
                ) { v -> onUpdateSettings { it.copy(simulatedArenaPreferred = v) } }
                SettingToggle(
                    "Opt-In Location Sharing",
                    "Shares quantized 1m arena offset only — never raw coordinates",
                    settings.locationSharingOptIn
                ) { v -> onUpdateSettings { it.copy(locationSharingOptIn = v) } }
            }
        }

        Spacer(Modifier.height(14.dp))
        TacticalCard(borderColor = EmeraldSafe.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldSafe)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SAFETY & PRIVACY PROTOCOLS", style = MaterialTheme.typography.labelLarge, color = EmeraldSafe)
                    Text("• Exact GPS coordinates are never transmitted or revealed to other players.", style = MaterialTheme.typography.bodySmall, color = TacticalWhite)
                    Text("• Gameplay pauses automatically if driving speed (> 20 km/h) is detected.", style = MaterialTheme.typography.bodySmall, color = TacticalWhite)
                    Text("• Stay inside open public safe areas; never enter private property or roadways.", style = MaterialTheme.typography.bodySmall, color = TacticalWhite)
                    Text("• Use the top-right Exit button anytime for immediate emergency exit.", style = MaterialTheme.typography.bodySmall, color = TacticalWhite)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TacticalWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnElectricBlue,
                checkedTrackColor = ElectricBlue
            )
        )
    }
}
