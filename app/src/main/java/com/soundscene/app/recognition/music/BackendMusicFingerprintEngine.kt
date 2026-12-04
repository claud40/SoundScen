package com.soundscene.app.recognition.music

import android.util.Base64
import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.data.remote.dto.MusicRecognitionRequestDto
import com.soundscene.app.data.remote.dto.MusicRecognitionResponseDto
import com.soundscene.app.data.repository.toReadableNetworkError
import com.soundscene.app.recognition.audio.AudioSampleRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates Android AudioRecord capture, secure audio upload to SoundScene's backend,
 * and result normalization without embedding third-party API credentials in the app.
 */
@Singleton
class BackendMusicFingerprintEngine @Inject constructor(
    private val audioSampleRecorder: AudioSampleRecorder,
    private val backendApi: SoundSceneBackendApi,
    private val resultProcessor: MusicRecognitionResultProcessor,
    private val json: Json
) : MusicFingerprintEngine {

    override suspend fun recognizeFromMicrophone(
        onListeningProgress: (elapsedSeconds: Int, amplitude: Float) -> Unit,
        onUploadingForMatch: () -> Unit
    ): MusicMatchOutcome = withContext(Dispatchers.IO) {
        try {
            val wavBytes = audioSampleRecorder.captureWavClip(
                durationSeconds = SAMPLE_DURATION_SECONDS,
                sampleRate = SAMPLE_RATE_HZ,
                onProgress = onListeningProgress
            )

            if (wavBytes.size <= WAV_HEADER_BYTES) {
                return@withContext MusicMatchOutcome.Failed(
                    "No microphone audio could be captured. Check your microphone and try again."
                )
            }

            onUploadingForMatch()

            val base64Audio = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
            val response = backendApi.recognizeMusic(
                MusicRecognitionRequestDto(
                    audioBase64 = base64Audio,
                    mimeType = "audio/wav",
                    durationSeconds = SAMPLE_DURATION_SECONDS
                )
            )

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return@withContext MusicMatchOutcome.Failed("Empty response from music recognition backend.")
                return@withContext resultProcessor.process(body)
            }

            if (response.code() == 503) {
                val rawErr = runCatching { response.errorBody()?.string() }.getOrNull()
                val parsed = rawErr?.let {
                    runCatching { json.decodeFromString<MusicRecognitionResponseDto>(it) }.getOrNull()
                }
                if (parsed != null) {
                    return@withContext resultProcessor.process(parsed)
                }
                return@withContext MusicMatchOutcome.ProviderNotConfigured(
                    "Music fingerprinting provider is not configured yet on the SoundScene backend."
                )
            }

            throw HttpException(response)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (t: Throwable) {
            MusicMatchOutcome.Failed(
                error = t.toReadableNetworkError(),
                isNetworkError = true
            )
        }
    }

    private companion object {
        const val SAMPLE_DURATION_SECONDS = 8
        const val SAMPLE_RATE_HZ = 16000
        const val WAV_HEADER_BYTES = 44
    }
}
