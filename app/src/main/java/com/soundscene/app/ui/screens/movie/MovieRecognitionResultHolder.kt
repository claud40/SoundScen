package com.soundscene.app.ui.screens.movie

import com.soundscene.app.domain.model.MovieRecognitionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRecognitionResultHolder @Inject constructor() {
    private val _latestResult = MutableStateFlow<MovieRecognitionResult?>(null)
    val latestResult: StateFlow<MovieRecognitionResult?> = _latestResult.asStateFlow()

    fun setResult(result: MovieRecognitionResult) {
        _latestResult.value = result
    }
}
