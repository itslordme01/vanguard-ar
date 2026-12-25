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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchSummary
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.TacticalWhite

@Composable
fun MatchResultsScreen(
    summary: MatchSummary,
    onPlayAgain: () -> Unit,
    onReturnHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = if (summary.won) GoldLegendary else ElectricBlue,
            modifier = Modifier.size(60.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (summary.won) "VICTORY" else "MATCH COMPLETE",
            style = MaterialTheme.typography.displayLarge,
            color = if (summary.won) GoldLegendary else TacticalWhite
        )
        Text(
            "${summary.mode} • Winner: ${summary.winnerName}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        // Summary KPI strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultTile("SCORE", "${summary.score}", ElectricBlue, Modifier.weight(1f))
            ResultTile("ELIMS", "${summary.eliminations}", EmeraldSafe, Modifier.weight(1f))
            ResultTile("ACCURACY", "${summary.accuracyPercent}%", GoldLegendary, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultTile("DURATION", "${summary.durationSeconds}s", TacticalWhite, Modifier.weight(1f))
            ResultTile("XP EARNED", "+${summary.xpEarned}", ElectricBlue, Modifier.weight(1f))
            ResultTile("CREDITS", "+${summary.creditsEarned}", GoldLegendary, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        TacticalCard(borderColor = GoldLegendary.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Toll, contentDescription = null, tint = GoldLegendary)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Rewards credited: +${summary.xpEarned} XP and +${summary.creditsEarned} virtual Credits",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalWhite
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionHeader("Final Rankings")
        summary.rankings.forEachIndexed { idx, entry ->
            TacticalCard(
                borderColor = if (idx == 0) GoldLegendary.copy(alpha = 0.6f) else HairlineBorder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = if (idx == 0) GoldLegendary else ElectricBlue.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "#${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (idx == 0) OnElectricBlue else ElectricBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(entry.callsign, style = MaterialTheme.typography.titleMedium, color = TacticalWhite)
                            Text(
                                "${entry.eliminations} K / ${entry.deaths} D • ${entry.accuracyPercent}% Acc",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("${entry.score} PTS", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onPlayAgain,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = OnElectricBlue),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("results_play_again_button")
        ) {
            Icon(Icons.Rounded.Replay, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("PLAY AGAIN", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onReturnHome,
            border = BorderStroke(1.dp, HairlineBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("results_home_button")
        ) {
            Text("RETURN TO MENU", style = MaterialTheme.typography.labelLarge, color = TacticalWhite)
        }
    }
}

@Composable
private fun ResultTile(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    TacticalCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor)
        }
    }
}
