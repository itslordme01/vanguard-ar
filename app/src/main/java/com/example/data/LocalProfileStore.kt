package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vanguardDataStore: DataStore<Preferences> by preferencesDataStore(name = "vanguard_local")

data class AppSettings(
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val aimSensitivity: Float = 1.0f,
    val simulatedArenaPreferred: Boolean = true,
    val locationSharingOptIn: Boolean = false,
    val practiceTimerEnabled: Boolean = true
)

/**
 * Offline DataStore persistence so Practice Mode, selected weapon/skins, character
 * customization, and settings persist across sessions even without internet connectivity.
 */
class LocalProfileStore(private val context: Context) {

    private object Keys {
        val CALLSIGN = stringPreferencesKey("callsign")
        val LEVEL = intPreferencesKey("level")
        val XP = intPreferencesKey("xp")
        val CREDITS = intPreferencesKey("credits")
        val PRIMARY_WEAPON = stringPreferencesKey("primary_weapon")
        val SECONDARY_WEAPON = stringPreferencesKey("secondary_weapon")
        val EQUIPMENT = stringPreferencesKey("equipment")
        val PRIMARY_SKIN = stringPreferencesKey("primary_skin")
        val SECONDARY_SKIN = stringPreferencesKey("secondary_skin")
        val FAVORITE_SKINS = stringSetPreferencesKey("favorite_skins")
        val CHARACTER_ID = stringPreferencesKey("character_id")
        val OUTFIT_ID = stringPreferencesKey("outfit_id")
        val HELMET_ID = stringPreferencesKey("helmet_id")
        val MASK_ID = stringPreferencesKey("mask_id")
        val GLOVES_ID = stringPreferencesKey("gloves_id")
        val BACKPACK_ID = stringPreferencesKey("backpack_id")
        val CHARACTER_SKIN = stringPreferencesKey("character_skin")
        val NAME_TAG = stringPreferencesKey("name_tag")
        val OWNED_WEAPONS = stringSetPreferencesKey("owned_weapons")
        val OWNED_SKINS = stringSetPreferencesKey("owned_skins")
        val OWNED_COSMETICS = stringSetPreferencesKey("owned_cosmetics")
        val DAILY_REWARD_DAY = stringPreferencesKey("daily_reward_day")
        val MATCHES_PLAYED = intPreferencesKey("matches_played")
        val MATCHES_WON = intPreferencesKey("matches_won")
        val TOTAL_ELIMS = intPreferencesKey("total_elims")
        val TOTAL_DEATHS = intPreferencesKey("total_deaths")
        val TOTAL_SHOTS_FIRED = intPreferencesKey("total_shots_fired")
        val TOTAL_SHOTS_HIT = intPreferencesKey("total_shots_hit")
        val BEST_PRACTICE = intPreferencesKey("best_practice")

        val SFX = booleanPreferencesKey("sfx_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val AIM_SENS = doublePreferencesKey("aim_sensitivity")
        val SIM_ARENA = booleanPreferencesKey("simulated_arena")
        val LOC_OPT_IN = booleanPreferencesKey("location_opt_in")
        val PRACTICE_TIMER = booleanPreferencesKey("practice_timer")
    }

    val localProfileFlow: Flow<UserProfile> = context.vanguardDataStore.data.map { p ->
        UserProfile(
            callsign = p[Keys.CALLSIGN] ?: "Vanguard",
            level = p[Keys.LEVEL] ?: 1,
            xp = p[Keys.XP] ?: 0,
            credits = p[Keys.CREDITS] ?: 1500,
            primaryWeaponId = p[Keys.PRIMARY_WEAPON] ?: "ar_vx7",
            secondaryWeaponId = p[Keys.SECONDARY_WEAPON] ?: "pistol_p9",
            equipmentId = p[Keys.EQUIPMENT] ?: "eq_pulse_frag",
            primarySkinId = p[Keys.PRIMARY_SKIN] ?: "skin_default",
            secondarySkinId = p[Keys.SECONDARY_SKIN] ?: "skin_default",
            favoriteSkinIds = (p[Keys.FAVORITE_SKINS] ?: setOf("skin_default")).toList(),
            characterId = p[Keys.CHARACTER_ID] ?: "op_vanguard",
            outfitId = p[Keys.OUTFIT_ID] ?: "outfit_onyx",
            helmetId = p[Keys.HELMET_ID] ?: "helm_visor",
            maskId = p[Keys.MASK_ID] ?: "mask_stealth",
            glovesId = p[Keys.GLOVES_ID] ?: "gloves_carbon",
            backpackId = p[Keys.BACKPACK_ID] ?: "pack_comms",
            characterSkinId = p[Keys.CHARACTER_SKIN] ?: "cskin_stealth",
            nameTagStyle = p[Keys.NAME_TAG] ?: "tag_electric",
            ownedWeaponIds = (p[Keys.OWNED_WEAPONS] ?: setOf("ar_vx7", "smg_k11", "pistol_p9", "eq_pulse_frag")).toList(),
            ownedSkinIds = (p[Keys.OWNED_SKINS] ?: setOf("skin_default", "skin_military")).toList(),
            ownedCosmeticIds = (p[Keys.OWNED_COSMETICS] ?: setOf(
                "op_vanguard", "outfit_onyx", "helm_visor", "mask_stealth",
                "gloves_carbon", "pack_comms", "cskin_stealth", "tag_electric"
            )).toList(),
            claimedDailyRewardDay = p[Keys.DAILY_REWARD_DAY] ?: "",
            matchesPlayed = p[Keys.MATCHES_PLAYED] ?: 0,
            matchesWon = p[Keys.MATCHES_WON] ?: 0,
            totalEliminations = p[Keys.TOTAL_ELIMS] ?: 0,
            totalDeaths = p[Keys.TOTAL_DEATHS] ?: 0,
            totalShotsFired = p[Keys.TOTAL_SHOTS_FIRED] ?: 0,
            totalShotsHit = p[Keys.TOTAL_SHOTS_HIT] ?: 0,
            bestPracticeScore = p[Keys.BEST_PRACTICE] ?: 0,
            locationSharingEnabled = p[Keys.LOC_OPT_IN] ?: false,
            aimSensitivity = p[Keys.AIM_SENS] ?: 1.0
        )
    }

    val settingsFlow: Flow<AppSettings> = context.vanguardDataStore.data.map { p ->
        AppSettings(
            sfxEnabled = p[Keys.SFX] ?: true,
            musicEnabled = p[Keys.MUSIC] ?: false,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            aimSensitivity = (p[Keys.AIM_SENS] ?: 1.0).toFloat().coerceIn(0.3f, 3.0f),
            simulatedArenaPreferred = p[Keys.SIM_ARENA] ?: true,
            locationSharingOptIn = p[Keys.LOC_OPT_IN] ?: false,
            practiceTimerEnabled = p[Keys.PRACTICE_TIMER] ?: true
        )
    }

    suspend fun saveProfile(profile: UserProfile) {
        context.vanguardDataStore.edit { p ->
            p[Keys.CALLSIGN] = profile.callsign.take(20)
            p[Keys.LEVEL] = profile.level.coerceAtLeast(1)
            p[Keys.XP] = profile.xp.coerceAtLeast(0)
            p[Keys.CREDITS] = profile.credits.coerceAtLeast(0)
            p[Keys.PRIMARY_WEAPON] = profile.primaryWeaponId
            p[Keys.SECONDARY_WEAPON] = profile.secondaryWeaponId
            p[Keys.EQUIPMENT] = profile.equipmentId
            p[Keys.PRIMARY_SKIN] = profile.primarySkinId
            p[Keys.SECONDARY_SKIN] = profile.secondarySkinId
            p[Keys.FAVORITE_SKINS] = profile.favoriteSkinIds.toSet()
            p[Keys.CHARACTER_ID] = profile.characterId
            p[Keys.OUTFIT_ID] = profile.outfitId
            p[Keys.HELMET_ID] = profile.helmetId
            p[Keys.MASK_ID] = profile.maskId
            p[Keys.GLOVES_ID] = profile.glovesId
            p[Keys.BACKPACK_ID] = profile.backpackId
            p[Keys.CHARACTER_SKIN] = profile.characterSkinId
            p[Keys.NAME_TAG] = profile.nameTagStyle
            p[Keys.OWNED_WEAPONS] = profile.ownedWeaponIds.toSet()
            p[Keys.OWNED_SKINS] = profile.ownedSkinIds.toSet()
            p[Keys.OWNED_COSMETICS] = profile.ownedCosmeticIds.toSet()
            p[Keys.DAILY_REWARD_DAY] = profile.claimedDailyRewardDay
            p[Keys.MATCHES_PLAYED] = profile.matchesPlayed
            p[Keys.MATCHES_WON] = profile.matchesWon
            p[Keys.TOTAL_ELIMS] = profile.totalEliminations
            p[Keys.TOTAL_DEATHS] = profile.totalDeaths
            p[Keys.TOTAL_SHOTS_FIRED] = profile.totalShotsFired
            p[Keys.TOTAL_SHOTS_HIT] = profile.totalShotsHit
            p[Keys.BEST_PRACTICE] = profile.bestPracticeScore
            p[Keys.LOC_OPT_IN] = profile.locationSharingEnabled
            p[Keys.AIM_SENS] = profile.aimSensitivity.coerceIn(0.3, 3.0)
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.vanguardDataStore.edit { p ->
            p[Keys.SFX] = settings.sfxEnabled
            p[Keys.MUSIC] = settings.musicEnabled
            p[Keys.HAPTICS] = settings.hapticsEnabled
            p[Keys.AIM_SENS] = settings.aimSensitivity.toDouble().coerceIn(0.3, 3.0)
            p[Keys.SIM_ARENA] = settings.simulatedArenaPreferred
            p[Keys.LOC_OPT_IN] = settings.locationSharingOptIn
            p[Keys.PRACTICE_TIMER] = settings.practiceTimerEnabled
        }
    }
}
