package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Procedural retro-arcade SFX & ambient chiptune arpeggio synthesizer using AudioTrack.
 */
class SoundEngine {
    enum class Sfx {
        BONK,
        MEGABONK,
        SHOOT,
        SHOTGUN,
        FIRE,
        ZAP,
        DASH,
        BOING,
        SHRINE,
        PICKUP,
        HEAL,
        HURT,
        CRATE,
        LEVEL_UP,
        WAVE_CLEAR,
        GAME_OVER,
        BUY,
        CLICK,
    }

    @Volatile var enabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var isPlayingMusic: Boolean = false
    @Volatile var isBossWave: Boolean = false

    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(3)
    private val musicExec: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor()
    private val arpNotes = doubleArrayOf(261.63, 329.63, 392.0, 523.25, 392.0, 329.63, 293.66, 349.23)
    private var beatIdx = 0

    private val lastPlayedMs = HashMap<Sfx, Long>()
    private val minCooldownMs = mapOf(
        Sfx.SHOOT to 75L,
        Sfx.BONK to 70L,
        Sfx.SHOTGUN to 110L,
        Sfx.FIRE to 120L,
        Sfx.ZAP to 90L,
        Sfx.PICKUP to 45L,
        Sfx.HURT to 180L,
        Sfx.CRATE to 100L,
    )

    private val cache: Map<Sfx, ShortArray> by lazy {
        Sfx.entries.associateWith { synthesize(it) }
    }

    private val arpPcmCache: Map<Int, ShortArray> by lazy {
        val out = HashMap<Int, ShortArray>()
        arpNotes.indices.forEach { idx ->
            out[idx] = synthNote(arpNotes[idx], 0.16f)
            out[idx + 100] = synthNote(arpNotes[idx] * 0.75, 0.16f)
        }
        out
    }

    init {
        musicExec.scheduleAtFixedRate({
            if (enabled && musicEnabled && isPlayingMusic) {
                val key = (beatIdx % arpNotes.size) + if (isBossWave) 100 else 0
                beatIdx++
                playRaw(arpPcmCache[key] ?: return@scheduleAtFixedRate, 0.16f)
            }
        }, 300, 260, TimeUnit.MILLISECONDS)
    }

    fun play(sfx: Sfx, volume: Float = 0.55f) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        val cooldown = minCooldownMs[sfx] ?: 35L
        synchronized(lastPlayedMs) {
            val prev = lastPlayedMs[sfx] ?: 0L
            if (now - prev < cooldown) return
            lastPlayedMs[sfx] = now
        }
        executor.execute {
            val pcm = cache[sfx] ?: return@execute
            playRaw(pcm, volume)
        }
    }

    private fun playRaw(pcm: ShortArray, volume: Float) {
        runCatching {
            val bufferBytes = pcm.size * 2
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
                .setBufferSizeInBytes(bufferBytes.coerceAtLeast(
                    AudioTrack.getMinBufferSize(
                        sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                    )
                ))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.setVolume(volume.coerceIn(0f, 1f))
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 35L)
            track.release()
        }
    }

    fun release() {
        musicExec.shutdownNow()
        executor.shutdownNow()
    }

    private fun synthNote(freq: Double, duration: Float): ShortArray {
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toFloat() / count
            phase += 2.0 * PI * freq / sampleRate
            // Soft triangle wave
            val tri = (2.0 / PI) * kotlin.math.asin(sin(phase))
            val env = exp(-p * 3.8)
            out[i] = (tri * env * Short.MAX_VALUE * 0.4).toInt().toShort()
        }
        return out
    }

    private fun synthesize(sfx: Sfx): ShortArray {
        val duration = when (sfx) {
            Sfx.BONK -> 0.14f
            Sfx.MEGABONK -> 0.28f
            Sfx.SHOOT -> 0.08f
            Sfx.SHOTGUN -> 0.16f
            Sfx.FIRE -> 0.17f
            Sfx.ZAP -> 0.12f
            Sfx.DASH -> 0.13f
            Sfx.BOING -> 0.24f
            Sfx.SHRINE -> 0.38f
            Sfx.PICKUP -> 0.075f
            Sfx.HEAL -> 0.22f
            Sfx.HURT -> 0.18f
            Sfx.CRATE -> 0.13f
            Sfx.LEVEL_UP -> 0.42f
            Sfx.WAVE_CLEAR -> 0.48f
            Sfx.GAME_OVER -> 0.55f
            Sfx.BUY -> 0.16f
            Sfx.CLICK -> 0.045f
        }
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var seed = 1337
        fun noise(): Double {
            seed = seed * 1103515245 + 12345
            return ((seed ushr 16) and 0x7FFF) / 16383.5 - 1.0
        }

        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val p = i.toFloat() / count
            val sample: Double = when (sfx) {
                Sfx.BONK -> {
                    val freq = 230.0 * exp(-p * 3.0) + 75.0
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase) * 0.75 + noise() * 0.25 * exp(-p * 14.0)) * exp(-p * 6.5)
                }
                Sfx.MEGABONK -> {
                    val freq = 180.0 * exp(-p * 2.4) + 48.0
                    phase += 2.0 * PI * freq / sampleRate
                    val ring = sin(2.0 * PI * 420.0 * t) * exp(-p * 10.0) * 0.3
                    (sin(phase) * 0.72 + noise() * 0.4 * exp(-p * 8.0) + ring) * exp(-p * 4.0)
                }
                Sfx.SHOOT -> {
                    val freq = 640.0 * (1.0 - p * 0.65)
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 7.5) * 0.55
                }
                Sfx.SHOTGUN -> {
                    val freq = 160.0 * (1.0 - p * 0.6)
                    phase += 2.0 * PI * freq / sampleRate
                    (noise() * 0.62 + sin(phase) * 0.45) * exp(-p * 6.5)
                }
                Sfx.FIRE -> {
                    val freq = 260.0 * (1.0 - p * 0.68)
                    phase += 2.0 * PI * freq / sampleRate
                    (noise() * 0.48 + sin(phase) * 0.55) * exp(-p * 5.2)
                }
                Sfx.ZAP -> {
                    val freq = 980.0 - 650.0 * p + sin(t * 280.0) * 140.0
                    phase += 2.0 * PI * freq / sampleRate
                    (if (sin(phase) > 0) 0.55 else -0.55) * exp(-p * 5.0)
                }
                Sfx.DASH -> {
                    val freq = 300.0 + 420.0 * p
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase) * 0.6 + noise() * 0.28) * exp(-p * 4.5)
                }
                Sfx.BOING -> {
                    val freq = 210.0 + 470.0 * p + sin(p * 18.0) * 35.0
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 3.0) * 0.62
                }
                Sfx.SHRINE -> {
                    val freq = when {
                        p < 0.35f -> 440.0
                        p < 0.7f -> 660.0
                        else -> 990.0
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.35) * 0.55
                }
                Sfx.PICKUP -> {
                    val freq = if (p < 0.45f) 660.0 else 990.0
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 5.5) * 0.42
                }
                Sfx.HEAL -> {
                    val freq = when {
                        p < 0.33f -> 523.25
                        p < 0.66f -> 659.25
                        else -> 783.99
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.5) * 0.5
                }
                Sfx.HURT -> {
                    val freq = 165.0 - 95.0 * p
                    phase += 2.0 * PI * freq / sampleRate
                    val saw = (phase / PI) % 2.0 - 1.0
                    (saw * 0.5 + noise() * 0.35) * exp(-p * 4.5)
                }
                Sfx.CRATE -> {
                    (noise() * 0.75 + sin(2.0 * PI * 190.0 * t) * 0.4) * exp(-p * 7.5)
                }
                Sfx.LEVEL_UP -> {
                    val freq = when {
                        p < 0.22f -> 523.25
                        p < 0.44f -> 659.25
                        p < 0.66f -> 783.99
                        else -> 1046.5
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.35) * 0.55
                }
                Sfx.WAVE_CLEAR -> {
                    val freq = when {
                        p < 0.25f -> 440.0
                        p < 0.50f -> 554.37
                        p < 0.75f -> 659.25
                        else -> 880.0
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase) * 0.7 + sin(phase * 1.5) * 0.2) * (1.0 - p * 0.45) * 0.52
                }
                Sfx.GAME_OVER -> {
                    val freq = when {
                        p < 0.28f -> 330.0
                        p < 0.56f -> 261.63
                        else -> 196.0
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.65) * 0.55
                }
                Sfx.BUY -> {
                    val freq = if (p < 0.4f) 740.0 else 1108.73
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 4.5) * 0.48
                }
                Sfx.CLICK -> {
                    val freq = 520.0 * (1.0 - p * 0.3)
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 12.0) * 0.4
                }
            }
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.85).toInt().toShort()
        }
        return out
    }
}
