package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "Vanguard",
    val level: Int = 1,
    val xp: Int = 0,
    val credits: Int = 1500,
    val primaryWeaponId: String = "ar_vx7",
    val secondaryWeaponId: String = "pistol_p9",
    val equipmentId: String = "eq_pulse_frag",
    val primarySkinId: String = "skin_default",
    val secondarySkinId: String = "skin_default",
    val favoriteSkinIds: List<String> = listOf("skin_default"),
    val characterId: String = "op_vanguard",
    val outfitId: String = "outfit_onyx",
    val helmetId: String = "helm_visor",
    val maskId: String = "mask_stealth",
    val glovesId: String = "gloves_carbon",
    val backpackId: String = "pack_comms",
    val characterSkinId: String = "cskin_stealth",
    val nameTagStyle: String = "tag_electric",
    val ownedWeaponIds: List<String> = listOf("ar_vx7", "smg_k11", "pistol_p9", "eq_pulse_frag"),
    val ownedSkinIds: List<String> = listOf("skin_default", "skin_military"),
    val ownedCosmeticIds: List<String> = listOf(
        "op_vanguard", "outfit_onyx", "helm_visor", "mask_stealth",
        "gloves_carbon", "pack_comms", "cskin_stealth", "tag_electric"
    ),
    val claimedDailyRewardDay: String = "",
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val totalEliminations: Int = 0,
    val totalDeaths: Int = 0,
    val totalShotsFired: Int = 0,
    val totalShotsHit: Int = 0,
    val bestPracticeScore: Int = 0,
    val locationSharingEnabled: Boolean = false,
    val aimSensitivity: Double = 1.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalShotsFired <= 0) 0 else ((totalShotsHit * 100f) / totalShotsFired).toInt().coerceIn(0, 100)

    val kdRatio: Float
        get() = if (totalDeaths <= 0) totalEliminations.toFloat() else totalEliminations.toFloat() / totalDeaths.toFloat()
}

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val mode: String = "PRACTICE",
    val won: Boolean = false,
    val placement: Int = 1,
    val eliminations: Int = 0,
    val deaths: Int = 0,
    val score: Int = 0,
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val durationSeconds: Int = 0,
    val xpEarned: Int = 0,
    val creditsEarned: Int = 0,
    val weaponId: String = "ar_vx7",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit * 100f) / shotsFired).toInt().coerceIn(0, 100)
}

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val mode: String = "FFA",
    val status: String = "LOBBY",
    val maxPlayers: Int = 5,
    val memberUids: List<String> = emptyList(),
    val durationSeconds: Int = 180,
    val simulatedArena: Boolean = true,
    val arenaRadiusMeters: Int = 60,
    val winnerUid: String = "",
    val winnerName: String = "",
    @ServerTimestamp val matchStartedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    @DocumentId val id: String = "",
    val uid: String = "",
    val roomCode: String = "",
    val memberUids: List<String> = emptyList(),
    val callsign: String = "Player",
    val team: String = "FFA",
    val connected: Boolean = true,
    val ready: Boolean = true,
    val health: Int = 100,
    val maxHealth: Int = 100,
    val ammo: Int = 30,
    val score: Int = 0,
    val eliminations: Int = 0,
    val deaths: Int = 0,
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val relX: Double = 0.0,
    val relZ: Double = 0.0,
    val gpsAccuracyMeters: Double = 5.0,
    val weaponId: String = "ar_vx7",
    val skinId: String = "skin_default",
    val characterId: String = "op_vanguard",
    val outfitId: String = "outfit_onyx",
    val helmetId: String = "helm_visor",
    val lastFireSeq: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CombatEvent(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val targetUid: String = "",
    val memberUids: List<String> = emptyList(),
    val eventType: String = "HIT",
    val damage: Int = 0,
    val weaponId: String = "ar_vx7",
    val senderName: String = "Player",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PlayerRankEntry(
    val uid: String,
    val callsign: String,
    val team: String,
    val eliminations: Int,
    val deaths: Int,
    val score: Int,
    val accuracyPercent: Int
)

data class MatchSummary(
    val mode: String,
    val winnerName: String,
    val won: Boolean,
    val durationSeconds: Int,
    val score: Int,
    val eliminations: Int,
    val deaths: Int,
    val shotsFired: Int,
    val shotsHit: Int,
    val xpEarned: Int,
    val creditsEarned: Int,
    val rankings: List<PlayerRankEntry>,
    val weaponId: String
) {
    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit * 100f) / shotsFired).toInt().coerceIn(0, 100)
}
