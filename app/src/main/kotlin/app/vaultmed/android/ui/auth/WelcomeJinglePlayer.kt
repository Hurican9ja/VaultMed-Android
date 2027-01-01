package app.vaultmed.android.ui.auth

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Rich, studio-style warm electric-piano + soft airy pad jingle (3.8s, F Major 9).
 * Synthesized purely in Kotlin (0 asset files, ~3 KB code):
 *  - Subtle detuned chorus pairs for organic warmth (not flat sine beeps)
 *  - Soft Rhodes-like harmonic blend (fundamental + warm 2nd + whisper 3rd)
 *  - Built-in multi-tap early-reflection reverb tail
 *  - Beat-locked to FreshInstallIntro choreography:
 *      0.00s: Horizon bloom (F2/C3/A3 lush pad swell)
 *      0.55s: Care Pocket lands (A4 warm tine)
 *      0.88s: Pocket settles (C5 warm tine)
 *      1.28s: Heart lub-dub bloom (F5 + Fmaj9 shimmer chord)
 *      1.56s: Second heartbeat sparkle (G5 + A5 soft bell)
 *      2.22s: Wordmark glow (E5 -> C5 -> F5 resolving cadence)
 *      3.10s-3.80s: Warm reverb bloom seamlessly bridges into Slide 1!
 */
object WelcomeJinglePlayer {
    private const val SAMPLE_RATE = 44_100
    private const val DURATION_SEC = 3.85

    private data class Voice(
        val startSec: Double,
        val freqHz: Double,
        val durationSec: Double,
        val amp: Double,
        val attackSec: Double,
        val decay: Double,
        val h2: Double,
        val h3: Double,
        val detune: Double = 0.0022,
    )

    // Lush F Major 9 voicing (calm, reassuring, Apple-like human warmth)
    private val VOICES = listOf(
        // Beat 1: Soft rising ambient bed
        Voice(0.02, 174.61, 3.60, 0.14, 0.38, 0.65, 0.18, 0.04, 0.0028), // F3
        Voice(0.10, 261.63, 3.45, 0.10, 0.42, 0.70, 0.14, 0.03, 0.0024), // C4
        Voice(0.18, 329.63, 3.30, 0.07, 0.45, 0.78, 0.10, 0.02, 0.0020), // E4 (maj7 air)

        // Beat 2: Care Pocket descends & settles (tactile marimba-Rhodes tines)
        Voice(0.55, 440.00, 1.35, 0.18, 0.014, 3.0, 0.24, 0.07, 0.0018), // A4
        Voice(0.88, 523.25, 1.35, 0.19, 0.014, 2.8, 0.22, 0.06, 0.0018), // C5

        // Beat 3: Coral Heart lub-dub bloom (warm Fmaj9 chord lift)
        Voice(1.28, 698.46, 1.90, 0.21, 0.018, 2.2, 0.20, 0.05, 0.0020), // F5 (lub)
        Voice(1.28, 349.23, 2.40, 0.12, 0.080, 1.2, 0.14, 0.03, 0.0025), // F4 body
        Voice(1.28, 440.00, 2.30, 0.09, 0.100, 1.3, 0.12, 0.02, 0.0022), // A4 warmth
        Voice(1.56, 783.99, 1.50, 0.13, 0.016, 2.8, 0.18, 0.06, 0.0018), // G5 (9th dub)
        Voice(1.74, 880.00, 1.55, 0.09, 0.022, 2.9, 0.14, 0.04, 0.0016), // A5 whisper bell

        // Beat 4: Wordmark & Slide 1 gentle resolving bloom
        Voice(2.22, 659.25, 1.05, 0.11, 0.018, 3.2, 0.16, 0.04, 0.0018), // E5
        Voice(2.46, 523.25, 1.25, 0.14, 0.018, 2.6, 0.18, 0.04, 0.0020), // C5
        Voice(2.70, 698.46, 1.15, 0.15, 0.024, 2.3, 0.16, 0.04, 0.0022), // F5 warm close
    )

    @Volatile
    private var activeTrack: AudioTrack? = null

    fun canPlayAudibly(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return false
        return am.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
    }

    suspend fun play(context: Context) {
        if (!canPlayAudibly(context)) return
        val pcm = withContext(Dispatchers.Default) { synthesizePcm() }
        withContext(Dispatchers.IO) {
            runCatching {
                stop()
                val byteCount = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                activeTrack = track
                track.play()
            }
        }
    }

    fun stop() {
        runCatching {
            activeTrack?.let { t ->
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    t.pause()
                    t.flush()
                }
                t.release()
            }
        }
        activeTrack = null
    }

    private fun synthesizePcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * DURATION_SEC).toInt()
        val dry = DoubleArray(totalSamples)

        for (v in VOICES) {
            val startIdx = (v.startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
            val len = (v.durationSec * SAMPLE_RATE).toInt()
            val endIdx = (startIdx + len).coerceAtMost(totalSamples)
            val wL = 2.0 * PI * (v.freqHz * (1.0 - v.detune))
            val wR = 2.0 * PI * (v.freqHz * (1.0 + v.detune))
            val w2 = 4.0 * PI * v.freqHz
            val w3 = 6.0 * PI * v.freqHz

            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / SAMPLE_RATE
                val attack = if (t < v.attackSec) {
                    val x = t / v.attackSec
                    x * x * (3.0 - 2.0 * x) // smoothstep attack (zero transient pop)
                } else {
                    1.0
                }
                val release = if (t > v.durationSec - 0.18) {
                    ((v.durationSec - t) / 0.18).coerceIn(0.0, 1.0)
                } else {
                    1.0
                }
                val env = attack * release * exp(-v.decay * t)
                val body = 0.5 * (sin(wL * t) + sin(wR * t))
                // Fast-decaying gentle upper harmonics mimic real warm electric piano tines
                val upper = (v.h2 * exp(-3.4 * t) * sin(w2 * t)) + (v.h3 * exp(-5.0 * t) * sin(w3 * t))
                dry[i] += (body + upper) * v.amp * env
            }
        }

        // Built-in warm room early-reflection reverb (4 gentle taps)
        val taps = arrayOf(
            (SAMPLE_RATE * 0.067).toInt() to 0.24,
            (SAMPLE_RATE * 0.131).toInt() to 0.16,
            (SAMPLE_RATE * 0.219).toInt() to 0.11,
            (SAMPLE_RATE * 0.347).toInt() to 0.07,
        )
        val wet = DoubleArray(totalSamples)
        for (i in 0 until totalSamples) {
            var acc = dry[i]
            for ((delaySamp, gain) in taps) {
                if (i >= delaySamp) acc += dry[i - delaySamp] * gain
            }
            wet[i] = acc
        }

        // Gentle soft-clip warmth + 380ms silk tail fade
        val fadeOut = (SAMPLE_RATE * 0.38).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            var s = wet[i] * 0.68
            // Smooth tanh-like soft saturation for analog fullness
            s = s / (1.0 + kotlin.math.abs(s) * 0.35)
            if (i >= totalSamples - fadeOut) {
                val r = (totalSamples - i).toDouble() / fadeOut
                s *= r * r
            }
            out[i] = (s.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
