package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import com.example.data.model.RingtonePreset
import com.example.data.model.SoundProfile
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

/**
 * Real-time procedural PCM audio synthesizer tuned for pure crystalline / quartz resonance,
 * plus selectable orbital ringtones and device ringtone playback.
 */
class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var beaconJob: Job? = null
    private var activeRingtone: Ringtone? = null
    private val sampleRate = 44100

    fun playDialKey(digit: Char, profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        // Serene C-Lydian crystal frequencies (avoiding arcade/DTMF video-game tones)
        val baseNote = when (digit) {
            '1' -> 1046.50 // C6
            '2' -> 1174.66 // D6
            '3' -> 1318.51 // E6
            '4' -> 1479.98 // F#6
            '5' -> 1567.98 // G6
            '6' -> 1760.00 // A6
            '7' -> 1975.53 // B6
            '8' -> 2093.00 // C7
            '9' -> 2349.32 // D7
            '*' -> 987.77  // B5
            '0' -> 1396.91 // F6 / gentle center
            '#' -> 1661.22 // G#6
            '+' -> 2637.02 // E7
            else -> 1567.98
        }
        val pitchScale = when (profile) {
            SoundProfile.ORBITAL_PURE -> 1.0
            SoundProfile.CYBER_PULSE -> 1.12246 // whole step brighter shimmer
            SoundProfile.STEALTH_LOW -> 0.5     // warm octave-down crystal
        }
        val durationMs = when (profile) {
            SoundProfile.ORBITAL_PURE -> 145
            SoundProfile.CYBER_PULSE -> 175
            SoundProfile.STEALTH_LOW -> 125
        }
        val amp = when (profile) {
            SoundProfile.ORBITAL_PURE -> 0.19
            SoundProfile.CYBER_PULSE -> 0.21
            SoundProfile.STEALTH_LOW -> 0.13
        }

        scope.launch {
            val samples = generateCrystalChime(
                fundamental = baseNote * pitchScale,
                durationMs = durationMs,
                amplitude = amp,
                shimmerIntensity = if (profile == SoundProfile.CYBER_PULSE) 0.34 else 0.20,
            )
            playPcm(samples)
        }
    }

    fun playBackspace(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            val scale = if (profile == SoundProfile.STEALTH_LOW) 0.5 else 1.0
            val first = generateCrystalChime(1174.66 * scale, 70, 0.13, 0.14)
            val second = generateCrystalChime(880.00 * scale, 105, 0.11, 0.10)
            val combined = mixLayered(
                totalDurationMs = 150,
                layers = listOf(0 to first, 38 to second),
            )
            playPcm(combined)
        }
    }

    fun playUiTick(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            val freq = when (profile) {
                SoundProfile.ORBITAL_PURE -> 2349.32
                SoundProfile.CYBER_PULSE -> 2637.02
                SoundProfile.STEALTH_LOW -> 1318.51
            }
            val samples = generateCrystalChime(
                fundamental = freq,
                durationMs = 46,
                amplitude = 0.10,
                shimmerIntensity = 0.12,
            )
            playPcm(samples)
        }
    }

    fun playUplinkSequence(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            val scale = when (profile) {
                SoundProfile.ORBITAL_PURE -> 1.0
                SoundProfile.CYBER_PULSE -> 1.12246
                SoundProfile.STEALTH_LOW -> 0.5
            }
            val amp = if (profile == SoundProfile.STEALTH_LOW) 0.14 else 0.18
            val shimmer = if (profile == SoundProfile.CYBER_PULSE) 0.34 else 0.22

            // Overlapping resonant crystal chord (C6 -> G6 -> B6 -> D7 -> E7)
            val c1 = generateCrystalChime(1046.50 * scale, 520, amp, shimmer)
            val c2 = generateCrystalChime(1567.98 * scale, 560, amp * 0.9, shimmer)
            val c3 = generateCrystalChime(1975.53 * scale, 620, amp * 0.85, shimmer)
            val c4 = generateCrystalChime(2349.32 * scale, 720, amp * 0.80, shimmer)

            val combined = mixLayered(
                totalDurationMs = 980,
                layers = listOf(
                    0 to c1,
                    95 to c2,
                    195 to c3,
                    300 to c4,
                ),
            )
            playPcm(combined)
        }
    }

    fun playTerminate(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        stopBeacon()
        scope.launch {
            val scale = if (profile == SoundProfile.STEALTH_LOW) 0.5 else 1.0
            val c1 = generateCrystalChime(1567.98 * scale, 220, 0.15, 0.18)
            val c2 = generateCrystalChime(1046.50 * scale, 320, 0.14, 0.14)
            val combined = mixLayered(
                totalDurationMs = 420,
                layers = listOf(0 to c1, 90 to c2),
            )
            playPcm(combined)
        }
    }

    fun startIncomingBeacon(
        context: Context? = null,
        ringtone: RingtonePreset = RingtonePreset.CRYSTAL_BEACON,
        systemRingtoneUri: String? = null,
        profile: SoundProfile,
        enabled: Boolean,
        isLiveSystemCall: Boolean = false,
    ) {
        stopBeacon()
        if (!enabled && ringtone != RingtonePreset.SYSTEM_RINGTONE) return

        if (ringtone == RingtonePreset.SYSTEM_RINGTONE) {
            if (context == null) return
            // Avoid double-ringing on the exact default system sound already attached to the call notification channel
            // The telephone service owns live ringing, including the default tone.
            beaconJob = scope.launch {
                val ringtonePlayer = resolveSystemRingtone(context, systemRingtoneUri)
                    ?: resolveSystemRingtone(context, null) ?: return@launch
                ringtonePlayer.audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                activeRingtone = ringtonePlayer
                try {
                    runCatching { ringtonePlayer.play() }
                    while (isActive) {
                        delay(600L)
                        val stillPlaying = runCatching { ringtonePlayer.isPlaying }.getOrDefault(false)
                        if (!stillPlaying && isActive) {
                            runCatching { ringtonePlayer.play() }
                        }
                    }
                } finally {
                    runCatching { ringtonePlayer.stop() }
                    if (activeRingtone === ringtonePlayer) {
                        activeRingtone = null
                    }
                }
            }
            return
        }

        beaconJob = scope.launch {
            val (pattern, pauseMs) = buildRingtonePattern(ringtone, profile)
            while (isActive) {
                playPcm(pattern, if (isLiveSystemCall) AudioAttributes.USAGE_NOTIFICATION_RINGTONE else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                delay(pauseMs)
            }
        }
    }

    fun previewRingtone(
        context: Context,
        ringtone: RingtonePreset,
        systemRingtoneUri: String?,
        profile: SoundProfile,
        onFinished: () -> Unit = {},
    ) {
        stopBeacon()
        beaconJob = scope.launch {
            try {
                if (ringtone == RingtonePreset.SYSTEM_RINGTONE) {
                    val ringtonePlayer = resolveSystemRingtone(context, systemRingtoneUri)
                    if (ringtonePlayer != null) {
                        activeRingtone = ringtonePlayer
                        try {
                            runCatching { ringtonePlayer.play() }
                            delay(3000L)
                        } finally {
                            runCatching { ringtonePlayer.stop() }
                            if (activeRingtone === ringtonePlayer) {
                                activeRingtone = null
                            }
                        }
                    }
                } else {
                    val (pattern, _) = buildRingtonePattern(ringtone, profile)
                    playPcm(pattern)
                }
            } finally {
                if (isActive) {
                    onFinished()
                }
            }
        }
    }

    fun stopBeacon() {
        beaconJob?.cancel()
        beaconJob = null
        activeRingtone?.let { ringtone ->
            runCatching { ringtone.stop() }
        }
        activeRingtone = null
    }

    private fun resolveSystemRingtone(context: Context, systemRingtoneUri: String?): Ringtone? {
        val uri = systemRingtoneUri
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        return runCatching {
            RingtoneManager.getRingtone(context.applicationContext, uri)
        }.getOrNull()
    }

    private fun buildRingtonePattern(
        ringtone: RingtonePreset,
        profile: SoundProfile,
    ): Pair<ShortArray, Long> {
        val scale = when (profile) {
            SoundProfile.ORBITAL_PURE -> 1.0
            SoundProfile.CYBER_PULSE -> 1.12246
            SoundProfile.STEALTH_LOW -> 0.5
        }
        val amp = if (profile == SoundProfile.STEALTH_LOW) 0.15 else 0.20
        val shimmer = if (profile == SoundProfile.CYBER_PULSE) 0.36 else 0.22

        return when (ringtone) {
            RingtonePreset.CRYSTAL_BEACON -> {
                val p1 = generateCrystalChime(1318.51 * scale, 420, amp, shimmer)
                val p2 = generateCrystalChime(1975.53 * scale, 480, amp * 0.9, shimmer)
                val p3 = generateCrystalChime(2637.02 * scale, 580, amp * 0.78, shimmer)
                mixLayered(
                    totalDurationMs = 860,
                    layers = listOf(0 to p1, 130 to p2, 260 to p3),
                ) to 1350L
            }

            RingtonePreset.ORBITAL_AURORA -> {
                val n1 = generateCrystalChime(1046.50 * scale, 580, amp * 0.92, shimmer)
                val n2 = generateCrystalChime(1567.98 * scale, 620, amp * 0.88, shimmer)
                val n3 = generateCrystalChime(2349.32 * scale, 640, amp * 0.82, shimmer)
                val n4 = generateCrystalChime(1975.53 * scale, 640, amp * 0.78, shimmer)
                val n5 = generateCrystalChime(2637.02 * scale, 760, amp * 0.75, shimmer)
                mixLayered(
                    totalDurationMs = 1480,
                    layers = listOf(0 to n1, 180 to n2, 360 to n3, 560 to n4, 740 to n5),
                ) to 1200L
            }

            RingtonePreset.QUANTUM_PULSE -> {
                val p1 = generateCrystalChime(1760.00 * scale, 160, amp, shimmer * 1.1)
                val p2 = generateCrystalChime(2637.02 * scale, 160, amp * 0.85, shimmer * 1.1)
                val p3 = generateCrystalChime(2349.32 * scale, 210, amp * 0.95, shimmer)
                mixLayered(
                    totalDurationMs = 920,
                    layers = listOf(
                        0 to p1,
                        110 to p2,
                        360 to p1,
                        470 to p3,
                        600 to p2,
                    ),
                ) to 950L
            }

            RingtonePreset.SOLAR_WIND -> {
                val w1 = generateCrystalChime(698.46 * scale, 720, amp * 0.95, shimmer * 0.75)
                val w2 = generateCrystalChime(1046.50 * scale, 760, amp * 0.88, shimmer * 0.85)
                val w3 = generateCrystalChime(1567.98 * scale, 820, amp * 0.80, shimmer * 0.90)
                val w4 = generateCrystalChime(1760.00 * scale, 860, amp * 0.72, shimmer * 0.80)
                mixLayered(
                    totalDurationMs = 1420,
                    layers = listOf(0 to w1, 190 to w2, 410 to w3, 620 to w4),
                ) to 1450L
            }

            RingtonePreset.NEBULA_CHIME -> {
                val s1 = generateCrystalChime(1174.66 * scale, 340, amp * 0.92, shimmer)
                val s2 = generateCrystalChime(1479.98 * scale, 360, amp * 0.90, shimmer)
                val s3 = generateCrystalChime(1760.00 * scale, 380, amp * 0.88, shimmer)
                val s4 = generateCrystalChime(2217.46 * scale, 420, amp * 0.82, shimmer)
                val s5 = generateCrystalChime(2637.02 * scale, 520, amp * 0.78, shimmer)
                val s6 = generateCrystalChime(3520.00 * scale, 560, amp * 0.55, shimmer)
                mixLayered(
                    totalDurationMs = 1280,
                    layers = listOf(
                        0 to s1,
                        115 to s2,
                        230 to s3,
                        345 to s4,
                        460 to s5,
                        600 to s6,
                    ),
                ) to 1150L
            }

            RingtonePreset.ECLIPSE_SIGNAL, RingtonePreset.SYSTEM_RINGTONE -> {
                val ping = generateCrystalChime(1760.00 * scale, 420, amp, shimmer * 0.9)
                val echo1 = generateCrystalChime(1760.00 * scale, 380, amp * 0.45, shimmer * 0.7)
                val echo2 = generateCrystalChime(1760.00 * scale, 340, amp * 0.20, shimmer * 0.5)
                mixLayered(
                    totalDurationMs = 1120,
                    layers = listOf(0 to ping, 340 to echo1, 680 to echo2),
                ) to 1500L
            }
        }
    }

    /**
     * Synthesizes a pure glass / quartz crystal chime using a smooth cosine-ramped strike
     * and fast-decaying upper crystal partials over a silky fundamental bell tail.
     */
    private fun generateCrystalChime(
        fundamental: Double,
        durationMs: Int,
        amplitude: Double,
        shimmerIntensity: Double,
    ): ShortArray {
        val count = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val attackSamples = (sampleRate * 0.008).toInt().coerceAtLeast(1) // 8ms silky onset
        val tailSamples = (sampleRate * 0.020).toInt().coerceAtLeast(1)

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / count

            val attackEnv = if (i < attackSamples) {
                val x = i.toDouble() / attackSamples
                0.5 * (1.0 - kotlin.math.cos(PI * x))
            } else 1.0

            val releaseEnv = if (i > count - tailSamples) {
                val x = (count - i).toDouble() / tailSamples
                0.5 * (1.0 - kotlin.math.cos(PI * x))
            } else 1.0

            // Fundamental body + bright octave + fleeting glassy inharmonic shimmer
            val bodyEnv = exp(-5.2 * progress)
            val octaveEnv = exp(-8.5 * progress)
            val glassEnv = exp(-18.0 * progress)

            val f1 = sin(2.0 * PI * fundamental * t) * bodyEnv
            val f2 = sin(2.0 * PI * (fundamental * 2.0) * t) * octaveEnv * shimmerIntensity
            val f3 = sin(2.0 * PI * (fundamental * 3.01) * t) * glassEnv * (shimmerIntensity * 0.55)
            val f4 = sin(2.0 * PI * (fundamental * 4.21) * t) * glassEnv * (shimmerIntensity * 0.25)

            val mixed = (f1 + f2 + f3 + f4) * attackEnv * releaseEnv * amplitude
            val sample = (mixed * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun mixLayered(
        totalDurationMs: Int,
        layers: List<Pair<Int, ShortArray>>,
    ): ShortArray {
        val totalCount = (sampleRate * (totalDurationMs / 1000.0)).toInt().coerceAtLeast(1)
        val accum = IntArray(totalCount)
        for ((offsetMs, buffer) in layers) {
            val startIdx = (sampleRate * (offsetMs / 1000.0)).toInt().coerceAtLeast(0)
            for (i in buffer.indices) {
                val target = startIdx + i
                if (target < totalCount) {
                    accum[target] += buffer[i].toInt()
                }
            }
        }
        return ShortArray(totalCount) { idx ->
            accum[idx].coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private suspend fun playPcm(samples: ShortArray, usage: Int = AudioAttributes.USAGE_ASSISTANCE_SONIFICATION) {
        if (samples.isEmpty()) return
        var audioTrack: AudioTrack? = null
        try {
            val bufferSize = samples.size * 2
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(samples, 0, samples.size)
            audioTrack.play()
            val durationMs = (samples.size * 1000L) / sampleRate + 60L
            delay(durationMs)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Ignore transient audio focus / hardware failures
        } finally {
            audioTrack?.let { track ->
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }
}
