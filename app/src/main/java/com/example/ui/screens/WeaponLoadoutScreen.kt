package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.data.model.WeaponCategory
import com.example.data.model.WeaponSpec
import com.example.ui.components.InteractiveWeaponShowcase
import com.example.ui.components.RarityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBar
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
fun WeaponLoadoutScreen(
    profile: UserProfile,
    onEquipWeapon: (WeaponSpec) -> Unit,
    onBuyWeapon: (WeaponSpec) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(WeaponCategory.ASSAULT_RIFLE) }
    val filteredWeapons = remember(selectedCategory) {
        GameCatalog.weapons.filter { it.category == selectedCategory }
    }
    var selectedWeaponId by remember(selectedCategory) {
        mutableStateOf(filteredWeapons.firstOrNull()?.id ?: GameCatalog.weapons.first().id)
    }
    val weapon = GameCatalog.weaponById(selectedWeaponId)
    val skin = GameCatalog.skinById(
        if (weapon.category.isPrimary) profile.primarySkinId else profile.secondarySkinId
    )
    val isOwned = weapon.id in profile.ownedWeaponIds
    val isEquipped = weapon.id == profile.primaryWeaponId ||
        weapon.id == profile.secondaryWeaponId ||
        weapon.id == profile.equipmentId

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
            Text("WEAPON LOADOUT", style = MaterialTheme.typography.headlineLarge, color = TacticalWhite)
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
        Spacer(Modifier.height(10.dp))

        // Active loadout summary strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LoadoutSlotChip("PRIMARY", GameCatalog.weaponById(profile.primaryWeaponId).name, Modifier.weight(1f))
            LoadoutSlotChip("SECONDARY", GameCatalog.weaponById(profile.secondaryWeaponId).name, Modifier.weight(1f))
            LoadoutSlotChip("EQUIP", GameCatalog.weaponById(profile.equipmentId).name, Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))

        // Category selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeaponCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = OnElectricBlue,
                        containerColor = SlateCard,
                        labelColor = TacticalWhite
                    ),
                    modifier = Modifier.testTag("cat_${cat.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Interactive rotatable/zoomable preview
        InteractiveWeaponShowcase(
            weapon = weapon,
            skin = skin,
            modifier = Modifier.height(215.dp)
        )

        Spacer(Modifier.height(12.dp))

        // Weapon details & stats card
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(weapon.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = TacticalWhite)
                        Text(
                            "${weapon.category.label} • Skin: ${skin.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RarityBadge(weapon.rarity)
                }
                Spacer(Modifier.height(6.dp))
                Text(weapon.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))

                StatBar("Damage", "${weapon.damage}", weapon.damage / 100f)
                Spacer(Modifier.height(8.dp))
                StatBar("Fire Rate", "${weapon.fireRateRpm} RPM", weapon.fireRateRpm / 900f, EmeraldSafe)
                Spacer(Modifier.height(8.dp))
                StatBar("Reload Speed", "${weapon.reloadSeconds}s", (1f - (weapon.reloadSeconds / 5f)).coerceIn(0.15f, 1f), GoldLegendary)
                Spacer(Modifier.height(8.dp))
                StatBar("Magazine", "${weapon.magazineSize} rds", weapon.magazineSize / 40f)

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { if (isOwned) onEquipWeapon(weapon) else onBuyWeapon(weapon) },
                    enabled = !isEquipped,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOwned) ElectricBlue else GoldLegendary,
                        contentColor = OnElectricBlue
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("weapon_action_button")
                ) {
                    val label = when {
                        isEquipped -> "EQUIPPED"
                        isOwned -> "EQUIP ${if (weapon.category.isEquipment) "EQUIPMENT" else if (weapon.category.isPrimary) "PRIMARY" else "SECONDARY"}"
                        else -> "UNLOCK FOR ${weapon.priceCredits} CR"
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader("${selectedCategory.label} Arsenal")

        filteredWeapons.forEach { item ->
            val owned = item.id in profile.ownedWeaponIds
            val active = item.id == profile.primaryWeaponId || item.id == profile.secondaryWeaponId || item.id == profile.equipmentId
            TacticalCard(
                borderColor = if (item.id == selectedWeaponId) ElectricBlue else HairlineBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { selectedWeaponId = item.id }
                    .testTag("weapon_row_${item.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = TacticalWhite)
                            Spacer(Modifier.width(8.dp))
                            RarityBadge(item.rarity)
                        }
                        Text(
                            "DMG ${item.damage} • ${item.fireRateRpm} RPM • MAG ${item.magazineSize}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        when {
                            active -> "ACTIVE"
                            owned -> "OWNED"
                            else -> "${item.priceCredits} CR"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            active -> EmeraldSafe
                            owned -> ElectricBlue
                            else -> GoldLegendary
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LoadoutSlotChip(slot: String, name: String, modifier: Modifier) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(slot, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
            Text(name, style = MaterialTheme.typography.bodySmall, color = TacticalWhite, maxLines = 1)
        }
    }
}
