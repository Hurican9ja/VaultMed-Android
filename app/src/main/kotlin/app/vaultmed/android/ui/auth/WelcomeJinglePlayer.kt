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
 * Pure-Kotlin, zero-asset warm marimba + soft pad jingle (3.6s, F Major).
 * Synced directly to FreshInstallIntroScreen choreography beats:
 *  - 0.00s: Horizon bloom (soft C4->F4 pad)
 *  - 0.58s: Care Pocket lands (A4 chime)
 *  - 0.95s: Pocket settles (C5 chime)
 *  - 1.38s: Heart lub-dub bloom (F5 + Fmaj7 shimmer)
 *  - 2.25s: Wordmark reveal (C5 -> A4 -> F5 warm resolving tail to 3.6s)
 *
 * Respects silent/vibrate mode and zero media volume safely.
 */
object WelcomeJinglePlayer {
    private const val SAMPLE_RATE = 44_100
    private const val DURATION_SEC = 3.60

    private data class Note(
        val startSec: Double,
        val freqHz: Double,
        val durationSec: Double,
        val amp: Double,
        val decay: Double,
        val harmonic: Double,
    )

    // Warm F-major friendly medical chime palette (never harsh or corporate)
    private val NOTES = listOf(
        // Beat 1: Soft rising sunrise pad (0.00s - 1.50s)
        Note(0.04, 174.61, 1.80, 0.14, 1.2, 0.12), // F3 warm base
        Note(0.10, 261.63, 1.70, 0.10, 1.4, 0.10), // C4
        // Beat 2: Care Pocket lands (0.58s) + settles (0.95s)
        Note(0.58, 440.00, 0.85, 0.22, 4.2, 0.18), // A4
        Note(0.95, 523.25, 0.85, 0.22, 4.0, 0.18), // C5
        // Beat 3: Heart lub-dub bloom (1.38s) + gentle shimmer (1.68s)
        Note(1.38, 698.46, 1.25, 0.24, 3.2, 0.16), // F5 (lub)
        Note(1.38, 349.23, 2.10, 0.13, 1.6, 0.10), // F4 body
        Note(1.38, 440.00, 2.10, 0.10, 1.7, 0.08), // A4 warmth
        Note(1.38, 659.25, 1.90, 0.08, 1.9, 0.06), // E5 (Fmaj7 air)
        Note(1.66, 783.99, 1.00, 0.14, 4.0, 0.14), // G5 (dub sparkle)
        // Beat 4: Wordmark warm resolution (2.25s -> 3.60s)
        Note(2.24, 659.25, 0.70, 0.15, 4.5, 0.14), // E5
        Note(2.48, 523.25, 0.80, 0.18, 3.8, 0.14), // C5
        Note(2.74, 698.46, 0.86, 0.20, 3.2, 0.12), // F5 final reassuring glow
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
        val mix = DoubleArray(totalSamples)

        for (note in NOTES) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
            val len = (note.durationSec * SAMPLE_RATE).toInt()
            val endIdx = (startIdx + len).coerceAtMost(totalSamples)
            val w1 = 2.0 * PI * note.freqHz
            val w2 = 4.0 * PI * note.freqHz
            val attackSec = 0.016 // 16ms soft hammer attack — zero click

            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / SAMPLE_RATE
                val attack = if (t < attackSec) t / attackSec else 1.0
                val release = if (t > note.durationSec - 0.14) {
                    ((note.durationSec - t) / 0.14).coerceIn(0.0, 1.0)
                } else {
                    1.0
                }
                val env = attack * release * exp(-note.decay * t)
                val tone = sin(w1 * t) + note.harmonic * sin(w2 * t)
                mix[i] += tone * note.amp * env
            }
        }

        // Soft master limiter + gentle 220ms tail fade out
        val fadeOutSamples = (SAMPLE_RATE * 0.22).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            var s = mix[i] * 0.72
            if (i >= totalSamples - fadeOutSamples) {
                s *= (totalSamples - i).toDouble() / fadeOutSamples
            }
            val clamped = s.coerceIn(-0.98, 0.98)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
