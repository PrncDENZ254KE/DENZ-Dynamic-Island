package com.example.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class AmbientAudioEngine {
    private var playbackJob: Job? = null
    @Volatile
    private var currentBaseFreqHz: Double = 220.0
    @Volatile
    private var currentVolumeGain: Float = 0.2f

    fun startAmbientPad(scope: CoroutineScope, baseFreqHz: Double, volumePercent: Int) {
        currentBaseFreqHz = baseFreqHz
        currentVolumeGain = (volumePercent.coerceIn(0, 100) / 100f) * 0.25f
        if (playbackJob?.isActive == true) return

        playbackJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            runCatching {
                track.play()
                val bufferSamples = 1024
                val pcm = ShortArray(bufferSamples)
                var sampleIndex = 0L

                while (isActive) {
                    val base = currentBaseFreqHz
                    val gain = currentVolumeGain
                    for (i in 0 until bufferSamples) {
                        val t = sampleIndex.toDouble() / sampleRate
                        // Gentle warm fifth + octave ambient synth chord with slow LFO breathing
                        val lfo = 0.65 + 0.35 * sin(2.0 * PI * 0.35 * t)
                        val wave = (
                            0.55 * sin(2.0 * PI * base * t) +
                                0.30 * sin(2.0 * PI * (base * 1.5) * t) +
                                0.15 * sin(2.0 * PI * (base * 2.0) * t)
                            ) * lfo * gain
                        pcm[i] = (wave * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        sampleIndex++
                    }
                    track.write(pcm, 0, pcm.size)
                }
            }

            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    fun updateParameters(baseFreqHz: Double, volumePercent: Int) {
        currentBaseFreqHz = baseFreqHz
        currentVolumeGain = (volumePercent.coerceIn(0, 100) / 100f) * 0.25f
    }

    fun stopAmbientPad() {
        playbackJob?.cancel()
        playbackJob = null
    }

    fun playTimerChime(scope: CoroutineScope) {
        scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val durationSamples = (sampleRate * 0.65).toInt()
            val pcm = ShortArray(durationSamples)
            for (i in 0 until durationSamples) {
                val t = i.toDouble() / sampleRate
                val envelope = (1.0 - (i.toDouble() / durationSamples))
                val tone = (0.6 * sin(2.0 * PI * 587.33 * t) + 0.4 * sin(2.0 * PI * 880.0 * t)) * envelope * 0.3
                pcm[i] = (tone * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            runCatching {
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(700)
                track.stop()
                track.release()
            }
        }
    }
}
