package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.data.model.WeaponSkinSpec
import com.example.ui.components.InteractiveWeaponShowcase
import com.example.ui.components.RarityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TacticalWhite

@Composable
fun WeaponSkinsScreen(
    profile: UserProfile,
    onEquipSkin: (WeaponSkinSpec, Boolean) -> Unit,
    onBuySkin: (WeaponSkinSpec) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var forPrimary by remember { mutableStateOf(true) }
    val previewWeapon = GameCatalog.weaponById(if (forPrimary) profile.primaryWeaponId else profile.secondaryWeaponId)
    var selectedSkinId by remember(forPrimary) {
        mutableStateOf(if (forPrimary) profile.primarySkinId else profile.secondarySkinId)
    }
    var onlyFavorites by remember { mutableStateOf(false) }

    val skin = GameCatalog.skinById(selectedSkinId)
    val owned = skin.id in profile.ownedSkinIds
    val equippedId = if (forPrimary) profile.primarySkinId else profile.secondarySkinId
    val isEquipped = skin.id == equippedId
    val isFav = skin.id in profile.favoriteSkinIds

    val displayedSkins = remember(onlyFavorites, profile.favoriteSkinIds) {
        if (onlyFavorites) GameCatalog.skins.filter { it.id in profile.favoriteSkinIds } else GameCatalog.skins
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("WEAPON SKINS", style = MaterialTheme.typography.headlineLarge, color = TacticalWhite)
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, GoldLegendary.copy(alpha = 0.4f))
            ) {
                Text(
                    "${profile.credits} CR",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldLegendary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Cosmetic finishes only — zero gameplay advantage.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(10.dp))

        // Primary vs Secondary target weapon chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = forPrimary,
                onClick = { forPrimary = true },
                label = { Text("PRIMARY: ${GameCatalog.weaponById(profile.primaryWeaponId).name}") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue)
            )
            FilterChip(
                selected = !forPrimary,
                onClick = { forPrimary = false },
                label = { Text("SECONDARY: ${GameCatalog.weaponById(profile.secondaryWeaponId).name}") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue)
            )
            FilterChip(
                selected = onlyFavorites,
                onClick = { onlyFavorites = !onlyFavorites },
                label = { Text("FAVORITES") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CrimsonAlert.copy(alpha = 0.3f), selectedLabelColor = TacticalWhite)
            )
        }

        Spacer(Modifier.height(12.dp))

        InteractiveWeaponShowcase(
            weapon = previewWeapon,
            skin = skin,
            modifier = Modifier.height(225.dp)
        )

        Spacer(Modifier.height(12.dp))

        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(skin.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = TacticalWhite)
                            if (skin.animated) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Animated", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            "${skin.category.label} • ${skin.finishLabel} Finish",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onToggleFavorite(skin.id) },
                        modifier = Modifier.testTag("skin_favorite_button")
                    ) {
                        Icon(
                            if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite skin",
                            tint = if (isFav) CrimsonAlert else TacticalWhite
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (owned) onEquipSkin(skin, forPrimary) else onBuySkin(skin)
                    },
                    enabled = !isEquipped,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (owned) ElectricBlue else GoldLegendary,
                        contentColor = OnElectricBlue
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("skin_action_button")
                ) {
                    Text(
                        when {
                            isEquipped -> "EQUIPPED"
                            owned -> "EQUIP SKIN"
                            else -> "UNLOCK FOR ${skin.priceCredits} CR"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader("Skin Collection (${displayedSkins.size})")

        if (displayedSkins.isEmpty()) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No favorite skins yet. Tap the heart icon on any skin to save it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }

        displayedSkins.forEach { item ->
            val itemOwned = item.id in profile.ownedSkinIds
            val active = item.id == equippedId
            TacticalCard(
                borderColor = if (item.id == selectedSkinId) item.accentColor else HairlineBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { selectedSkinId = item.id }
                    .testTag("skin_row_${item.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(item.primaryColor, item.accentColor)))
                            .border(1.5.dp, item.accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!itemOwned) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = TacticalWhite, modifier = Modifier.size(18.dp))
                        } else if (item.animated) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Animated", tint = TacticalWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = TacticalWhite)
                            Spacer(Modifier.width(8.dp))
                            RarityBadge(item.rarity)
                        }
                        Text(
                            "${item.category.label} • ${item.finishLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        when {
                            active -> "ACTIVE"
                            itemOwned -> "OWNED"
                            else -> "${item.priceCredits} CR"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            active -> EmeraldSafe
                            itemOwned -> ElectricBlue
                            else -> GoldLegendary
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
