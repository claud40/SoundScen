package com.soundscene.app.recognition.movie

import android.util.Base64
import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.data.remote.dto.MovieAudioRecognitionRequestDto
import com.soundscene.app.data.repository.toDomain
import com.soundscene.app.data.repository.toReadableNetworkError
import com.soundscene.app.domain.model.MovieRecognitionResult
import com.soundscene.app.recognition.audio.AudioSampleRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieAudioRecognizer @Inject constructor(
    private val audioSampleRecorder: AudioSampleRecorder,
    private val backendApi: SoundSceneBackendApi
) {
    suspend fun recordAudioSample(
        durationSeconds: Int = 8,
        onProgress: (elapsedSeconds: Int, amplitude: Float) -> Unit
    ): Result<ByteArray> = runCatching {
        audioSampleRecorder.captureWavClip(
            durationSeconds = durationSeconds,
            sampleRate = 16000,
            onProgress = onProgress
        )
    }

    suspend fun recognizeFromAudioBytes(wavBytes: ByteArray): Result<MovieRecognitionResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base64Audio = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
                val response = backendApi.recognizeMovieFromAudio(
                    MovieAudioRecognitionRequestDto(
                        audioBase64 = base64Audio,
                        mimeType = "audio/wav",
                        durationSeconds = 8
                    )
                )
                response.toDomain()
            }.recoverCatching { err ->
                throw IllegalStateException(err.toReadableNetworkError(), err)
            }
        }
}
