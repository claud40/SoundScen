package com.soundscene.app.ui.screens.movie

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.MovieRecognitionResult
import com.soundscene.app.domain.repository.MovieRecognitionRepository
import com.soundscene.app.recognition.movie.MovieAudioRecognizer
import com.soundscene.app.utils.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MovieRecognitionMode {
    VISUAL,
    AUDIO
}

sealed interface MovieRecognitionUiState {
    data object Idle : MovieRecognitionUiState
    data class RecordingAudio(val elapsedSeconds: Int, val amplitude: Float) : MovieRecognitionUiState
    data object Analyzing : MovieRecognitionUiState
    data class ResultReady(val result: MovieRecognitionResult) : MovieRecognitionUiState
    data class Error(val message: String) : MovieRecognitionUiState
}

@HiltViewModel
class MovieRecognitionViewModel @Inject constructor(
    private val movieAudioRecognizer: MovieAudioRecognizer,
    private val movieRecognitionRepository: MovieRecognitionRepository,
    private val resultHolder: MovieRecognitionResultHolder,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _mode = MutableStateFlow(MovieRecognitionMode.VISUAL)
    val mode: StateFlow<MovieRecognitionMode> = _mode.asStateFlow()

    private val _capturedFrames = MutableStateFlow<List<Uri>>(emptyList())
    val capturedFrames: StateFlow<List<Uri>> = _capturedFrames.asStateFlow()

    private val _uiState = MutableStateFlow<MovieRecognitionUiState>(MovieRecognitionUiState.Idle)
    val uiState: StateFlow<MovieRecognitionUiState> = _uiState.asStateFlow()

    val latestResult: StateFlow<MovieRecognitionResult?> = resultHolder.latestResult

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private var activeJob: Job? = null

    fun selectMode(newMode: MovieRecognitionMode) {
        if (_uiState.value is MovieRecognitionUiState.Idle ||
            _uiState.value is MovieRecognitionUiState.Error
        ) {
            _mode.value = newMode
            _uiState.value = MovieRecognitionUiState.Idle
        }
    }

    fun addCapturedFrame(uri: Uri) {
        val current = _capturedFrames.value
        if (current.size < 4) {
            _capturedFrames.value = current + uri
        }
    }

    fun addSelectedFrames(uris: List<Uri>) {
        val merged = (_capturedFrames.value + uris).distinct().take(4)
        _capturedFrames.value = merged
    }

    fun removeCapturedFrame(uri: Uri) {
        _capturedFrames.value = _capturedFrames.value.filterNot { it == uri }
    }

    fun clearCapturedFrames() {
        _capturedFrames.value = emptyList()
    }

    fun startAudioRecognition() {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = MovieRecognitionUiState.RecordingAudio(0, 0.1f)
            val clipResult = movieAudioRecognizer.recordAudioSample(
                durationSeconds = 8,
                onProgress = { elapsed, amp ->
                    _uiState.value = MovieRecognitionUiState.RecordingAudio(elapsed, amp)
                }
            )
            clipResult.onFailure { err ->
                _uiState.value = MovieRecognitionUiState.Error(
                    err.message ?: "Failed to record microphone audio."
                )
                return@launch
            }

            _uiState.value = MovieRecognitionUiState.Analyzing
            val wavBytes = clipResult.getOrThrow()
            movieRecognitionRepository.recognizeMovieFromAudio(wavBytes)
                .onSuccess { result ->
                    resultHolder.setResult(result)
                    _uiState.value = MovieRecognitionUiState.ResultReady(result)
                }
                .onFailure { err ->
                    _uiState.value = MovieRecognitionUiState.Error(
                        err.message ?: "Could not analyse movie audio."
                    )
                }
        }
    }

    fun analyzeCapturedFrames() {
        val frames = _capturedFrames.value
        if (frames.isEmpty()) {
            _uiState.value = MovieRecognitionUiState.Error("Capture or select at least one scene frame first.")
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = MovieRecognitionUiState.Analyzing
            movieRecognitionRepository.recognizeMovieFromImages(frames)
                .onSuccess { result ->
                    resultHolder.setResult(result)
                    _uiState.value = MovieRecognitionUiState.ResultReady(result)
                }
                .onFailure { err ->
                    _uiState.value = MovieRecognitionUiState.Error(
                        err.message ?: "Could not analyse visual scene."
                    )
                }
        }
    }

    fun cancelAnalysis() {
        activeJob?.cancel()
        activeJob = null
        _uiState.value = MovieRecognitionUiState.Idle
    }

    fun resetToIdle() {
        _uiState.value = MovieRecognitionUiState.Idle
    }
}
