package com.example.data.model

enum class PracticeDifficulty(
    val label: String,
    val speedMultiplier: Float,
    val maxActiveDrones: Int,
    val scoreMultiplier: Float
) {
    EASY("Easy", 0.65f, 4, 1.0f),
    MEDIUM("Medium", 1.15f, 5, 1.5f),
    HARD("Hard", 1.75f, 6, 2.2f)
}

enum class DronePattern {
    ORBIT,
    WEAVE,
    DART
}

enum class DroneSizeTier(val radiusMeters: Float, val baseHp: Int, val basePoints: Int, val label: String) {
    SCOUT(0.95f, 25, 150, "Scout"),
    STANDARD(1.35f, 50, 100, "Striker"),
    HEAVY(1.85f, 95, 220, "Heavy")
}

data class DroneTarget(
    val id: Int,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distanceMeters: Float,
    val angularVelYaw: Float,
    val angularVelPitch: Float,
    val tier: DroneSizeTier,
    val pattern: DronePattern,
    val hp: Int,
    val maxHp: Int,
    val phaseOffset: Float,
    val hitFlashMs: Long = 0L,
    val respawnCooldownMs: Long = 0L
)

data class HitBurst(
    val id: Int,
    val screenOffsetX: Float,
    val screenOffsetY: Float,
    val label: String,
    val isElim: Boolean,
    val ageMs: Long = 0L,
    val maxAgeMs: Long = 650L
)
