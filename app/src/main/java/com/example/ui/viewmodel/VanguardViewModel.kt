package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AudioFeedbackManager
import com.example.data.AppSettings
import com.example.data.LocalProfileStore
import com.example.data.VanguardRepository
import com.example.data.model.AchievementReward
import com.example.data.model.CosmeticItem
import com.example.data.model.CosmeticSlot
import com.example.data.model.GameCatalog
import com.example.data.model.MatchRecord
import com.example.data.model.MatchSummary
import com.example.data.model.ShopBundle
import com.example.data.model.UserProfile
import com.example.data.model.WeaponCategory
import com.example.data.model.WeaponSkinSpec
import com.example.data.model.WeaponSpec
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class VanguardViewModel(
    private val localStore: LocalProfileStore,
    private val repository: VanguardRepository?,
    private val audio: AudioFeedbackManager,
    val signedInUserId: String?
) : ViewModel() {

    private val _profile = MutableStateFlow(UserProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _matchHistory = MutableStateFlow<List<MatchRecord>>(emptyList())
    val matchHistory: StateFlow<List<MatchRecord>> = _matchHistory.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _lastMatchSummary = MutableStateFlow<MatchSummary?>(null)
    val lastMatchSummary: StateFlow<MatchSummary?> = _lastMatchSummary.asStateFlow()

    private var cloudSyncJob: Job? = null
    private var historyJob: Job? = null

    init {
        viewModelScope.launch {
            localStore.localProfileFlow.collect { local ->
                if (signedInUserId == null || _profile.value.userId.isBlank()) {
                    _profile.value = local
                }
            }
        }
        viewModelScope.launch {
            localStore.settingsFlow.collect { s ->
                _settings.value = s
                audio.sfxEnabled = s.sfxEnabled
                audio.hapticsEnabled = s.hapticsEnabled
                audio.setMenuMusicActive(s.musicEnabled)
            }
        }
        if (signedInUserId != null && repository != null) {
            startCloudSync(signedInUserId)
        }
    }

    private fun startCloudSync(uid: String) {
        val repo = repository ?: return
        cloudSyncJob?.cancel()
        cloudSyncJob = viewModelScope.launch {
            repo.ensureProfile(uid, _profile.value.copy(userId = uid))
                .onSuccess { loaded ->
                    _profile.value = loaded
                    localStore.saveProfile(loaded)
                }
            repo.observeProfile(uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Profile sync warning", fsErr ?: error)
                }
                .collect { remote ->
                    if (remote != null) {
                        _profile.value = remote
                        localStore.saveProfile(remote)
                    }
                }
        }
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repo.observeMatchHistory(uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "History sync warning", fsErr ?: error)
                }
                .collect { records ->
                    _matchHistory.value = records
                }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postToast(message: String) {
        _toastMessage.value = message
    }

    fun setLastMatchSummary(summary: MatchSummary?) {
        _lastMatchSummary.value = summary
    }

    private fun persistProfile(updated: UserProfile, cloudFields: Map<String, Any>) {
        _profile.value = updated
        viewModelScope.launch {
            localStore.saveProfile(updated)
            val uid = signedInUserId
            if (uid != null && repository != null) {
                repository.updateProfile(uid, cloudFields)
                    .onFailure {
                        Log.w(TAG, "Cloud profile update deferred (offline): ${it.message}")
                    }
            }
        }
    }

    fun updateCallsign(raw: String) {
        val cleaned = raw.trim().take(20)
        if (cleaned.length < 2) {
            postToast("Callsign must be at least 2 characters.")
            return
        }
        audio.playUiTap()
        persistProfile(_profile.value.copy(callsign = cleaned), mapOf("callsign" to cleaned))
        postToast("Callsign updated to $cleaned")
    }

    fun equipWeapon(weapon: WeaponSpec) {
        val cur = _profile.value
        if (weapon.id !in cur.ownedWeaponIds) {
            postToast("Unlock ${weapon.name} in the Armory or Shop first.")
            return
        }
        audio.playUiTap()
        val updated: UserProfile
        val field: Map<String, Any>
        when {
            weapon.category.isEquipment -> {
                updated = cur.copy(equipmentId = weapon.id)
                field = mapOf("equipmentId" to weapon.id)
            }
            weapon.category.isPrimary -> {
                updated = cur.copy(primaryWeaponId = weapon.id)
                field = mapOf("primaryWeaponId" to weapon.id)
            }
            else -> {
                updated = cur.copy(secondaryWeaponId = weapon.id)
                field = mapOf("secondaryWeaponId" to weapon.id)
            }
        }
        persistProfile(updated, field)
        postToast("Equipped ${weapon.name}")
    }

    fun buyWeapon(weapon: WeaponSpec) {
        val cur = _profile.value
        if (weapon.id in cur.ownedWeaponIds) {
            equipWeapon(weapon)
            return
        }
        if (cur.credits < weapon.priceCredits) {
            postToast("Not enough Credits (${weapon.priceCredits} needed).")
            return
        }
        audio.playElimination()
        val newCredits = cur.credits - weapon.priceCredits
        val newOwned = (cur.ownedWeaponIds + weapon.id).distinct()
        val updated = cur.copy(credits = newCredits, ownedWeaponIds = newOwned)
        persistProfile(updated, mapOf("credits" to newCredits, "ownedWeaponIds" to newOwned))
        postToast("Unlocked ${weapon.name}!")
    }

    fun equipSkin(skin: WeaponSkinSpec, forPrimary: Boolean) {
        val cur = _profile.value
        if (skin.id !in cur.ownedSkinIds) {
            postToast("Unlock ${skin.name} first.")
            return
        }
        audio.playUiTap()
        val updated = if (forPrimary) cur.copy(primarySkinId = skin.id) else cur.copy(secondarySkinId = skin.id)
        val field = if (forPrimary) mapOf("primarySkinId" to skin.id) else mapOf("secondarySkinId" to skin.id)
        persistProfile(updated, field)
        postToast("Applied ${skin.name} to ${if (forPrimary) "Primary" else "Secondary"}")
    }

    fun buySkin(skin: WeaponSkinSpec) {
        val cur = _profile.value
        if (skin.id in cur.ownedSkinIds) {
            postToast("Skin already owned.")
            return
        }
        if (cur.credits < skin.priceCredits) {
            postToast("Need ${skin.priceCredits} Credits.")
            return
        }
        audio.playElimination()
        val newCredits = cur.credits - skin.priceCredits
        val newOwned = (cur.ownedSkinIds + skin.id).distinct()
        persistProfile(
            cur.copy(credits = newCredits, ownedSkinIds = newOwned),
            mapOf("credits" to newCredits, "ownedSkinIds" to newOwned)
        )
        postToast("Unlocked skin: ${skin.name}!")
    }

    fun toggleFavoriteSkin(skinId: String) {
        audio.playUiTap()
        val cur = _profile.value
        val next = if (skinId in cur.favoriteSkinIds) {
            cur.favoriteSkinIds - skinId
        } else {
            (cur.favoriteSkinIds + skinId).take(30)
        }
        persistProfile(cur.copy(favoriteSkinIds = next), mapOf("favoriteSkinIds" to next))
    }

    fun equipCosmetic(item: CosmeticItem) {
        val cur = _profile.value
        if (item.id !in cur.ownedCosmeticIds) {
            postToast("Unlock ${item.name} first.")
            return
        }
        audio.playUiTap()
        val (updated, fieldName) = when (item.slot) {
            CosmeticSlot.CHARACTER -> cur.copy(characterId = item.id) to "characterId"
            CosmeticSlot.OUTFIT -> cur.copy(outfitId = item.id) to "outfitId"
            CosmeticSlot.HELMET -> cur.copy(helmetId = item.id) to "helmetId"
            CosmeticSlot.MASK -> cur.copy(maskId = item.id) to "maskId"
            CosmeticSlot.GLOVES -> cur.copy(glovesId = item.id) to "glovesId"
            CosmeticSlot.BACKPACK -> cur.copy(backpackId = item.id) to "backpackId"
            CosmeticSlot.ARMOR_SKIN -> cur.copy(characterSkinId = item.id) to "characterSkinId"
            CosmeticSlot.NAME_TAG -> cur.copy(nameTagStyle = item.id) to "nameTagStyle"
        }
        persistProfile(updated, mapOf(fieldName to item.id))
        postToast("Equipped ${item.name}")
    }

    fun buyCosmetic(item: CosmeticItem) {
        val cur = _profile.value
        if (item.id in cur.ownedCosmeticIds) {
            equipCosmetic(item)
            return
        }
        if (cur.credits < item.priceCredits) {
            postToast("Need ${item.priceCredits} Credits.")
            return
        }
        audio.playElimination()
        val newCredits = cur.credits - item.priceCredits
        val newOwned = (cur.ownedCosmeticIds + item.id).distinct()
        persistProfile(
            cur.copy(credits = newCredits, ownedCosmeticIds = newOwned),
            mapOf("credits" to newCredits, "ownedCosmeticIds" to newOwned)
        )
        postToast("Unlocked ${item.name}!")
    }

    fun buyBundle(bundle: ShopBundle) {
        val cur = _profile.value
        val alreadyOwnsAll = bundle.weaponIds.all { it in cur.ownedWeaponIds } &&
            bundle.skinIds.all { it in cur.ownedSkinIds } &&
            bundle.cosmeticIds.all { it in cur.ownedCosmeticIds }
        if (alreadyOwnsAll) {
            postToast("You already own everything in ${bundle.title}.")
            return
        }
        if (cur.credits < bundle.priceCredits) {
            postToast("Need ${bundle.priceCredits} Credits.")
            return
        }
        audio.playElimination()
        val newCredits = cur.credits - bundle.priceCredits
        val newWeapons = (cur.ownedWeaponIds + bundle.weaponIds).distinct()
        val newSkins = (cur.ownedSkinIds + bundle.skinIds).distinct()
        val newCosmetics = (cur.ownedCosmeticIds + bundle.cosmeticIds).distinct()
        persistProfile(
            cur.copy(
                credits = newCredits,
                ownedWeaponIds = newWeapons,
                ownedSkinIds = newSkins,
                ownedCosmeticIds = newCosmetics
            ),
            mapOf(
                "credits" to newCredits,
                "ownedWeaponIds" to newWeapons,
                "ownedSkinIds" to newSkins,
                "ownedCosmeticIds" to newCosmetics
            )
        )
        postToast("Purchased ${bundle.title}!")
    }

    fun claimDailyReward() {
        val today = todayUtc()
        val cur = _profile.value
        if (cur.claimedDailyRewardDay == today) {
            postToast("Daily supply drop already claimed today.")
            return
        }
        audio.playElimination()
        val reward = 300
        val newCredits = cur.credits + reward
        persistProfile(
            cur.copy(credits = newCredits, claimedDailyRewardDay = today),
            mapOf("credits" to newCredits, "claimedDailyRewardDay" to today)
        )
        postToast("+$reward Credits daily reward claimed!")
    }

    fun isDailyRewardAvailable(): Boolean = _profile.value.claimedDailyRewardDay != todayUtc()

    fun claimAchievement(ach: AchievementReward) {
        val cur = _profile.value
        val progress = ach.currentValue(cur)
        if (progress < ach.targetValue) {
            postToast("Progress: $progress / ${ach.targetValue}")
            return
        }
        val marker = "ach_${ach.id}"
        if (marker in cur.ownedCosmeticIds) {
            postToast("Reward already claimed.")
            return
        }
        audio.playElimination()
        val newCredits = cur.credits + ach.rewardCredits
        val newCosmetics = (cur.ownedCosmeticIds + marker).distinct()
        val newSkins = if (ach.rewardSkinId != null) (cur.ownedSkinIds + ach.rewardSkinId).distinct() else cur.ownedSkinIds
        persistProfile(
            cur.copy(credits = newCredits, ownedCosmeticIds = newCosmetics, ownedSkinIds = newSkins),
            mapOf("credits" to newCredits, "ownedCosmeticIds" to newCosmetics, "ownedSkinIds" to newSkins)
        )
        postToast("Achievement reward claimed: +${ach.rewardCredits} Credits!")
    }

    fun recordMatchResult(summary: MatchSummary) {
        _lastMatchSummary.value = summary
        val cur = _profile.value
        val newXp = cur.xp + summary.xpEarned
        val newLevel = (newXp / 500) + 1
        val newCredits = cur.credits + summary.creditsEarned
        val newMatches = cur.matchesPlayed + 1
        val newWins = cur.matchesWon + if (summary.won) 1 else 0
        val newElims = cur.totalEliminations + summary.eliminations
        val newDeaths = cur.totalDeaths + summary.deaths
        val newFired = cur.totalShotsFired + summary.shotsFired
        val newHit = cur.totalShotsHit + summary.shotsHit.coerceAtMost(summary.shotsFired)
        val newBestPractice = if (summary.mode == "PRACTICE") maxOf(cur.bestPracticeScore, summary.score) else cur.bestPracticeScore

        val updated = cur.copy(
            xp = newXp,
            level = newLevel,
            credits = newCredits,
            matchesPlayed = newMatches,
            matchesWon = newWins,
            totalEliminations = newElims,
            totalDeaths = newDeaths,
            totalShotsFired = newFired,
            totalShotsHit = newHit,
            bestPracticeScore = newBestPractice
        )
        persistProfile(
            updated,
            mapOf(
                "xp" to newXp,
                "level" to newLevel,
                "credits" to newCredits,
                "matchesPlayed" to newMatches,
                "matchesWon" to newWins,
                "totalEliminations" to newElims,
                "totalDeaths" to newDeaths,
                "totalShotsFired" to newFired,
                "totalShotsHit" to newHit,
                "bestPracticeScore" to newBestPractice
            )
        )

        val record = MatchRecord(
            mode = summary.mode,
            won = summary.won,
            placement = summary.rankings.indexOfFirst { it.callsign == cur.callsign }.let { if (it >= 0) it + 1 else 1 },
            eliminations = summary.eliminations,
            deaths = summary.deaths,
            score = summary.score,
            shotsFired = summary.shotsFired,
            shotsHit = summary.shotsHit.coerceAtMost(summary.shotsFired),
            durationSeconds = summary.durationSeconds,
            xpEarned = summary.xpEarned,
            creditsEarned = summary.creditsEarned,
            weaponId = summary.weaponId
        )
        val uid = signedInUserId
        if (uid != null && repository != null) {
            viewModelScope.launch {
                repository.saveMatchRecord(uid, record)
            }
        } else {
            _matchHistory.value = listOf(record) + _matchHistory.value.take(19)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        audio.sfxEnabled = next.sfxEnabled
        audio.hapticsEnabled = next.hapticsEnabled
        audio.setMenuMusicActive(next.musicEnabled)
        viewModelScope.launch {
            localStore.saveSettings(next)
            val uid = signedInUserId
            if (uid != null && repository != null) {
                repository.updateProfile(
                    uid,
                    mapOf(
                        "locationSharingEnabled" to next.locationSharingOptIn,
                        "aimSensitivity" to next.aimSensitivity.toDouble()
                    )
                )
            }
        }
    }

    private fun todayUtc(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    override fun onCleared() {
        super.onCleared()
        cloudSyncJob?.cancel()
        historyJob?.cancel()
    }

    companion object {
        private const val TAG = "VanguardVM"
    }
}
