package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CosmeticItem
import com.example.data.model.CosmeticSlot
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.RarityBadge
import com.example.ui.components.TacticalCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnElectricBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TacticalWhite

@Composable
fun CharacterCustomScreen(
    profile: UserProfile,
    onEquipCosmetic: (CosmeticItem) -> Unit,
    onBuyCosmetic: (CosmeticItem) -> Unit
) {
    var selectedSlot by remember { mutableStateOf(CosmeticSlot.CHARACTER) }
    var rotY by remember { mutableFloatStateOf(0f) }

    val operator = GameCatalog.cosmeticById(profile.characterId)
    val outfit = GameCatalog.cosmeticById(profile.outfitId)
    val nameTag = GameCatalog.cosmeticById(profile.nameTagStyle)
    val itemsForSlot = remember(selectedSlot) {
        GameCatalog.cosmetics.filter { it.slot == selectedSlot }
    }

    fun equippedIdFor(slot: CosmeticSlot): String = when (slot) {
        CosmeticSlot.CHARACTER -> profile.characterId
        CosmeticSlot.OUTFIT -> profile.outfitId
        CosmeticSlot.HELMET -> profile.helmetId
        CosmeticSlot.MASK -> profile.maskId
        CosmeticSlot.GLOVES -> profile.glovesId
        CosmeticSlot.BACKPACK -> profile.backpackId
        CosmeticSlot.ARMOR_SKIN -> profile.characterSkinId
        CosmeticSlot.NAME_TAG -> profile.nameTagStyle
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
            Text("OPERATOR", style = MaterialTheme.typography.headlineLarge, color = TacticalWhite)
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

        // Rotatable Operator Showcase
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.radialGradient(
                        listOf(operator.accentColor.copy(alpha = 0.28f), CharcoalSurface),
                        radius = 520f
                    )
                )
                .border(1.dp, operator.accentColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectDragGestures { _, drag ->
                        rotY = (rotY + drag.x * 0.35f).coerceIn(-38f, 38f)
                    }
                }
        ) {
            // Name tag banner preview
            Surface(
                color = nameTag.secondaryColor,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, nameTag.accentColor),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
            ) {
                Text(
                    "${profile.callsign.uppercase()} • LVL ${profile.level}",
                    style = MaterialTheme.typography.labelMedium,
                    color = nameTag.accentColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            AsyncImage(
                model = R.drawable.img_operator_vanguard,
                contentDescription = "Operator ${operator.name}",
                placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.img_operator_vanguard) else null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(230.dp)
                    .padding(top = 16.dp)
                    .graphicsLayer {
                        rotationY = rotY
                        cameraDistance = 14f * density
                    }
            )

            // Active color chip & rotation hint
            Text(
                "${operator.name.uppercase()} • ${outfit.name.uppercase()} • DRAG TO ROTATE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Slot tabs (Character, Outfit, Helmet, Mask, Gloves, Backpack, Skin, Name Tag)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CosmeticSlot.entries.forEach { slot ->
                FilterChip(
                    selected = selectedSlot == slot,
                    onClick = { selectedSlot = slot },
                    label = { Text(slot.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = OnElectricBlue,
                        containerColor = SlateCard,
                        labelColor = TacticalWhite
                    ),
                    modifier = Modifier.testTag("slot_${slot.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        itemsForSlot.forEach { item ->
            val owned = item.id in profile.ownedCosmeticIds
            val active = item.id == equippedIdFor(selectedSlot)
            TacticalCard(
                borderColor = if (active) ElectricBlue else HairlineBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clickable { if (owned) onEquipCosmetic(item) else onBuyCosmetic(item) }
                    .testTag("cosmetic_${item.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(item.accentColor, item.secondaryColor)))
                            .border(1.5.dp, item.accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            active -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Equipped", tint = TacticalWhite, modifier = Modifier.size(20.dp))
                            !owned -> Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = TacticalWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = TacticalWhite)
                            Spacer(Modifier.width(8.dp))
                            RarityBadge(item.rarity)
                        }
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { if (owned) onEquipCosmetic(item) else onBuyCosmetic(item) },
                        enabled = !active,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (owned) ElectricBlue else GoldLegendary,
                            contentColor = OnElectricBlue
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            when {
                                active -> "ON"
                                owned -> "EQUIP"
                                else -> "${item.priceCredits}"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
