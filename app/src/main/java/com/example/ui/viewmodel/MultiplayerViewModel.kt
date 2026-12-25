package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AudioFeedbackManager
import com.example.data.VanguardRepository
import com.example.data.model.CombatEvent
import com.example.data.model.GameCatalog
import com.example.data.model.MatchRoom
import com.example.data.model.MatchSummary
import com.example.data.model.PlayerRankEntry
import com.example.data.model.RoomPlayer
import com.example.data.model.UserProfile
import com.example.data.model.WeaponSpec
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

data class OpponentArTarget(
    val uid: String,
    val callsign: String,
    val team: String,
    val health: Int,
    val maxHealth: Int,
    val distanceMeters: Float,
    val yawDeg: Float,
    val pitchDeg: Float,
    val weaponId: String,
    val skinId: String,
    val connected: Boolean,
    val isSimulatedBot: Boolean = false
)

data class MultiplayerUiState(
    val room: MatchRoom? = null,
    val players: List<RoomPlayer> = emptyList(),
    val events: List<CombatEvent> = emptyList(),
    val targets: List<OpponentArTarget> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val reconnecting: Boolean = false,
    val timeRemainingSeconds: Int = 180,
    val usingPrimary: Boolean = true,
    val primaryAmmo: Int = 30,
    val secondaryAmmo: Int = 15,
    val health: Int = 100,
    val score: Int = 0,
    val eliminations: Int = 0,
    val deaths: Int = 0,
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val muzzleFlashActive: Boolean = false,
    val recoilOffset: Float = 0f,
    val hitMarkerActive: Boolean = false,
    val hitMarkerElim: Boolean = false,
    val fireSeq: Int = 0,
    val feedBanner: String? = null
)

/**
 * Coordinates real-time Firestore multiplayer rooms (2–5 players), lobbies,
 * player state sync, quantized radar offsets, hit/elim event delivery, and auto-reconnect.
 */
class MultiplayerViewModel(
    private val repository: VanguardRepository?,
    private val audio: AudioFeedbackManager,
    private val currentUserId: String?
) : ViewModel() {

    private val _state = MutableStateFlow(MultiplayerUiState())
    val state: StateFlow<MultiplayerUiState> = _state.asStateFlow()

    private var roomJob: Job? = null
    private var playersJob: Job? = null
    private var eventsJob: Job? = null
    private var timerJob: Job? = null
    private var reloadJob: Job? = null
    private var processedEventIds = mutableSetOf<String>()
    private var activeProfile = UserProfile()
    private var lastFireTimeMs = 0L

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun createRoom(
        profile: UserProfile,
        mode: String,
        simulatedArena: Boolean,
        durationSeconds: Int,
        onRoomReady: (String) -> Unit
    ) {
        val repo = repository
        if (repo == null || currentUserId.isNullOrBlank()) {
            _state.value = _state.value.copy(errorMessage = "Sign in with Google to host multiplayer rooms.")
            return
        }
        activeProfile = profile
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            repo.createRoom(profile, mode, simulatedArena, durationSeconds)
                .onSuccess { code ->
                    _state.value = _state.value.copy(isLoading = false)
                    attachRoomListeners(code, currentUserId)
                    onRoomReady(code)
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to create room."
                    )
                }
        }
    }

    fun joinRoom(
        roomCode: String,
        profile: UserProfile,
        onRoomReady: (String) -> Unit
    ) {
        val repo = repository
        if (repo == null || currentUserId.isNullOrBlank()) {
            _state.value = _state.value.copy(errorMessage = "Sign in with Google to join multiplayer rooms.")
            return
        }
        activeProfile = profile
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            repo.joinRoom(roomCode, profile)
                .onSuccess { room ->
                    _state.value = _state.value.copy(isLoading = false)
                    attachRoomListeners(room.roomCode, currentUserId)
                    onRoomReady(room.roomCode)
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Could not join room."
                    )
                }
        }
    }

    fun setMode(mode: String) {
        val room = _state.value.room ?: return
        val repo = repository ?: return
        if (room.hostUid != currentUserId || room.status != "LOBBY") return
        viewModelScope.launch {
            repo.updateHostRoom(room.roomCode, mapOf("mode" to mode))
        }
    }

    fun toggleReady() {
        val room = _state.value.room ?: return
        val repo = repository ?: return
        val me = _state.value.players.firstOrNull { it.uid == currentUserId } ?: return
        viewModelScope.launch {
            repo.updateMyPlayerState(room.roomCode, mapOf("ready" to !me.ready))
        }
    }

    fun switchTeam(team: String) {
        val room = _state.value.room ?: return
        val repo = repository ?: return
        if (room.mode != "TDM") return
        viewModelScope.launch {
            repo.updateMyPlayerState(room.roomCode, mapOf("team" to team))
        }
    }

    fun startMatch(profile: UserProfile) {
        activeProfile = profile
        val room = _state.value.room ?: return
        val repo = repository ?: return
        if (room.hostUid != currentUserId) return
        val pWeapon = GameCatalog.weaponById(profile.primaryWeaponId)
        val sWeapon = GameCatalog.weaponById(profile.secondaryWeaponId)
        _state.value = _state.value.copy(
            timeRemainingSeconds = room.durationSeconds,
            health = 100,
            score = 0,
            eliminations = 0,
            deaths = 0,
            shotsFired = 0,
            shotsHit = 0,
            primaryAmmo = pWeapon.magazineSize,
            secondaryAmmo = sWeapon.magazineSize,
            usingPrimary = true
        )
        viewModelScope.launch {
            repo.updateHostRoom(
                room.roomCode,
                mapOf(
                    "status" to "ACTIVE",
                    "matchStartedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            )
        }
        startMatchTimer(room.durationSeconds)
    }

    fun syncLocation(relX: Double, relZ: Double, accuracyMeters: Double) {
        val room = _state.value.room ?: return
        val repo = repository ?: return
        if (room.status != "ACTIVE") return
        viewModelScope.launch {
            repo.updateMyPlayerState(
                room.roomCode,
                mapOf(
                    "relX" to relX.coerceIn(-500.0, 500.0),
                    "relZ" to relZ.coerceIn(-500.0, 500.0),
                    "gpsAccuracyMeters" to accuracyMeters.coerceIn(0.0, 500.0),
                    "connected" to true
                )
            )
        }
    }

    fun currentWeapon(): WeaponSpec {
        val id = if (_state.value.usingPrimary) activeProfile.primaryWeaponId else activeProfile.secondaryWeaponId
        return GameCatalog.weaponById(id)
    }

    fun switchWeapon() {
        reloadJob?.cancel()
        audio.playUiTap()
        val nextPrimary = !_state.value.usingPrimary
        val w = GameCatalog.weaponById(if (nextPrimary) activeProfile.primaryWeaponId else activeProfile.secondaryWeaponId)
        val skin = if (nextPrimary) activeProfile.primarySkinId else activeProfile.secondarySkinId
        _state.value = _state.value.copy(usingPrimary = nextPrimary, isReloading = false, reloadProgress = 0f)
        val room = _state.value.room
        if (room != null && repository != null) {
            viewModelScope.launch {
                repository.updateMyPlayerState(room.roomCode, mapOf("weaponId" to w.id, "skinId" to skin))
            }
        }
    }

    fun reload() {
        val s = _state.value
        val w = currentWeapon()
        val curAmmo = if (s.usingPrimary) s.primaryAmmo else s.secondaryAmmo
        if (s.isReloading || curAmmo >= w.magazineSize) return
        audio.playReload()
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            val totalMs = (w.reloadSeconds * 1000).toLong().coerceAtLeast(450L)
            val steps = 16
            for (i in 1..steps) {
                _state.value = _state.value.copy(isReloading = true, reloadProgress = i.toFloat() / steps)
                delay(totalMs / steps)
            }
            _state.value = if (_state.value.usingPrimary) {
                _state.value.copy(primaryAmmo = w.magazineSize, isReloading = false, reloadProgress = 0f)
            } else {
                _state.value.copy(secondaryAmmo = w.magazineSize, isReloading = false, reloadProgress = 0f)
            }
            val room = _state.value.room
            if (room != null && repository != null) {
                repository.updateMyPlayerState(room.roomCode, mapOf("ammo" to w.magazineSize))
            }
        }
    }

    fun fire(aimYawDeg: Float, aimPitchDeg: Float) {
        val s = _state.value
        val room = s.room ?: return
        if (s.isReloading) return
        val weapon = currentWeapon()
        val now = System.currentTimeMillis()
        if (now - lastFireTimeMs < weapon.cooldownMs) return
        val ammo = if (s.usingPrimary) s.primaryAmmo else s.secondaryAmmo
        if (ammo <= 0) {
            reload()
            return
        }
        lastFireTimeMs = now
        audio.playWeaponFire(weapon.category)
        val newAmmo = ammo - 1
        val newFireSeq = s.fireSeq + 1

        // Hit detection against projected virtual opponent AR silhouettes
        val hitTarget = s.targets.firstOrNull { target ->
            if (target.health <= 0) return@firstOrNull false
            val dYaw = shortestAngleDelta(target.yawDeg, aimYawDeg)
            val dPitch = target.pitchDeg - aimPitchDeg
            val cone = if (weapon.category.name == "SHOTGUN") 14f else 10.5f
            hypot(dYaw, dPitch) <= cone
        }

        val myTeam = s.players.firstOrNull { it.uid == currentUserId }?.team ?: "FFA"
        val validEnemy = hitTarget != null && (room.mode == "FFA" || hitTarget.team != myTeam)

        var newScore = s.score
        var newElims = s.eliminations
        var newHits = s.shotsHit
        var isElim = false
        var banner: String? = null

        if (validEnemy && hitTarget != null) {
            newHits++
            val predictedHp = hitTarget.health - weapon.damage
            if (predictedHp <= 0) {
                isElim = true
                newElims++
                newScore += 150
                audio.playElimination()
                banner = "ELIMINATED ${hitTarget.callsign} (+150)"
            } else {
                newScore += 25
                audio.playHitConfirm()
                banner = "HIT ${hitTarget.callsign} -${weapon.damage}"
            }

            if (repository != null && currentUserId != null) {
                viewModelScope.launch {
                    repository.sendCombatEvent(
                        roomCode = room.roomCode,
                        targetUid = hitTarget.uid,
                        memberUids = room.memberUids,
                        eventType = if (isElim) "ELIM" else "HIT",
                        damage = weapon.damage,
                        weaponId = weapon.id,
                        senderName = activeProfile.callsign
                    )
                }
            }
        }

        _state.value = s.copy(
            primaryAmmo = if (s.usingPrimary) newAmmo else s.primaryAmmo,
            secondaryAmmo = if (!s.usingPrimary) newAmmo else s.secondaryAmmo,
            shotsFired = s.shotsFired + 1,
            shotsHit = newHits,
            score = newScore,
            eliminations = newElims,
            fireSeq = newFireSeq,
            muzzleFlashActive = true,
            recoilOffset = 1f,
            hitMarkerActive = validEnemy,
            hitMarkerElim = isElim,
            feedBanner = banner ?: s.feedBanner
        )

        if (repository != null) {
            viewModelScope.launch {
                repository.updateMyPlayerState(
                    room.roomCode,
                    mapOf(
                        "ammo" to newAmmo,
                        "score" to newScore,
                        "eliminations" to newElims,
                        "shotsFired" to (s.shotsFired + 1),
                        "shotsHit" to newHits,
                        "lastFireSeq" to newFireSeq
                    )
                )
            }
        }

        viewModelScope.launch {
            delay(75)
            _state.value = _state.value.copy(muzzleFlashActive = false, recoilOffset = 0.25f)
            delay(95)
            _state.value = _state.value.copy(recoilOffset = 0f, hitMarkerActive = false, hitMarkerElim = false)
        }
        if (newAmmo == 0) reload()
    }

    fun finishMatch(): MatchSummary {
        timerJob?.cancel()
        val s = _state.value
        val room = s.room
        val ranked = s.players
            .map { p ->
                val acc = if (p.shotsFired <= 0) 0 else ((p.shotsHit * 100f) / p.shotsFired).toInt().coerceIn(0, 100)
                PlayerRankEntry(p.uid, p.callsign, p.team, p.eliminations, p.deaths, p.score, acc)
            }
            .sortedByDescending { it.score }
            .ifEmpty {
                val acc = if (s.shotsFired <= 0) 0 else ((s.shotsHit * 100f) / s.shotsFired).toInt()
                listOf(PlayerRankEntry(currentUserId ?: "local", activeProfile.callsign, "FFA", s.eliminations, s.deaths, s.score, acc))
            }
        val winner = ranked.first()
        val won = winner.uid == currentUserId
        if (room != null && room.hostUid == currentUserId && room.status != "FINISHED" && repository != null) {
            viewModelScope.launch {
                repository.updateHostRoom(
                    room.roomCode,
                    mapOf(
                        "status" to "FINISHED",
                        "winnerUid" to winner.uid,
                        "winnerName" to winner.callsign
                    )
                )
            }
        }
        val xp = 80 + s.eliminations * 40 + if (won) 120 else 25
        val credits = 60 + s.eliminations * 25 + if (won) 100 else 15
        return MatchSummary(
            mode = room?.mode ?: "FFA",
            winnerName = winner.callsign,
            won = won,
            durationSeconds = ((room?.durationSeconds ?: 180) - s.timeRemainingSeconds).coerceAtLeast(1),
            score = s.score,
            eliminations = s.eliminations,
            deaths = s.deaths,
            shotsFired = s.shotsFired,
            shotsHit = s.shotsHit,
            xpEarned = xp,
            creditsEarned = credits,
            rankings = ranked,
            weaponId = currentWeapon().id
        )
    }

    fun leaveRoom() {
        val room = _state.value.room
        detachListeners()
        if (room != null && repository != null) {
            viewModelScope.launch {
                repository.leaveRoom(room.roomCode, room)
            }
        }
        _state.value = MultiplayerUiState()
    }

    private fun attachRoomListeners(roomCode: String, uid: String) {
        val repo = repository ?: return
        detachListeners()
        processedEventIds.clear()

        roomJob = viewModelScope.launch {
            repo.observeRoom(roomCode)
                .catch { e ->
                    val fs = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && e is CancellationException) throw e
                    Log.w(TAG, "Room listener error", fs ?: e)
                    _state.value = _state.value.copy(reconnecting = true)
                }
                .collect { room ->
                    _state.value = _state.value.copy(room = room, reconnecting = false)
                    if (room?.status == "ACTIVE" && timerJob?.isActive != true) {
                        startMatchTimer(room.durationSeconds)
                    }
                }
        }

        playersJob = viewModelScope.launch {
            repo.observeRoomPlayers(roomCode, uid)
                .catch { e ->
                    val fs = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && e is CancellationException) throw e
                    Log.w(TAG, "Players listener error", fs ?: e)
                    _state.value = _state.value.copy(reconnecting = true)
                }
                .collect { players ->
                    val me = players.firstOrNull { it.uid == uid }
                    val myX = me?.relX ?: 0.0
                    val myZ = me?.relZ ?: 0.0
                    val others = players.filter { it.uid != uid }.mapIndexed { idx, p ->
                        val dx = p.relX - myX
                        val dz = p.relZ - myZ
                        val dist = hypot(dx, dz).toFloat().coerceAtLeast(8f)
                        val yaw = if (dx == 0.0 && dz == 0.0) {
                            (idx * 42f - 28f)
                        } else {
                            Math.toDegrees(atan2(dx, dz)).toFloat()
                        }
                        OpponentArTarget(
                            uid = p.uid,
                            callsign = p.callsign,
                            team = p.team,
                            health = p.health,
                            maxHealth = p.maxHealth,
                            distanceMeters = dist,
                            yawDeg = yaw,
                            pitchDeg = 0f,
                            weaponId = p.weaponId,
                            skinId = p.skinId,
                            connected = p.connected
                        )
                    }
                    _state.value = _state.value.copy(players = players, targets = others, reconnecting = false)
                }
        }

        eventsJob = viewModelScope.launch {
            repo.observeRoomEvents(roomCode, uid)
                .catch { e ->
                    val fs = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && e is CancellationException) throw e
                    Log.w(TAG, "Events listener error", fs ?: e)
                }
                .collect { events ->
                    events.forEach { evt ->
                        if (evt.id.isNotBlank() && processedEventIds.add(evt.id)) {
                            if (evt.targetUid == uid && (evt.eventType == "HIT" || evt.eventType == "ELIM")) {
                                applyIncomingDamage(evt)
                            }
                        }
                    }
                    _state.value = _state.value.copy(events = events)
                }
        }
    }

    private fun applyIncomingDamage(evt: CombatEvent) {
        val room = _state.value.room ?: return
        val s = _state.value
        val newHp = (s.health - evt.damage).coerceAtLeast(0)
        val died = newHp == 0
        val newDeaths = if (died) s.deaths + 1 else s.deaths
        _state.value = s.copy(
            health = if (died) 100 else newHp,
            deaths = newDeaths,
            feedBanner = if (died) "Eliminated by ${evt.senderName} — Respawned" else "Hit by ${evt.senderName} (-${evt.damage})"
        )
        if (repository != null) {
            viewModelScope.launch {
                repository.updateMyPlayerState(
                    room.roomCode,
                    mapOf("health" to if (died) 100 else newHp, "deaths" to newDeaths)
                )
            }
        }
    }

    private fun startMatchTimer(durationSeconds: Int) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = durationSeconds
            while (isActive && remaining > 0) {
                _state.value = _state.value.copy(timeRemainingSeconds = remaining)
                delay(1000L)
                remaining--
            }
            _state.value = _state.value.copy(timeRemainingSeconds = 0)
        }
    }

    private fun detachListeners() {
        roomJob?.cancel()
        playersJob?.cancel()
        eventsJob?.cancel()
        timerJob?.cancel()
        reloadJob?.cancel()
        roomJob = null
        playersJob = null
        eventsJob = null
        timerJob = null
        reloadJob = null
    }

    private fun shortestAngleDelta(target: Float, current: Float): Float {
        var diff = (target - current) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    override fun onCleared() {
        super.onCleared()
        detachListeners()
    }

    companion object {
        private const val TAG = "MultiplayerVM"
    }
}
