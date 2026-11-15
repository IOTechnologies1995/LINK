package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
 * Real-time procedural PCM audio synthesizer tuned for pure crystalline / quartz resonance.
 */
class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var beaconJob: Job? = null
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

    fun startIncomingBeacon(profile: SoundProfile, enabled: Boolean) {
        stopBeacon()
        if (!enabled) return
        beaconJob = scope.launch {
            val scale = when (profile) {
                SoundProfile.ORBITAL_PURE -> 1.0
                SoundProfile.CYBER_PULSE -> 1.12246
                SoundProfile.STEALTH_LOW -> 0.5
            }
            val amp = if (profile == SoundProfile.STEALTH_LOW) 0.14 else 0.19
            val shimmer = if (profile == SoundProfile.CYBER_PULSE) 0.34 else 0.22

            val p1 = generateCrystalChime(1318.51 * scale, 420, amp, shimmer)
            val p2 = generateCrystalChime(1975.53 * scale, 480, amp * 0.9, shimmer)
            val p3 = generateCrystalChime(2637.02 * scale, 580, amp * 0.75, shimmer)
            val pattern = mixLayered(
                totalDurationMs = 820,
                layers = listOf(0 to p1, 130 to p2, 260 to p3),
            )

            while (isActive) {
                playPcm(pattern)
                delay(1450)
            }
        }
    }

    fun stopBeacon() {
        beaconJob?.cancel()
        beaconJob = null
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

    private suspend fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        var audioTrack: AudioTrack? = null
        try {
            val bufferSize = samples.size * 2
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
