package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.GoldLegendary
import com.example.ui.theme.MilitaryOlive
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.VioletEpic

enum class WeaponCategory(val label: String, val isPrimary: Boolean, val isEquipment: Boolean = false) {
    ASSAULT_RIFLE("Assault Rifles", isPrimary = true),
    SMG("SMGs", isPrimary = true),
    SHOTGUN("Shotguns", isPrimary = true),
    SNIPER("Sniper Rifles", isPrimary = true),
    PISTOL("Pistols", isPrimary = false),
    REVOLVER("Revolvers", isPrimary = false),
    EQUIPMENT("Equipment", isPrimary = false, isEquipment = true)
}

enum class Rarity(val label: String, val color: Color) {
    STANDARD("Standard", MutedSteel),
    TACTICAL("Tactical", EmeraldSafe),
    RARE("Rare", ElectricBlue),
    EPIC("Epic", VioletEpic),
    LEGENDARY("Legendary", GoldLegendary)
}

enum class SkinCategory(val label: String) {
    DEFAULT("Default"),
    MILITARY("Military"),
    CARBON("Carbon"),
    NEON("Neon"),
    GOLD("Gold"),
    DIAMOND("Diamond"),
    FUTURISTIC("Futuristic"),
    ANIMATED("Animated")
}

data class WeaponSpec(
    val id: String,
    val name: String,
    val category: WeaponCategory,
    val rarity: Rarity,
    val damage: Int,
    val fireRateRpm: Int,
    val reloadSeconds: Float,
    val magazineSize: Int,
    val automatic: Boolean,
    val rangeMeters: Int,
    val priceCredits: Int,
    val previewRes: Int,
    val description: String
) {
    val cooldownMs: Long
        get() = (60_000L / fireRateRpm.coerceAtLeast(30)).coerceAtLeast(65L)
}

data class WeaponSkinSpec(
    val id: String,
    val name: String,
    val category: SkinCategory,
    val rarity: Rarity,
    val primaryColor: Color,
    val accentColor: Color,
    val finishLabel: String,
    val animated: Boolean,
    val priceCredits: Int
)

enum class CosmeticSlot(val label: String) {
    CHARACTER("Operator"),
    OUTFIT("Outfit"),
    HELMET("Helmet"),
    MASK("Mask"),
    GLOVES("Gloves"),
    BACKPACK("Backpack"),
    ARMOR_SKIN("Skin"),
    NAME_TAG("Name Tag")
}

data class CosmeticItem(
    val id: String,
    val name: String,
    val slot: CosmeticSlot,
    val rarity: Rarity,
    val accentColor: Color,
    val secondaryColor: Color,
    val priceCredits: Int,
    val description: String
)

data class ShopBundle(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val priceCredits: Int,
    val weaponIds: List<String> = emptyList(),
    val skinIds: List<String> = emptyList(),
    val cosmeticIds: List<String> = emptyList(),
    val accentColor: Color = ElectricBlue
)

data class AchievementReward(
    val id: String,
    val title: String,
    val description: String,
    val targetValue: Int,
    val currentValue: (UserProfile) -> Int,
    val rewardCredits: Int,
    val rewardSkinId: String? = null
)

object GameCatalog {

    val weapons: List<WeaponSpec> = listOf(
        // Primary: Assault Rifles
        WeaponSpec(
            id = "ar_vx7",
            name = "VX-7 Vanguard",
            category = WeaponCategory.ASSAULT_RIFLE,
            rarity = Rarity.RARE,
            damage = 28,
            fireRateRpm = 560,
            reloadSeconds = 1.9f,
            magazineSize = 30,
            automatic = true,
            rangeMeters = 120,
            priceCredits = 0,
            previewRes = R.drawable.img_weapon_ar_preview,
            description = "Balanced modular AR with crisp AR reflex optic."
        ),
        WeaponSpec(
            id = "ar_m4x",
            name = "M4X Carbon",
            category = WeaponCategory.ASSAULT_RIFLE,
            rarity = Rarity.EPIC,
            damage = 31,
            fireRateRpm = 610,
            reloadSeconds = 1.7f,
            magazineSize = 32,
            automatic = true,
            rangeMeters = 135,
            priceCredits = 950,
            previewRes = R.drawable.img_weapon_ar_preview,
            description = "Lightweight forged-carbon carbine tuned for rapid follow-ups."
        ),
        // Primary: SMGs
        WeaponSpec(
            id = "smg_k11",
            name = "K11 Phantom",
            category = WeaponCategory.SMG,
            rarity = Rarity.TACTICAL,
            damage = 20,
            fireRateRpm = 780,
            reloadSeconds = 1.4f,
            magazineSize = 36,
            automatic = true,
            rangeMeters = 65,
            priceCredits = 0,
            previewRes = R.drawable.img_weapon_smg_preview,
            description = "High-cadence close-quarters SMG with swift reload."
        ),
        WeaponSpec(
            id = "smg_v9",
            name = "Vector-9 Pulse",
            category = WeaponCategory.SMG,
            rarity = Rarity.EPIC,
            damage = 22,
            fireRateRpm = 880,
            reloadSeconds = 1.3f,
            magazineSize = 40,
            automatic = true,
            rangeMeters = 70,
            priceCredits = 1100,
            previewRes = R.drawable.img_weapon_smg_preview,
            description = "Ultra-fast cyclic SMG engineered for dynamic drone sweeps."
        ),
        // Primary: Shotguns
        WeaponSpec(
            id = "sg_b12",
            name = "Breach-12 Tact",
            category = WeaponCategory.SHOTGUN,
            rarity = Rarity.RARE,
            damage = 68,
            fireRateRpm = 115,
            reloadSeconds = 2.4f,
            magazineSize = 8,
            automatic = false,
            rangeMeters = 35,
            priceCredits = 800,
            previewRes = R.drawable.img_weapon_ar_preview,
            description = "Heavy spread scatter-blaster dominating short arena lanes."
        ),
        // Primary: Sniper Rifles
        WeaponSpec(
            id = "sr_longbow",
            name = "Longbow-X Rail",
            category = WeaponCategory.SNIPER,
            rarity = Rarity.LEGENDARY,
            damage = 95,
            fireRateRpm = 58,
            reloadSeconds = 2.8f,
            magazineSize = 6,
            automatic = false,
            rangeMeters = 260,
            priceCredits = 1600,
            previewRes = R.drawable.img_weapon_ar_preview,
            description = "Precision electromagnetic marksman rifle for long-range locks."
        ),
        // Secondary: Pistols
        WeaponSpec(
            id = "pistol_p9",
            name = "P9 Sidearm",
            category = WeaponCategory.PISTOL,
            rarity = Rarity.STANDARD,
            damage = 24,
            fireRateRpm = 340,
            reloadSeconds = 1.2f,
            magazineSize = 15,
            automatic = false,
            rangeMeters = 55,
            priceCredits = 0,
            previewRes = R.drawable.img_weapon_smg_preview,
            description = "Dependable tactical backup sidearm with crisp trigger reset."
        ),
        WeaponSpec(
            id = "pistol_stryker",
            name = "Stryker Auto",
            category = WeaponCategory.PISTOL,
            rarity = Rarity.RARE,
            damage = 19,
            fireRateRpm = 540,
            reloadSeconds = 1.3f,
            magazineSize = 20,
            automatic = true,
            rangeMeters = 50,
            priceCredits = 650,
            previewRes = R.drawable.img_weapon_smg_preview,
            description = "Compact select-fire machine pistol for rapid swaps."
        ),
        // Secondary: Revolvers
        WeaponSpec(
            id = "rev_apex44",
            name = "Magnum-44 Apex",
            category = WeaponCategory.REVOLVER,
            rarity = Rarity.EPIC,
            damage = 62,
            fireRateRpm = 140,
            reloadSeconds = 2.1f,
            magazineSize = 6,
            automatic = false,
            rangeMeters = 85,
            priceCredits = 900,
            previewRes = R.drawable.img_weapon_smg_preview,
            description = "Six-chamber heavy virtual hand cannon with crisp recoil."
        ),
        // Additional Equipment (virtual game items)
        WeaponSpec(
            id = "eq_pulse_frag",
            name = "Pulse Frag",
            category = WeaponCategory.EQUIPMENT,
            rarity = Rarity.TACTICAL,
            damage = 75,
            fireRateRpm = 60,
            reloadSeconds = 4.0f,
            magazineSize = 2,
            automatic = false,
            rangeMeters = 45,
            priceCredits = 0,
            previewRes = R.drawable.img_drone_target,
            description = "Virtual kinetic pulse charge emitting a radial shockwave."
        ),
        WeaponSpec(
            id = "eq_emp_node",
            name = "EMP Disruptor",
            category = WeaponCategory.EQUIPMENT,
            rarity = Rarity.RARE,
            damage = 45,
            fireRateRpm = 60,
            reloadSeconds = 5.0f,
            magazineSize = 2,
            automatic = false,
            rangeMeters = 55,
            priceCredits = 550,
            previewRes = R.drawable.img_drone_target,
            description = "Disables virtual drone shields and scrambles radar briefly."
        )
    )

    val skins: List<WeaponSkinSpec> = listOf(
        WeaponSkinSpec("skin_default", "Obsidian Issue", SkinCategory.DEFAULT, Rarity.STANDARD, Color(0xFF1F2833), Color(0xFF8C9EB2), "Matte", false, 0),
        WeaponSkinSpec("skin_military", "Forest Recon", SkinCategory.MILITARY, Rarity.TACTICAL, Color(0xFF283526), MilitaryOlive, "Camo Matte", false, 0),
        WeaponSkinSpec("skin_carbon", "Forged Carbon", SkinCategory.CARBON, Rarity.RARE, Color(0xFF161A20), ElectricBlue, "Woven Gloss", false, 450),
        WeaponSkinSpec("skin_neon", "Volt Circuit", SkinCategory.NEON, Rarity.RARE, Color(0xFF0A1D29), Color(0xFF00F5FF), "Emissive Neon", false, 600),
        WeaponSkinSpec("skin_gold", "Imperial Gold", SkinCategory.GOLD, Rarity.EPIC, Color(0xFF3E3012), GoldLegendary, "Brushed Gold", false, 900),
        WeaponSkinSpec("skin_diamond", "Prism Diamond", SkinCategory.DIAMOND, Rarity.LEGENDARY, Color(0xFF1C2D3D), Color(0xFFB5F2FF), "Faceted Crystal", false, 1400),
        WeaponSkinSpec("skin_futuristic", "Quantum Holo", SkinCategory.FUTURISTIC, Rarity.EPIC, Color(0xFF1B1933), VioletEpic, "Holographic", false, 1100),
        WeaponSkinSpec("skin_animated", "Plasma Surge", SkinCategory.ANIMATED, Rarity.LEGENDARY, Color(0xFF092334), Color(0xFF00E5FF), "Live Animated", true, 1800)
    )

    val cosmetics: List<CosmeticItem> = listOf(
        // Operators
        CosmeticItem("op_vanguard", "Vanguard", CosmeticSlot.CHARACTER, Rarity.RARE, ElectricBlue, Color(0xFF131A22), 0, "Frontline AR reconnaissance specialist."),
        CosmeticItem("op_spectre", "Spectre", CosmeticSlot.CHARACTER, Rarity.EPIC, VioletEpic, Color(0xFF1B1628), 800, "Silent optical-stealth flanker."),
        CosmeticItem("op_apex", "Apex", CosmeticSlot.CHARACTER, Rarity.LEGENDARY, GoldLegendary, Color(0xFF282012), 1200, "Heavy assault arena commander."),
        // Outfits
        CosmeticItem("outfit_onyx", "Onyx Carbon", CosmeticSlot.OUTFIT, Rarity.STANDARD, Color(0xFF202A36), ElectricBlue, 0, "Standard matte carbon rig."),
        CosmeticItem("outfit_arctic", "Arctic Ghost", CosmeticSlot.OUTFIT, Rarity.RARE, Color(0xFF9EB4C8), ElectricBlue, 500, "High-contrast frost tactical weave."),
        CosmeticItem("outfit_valkyrie", "Crimson Ops", CosmeticSlot.OUTFIT, Rarity.EPIC, Color(0xFFFF3B5C), Color(0xFF261218), 750, "Night-raid red trim exoskeleton."),
        // Helmets
        CosmeticItem("helm_visor", "Cyan Visor", CosmeticSlot.HELMET, Rarity.STANDARD, ElectricBlue, Color(0xFF18222E), 0, "HUD-projected angular visor."),
        CosmeticItem("helm_predator", "Solar Dome", CosmeticSlot.HELMET, Rarity.EPIC, GoldLegendary, Color(0xFF2B2214), 600, "Polarized amber panoramic shield."),
        // Masks
        CosmeticItem("mask_stealth", "Stealth Rebreather", CosmeticSlot.MASK, Rarity.STANDARD, Color(0xFF39495B), ElectricBlue, 0, "Low-profile acoustic mesh mask."),
        CosmeticItem("mask_neon", "Pulse Jawline", CosmeticSlot.MASK, Rarity.RARE, Color(0xFF00F5FF), Color(0xFF102029), 400, "Lit chevron respirator shell."),
        // Gloves
        CosmeticItem("gloves_carbon", "Carbon Grip", CosmeticSlot.GLOVES, Rarity.STANDARD, Color(0xFF26323F), ElectricBlue, 0, "Haptic-stabilized trigger gloves."),
        CosmeticItem("gloves_gold", "Apex Gauntlets", CosmeticSlot.GLOVES, Rarity.EPIC, GoldLegendary, Color(0xFF2A2112), 350, "Gilded armored knuckles."),
        // Backpacks
        CosmeticItem("pack_comms", "Comms Relay", CosmeticSlot.BACKPACK, Rarity.STANDARD, Color(0xFF2A3644), ElectricBlue, 0, "Short-range arena transponder pack."),
        CosmeticItem("pack_reactor", "Core Capacitor", CosmeticSlot.BACKPACK, Rarity.LEGENDARY, VioletEpic, ElectricBlue, 700, "Twin-cell glowing telemetry pack."),
        // Character Skins
        CosmeticItem("cskin_stealth", "Tactical Slate", CosmeticSlot.ARMOR_SKIN, Rarity.STANDARD, Color(0xFF1B2430), ElectricBlue, 0, "Low-glare field armor coating."),
        CosmeticItem("cskin_prism", "Cyber Prism", CosmeticSlot.ARMOR_SKIN, Rarity.LEGENDARY, Color(0xFF00E5FF), VioletEpic, 1200, "Iridescent reactive alloy finish."),
        // Name Tags
        CosmeticItem("tag_electric", "Electric Bar", CosmeticSlot.NAME_TAG, Rarity.STANDARD, ElectricBlue, Color(0xFF092B36), 0, "Clean electric-blue tactical bar."),
        CosmeticItem("tag_solar", "Champion Gold", CosmeticSlot.NAME_TAG, Rarity.LEGENDARY, GoldLegendary, Color(0xFF33270F), 500, "Ranked champion metallic plaque."),
        CosmeticItem("tag_crimson", "Strike Signal", CosmeticSlot.NAME_TAG, Rarity.EPIC, AmberWarning, Color(0xFF331D0F), 400, "High-visibility strike chevron tag.")
    )

    val shopBundles: List<ShopBundle> = listOf(
        ShopBundle(
            id = "bundle_daily_plasma",
            title = "Plasma Surge Pack",
            subtitle = "Animated Plasma Skin + Volt Mask",
            badge = "DAILY FEATURED",
            priceCredits = 1650,
            skinIds = listOf("skin_animated"),
            cosmeticIds = listOf("mask_neon"),
            accentColor = ElectricBlue
        ),
        ShopBundle(
            id = "bundle_imperial",
            title = "Imperial Sovereign",
            subtitle = "Gold Skin + Apex Gauntlets + Gold Tag",
            badge = "LIMITED DROP",
            priceCredits = 1350,
            skinIds = listOf("skin_gold"),
            cosmeticIds = listOf("gloves_gold", "tag_solar"),
            accentColor = GoldLegendary
        ),
        ShopBundle(
            id = "bundle_phantom",
            title = "Spectre Recon Kit",
            subtitle = "Spectre Operator + Quantum Holo Skin",
            badge = "OPERATOR SET",
            priceCredits = 1500,
            skinIds = listOf("skin_futuristic"),
            cosmeticIds = listOf("op_spectre"),
            accentColor = VioletEpic
        )
    )

    val achievements: List<AchievementReward> = listOf(
        AchievementReward("ach_first_practice", "Drone Hunter", "Reach 500 points in Practice Mode.", 500, { it.bestPracticeScore }, 250),
        AchievementReward("ach_sharpshooter", "Zero Drift", "Land 50 total virtual hits.", 50, { it.totalShotsHit }, 350, "skin_carbon"),
        AchievementReward("ach_veteran", "Arena Veteran", "Complete 5 matches or drills.", 5, { it.matchesPlayed }, 500)
    )

    fun weaponById(id: String): WeaponSpec = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun skinById(id: String): WeaponSkinSpec = skins.firstOrNull { it.id == id } ?: skins.first()
    fun cosmeticById(id: String): CosmeticItem = cosmetics.firstOrNull { it.id == id } ?: cosmetics.first()
}
