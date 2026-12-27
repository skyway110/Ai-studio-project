package com.example.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin procedural AudioTrack synthesizer delivering:
 * - Soft ambient Persian Dastgah (Homayoun / Shur inspired) drone + Santur/Setar plucked harmonics + Ney shimmer
 * - Crisp paper page-turning SFX
 * - Subtle golden chime SFX
 * Never autoplays without explicit user action.
 */
class PersianSoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var musicVolume: Float = 0.45f
    @Volatile
    private var sfxVolume: Float = 0.7f
    @Volatile
    private var sfxEnabled: Boolean = true
    @Volatile
    private var musicRunning: Boolean = false

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    // Persian Homayoun / Shur-inspired frequencies (in Hz)
    private val scaleNotes = doubleArrayOf(
        220.0, // A3
        246.94, // B3
        261.63, // C4
        293.66, // D4
        329.63, // E4
        349.23, // F4
        392.00, // G4
        440.00  // A4
    )

    fun updateVolumes(musicVol: Float, sfxVol: Float, sfxOn: Boolean) {
        musicVolume = musicVol.coerceIn(0f, 1f)
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        sfxEnabled = sfxOn
    }

    fun setMusicEnabled(enabled: Boolean) {
        if (enabled && !musicRunning) {
            startAmbientMusic()
        } else if (!enabled && musicRunning) {
            stopAmbientMusic()
        }
    }

    private fun startAmbientMusic() {
        musicRunning = true
        musicJob = scope.launch {
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                musicTrack = track
                track.play()

                val chunkSize = 1024
                val pcm = ShortArray(chunkSize)
                var sampleIndex = 0L
                var nextPluckAt = sampleRate / 2L
                var activeFreq = 293.66
                var pluckStartSample = 0L
                val rng = Random(System.currentTimeMillis())

                while (isActive && musicRunning) {
                    val vol = musicVolume
                    for (i in 0 until chunkSize) {
                        val t = sampleIndex.toDouble() / sampleRate
                        if (sampleIndex >= nextPluckAt) {
                            activeFreq = scaleNotes[rng.nextInt(scaleNotes.size)]
                            pluckStartSample = sampleIndex
                            nextPluckAt = sampleIndex + (sampleRate * (1.8 + rng.nextDouble() * 2.2)).toLong()
                        }

                        // Soft warm drone (A2 + E3 fifth)
                        val drone = (sin(2.0 * PI * 110.0 * t) * 0.22 +
                            sin(2.0 * PI * 164.81 * t) * 0.14) *
                            (0.85 + 0.15 * sin(2.0 * PI * 0.12 * t))

                        // Delicate Santur / Setar plucked harmonic
                        val dt = (sampleIndex - pluckStartSample).coerceAtLeast(0).toDouble() / sampleRate
                        val env = exp(-dt * 2.2) * (1.0 - exp(-dt * 120.0))
                        val santur = (sin(2.0 * PI * activeFreq * dt) * 0.5 +
                            sin(2.0 * PI * activeFreq * 2.0 * dt) * 0.22 +
                            sin(2.0 * PI * activeFreq * 3.0 * dt) * 0.08) * env * 0.35

                        // Subtle Ney-like breath tone
                        val neyMod = sin(2.0 * PI * 0.07 * t)
                        val ney = if (neyMod > 0.2) {
                            sin(2.0 * PI * 440.0 * t) * (neyMod - 0.2) * 0.08
                        } else 0.0

                        val sample = ((drone + santur + ney) * vol * 0.55).coerceIn(-0.95, 0.95)
                        pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Exception) {
                // Gracefully stop audio on devices lacking audio mixer
            } finally {
                stopAndReleaseTrack()
            }
        }
    }

    fun stopAmbientMusic() {
        musicRunning = false
        musicJob?.cancel()
        musicJob = null
        stopAndReleaseTrack()
    }

    private fun stopAndReleaseTrack() {
        try {
            musicTrack?.pause()
            musicTrack?.flush()
            musicTrack?.release()
        } catch (_: Exception) {
        } finally {
            musicTrack = null
        }
    }

    fun playPageTurn() {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        val vol = sfxVolume
        scope.launch {
            val durationSamples = (sampleRate * 0.32).toInt()
            val pcm = ShortArray(durationSamples)
            val rng = Random(System.nanoTime())
            var prev = 0.0
            for (i in 0 until durationSamples) {
                val p = i.toDouble() / durationSamples
                val env = sin(PI * p) * exp(-p * 1.4)
                val white = rng.nextDouble(-1.0, 1.0)
                // Band-shaped parchment brush noise
                val filtered = (white - prev) * 0.55
                prev = white * 0.45
                val sample = (filtered * env * vol * 0.55).coerceIn(-0.95, 0.95)
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playOneShot(pcm)
        }
    }

    fun playGoldenChime() {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        val vol = sfxVolume
        scope.launch {
            val durationSamples = (sampleRate * 0.85).toInt()
            val pcm = ShortArray(durationSamples)
            for (i in 0 until durationSamples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 3.8) * (1.0 - exp(-t * 160.0))
                val wave = sin(2.0 * PI * 587.33 * t) * 0.45 +
                    sin(2.0 * PI * 880.0 * t) * 0.30 +
                    sin(2.0 * PI * 1174.66 * t) * 0.18
                val sample = (wave * env * vol * 0.35).coerceIn(-0.95, 0.95)
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playOneShot(pcm)
        }
    }

    private fun playOneShot(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
        } catch (_: Exception) {
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        stopAmbientMusic()
    }
}
