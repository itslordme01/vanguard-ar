package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.WeaponCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural synthesizer for weapon SFX, hit confirmations, UI clicks,
 * ambient tactical menu pulse, and haptic feedback. No external audio files needed.
 */
class AudioFeedbackManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = false
    @Volatile var hapticsEnabled: Boolean = true

    private val sampleRate = 22050

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun playUiTap() {
        if (sfxEnabled) {
            playBuffer(synthTone(freqStart = 980f, freqEnd = 520f, durationMs = 28, noiseMix = 0.05f, volume = 0.22f))
        }
        vibrateMs(10L)
    }

    fun playWeaponFire(category: WeaponCategory) {
        if (sfxEnabled) {
            val buf = when (category) {
                WeaponCategory.ASSAULT_RIFLE -> synthTone(210f, 65f, 88, 0.58f, 0.45f)
                WeaponCategory.SMG -> synthTone(320f, 110f, 55, 0.48f, 0.35f)
                WeaponCategory.SHOTGUN -> synthTone(135f, 38f, 165, 0.78f, 0.62f)
                WeaponCategory.SNIPER -> synthTone(420f, 45f, 220, 0.65f, 0.65f)
                WeaponCategory.PISTOL -> synthTone(290f, 95f, 65, 0.44f, 0.38f)
                WeaponCategory.REVOLVER -> synthTone(190f, 52f, 145, 0.68f, 0.56f)
                WeaponCategory.EQUIPMENT -> synthTone(180f, 420f, 180, 0.35f, 0.42f)
            }
            playBuffer(buf)
        }
        val vibeMs = when (category) {
            WeaponCategory.SNIPER, WeaponCategory.SHOTGUN -> 42L
            WeaponCategory.REVOLVER -> 32L
            WeaponCategory.SMG -> 14L
            else -> 22L
        }
        vibrateMs(vibeMs)
    }

    fun playReload() {
        if (!sfxEnabled) return
        scope.launch {
            playBuffer(synthTone(640f, 420f, 45, 0.18f, 0.25f))
            delay(140)
            playBuffer(synthTone(380f, 860f, 65, 0.15f, 0.30f))
        }
    }

    fun playHitConfirm() {
        if (sfxEnabled) {
            playBuffer(synthTone(1680f, 1320f, 42, 0.04f, 0.38f))
        }
        vibrateMs(16L)
    }

    fun playElimination() {
        if (sfxEnabled) {
            scope.launch {
                playBuffer(synthTone(880f, 1180f, 70, 0.04f, 0.40f))
                delay(55)
                playBuffer(synthTone(1320f, 1760f, 120, 0.02f, 0.44f))
            }
        }
        vibrateMs(55L)
    }

    fun setMenuMusicActive(enabled: Boolean) {
        musicEnabled = enabled
        if (!enabled) {
            musicJob?.cancel()
            musicJob = null
            return
        }
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val notes = floatArrayOf(110f, 130.81f, 146.83f, 123.47f)
            var idx = 0
            while (isActive && musicEnabled) {
                val freq = notes[idx % notes.size]
                idx++
                playBuffer(synthPad(freq, 950, 0.07f))
                delay(1050)
            }
        }
    }

    fun release() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun vibrateMs(ms: Long) {
        if (!hapticsEnabled || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Exception) {
            // Safe ignore on headless/emulator devices
        }
    }

    private fun synthTone(
        freqStart: Float,
        freqEnd: Float,
        durationMs: Int,
        noiseMix: Float,
        volume: Float
    ): ShortArray {
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 5.2f)
            val tone = sin(phase).toFloat()
            val noise = Random.nextFloat() * 2f - 1f
            val mixed = ((tone * (1f - noiseMix)) + (noise * noiseMix)) * env * volume
            out[i] = (mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthPad(freq: Float, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(PI * t).toFloat()
            val wave = (sin(2.0 * PI * freq * i / sampleRate) * 0.65 +
                sin(2.0 * PI * (freq * 1.5) * i / sampleRate) * 0.35).toFloat()
            out[i] = ((wave * env * volume).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playBuffer(samples: ShortArray) {
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                delay((samples.size * 1000L / sampleRate) + 40L)
                track.release()
            } catch (_: Exception) {
                // Gracefully ignore audio errors on constrained devices
            }
        }
    }
}
