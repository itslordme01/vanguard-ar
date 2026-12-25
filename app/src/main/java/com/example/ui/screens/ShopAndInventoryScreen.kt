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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AchievementReward
import com.example.data.model.GameCatalog
import com.example.data.model.ShopBundle
import com.example.data.model.UserProfile
import com.example.ui.components.RarityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TacticalWhite

@Composable
fun ShopAndInventoryScreen(
    profile: UserProfile,
    dailyAvailable: Boolean,
    initialShowInventory: Boolean = false,
    onClaimDaily: () -> Unit,
    onBuyBundle: (ShopBundle) -> Unit,
    onClaimAchievement: (AchievementReward) -> Unit
) {
    var showInventory by remember(initialShowInventory) { mutableStateOf(initialShowInventory) }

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
            Text(
                if (showInventory) "INVENTORY" else "SUPPLY SHOP",
                style = MaterialTheme.typography.headlineLarge,
                color = TacticalWhite
            )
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
            "Virtual in-game currency only. No real-money purchases.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = !showInventory,
                onClick = { showInventory = false },
                leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("SHOP") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue),
                modifier = Modifier.testTag("tab_shop")
            )
            FilterChip(
                selected = showInventory,
                onClick = { showInventory = true },
                leadingIcon = { Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("INVENTORY") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = OnElectricBlue),
                modifier = Modifier.testTag("tab_inventory")
            )
        }

        Spacer(Modifier.height(12.dp))

        if (!showInventory) {
            // Free Daily Reward
            TacticalCard(
                borderColor = if (dailyAvailable) GoldLegendary else HairlineBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = GoldLegendary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("DAILY FREE DROP", style = MaterialTheme.typography.titleMedium, color = TacticalWhite)
                            Text("+300 virtual Credits every 24h", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = onClaimDaily,
                        enabled = dailyAvailable,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldLegendary, contentColor = OnElectricBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("shop_claim_daily_button")
                    ) {
                        Text(if (dailyAvailable) "CLAIM" else "CLAIMED", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionHeader("Featured Collections")
            GameCatalog.shopBundles.forEach { bundle ->
                val ownedAll = bundle.weaponIds.all { it in profile.ownedWeaponIds } &&
                    bundle.skinIds.all { it in profile.ownedSkinIds } &&
                    bundle.cosmeticIds.all { it in profile.ownedCosmeticIds }
                TacticalCard(
                    borderColor = bundle.accentColor.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = bundle.accentColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    bundle.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bundle.accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text("${bundle.priceCredits} CR", style = MaterialTheme.typography.labelLarge, color = GoldLegendary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(bundle.title.uppercase(), style = MaterialTheme.typography.titleLarge, color = TacticalWhite)
                        Text(bundle.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onBuyBundle(bundle) },
                            enabled = !ownedAll,
                            colors = ButtonDefaults.buttonColors(containerColor = bundle.accentColor, contentColor = OnElectricBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bundle_buy_${bundle.id}")
                        ) {
                            Text(if (ownedAll) "OWNED" else "PURCHASE BUNDLE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionHeader("Achievement Rewards")
            GameCatalog.achievements.forEach { ach ->
                val progress = ach.currentValue(profile)
                val claimed = "ach_${ach.id}" in profile.ownedCosmeticIds
                val ready = progress >= ach.targetValue && !claimed
                TacticalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldLegendary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(ach.title, style = MaterialTheme.typography.titleMedium, color = TacticalWhite)
                                    Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = { onClaimAchievement(ach) },
                                enabled = ready,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSafe, contentColor = OnElectricBlue),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    when {
                                        claimed -> "DONE"
                                        ready -> "+${ach.rewardCredits}"
                                        else -> "$progress/${ach.targetValue}"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (progress.toFloat() / ach.targetValue).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (claimed) EmeraldSafe else ElectricBlue,
                            trackColor = SlateCard
                        )
                    }
                }
            }
        } else {
            SectionHeader("Owned Weapons (${profile.ownedWeaponIds.size})")
            profile.ownedWeaponIds.forEach { id ->
                val w = GameCatalog.weaponById(id)
                InventoryRow(title = w.name, subtitle = w.category.label, rarity = w.rarity)
            }
            Spacer(Modifier.height(12.dp))
            SectionHeader("Owned Weapon Skins (${profile.ownedSkinIds.size})")
            profile.ownedSkinIds.forEach { id ->
                val s = GameCatalog.skinById(id)
                InventoryRow(title = s.name, subtitle = "${s.category.label} • ${s.finishLabel}", rarity = s.rarity)
            }
            Spacer(Modifier.height(12.dp))
            val ownedGear = profile.ownedCosmeticIds.filter { !it.startsWith("ach_") }
            SectionHeader("Owned Cosmetics (${ownedGear.size})")
            ownedGear.forEach { id ->
                val c = GameCatalog.cosmeticById(id)
                InventoryRow(title = c.name, subtitle = c.slot.label, rarity = c.rarity)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InventoryRow(title: String, subtitle: String, rarity: com.example.data.model.Rarity) {
    TacticalCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = TacticalWhite)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            RarityBadge(rarity)
        }
    }
}
