package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round

data class ArenaLocationState(
    val relX: Double = 0.0,
    val relZ: Double = 0.0,
    val accuracyMeters: Double = 5.0,
    val speedKmh: Float = 0f,
    val outsideSafeArea: Boolean = false,
    val drivingWarning: Boolean = false,
    val simulatedMode: Boolean = true,
    val hasFix: Boolean = false,
    val statusText: String = "SIMULATED ARENA"
)

/**
 * Privacy-first GPS arena tracker.
 * Converts raw coordinates strictly into quantized relative arena offsets (1m grid).
 * Raw latitude/longitude are NEVER exposed outside this class or transmitted to Firestore.
 */
class GpsArenaTracker(context: Context) {

    private val client: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    private var originLat: Double? = null
    private var originLng: Double? = null
    private var arenaRadiusMeters: Int = 60
    private var isTracking = false

    private val _state = MutableStateFlow(ArenaLocationState())
    val state: StateFlow<ArenaLocationState> = _state.asStateFlow()

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            val oLat = originLat ?: loc.latitude.also { originLat = it }
            val oLng = originLng ?: loc.longitude.also { originLng = it }

            val metersPerDegLat = 111_132.0
            val metersPerDegLng = 111_320.0 * cos(Math.toRadians(oLat))

            // Quantize to 1m grid and clamp inside virtual arena safety range
            val rawX = ((loc.longitude - oLng) * metersPerDegLng)
            val rawZ = ((loc.latitude - oLat) * metersPerDegLat)
            val qX = round(rawX).coerceIn(-500.0, 500.0)
            val qZ = round(rawZ).coerceIn(-500.0, 500.0)
            val dist = hypot(qX, qZ)
            val speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6f) else 0f
            val acc = loc.accuracy.toDouble().coerceIn(1.0, 500.0)
            val driving = speedKmh > 20f
            val outOfBounds = dist > arenaRadiusMeters

            val status = when {
                driving -> "DRIVING DETECTED"
                outOfBounds -> "OUTSIDE SAFE ZONE"
                acc <= 10.0 -> "GPS LOCK ±${acc.toInt()}m"
                acc <= 25.0 -> "GPS GOOD ±${acc.toInt()}m"
                else -> "GPS WEAK ±${acc.toInt()}m"
            }

            _state.value = ArenaLocationState(
                relX = qX,
                relZ = qZ,
                accuracyMeters = acc,
                speedKmh = speedKmh,
                outsideSafeArea = outOfBounds,
                drivingWarning = driving,
                simulatedMode = false,
                hasFix = true,
                statusText = status
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun start(
        useSimulatedArena: Boolean,
        hasLocationPermission: Boolean,
        arenaRadiusMeters: Int = 60
    ) {
        this.arenaRadiusMeters = arenaRadiusMeters.coerceIn(30, 300)
        if (useSimulatedArena || !hasLocationPermission) {
            stop()
            _state.value = ArenaLocationState(
                relX = 0.0,
                relZ = 0.0,
                accuracyMeters = 2.0,
                speedKmh = 0f,
                outsideSafeArea = false,
                drivingWarning = false,
                simulatedMode = true,
                hasFix = true,
                statusText = "SIMULATED ARENA"
            )
            return
        }
        if (isTracking) return
        try {
            val req = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 2500L)
                .setMinUpdateIntervalMillis(1500L)
                .setMaxUpdateDelayMillis(4000L)
                .build()
            client.requestLocationUpdates(req, callback, Looper.getMainLooper())
            isTracking = true
            _state.value = _state.value.copy(
                simulatedMode = false,
                statusText = "ACQUIRING GPS..."
            )
        } catch (_: Exception) {
            _state.value = ArenaLocationState(
                simulatedMode = true,
                hasFix = true,
                statusText = "SIMULATED ARENA"
            )
        }
    }

    fun resetOrigin() {
        originLat = null
        originLng = null
    }

    fun stop() {
        if (!isTracking) return
        try {
            client.removeLocationUpdates(callback)
        } catch (_: Exception) {
            // Safe ignore
        }
        isTracking = false
    }
}
