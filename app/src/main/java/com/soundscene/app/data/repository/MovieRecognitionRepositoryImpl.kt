package com.soundscene.app.data.repository

import android.net.Uri
import com.soundscene.app.domain.model.MovieRecognitionResult
import com.soundscene.app.domain.repository.MovieRecognitionRepository
import com.soundscene.app.recognition.movie.MovieAudioRecognizer
import com.soundscene.app.recognition.movie.MovieVisualRecognizer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRecognitionRepositoryImpl @Inject constructor(
    private val movieAudioRecognizer: MovieAudioRecognizer,
    private val movieVisualRecognizer: MovieVisualRecognizer,
    private val discoveryHistoryRepository: DiscoveryHistoryRepositoryImpl
) : MovieRecognitionRepository {

    override suspend fun recognizeMovieFromAudio(wavBytes: ByteArray): Result<MovieRecognitionResult> {
        val result = movieAudioRecognizer.recognizeFromAudioBytes(wavBytes)
        result.onSuccess { recognition ->
            if (recognition.candidates.isNotEmpty()) {
                discoveryHistoryRepository.saveMovieDiscovery(recognition, selectedIndex = 0)
            }
        }
        return result
    }

    override suspend fun recognizeMovieFromImages(imageUris: List<Uri>): Result<MovieRecognitionResult> {
        val result = movieVisualRecognizer.recognizeFromImages(imageUris)
        result.onSuccess { recognition ->
            if (recognition.candidates.isNotEmpty()) {
                discoveryHistoryRepository.saveMovieDiscovery(recognition, selectedIndex = 0)
            }
        }
        return result
    }
}
