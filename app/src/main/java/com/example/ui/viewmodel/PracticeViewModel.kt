package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AudioFeedbackManager
import com.example.data.model.DronePattern
import com.example.data.model.DroneSizeTier
import com.example.data.model.DroneTarget
import com.example.data.model.GameCatalog
import com.example.data.model.HitBurst
import com.example.data.model.MatchSummary
import com.example.data.model.PlayerRankEntry
import com.example.data.model.PracticeDifficulty
import com.example.data.model.UserProfile
import com.example.data.model.WeaponSpec
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

data class PracticeUiState(
    val running: Boolean = false,
    val difficulty: PracticeDifficulty = PracticeDifficulty.MEDIUM,
    val timerEnabled: Boolean = true,
    val timeRemainingSeconds: Int = 90,
    val elapsedSeconds: Int = 0,
    val score: Int = 0,
    val dronesEliminated: Int = 0,
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val usingPrimary: Boolean = true,
    val primaryAmmo: Int = 30,
    val secondaryAmmo: Int = 15,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val muzzleFlashActive: Boolean = false,
    val recoilOffset: Float = 0f,
    val hitMarkerActive: Boolean = false,
    val hitMarkerElim: Boolean = false,
    val drones: List<DroneTarget> = emptyList(),
    val bursts: List<HitBurst> = emptyList(),
    val notification: String? = null
) {
    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit * 100f) / shotsFired).toInt().coerceIn(0, 100)
}

/**
 * Offline-capable Practice Mode controller managing continuous virtual 3D drone targets,
 * difficulty tiers, weapon fire cooldowns, reloads, hit detection, and scoring.
 */
class PracticeViewModel(
    private val audio: AudioFeedbackManager
) : ViewModel() {

    private val _state = MutableStateFlow(PracticeUiState())
    val state: StateFlow<PracticeUiState> = _state.asStateFlow()

    private var loopJob: Job? = null
    private var reloadJob: Job? = null
    private var lastFireTimeMs = 0L
    private var nextBurstId = 1
    private var nextDroneId = 1
    private var activeProfile = UserProfile()

    fun startSession(
        profile: UserProfile,
        difficulty: PracticeDifficulty,
        timerEnabled: Boolean
    ) {
        activeProfile = profile
        val pWeapon = GameCatalog.weaponById(profile.primaryWeaponId)
        val sWeapon = GameCatalog.weaponById(profile.secondaryWeaponId)
        nextDroneId = 1
        val initialDrones = List(difficulty.maxActiveDrones) { idx ->
            spawnDrone(difficulty, spreadIdx = idx, total = difficulty.maxActiveDrones)
        }
        _state.value = PracticeUiState(
            running = true,
            difficulty = difficulty,
            timerEnabled = timerEnabled,
            timeRemainingSeconds = 90,
            elapsedSeconds = 0,
            score = 0,
            dronesEliminated = 0,
            shotsFired = 0,
            shotsHit = 0,
            usingPrimary = true,
            primaryAmmo = pWeapon.magazineSize,
            secondaryAmmo = sWeapon.magazineSize,
            drones = initialDrones
        )
        startLoop()
    }

    fun setDifficulty(difficulty: PracticeDifficulty) {
        val current = _state.value
        val updatedDrones = current.drones.toMutableList()
        while (updatedDrones.size < difficulty.maxActiveDrones) {
            updatedDrones.add(spawnDrone(difficulty, updatedDrones.size, difficulty.maxActiveDrones))
        }
        while (updatedDrones.size > difficulty.maxActiveDrones) {
            updatedDrones.removeAt(updatedDrones.lastIndex)
        }
        _state.value = current.copy(difficulty = difficulty, drones = updatedDrones)
    }

    fun toggleTimerEnabled() {
        _state.value = _state.value.copy(timerEnabled = !_state.value.timerEnabled)
    }

    fun currentWeapon(): WeaponSpec {
        val id = if (_state.value.usingPrimary) activeProfile.primaryWeaponId else activeProfile.secondaryWeaponId
        return GameCatalog.weaponById(id)
    }

    fun currentAmmo(): Int = if (_state.value.usingPrimary) _state.value.primaryAmmo else _state.value.secondaryAmmo

    fun switchWeapon() {
        if (_state.value.isReloading) {
            reloadJob?.cancel()
        }
        audio.playUiTap()
        _state.value = _state.value.copy(
            usingPrimary = !_state.value.usingPrimary,
            isReloading = false,
            reloadProgress = 0f,
            notification = "Switched to ${GameCatalog.weaponById(if (!_state.value.usingPrimary) activeProfile.primaryWeaponId else activeProfile.secondaryWeaponId).name}"
        )
    }

    fun reload() {
        val s = _state.value
        val weapon = currentWeapon()
        if (s.isReloading || currentAmmo() >= weapon.magazineSize) return
        audio.playReload()
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            val totalMs = (weapon.reloadSeconds * 1000).toLong().coerceAtLeast(450L)
            val steps = 20
            val stepMs = totalMs / steps
            for (i in 1..steps) {
                _state.value = _state.value.copy(isReloading = true, reloadProgress = i.toFloat() / steps)
                delay(stepMs)
            }
            _state.value = if (_state.value.usingPrimary) {
                _state.value.copy(primaryAmmo = weapon.magazineSize, isReloading = false, reloadProgress = 0f)
            } else {
                _state.value.copy(secondaryAmmo = weapon.magazineSize, isReloading = false, reloadProgress = 0f)
            }
        }
    }

    /**
     * Fires virtual projectile straight through center crosshair against camera-aim yaw/pitch.
     */
    fun fire(aimYawDeg: Float, aimPitchDeg: Float) {
        val s = _state.value
        if (!s.running || s.isReloading) return
        val weapon = currentWeapon()
        val now = System.currentTimeMillis()
        if (now - lastFireTimeMs < weapon.cooldownMs) return

        val ammo = currentAmmo()
        if (ammo <= 0) {
            reload()
            return
        }
        lastFireTimeMs = now
        audio.playWeaponFire(weapon.category)

        val newAmmo = ammo - 1
        // Angular hit cone scales gently with weapon category (shotgun wider, sniper precise)
        val hitConeBoost = when (weapon.category.name) {
            "SHOTGUN" -> 4.2f
            "SMG" -> 2.0f
            else -> 2.4f
        }

        // Find closest drone under crosshair
        var hitIndex = -1
        var bestDistScore = Float.MAX_VALUE
        s.drones.forEachIndexed { idx, drone ->
            if (drone.respawnCooldownMs > 0L) return@forEachIndexed
            val dYaw = shortestAngleDelta(drone.yawDeg, aimYawDeg)
            val dPitch = drone.pitchDeg - aimPitchDeg
            val angularRadius = (drone.tier.radiusMeters / drone.distanceMeters.coerceAtLeast(6f)) * 57.3f + hitConeBoost
            val angularErr = kotlin.math.hypot(dYaw, dPitch)
            if (angularErr <= angularRadius && drone.distanceMeters < bestDistScore) {
                hitIndex = idx
                bestDistScore = drone.distanceMeters
            }
        }

        val updatedDrones = s.drones.toMutableList()
        val updatedBursts = s.bursts.toMutableList()
        var newScore = s.score
        var newElims = s.dronesEliminated
        var newHits = s.shotsHit
        var wasHit = false
        var wasElim = false
        var notif: String? = null

        if (hitIndex >= 0) {
            wasHit = true
            newHits++
            val d = updatedDrones[hitIndex]
            val newHp = d.hp - weapon.damage
            if (newHp <= 0) {
                wasElim = true
                newElims++
                val pts = (d.tier.basePoints * s.difficulty.scoreMultiplier).toInt()
                newScore += pts
                audio.playElimination()
                notif = "${d.tier.label} Drone eliminated (+$pts)"
                updatedDrones[hitIndex] = d.copy(hp = 0, hitFlashMs = 0L, respawnCooldownMs = 1100L)
                updatedBursts.add(
                    HitBurst(
                        id = nextBurstId++,
                        screenOffsetX = Random.nextFloat() * 0.08f - 0.04f,
                        screenOffsetY = -0.06f,
                        label = "+$pts ELIM",
                        isElim = true
                    )
                )
            } else {
                audio.playHitConfirm()
                updatedDrones[hitIndex] = d.copy(hp = newHp, hitFlashMs = 180L)
                updatedBursts.add(
                    HitBurst(
                        id = nextBurstId++,
                        screenOffsetX = Random.nextFloat() * 0.06f - 0.03f,
                        screenOffsetY = -0.03f,
                        label = "-${weapon.damage}",
                        isElim = false
                    )
                )
            }
        }

        _state.value = s.copy(
            primaryAmmo = if (s.usingPrimary) newAmmo else s.primaryAmmo,
            secondaryAmmo = if (!s.usingPrimary) newAmmo else s.secondaryAmmo,
            shotsFired = s.shotsFired + 1,
            shotsHit = newHits,
            score = newScore,
            dronesEliminated = newElims,
            drones = updatedDrones,
            bursts = updatedBursts.takeLast(8),
            muzzleFlashActive = true,
            recoilOffset = 1f,
            hitMarkerActive = wasHit,
            hitMarkerElim = wasElim,
            notification = notif ?: s.notification
        )

        viewModelScope.launch {
            delay(75)
            _state.value = _state.value.copy(muzzleFlashActive = false, recoilOffset = 0.25f)
            delay(95)
            _state.value = _state.value.copy(recoilOffset = 0f, hitMarkerActive = false, hitMarkerElim = false)
        }
        if (newAmmo == 0) {
            reload()
        }
    }

    fun finishSession(): MatchSummary {
        stopLoop()
        val s = _state.value
        val xp = (s.score / 5) + s.dronesEliminated * 15
        val credits = (s.score / 12) + s.dronesEliminated * 8
        return MatchSummary(
            mode = "PRACTICE",
            winnerName = activeProfile.callsign,
            won = s.score >= 300,
            durationSeconds = s.elapsedSeconds.coerceAtLeast(1),
            score = s.score,
            eliminations = s.dronesEliminated,
            deaths = 0,
            shotsFired = s.shotsFired,
            shotsHit = s.shotsHit,
            xpEarned = xp,
            creditsEarned = credits,
            rankings = listOf(
                PlayerRankEntry(
                    uid = activeProfile.userId.ifBlank { "local" },
                    callsign = activeProfile.callsign,
                    team = "FFA",
                    eliminations = s.dronesEliminated,
                    deaths = 0,
                    score = s.score,
                    accuracyPercent = s.accuracyPercent
                )
            ),
            weaponId = currentWeapon().id
        )
    }

    fun stopLoop() {
        loopJob?.cancel()
        loopJob = null
        reloadJob?.cancel()
        reloadJob = null
        _state.value = _state.value.copy(running = false)
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var tickAccumMs = 0L
            val frameMs = 33L
            while (isActive && _state.value.running) {
                delay(frameMs)
                tickAccumMs += frameMs
                val s = _state.value
                val dt = frameMs / 1000f
                val elapsedSec = (tickAccumMs / 1000L).toInt()
                val timeLeft = if (s.timerEnabled) (90 - elapsedSec).coerceAtLeast(0) else s.timeRemainingSeconds

                val speed = s.difficulty.speedMultiplier
                val nextDrones = s.drones.map { d ->
                    if (d.respawnCooldownMs > 0L) {
                        val rem = (d.respawnCooldownMs - frameMs).coerceAtLeast(0L)
                        if (rem == 0L) {
                            spawnDrone(s.difficulty, Random.nextInt(6), s.difficulty.maxActiveDrones)
                        } else d.copy(respawnCooldownMs = rem)
                    } else {
                        val t = tickAccumMs / 1000f + d.phaseOffset
                        val dYaw = when (d.pattern) {
                            DronePattern.ORBIT -> d.angularVelYaw * speed * dt
                            DronePattern.WEAVE -> (d.angularVelYaw + sin(t * 1.9f) * 18f) * speed * dt
                            DronePattern.DART -> (d.angularVelYaw + sin(t * 3.4f) * 32f) * speed * dt
                        }
                        val nextYaw = wrapYaw(d.yawDeg + dYaw).coerceIn(-68f, 68f)
                        val nextVelYaw = if (abs(nextYaw) >= 67f) -d.angularVelYaw else d.angularVelYaw
                        val pitchWave = sin(t * (if (d.pattern == DronePattern.DART) 2.6f else 1.2f)) * 12f
                        val nextPitch = (pitchWave + d.angularVelPitch).coerceIn(-18f, 22f)
                        d.copy(
                            yawDeg = nextYaw,
                            angularVelYaw = nextVelYaw,
                            pitchDeg = nextPitch,
                            hitFlashMs = (d.hitFlashMs - frameMs).coerceAtLeast(0L)
                        )
                    }
                }

                val nextBursts = s.bursts.mapNotNull { b ->
                    val age = b.ageMs + frameMs
                    if (age >= b.maxAgeMs) null else b.copy(ageMs = age)
                }

                _state.value = s.copy(
                    elapsedSeconds = elapsedSec,
                    timeRemainingSeconds = timeLeft,
                    drones = nextDrones,
                    bursts = nextBursts,
                    notification = if (tickAccumMs % 3000L < frameMs) null else s.notification
                )
            }
        }
    }

    private fun spawnDrone(diff: PracticeDifficulty, spreadIdx: Int, total: Int): DroneTarget {
        val tierRoll = Random.nextInt(100)
        val tier = when {
            tierRoll < 32 -> DroneSizeTier.SCOUT
            tierRoll < 78 -> DroneSizeTier.STANDARD
            else -> DroneSizeTier.HEAVY
        }
        val pattern = when (diff) {
            PracticeDifficulty.EASY -> DronePattern.ORBIT
            PracticeDifficulty.MEDIUM -> if (Random.nextBoolean()) DronePattern.ORBIT else DronePattern.WEAVE
            PracticeDifficulty.HARD -> DronePattern.entries[Random.nextInt(DronePattern.entries.size)]
        }
        val spread = if (total <= 1) 0f else ((spreadIdx.toFloat() / (total - 1)) * 78f - 39f)
        val dir = if (Random.nextBoolean()) 1f else -1f
        return DroneTarget(
            id = nextDroneId++,
            yawDeg = (spread + Random.nextFloat() * 14f - 7f).coerceIn(-55f, 55f),
            pitchDeg = Random.nextFloat() * 20f - 8f,
            distanceMeters = Random.nextFloat() * 18f + 12f,
            angularVelYaw = dir * (Random.nextFloat() * 14f + 9f),
            angularVelPitch = Random.nextFloat() * 8f - 4f,
            tier = tier,
            pattern = pattern,
            hp = tier.baseHp,
            maxHp = tier.baseHp,
            phaseOffset = Random.nextFloat() * 10f
        )
    }

    private fun wrapYaw(angle: Float): Float {
        var a = angle % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    private fun shortestAngleDelta(target: Float, current: Float): Float {
        var diff = (target - current) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    override fun onCleared() {
        super.onCleared()
        stopLoop()
    }
}
