package com.soundscene.app.recognition.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

data class AudioCaptureChunk(
    val pcmBytes: ByteArray,
    val bytesRead: Int,
    val normalizedAmplitude: Float,
    val elapsedSeconds: Int
)

/**
 * Low-level Android AudioRecord wrapper with real-time RMS amplitude calculation
 * and WAV encoding for backend audio analysis.
 */
@Singleton
class AudioSampleRecorder @Inject constructor() {

    @SuppressLint("MissingPermission")
    suspend fun captureWavClip(
        durationSeconds: Int = 8,
        sampleRate: Int = 16000,
        onProgress: (elapsedSeconds: Int, amplitude: Float) -> Unit
    ): ByteArray = withContext(Dispatchers.IO) {
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuffer = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            .coerceAtLeast(4096)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            encoding,
            minBuffer * 2
        )

        check(recorder.state == AudioRecord.STATE_INITIALIZED) {
            "Microphone hardware failed to initialize."
        }

        val pcmStream = ByteArrayOutputStream()
        val readBuffer = ShortArray(minBuffer / 2)
        val totalTargetBytes = durationSeconds * sampleRate * 2 // 16-bit mono = 2 bytes/sample
        val startTime = System.currentTimeMillis()

        try {
            recorder.startRecording()
            while (currentCoroutineContext().isActive && pcmStream.size() < totalTargetBytes) {
                val readSamples = recorder.read(readBuffer, 0, readBuffer.size)
                if (readSamples > 0) {
                    val byteBuffer = ByteBuffer.allocate(readSamples * 2)
                        .order(ByteOrder.LITTLE_ENDIAN)
                    var sumSquares = 0.0
                    for (i in 0 until readSamples) {
                        val sample = readBuffer[i]
                        byteBuffer.putShort(sample)
                        val normalized = sample / 32768.0
                        sumSquares += normalized * normalized
                    }
                    pcmStream.write(byteBuffer.array())
                    val rms = sqrt(sumSquares / readSamples).toFloat().coerceIn(0f, 1f)
                    val elapsed = ((System.currentTimeMillis() - startTime) / 1000L).toInt()
                    onProgress(elapsed, (rms * 3.5f).coerceIn(0.05f, 1f))
                } else if (readSamples < 0) {
                    break
                }
            }
        } finally {
            runCatching {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            }
            recorder.release()
        }

        encodePcmToWav(pcmStream.toByteArray(), sampleRate = sampleRate, channels = 1, bitsPerSample = 16)
    }

    fun encodePcmToWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1.toShort()) // PCM format = 1
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        return ByteArray(header.size + pcmData.size).apply {
            System.arraycopy(header, 0, this, 0, header.size)
            System.arraycopy(pcmData, 0, this, header.size, pcmData.size)
        }
    }
}
