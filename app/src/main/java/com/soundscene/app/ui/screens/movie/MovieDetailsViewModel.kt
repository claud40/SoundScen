package com.soundscene.app.ui.screens.movie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.UiState
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.domain.repository.TmdbRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailsViewModel @Inject constructor(
    private val tmdbRepository: TmdbRepository,
    private val favouritesRepository: FavouritesRepository
) : ViewModel() {

    private val _detailsState = MutableStateFlow<UiState<MovieMedia>>(UiState.Loading)
    val detailsState: StateFlow<UiState<MovieMedia>> = _detailsState.asStateFlow()

    private val _recommendations = MutableStateFlow<List<MovieMedia>>(emptyList())
    val recommendations: StateFlow<List<MovieMedia>> = _recommendations.asStateFlow()

    private val _isFavourite = MutableStateFlow(false)
    val isFavourite: StateFlow<Boolean> = _isFavourite.asStateFlow()

    fun load(tmdbId: Int, category: MediaCategory) {
        viewModelScope.launch {
            _detailsState.value = UiState.Loading
            val result = if (category == MediaCategory.TV) {
                tmdbRepository.getTvDetails(tmdbId)
            } else {
                tmdbRepository.getMovieDetails(tmdbId)
            }

            result.onSuccess { media ->
                _detailsState.value = UiState.Success(media)
                launch {
                    favouritesRepository.observeIsFavourite(tmdbId.toString(), category)
                        .collect { _isFavourite.value = it }
                }
                if (category == MediaCategory.MOVIE) {
                    tmdbRepository.getMovieRecommendations(tmdbId).onSuccess {
                        _recommendations.value = it.take(10)
                    }
                }
            }.onFailure { err ->
                _detailsState.value = UiState.Error(
                    err.message ?: "Could not load details from TMDB."
                )
            }
        }
    }

    fun toggleFavourite(media: MovieMedia) {
        viewModelScope.launch {
            favouritesRepository.toggleFavouriteMovie(media)
        }
    }
}
