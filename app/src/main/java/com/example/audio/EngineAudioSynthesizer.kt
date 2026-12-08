package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural real-time automotive sound synthesizer:
 * - Multi-harmonic engine RPM & throttle growl
 * - Tire slip screech
 * - Mechanical turn-signal relay click
 * - Dual-tone European horn
 * - Rain patter ambience
 */
class EngineAudioSynthesizer {

    @Volatile
    private var enabled = true

    @Volatile
    private var paused = false

    @Volatile
    private var rpm = 850f

    @Volatile
    private var basePitchHz = 56f

    @Volatile
    private var throttle = 0f

    @Volatile
    private var isSkidding = false

    @Volatile
    private var hornActive = false

    @Volatile
    private var rainActive = false

    @Volatile
    private var signalActive = false

    @Volatile
    private var signalPhase = false

    private var workerThread: Thread? = null
    @Volatile
    private var running = false

    fun updateTelemetry(
        rpm: Float,
        basePitchHz: Float,
        throttle: Float,
        isSkidding: Boolean,
        hornActive: Boolean,
        rainActive: Boolean,
        signalActive: Boolean,
        signalPhase: Boolean
    ) {
        this.rpm = rpm
        this.basePitchHz = basePitchHz
        this.throttle = throttle
        this.isSkidding = isSkidding
        this.hornActive = hornActive
        this.rainActive = rainActive
        this.signalActive = signalActive
        this.signalPhase = signalPhase
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    fun setPaused(paused: Boolean) {
        this.paused = paused
    }

    fun start() {
        if (running) return
        running = true
        workerThread = Thread({
            runSynthesisLoop()
        }, "EngineAudioThread").apply {
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun stop() {
        running = false
        workerThread?.interrupt()
        workerThread = null
    }

    private fun runSynthesisLoop() {
        val sampleRate = 22050
        val chunkSamples = 512
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkSamples * 4)

        val track = try {
            AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        try {
            track.play()
        } catch (_: Throwable) {
            track.release()
            return
        }

        val pcm = ShortArray(chunkSamples)
        var enginePhase = 0.0
        var hornPhase1 = 0.0
        var hornPhase2 = 0.0
        var screechPhase = 0.0
        var lastSignalPhase = false
        var clickEnvelope = 0f
        var rainFilter = 0f
        val rnd = Random(77)

        while (running && !Thread.currentThread().isInterrupted) {
            if (!enabled || paused) {
                pcm.fill(0)
                try {
                    track.write(pcm, 0, pcm.size)
                    Thread.sleep(24)
                } catch (_: Throwable) {
                    break
                }
                continue
            }

            val curRpm = rpm.coerceIn(750f, 7500f)
            val freq = (basePitchHz * (curRpm / 1400f)).coerceIn(28f, 340f)
            val engineStep = 2.0 * PI * freq / sampleRate
            val load = 0.45f + throttle * 0.55f

            val sigNow = signalActive && signalPhase
            if (signalActive && sigNow != lastSignalPhase) {
                clickEnvelope = 1.0f
            }
            lastSignalPhase = sigNow

            for (i in 0 until chunkSamples) {
                enginePhase += engineStep
                if (enginePhase > 2.0 * PI) enginePhase -= 2.0 * PI

                // Multi-harmonic engine note
                val h1 = sin(enginePhase) * 0.50
                val h2 = sin(enginePhase * 2.0) * 0.30
                val h3 = sin(enginePhase * 3.0) * (0.14 + throttle * 0.16)
                val h4 = sin(enginePhase * 4.0) * (0.06 + throttle * 0.10)
                var sample = (h1 + h2 + h3 + h4).toFloat() * 0.16f * load

                // Horn (dual-tone F#4 + A#4 approx)
                if (hornActive) {
                    hornPhase1 += 2.0 * PI * 375.0 / sampleRate
                    hornPhase2 += 2.0 * PI * 472.0 / sampleRate
                    if (hornPhase1 > 2.0 * PI) hornPhase1 -= 2.0 * PI
                    if (hornPhase2 > 2.0 * PI) hornPhase2 -= 2.0 * PI
                    sample += ((sin(hornPhase1) + sin(hornPhase2)) * 0.18).toFloat()
                }

                // Tire screech
                if (isSkidding) {
                    screechPhase += 2.0 * PI * 1420.0 / sampleRate
                    if (screechPhase > 2.0 * PI) screechPhase -= 2.0 * PI
                    val jitter = (rnd.nextFloat() - 0.5f) * 0.08f
                    sample += sin(screechPhase).toFloat() * 0.09f + jitter
                }

                // Rain hiss
                if (rainActive) {
                    val white = rnd.nextFloat() * 2f - 1f
                    rainFilter = rainFilter * 0.86f + white * 0.14f
                    sample += rainFilter * 0.065f
                }

                // Turn-signal relay tick-tock
                if (clickEnvelope > 0.005f) {
                    val clickTone = sin(i * 0.9f) * clickEnvelope * 0.22f
                    sample += clickTone
                    clickEnvelope *= 0.965f
                }

                val clamped = (sample.coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
                pcm[i] = clamped
            }

            try {
                track.write(pcm, 0, pcm.size)
            } catch (_: Throwable) {
                break
            }
        }

        try {
            track.stop()
            track.release()
        } catch (_: Throwable) {
        }
    }
}
