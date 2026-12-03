package com.soundscene.app.ui.screens.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.domain.repository.MusicIdentificationState
import com.soundscene.app.domain.repository.MusicRecognitionRepository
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

@HiltViewModel
class MusicRecognitionViewModel @Inject constructor(
    private val musicRepository: MusicRecognitionRepository,
    private val favouritesRepository: FavouritesRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _state = MutableStateFlow<MusicIdentificationState>(MusicIdentificationState.Idle)
    val state: StateFlow<MusicIdentificationState> = _state.asStateFlow()

    private val _selectedTrack = MutableStateFlow<MusicTrack?>(null)
    val selectedTrack: StateFlow<MusicTrack?> = _selectedTrack.asStateFlow()

    private val _isSelectedTrackFavourite = MutableStateFlow(false)
    val isSelectedTrackFavourite: StateFlow<Boolean> = _isSelectedTrackFavourite.asStateFlow()

    private val _trackNotFound = MutableStateFlow(false)
    val trackNotFound: StateFlow<Boolean> = _trackNotFound.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private var listenJob: Job? = null

    fun startListening() {
        listenJob?.cancel()
        listenJob = viewModelScope.launch {
            musicRepository.identifyMusic().collect { nextState ->
                _state.value = nextState
                if (nextState is MusicIdentificationState.Matched) {
                    _trackNotFound.value = false
                    _selectedTrack.value = nextState.track
                    observeFavouriteStatus(nextState.track.id)
                }
            }
        }
    }

    fun cancelListening() {
        listenJob?.cancel()
        viewModelScope.launch {
            musicRepository.cancelIdentification()
            _state.value = MusicIdentificationState.Idle
        }
    }

    fun resetToIdle() {
        _state.value = MusicIdentificationState.Idle
    }

    fun loadTrackDetails(trackId: String) {
        viewModelScope.launch {
            _trackNotFound.value = false
            val loaded = musicRepository.getTrackById(trackId)
            if (loaded != null) {
                _selectedTrack.value = loaded
                observeFavouriteStatus(loaded.id)
            } else {
                _trackNotFound.value = true
            }
        }
    }

    private fun observeFavouriteStatus(trackId: String) {
        viewModelScope.launch {
            favouritesRepository.observeIsFavourite(trackId, MediaCategory.MUSIC)
                .collect { isFav ->
                    _isSelectedTrackFavourite.value = isFav
                }
        }
    }

    fun toggleFavourite(track: MusicTrack) {
        viewModelScope.launch {
            favouritesRepository.toggleFavouriteMusic(track)
        }
    }

    fun onPermissionRevokedWhileListening() {
        cancelListening()
        _state.value = MusicIdentificationState.Error(
            message = "Microphone permission was revoked while listening. Please re-enable it to continue."
        )
    }
}
