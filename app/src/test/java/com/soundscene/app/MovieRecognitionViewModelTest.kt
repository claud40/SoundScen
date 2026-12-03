package com.soundscene.app

import android.net.Uri
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieCandidate
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MovieRecognitionResult
import com.soundscene.app.domain.model.RecognitionConfidence
import com.soundscene.app.domain.model.RecognitionMethod
import com.soundscene.app.domain.repository.MovieRecognitionRepository
import com.soundscene.app.recognition.movie.MovieAudioRecognizer
import com.soundscene.app.ui.screens.movie.MovieRecognitionMode
import com.soundscene.app.ui.screens.movie.MovieRecognitionResultHolder
import com.soundscene.app.ui.screens.movie.MovieRecognitionUiState
import com.soundscene.app.ui.screens.movie.MovieRecognitionViewModel
import com.soundscene.app.utils.NetworkMonitor
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MovieRecognitionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var audioRecognizer: MovieAudioRecognizer
    private lateinit var movieRepo: MovieRecognitionRepository
    private lateinit var resultHolder: MovieRecognitionResultHolder
    private lateinit var networkMonitor: NetworkMonitor

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        audioRecognizer = mockk(relaxed = true)
        movieRepo = mockk(relaxed = true)
        resultHolder = MovieRecognitionResultHolder()
        networkMonitor = mockk { every { isOnline } returns flowOf(true) }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `adding and removing captured frames respects max 4 limit`() = runTest {
        val vm = MovieRecognitionViewModel(audioRecognizer, movieRepo, resultHolder, networkMonitor)
        val uris = (1..5).map { mockk<Uri>(relaxed = true) }
        uris.forEach { vm.addCapturedFrame(it) }

        assertEquals(4, vm.capturedFrames.value.size)
        vm.removeCapturedFrame(uris.first())
        assertEquals(3, vm.capturedFrames.value.size)
        vm.selectMode(MovieRecognitionMode.AUDIO)
        assertEquals(MovieRecognitionMode.AUDIO, vm.mode.value)
    }

    @Test
    fun `analyzeCapturedFrames stores ResultReady and updates ResultHolder`() = runTest {
        val frame = mockk<Uri>(relaxed = true)
        val fakeResult = MovieRecognitionResult(
            method = RecognitionMethod.MOVIE_VISUAL,
            overallConfidence = RecognitionConfidence.AI_ASSISTED_POSSIBLE,
            summaryNote = "Matched desert sci-fi cinematography.",
            candidates = listOf(
                MovieCandidate(
                    media = MovieMedia(tmdbId = 438631, mediaCategory = MediaCategory.MOVIE, title = "Dune"),
                    confidence = RecognitionConfidence.AI_ASSISTED_POSSIBLE,
                    matchReason = "Stillsuit costume and desert dune aesthetic."
                )
            )
        )
        coEvery { movieRepo.recognizeMovieFromImages(listOf(frame)) } returns Result.success(fakeResult)

        val vm = MovieRecognitionViewModel(audioRecognizer, movieRepo, resultHolder, networkMonitor)
        vm.addCapturedFrame(frame)
        vm.analyzeCapturedFrames()
        advanceUntilIdle()

        assertTrue(vm.uiState.value is MovieRecognitionUiState.ResultReady)
        assertEquals("Dune", resultHolder.latestResult.value?.candidates?.first()?.media?.title)
    }
}
