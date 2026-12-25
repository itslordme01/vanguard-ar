package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.RarityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TacticalWhite

@Composable
fun MainMenuScreen(
    profile: UserProfile,
    dailyAvailable: Boolean,
    isSignedIn: Boolean,
    onPlayMultiplayer: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onPracticeMode: () -> Unit,
    onOpenLoadout: () -> Unit,
    onOpenSkins: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onClaimDaily: () -> Unit
) {
    val weapon = GameCatalog.weaponById(profile.primaryWeaponId)
    val skin = GameCatalog.skinById(profile.primarySkinId)
    val operator = GameCatalog.cosmeticById(profile.characterId)

    val floatAnim = rememberInfiniteTransition(label = "heroFloat")
    val operatorOffsetY by floatAnim.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "opFloat"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top HUD Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenProfile)
                    .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
                    .testTag("menu_profile_chip")
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SlateElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = "Profile", tint = ElectricBlue)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(profile.callsign.uppercase(), style = MaterialTheme.typography.titleLarge, color = TacticalWhite)
                    Text(
                        "LVL ${profile.level} • ${if (isSignedIn) "ONLINE" else "OFFLINE MODE"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSignedIn) ElectricBlue else GoldLegendary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GoldLegendary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clickable(onClick = onOpenShop)
                        .testTag("menu_credits_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Toll, contentDescription = "Credits", tint = GoldLegendary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${profile.credits}", style = MaterialTheme.typography.labelMedium, color = GoldLegendary, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("menu_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TacticalWhite)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Hero Arena + Operator Showcase Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SlateCard)
        ) {
            AsyncImage(
                model = R.drawable.img_hero_arena,
                contentDescription = "Tactical AR Arena",
                placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_arena) else null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xEE070A0E), Color(0x88070A0E), Color(0x33070A0E))
                        )
                    )
            )

            // Operator showcase on the right
            AsyncImage(
                model = R.drawable.img_operator_vanguard,
                contentDescription = "Equipped Operator ${operator.name}",
                placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.img_operator_vanguard) else null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(210.dp)
                    .padding(end = 6.dp)
                    .graphicsLayer { translationY = operatorOffsetY }
            )

            // Left hero copy & active loadout chip
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(18.dp)
                    .fillMaxWidth(0.58f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = ElectricBlue.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f))
                ) {
                    Text(
                        "SEASON 01 • AR COMBAT",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text("VANGUARD\nAR OPS", style = MaterialTheme.typography.displayMedium, color = TacticalWhite)
                Text(
                    "${operator.name} • ${weapon.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RarityBadge(skin.rarity)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Daily Supply Drop Banner
        if (dailyAvailable) {
            TacticalCard(
                borderColor = GoldLegendary.copy(alpha = 0.55f),
                containerColor = Color(0xFF1F1A10),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClaimDaily)
                    .testTag("claim_daily_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = GoldLegendary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("FREE DAILY SUPPLY DROP", style = MaterialTheme.typography.labelLarge, color = GoldLegendary)
                            Text("Tap to claim +300 virtual Credits", style = MaterialTheme.typography.bodySmall, color = TacticalWhite)
                        }
                    }
                    Text("CLAIM", style = MaterialTheme.typography.labelLarge, color = GoldLegendary)
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Primary CTA: Play Multiplayer & Practice Drones
        Button(
            onClick = onPlayMultiplayer,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricBlue,
                contentColor = OnElectricBlue
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .testTag("play_multiplayer_button")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text("PLAY MULTIPLAYER (2–5 PLAYERS)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCreateRoom,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("create_room_button")
            ) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("CREATE ROOM", style = MaterialTheme.typography.labelLarge, color = TacticalWhite)
            }
            OutlinedButton(
                onClick = onJoinRoom,
                border = BorderStroke(1.dp, HairlineBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("join_room_button")
            ) {
                Icon(Icons.Rounded.Login, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("JOIN ROOM", style = MaterialTheme.typography.labelLarge, color = TacticalWhite)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Practice Mode Card (Flying Drone Targets — Offline!)
        TacticalCard(
            borderColor = ElectricBlue.copy(alpha = 0.38f),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPracticeMode)
                .testTag("practice_mode_button")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = R.drawable.img_drone_target,
                    contentDescription = "Practice drone target",
                    placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.img_drone_target) else null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PRACTICE • FLYING DRONES", style = MaterialTheme.typography.titleLarge, color = TacticalWhite)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Offline AR drone range • Best: ${profile.bestPracticeScore} pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionHeader("Active Loadout & Quick Access")
        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickMenuTile("LOADOUT", weapon.name, Icons.Rounded.Groups, Modifier.weight(1f), onOpenLoadout, "tile_loadout")
            QuickMenuTile("SKINS", skin.name, Icons.Rounded.CardGiftcard, Modifier.weight(1f), onOpenSkins, "tile_skins")
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickMenuTile("INVENTORY", "${profile.ownedWeaponIds.size + profile.ownedSkinIds.size} items", Icons.Rounded.Inventory2, Modifier.weight(1f), onOpenInventory, "tile_inventory")
            QuickMenuTile("STATS", "${profile.accuracyPercent}% Acc", Icons.Rounded.Person, Modifier.weight(1f), onOpenProfile, "tile_stats")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QuickMenuTile(
    label: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
    testTag: String
) {
    TacticalCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = label, tint = ElectricBlue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TacticalWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
