package com.example.system

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.example.model.VoicePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Local voice recorder & DSP effect preview engine.
 * Records PCM audio via AudioRecord and plays back processed audio via AudioTrack
 * using pitch shifting, ring modulation, echo delay, and soft clipping.
 */
class VoiceEffectsEngine {

    private val sampleRate = 22050
    @Volatile
    private var recording = false
    private var lastCapturedSamples: ShortArray = ShortArray(0)
    @Volatile
    private var activeTrack: AudioTrack? = null

    fun hasRecording(): Boolean = lastCapturedSamples.isNotEmpty()

    @SuppressLint("MissingPermission")
    suspend fun recordForPreview(
        maxDurationMs: Long = 5000L,
        onLevel: (Float) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) return@withContext false

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        }.getOrNull() ?: return@withContext false

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext false
        }

        val collected = ArrayList<Short>(sampleRate * 5)
        val chunk = ShortArray(minBuf / 2)
        val startMs = System.currentTimeMillis()
        recording = true

        try {
            recorder.startRecording()
            while (recording && (System.currentTimeMillis() - startMs) < maxDurationMs) {
                val read = recorder.read(chunk, 0, chunk.size)
                if (read > 0) {
                    var peak = 0
                    for (i in 0 until read) {
                        val s = chunk[i]
                        collected.add(s)
                        val a = kotlin.math.abs(s.toInt())
                        if (a > peak) peak = a
                    }
                    onLevel((peak / 32768f).coerceIn(0f, 1f))
                }
            }
        } catch (_: Throwable) {
            // Gracefully stop if mic interrupted
        } finally {
            recording = false
            runCatching { recorder.stop() }
            recorder.release()
            onLevel(0f)
        }

        if (collected.size < sampleRate / 5) return@withContext false
        lastCapturedSamples = collected.toShortArray()
        true
    }

    fun stopRecording() {
        recording = false
    }

    fun stopPlayback() {
        activeTrack?.let {
            runCatching {
                it.pause()
                it.flush()
                it.stop()
                it.release()
            }
        }
        activeTrack = null
    }

    suspend fun playWithPreset(preset: VoicePreset): Boolean = withContext(Dispatchers.IO) {
        val raw = lastCapturedSamples
        if (raw.isEmpty()) return@withContext false
        stopPlayback()

        val processed = applyEffect(raw, preset)
        val outSampleRate = (sampleRate * preset.pitchFactor.coerceIn(0.55f, 1.85f)).toInt()
        val bufSize = processed.size * 2

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(outSampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufSize.coerceAtLeast(4096))
                .build()
        }.getOrNull() ?: return@withContext false

        activeTrack = track
        return@withContext try {
            track.write(processed, 0, processed.size)
            track.play()
            val durationMs = ((processed.size * 1000L) / outSampleRate) + 120L
            Thread.sleep(durationMs.coerceAtMost(8000L))
            true
        } catch (_: Throwable) {
            false
        } finally {
            stopPlayback()
        }
    }

    private fun applyEffect(input: ShortArray, preset: VoicePreset): ShortArray {
        val delaySamples = (sampleRate * 0.17f).toInt()
        val extraTail = if (preset.echoMix > 0f) delaySamples * 2 else 0
        val out = ShortArray(input.size + extraTail)
        val floatBuf = FloatArray(out.size)

        for (i in out.indices) {
            var sample = if (i < input.size) input[i] / 32768f else 0f

            if (preset.ringModHz > 0f) {
                val mod = sin(2.0 * PI * preset.ringModHz * i / sampleRate).toFloat()
                sample = sample * 0.55f + (sample * mod) * 0.65f
            }

            if (preset.drive > 1.01f) {
                sample = tanh(sample * preset.drive)
            } else {
                sample *= preset.drive
            }

            if (preset.echoMix > 0f && i >= delaySamples) {
                sample += floatBuf[i - delaySamples] * preset.echoMix
            }

            val clamped = sample.coerceIn(-0.98f, 0.98f)
            floatBuf[i] = clamped
            out[i] = (clamped * 32767f).toInt().toShort()
        }
        return out
    }
}
