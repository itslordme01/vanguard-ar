package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.CombatEvent
import com.example.data.model.MatchRecord
import com.example.data.model.MatchRoom
import com.example.data.model.RoomPlayer
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

/**
 * Firestore repository strictly using the provisioned named database ID
 * (R.string.firestore_database_id). Never falls back to default database or anonymous auth.
 */
class VanguardRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required before accessing cloud multiplayer.")

    // --- User Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }

    suspend fun ensureProfile(userId: String, initial: UserProfile): Result<UserProfile> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val loaded = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                return Result.success(loaded ?: initial.copy(userId = uid))
            }
            val safeCallsign = initial.callsign.trim().ifBlank { "Vanguard" }.take(20).padEnd(2, 'X')
            val payload = mapOf(
                "userId" to uid,
                "callsign" to safeCallsign,
                "level" to initial.level.coerceAtLeast(1),
                "xp" to initial.xp.coerceAtLeast(0),
                "credits" to initial.credits.coerceAtLeast(0),
                "primaryWeaponId" to initial.primaryWeaponId,
                "secondaryWeaponId" to initial.secondaryWeaponId,
                "equipmentId" to initial.equipmentId,
                "primarySkinId" to initial.primarySkinId,
                "secondarySkinId" to initial.secondarySkinId,
                "favoriteSkinIds" to initial.favoriteSkinIds.take(30),
                "characterId" to initial.characterId,
                "outfitId" to initial.outfitId,
                "helmetId" to initial.helmetId,
                "maskId" to initial.maskId,
                "glovesId" to initial.glovesId,
                "backpackId" to initial.backpackId,
                "characterSkinId" to initial.characterSkinId,
                "nameTagStyle" to initial.nameTagStyle,
                "ownedWeaponIds" to initial.ownedWeaponIds.take(40),
                "ownedSkinIds" to initial.ownedSkinIds.take(80),
                "ownedCosmeticIds" to initial.ownedCosmeticIds.take(80),
                "claimedDailyRewardDay" to initial.claimedDailyRewardDay.take(20),
                "matchesPlayed" to initial.matchesPlayed,
                "matchesWon" to initial.matchesWon,
                "totalEliminations" to initial.totalEliminations,
                "totalDeaths" to initial.totalDeaths,
                "totalShotsFired" to initial.totalShotsFired,
                "totalShotsHit" to initial.totalShotsHit,
                "bestPracticeScore" to initial.bestPracticeScore,
                "locationSharingEnabled" to initial.locationSharingEnabled,
                "aimSensitivity" to initial.aimSensitivity.coerceIn(0.3, 3.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(initial.copy(userId = uid, callsign = safeCallsign))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(userId: String, updates: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val merged = updates.toMutableMap()
            merged["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(merged).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Match History ---

    fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> =
        db.collection("users").document(userId).collection("matches")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { it.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun saveMatchRecord(userId: String, record: MatchRecord): Result<Unit> {
        val path = "users/$userId/matches"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val safeHits = record.shotsHit.coerceAtMost(record.shotsFired).coerceAtLeast(0)
            val docRef = db.collection("users").document(uid).collection("matches").document()
            val payload = mapOf(
                "mode" to record.mode,
                "won" to record.won,
                "placement" to record.placement.coerceIn(1, 10),
                "eliminations" to record.eliminations.coerceIn(0, 999),
                "deaths" to record.deaths.coerceIn(0, 999),
                "score" to record.score.coerceIn(0, 999999),
                "shotsFired" to record.shotsFired.coerceIn(0, 99999),
                "shotsHit" to safeHits,
                "durationSeconds" to record.durationSeconds.coerceIn(0, 7200),
                "xpEarned" to record.xpEarned.coerceIn(0, 100000),
                "creditsEarned" to record.creditsEarned.coerceIn(0, 50000),
                "weaponId" to record.weaponId.ifBlank { "ar_vx7" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Multiplayer Rooms ---

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(chars[Random.nextInt(chars.length)]) }
        }
    }

    suspend fun createRoom(
        profile: UserProfile,
        mode: String,
        simulatedArena: Boolean,
        durationSeconds: Int,
        maxPlayers: Int = 5
    ): Result<String> {
        var roomPath = "rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            roomPath = "rooms/$code"
            val roomRef = db.collection("rooms").document(code)
            val playerRef = roomRef.collection("players").document(uid)

            val roomPayload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "mode" to if (mode == "TDM") "TDM" else "FFA",
                "status" to "LOBBY",
                "maxPlayers" to maxPlayers.coerceIn(2, 5),
                "memberUids" to listOf(uid),
                "durationSeconds" to durationSeconds.coerceIn(60, 600),
                "simulatedArena" to simulatedArena,
                "arenaRadiusMeters" to 60,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val team = if (mode == "TDM") "BLUE" else "FFA"
            val playerPayload = buildPlayerPayload(uid, code, listOf(uid), profile, team)

            val batch = db.batch()
            batch.set(roomRef, roomPayload)
            batch.set(playerRef, playerPayload)
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, profile: UserProfile): Result<MatchRoom> {
        val code = rawCode.trim().uppercase()
        val roomPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.length == 6 && code.all { it in 'A'..'Z' || it in '0'..'9' }) {
                "Enter a valid 6-character room code."
            }
            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            val room = snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Room $code not found.")
            if (room.status == "FINISHED") throw IllegalStateException("This match has already ended.")

            val alreadyIn = uid in room.memberUids
            if (!alreadyIn) {
                if (room.status != "LOBBY") throw IllegalStateException("Match already in progress.")
                if (room.memberUids.size >= room.maxPlayers) throw IllegalStateException("Room is full (max ${room.maxPlayers}).")
            }

            val updatedMembers = if (alreadyIn) room.memberUids else (room.memberUids + uid).distinct()
            val team = if (room.mode == "TDM") {
                if (updatedMembers.size % 2 == 0) "RED" else "BLUE"
            } else "FFA"

            val batch = db.batch()
            if (!alreadyIn) {
                batch.update(
                    roomRef,
                    mapOf("memberUids" to updatedMembers, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            val playerRef = roomRef.collection("players").document(uid)
            batch.set(playerRef, buildPlayerPayload(uid, code, updatedMembers, profile, team))
            batch.commit().await()

            // Propagate updated memberUids to other participants so real-time list queries include new player
            for (memberUid in updatedMembers) {
                if (memberUid != uid) {
                    try {
                        roomRef.collection("players").document(memberUid).update(
                            mapOf("memberUids" to updatedMembers, "updatedAt" to FieldValue.serverTimestamp())
                        ).await()
                    } catch (_: Exception) {
                        // Best-effort sync
                    }
                }
            }
            Result.success(room.copy(memberUids = updatedMembers))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roomPath)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String, room: MatchRoom): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val roomPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            val remaining = room.memberUids.filter { it != uid }
            if (remaining.isNotEmpty() && room.status != "FINISHED") {
                roomRef.update(
                    mapOf("memberUids" to remaining, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            roomRef.collection("players").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomPath)
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<MatchRoom?> =
        db.collection("rooms").document(roomCode.uppercase())
            .snapshots()
            .map { if (it.exists()) it.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null }

    fun observeRoomPlayers(roomCode: String, userId: String): Flow<List<RoomPlayer>> =
        db.collection("rooms").document(roomCode.uppercase())
            .collection("players")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { it.toObjects(RoomPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeRoomEvents(roomCode: String, userId: String): Flow<List<CombatEvent>> =
        db.collection("rooms").document(roomCode.uppercase())
            .collection("events")
            .whereArrayContains("memberUids", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { it.toObjects(CombatEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun updateHostRoom(roomCode: String, updates: Map<String, Any>): Result<Unit> {
        val code = roomCode.uppercase()
        return try {
            requireUserId()
            val merged = updates.toMutableMap()
            merged["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("rooms").document(code).update(merged).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$code")
            Result.failure(e)
        }
    }

    suspend fun updateMyPlayerState(roomCode: String, updates: Map<String, Any>): Result<Unit> {
        val code = roomCode.uppercase()
        return try {
            val uid = requireUserId()
            val merged = updates.toMutableMap()
            merged["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("rooms").document(code).collection("players").document(uid).update(merged).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$code/players")
            Result.failure(e)
        }
    }

    suspend fun sendCombatEvent(
        roomCode: String,
        targetUid: String,
        memberUids: List<String>,
        eventType: String,
        damage: Int,
        weaponId: String,
        senderName: String
    ): Result<Unit> {
        val code = roomCode.uppercase()
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(code).collection("events").document()
            val payload = mapOf(
                "senderUid" to uid,
                "targetUid" to targetUid.ifBlank { uid },
                "memberUids" to memberUids.take(5),
                "eventType" to eventType,
                "damage" to damage.coerceIn(0, 150),
                "weaponId" to weaponId.ifBlank { "ar_vx7" },
                "senderName" to senderName.ifBlank { "Player" }.take(24),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$code/events")
            Result.failure(e)
        }
    }

    private fun buildPlayerPayload(
        uid: String,
        roomCode: String,
        memberUids: List<String>,
        profile: UserProfile,
        team: String
    ): Map<String, Any> = mapOf(
        "uid" to uid,
        "roomCode" to roomCode,
        "memberUids" to memberUids.take(5),
        "callsign" to profile.callsign.trim().ifBlank { "Player" }.take(20).padEnd(2, 'X'),
        "team" to team,
        "connected" to true,
        "ready" to true,
        "health" to 100,
        "maxHealth" to 100,
        "ammo" to 30,
        "score" to 0,
        "eliminations" to 0,
        "deaths" to 0,
        "shotsFired" to 0,
        "shotsHit" to 0,
        "relX" to 0.0,
        "relZ" to 0.0,
        "gpsAccuracyMeters" to 5.0,
        "weaponId" to profile.primaryWeaponId,
        "skinId" to profile.primarySkinId,
        "characterId" to profile.characterId,
        "outfitId" to profile.outfitId,
        "helmetId" to profile.helmetId,
        "lastFireSeq" to 0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
