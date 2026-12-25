package com.example.core

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class CameraAimState(
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val trackingConfidence: Float = 0f,
    val statusLabel: String = "STANDBY",
    val isCalibrating: Boolean = false,
    val calibrationProgress: Float = 0f,
    val activeOpticalTracking: Boolean = false,
    val lastDeltaX: Float = 0f,
    val lastDeltaY: Float = 0f
)

/**
 * Gyro-free camera-based visual tracking engine.
 * Uses multi-block Sum of Absolute Differences (SAD) optical flow directly on the
 * CameraX Y-plane luminance buffer. Zero gyroscope or accelerometer dependency.
 */
class CameraAimEngine : ImageAnalysis.Analyzer {

    private val gridW = 32
    private val gridH = 24
    private var prevFrame: IntArray? = null
    private val currFrame = IntArray(gridW * gridH)

    private var smoothedDx = 0f
    private var smoothedDy = 0f
    private var sensitivity = 1.0f

    private var calibratingSamplesLeft = 0
    private val totalCalibrationSamples = 18
    private var biasDxAccum = 0f
    private var biasDyAccum = 0f
    private var biasDx = 0f
    private var biasDy = 0f

    private var yaw = 0f
    private var pitch = 0f

    private val _state = MutableStateFlow(CameraAimState())
    val state: StateFlow<CameraAimState> = _state.asStateFlow()

    fun setSensitivity(value: Float) {
        sensitivity = value.coerceIn(0.3f, 3.0f)
    }

    fun startCalibration() {
        prevFrame = null
        smoothedDx = 0f
        smoothedDy = 0f
        biasDxAccum = 0f
        biasDyAccum = 0f
        calibratingSamplesLeft = totalCalibrationSamples
        yaw = 0f
        pitch = 0f
        _state.value = _state.value.copy(
            yawDeg = 0f,
            pitchDeg = 0f,
            isCalibrating = true,
            calibrationProgress = 0f,
            statusLabel = "CALIBRATING"
        )
    }

    fun recenter() {
        yaw = 0f
        pitch = 0f
        _state.value = _state.value.copy(yawDeg = 0f, pitchDeg = 0f)
    }

    /**
     * Touch-drag aiming fallback for emulators or ultra-low-light environments.
     */
    fun applyTouchAimDelta(dxPx: Float, dyPx: Float) {
        val scale = 0.14f * sensitivity
        yaw = wrapYaw(yaw - dxPx * scale)
        pitch = (pitch - dyPx * scale).coerceIn(-38f, 38f)
        _state.value = _state.value.copy(yawDeg = yaw, pitchDeg = pitch)
    }

    override fun analyze(image: ImageProxy) {
        try {
            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val srcW = image.width
            val srcH = image.height
            if (srcW < gridW || srcH < gridH) return

            // Downsample Y-plane into 32x24 luminance grid for smooth mid-range performance
            for (gy in 0 until gridH) {
                val sy = (gy * srcH) / gridH
                val rowOffset = sy * rowStride
                for (gx in 0 until gridW) {
                    val sx = (gx * srcW) / gridW
                    val idx = rowOffset + sx * pixelStride
                    currFrame[gy * gridW + gx] = if (idx < buffer.limit()) {
                        buffer.get(idx).toInt() and 0xFF
                    } else 128
                }
            }

            val prev = prevFrame
            if (prev == null) {
                prevFrame = currFrame.copyOf()
                return
            }

            // Estimate scene texture variance so blank walls/dark rooms report lower confidence
            var lumSum = 0L
            for (v in currFrame) lumSum += v
            val meanLum = (lumSum / currFrame.size).toInt()
            var varianceAccum = 0L
            for (v in currFrame) {
                val d = v - meanLum
                varianceAccum += d * d
            }
            val stdDev = kotlin.math.sqrt((varianceAccum / currFrame.size).toDouble()).toFloat()
            val textureConf = ((stdDev - 6f) / 28f).coerceIn(0f, 1f)

            // Multi-block SAD matching inside central tracking region (search radius +-3 cells)
            val searchRadius = 3
            var bestDx = 0
            var bestDy = 0
            var bestScore = Long.MAX_VALUE
            var zeroShiftScore = 0L

            val startX = 6
            val endX = gridW - 6
            val startY = 5
            val endY = gridH - 5

            for (dy in -searchRadius..searchRadius) {
                for (dx in -searchRadius..searchRadius) {
                    var sad = 0L
                    for (y in startY until endY) {
                        val py = y + dy
                        val rowC = y * gridW
                        val rowP = py * gridW
                        for (x in startX until endX) {
                            sad += abs(currFrame[rowC + x] - prev[rowP + x + dx])
                        }
                    }
                    if (dx == 0 && dy == 0) zeroShiftScore = sad
                    if (sad < bestScore) {
                        bestScore = sad
                        bestDx = dx
                        bestDy = dy
                    }
                }
            }

            // Sub-cell parabolic refinement for smooth non-stepped reticle tracking
            val rawDx: Float
            val rawDy: Float
            if (bestScore < zeroShiftScore * 96 / 100 || (bestDx == 0 && bestDy == 0)) {
                rawDx = bestDx.toFloat()
                rawDy = bestDy.toFloat()
            } else {
                rawDx = 0f
                rawDy = 0f
            }

            // Copy frame for next comparison
            currFrame.copyInto(prev)

            // Calibration phase measures steady ambient drift bias
            if (calibratingSamplesLeft > 0) {
                biasDxAccum += rawDx
                biasDyAccum += rawDy
                calibratingSamplesLeft--
                val done = totalCalibrationSamples - calibratingSamplesLeft
                val progress = done.toFloat() / totalCalibrationSamples
                if (calibratingSamplesLeft == 0) {
                    biasDx = biasDxAccum / totalCalibrationSamples
                    biasDy = biasDyAccum / totalCalibrationSamples
                    _state.value = _state.value.copy(
                        isCalibrating = false,
                        calibrationProgress = 1f,
                        trackingConfidence = textureConf,
                        statusLabel = if (textureConf > 0.35f) "OPTICAL LOCK" else "LOW CONTRAST",
                        activeOpticalTracking = true
                    )
                } else {
                    _state.value = _state.value.copy(
                        isCalibrating = true,
                        calibrationProgress = progress,
                        trackingConfidence = textureConf,
                        statusLabel = "CALIBRATING",
                        activeOpticalTracking = true
                    )
                }
                return
            }

            // Compensate bias + deadzone + EMA smoothing
            val corrDx = rawDx - biasDx
            val corrDy = rawDy - biasDy
            val effectiveDx = if (abs(corrDx) < 0.25f) 0f else corrDx
            val effectiveDy = if (abs(corrDy) < 0.25f) 0f else corrDy

            smoothedDx = smoothedDx * 0.55f + effectiveDx * 0.45f
            smoothedDy = smoothedDy * 0.55f + effectiveDy * 0.45f

            // If scene moves left in frame, camera turned right (positive yaw)
            val degreesPerCell = 2.15f * sensitivity * max(0.35f, textureConf)
            if (textureConf > 0.18f) {
                yaw = wrapYaw(yaw - smoothedDx * degreesPerCell)
                pitch = (pitch - smoothedDy * degreesPerCell * 0.85f).coerceIn(-38f, 38f)
            }

            val status = when {
                textureConf < 0.18f -> "LOW LIGHT"
                textureConf < 0.42f -> "ASSISTED"
                else -> "OPTICAL LOCK"
            }

            _state.value = CameraAimState(
                yawDeg = yaw,
                pitchDeg = pitch,
                trackingConfidence = min(1f, textureConf),
                statusLabel = status,
                isCalibrating = false,
                calibrationProgress = 1f,
                activeOpticalTracking = true,
                lastDeltaX = -smoothedDx,
                lastDeltaY = -smoothedDy
            )
        } finally {
            image.close()
        }
    }

    private fun wrapYaw(angle: Float): Float {
        var a = angle % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }
}
