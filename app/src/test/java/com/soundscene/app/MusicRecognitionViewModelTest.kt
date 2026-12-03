package com.soundscene.app

import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.RecognitionConfidence
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.domain.repository.MusicIdentificationState
import com.soundscene.app.domain.repository.MusicRecognitionRepository
import com.soundscene.app.ui.screens.music.MusicRecognitionViewModel
import com.soundscene.app.utils.NetworkMonitor
import io.mockk.coVerify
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
class MusicRecognitionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var musicRepo: MusicRecognitionRepository
    private lateinit var favRepo: FavouritesRepository
    private lateinit var networkMonitor: NetworkMonitor

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        musicRepo = mockk(relaxed = true)
        favRepo = mockk(relaxed = true)
        networkMonitor = mockk {
            every { isOnline } returns flowOf(true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `startListening transitions to Matched and updates selectedTrack`() = runTest {
        val sampleTrack = MusicTrack(
            id = "shazam_101",
            title = "Midnight City",
            artist = "M83",
            confidence = RecognitionConfidence.CONFIRMED
        )
        every { musicRepo.identifyMusic() } returns flowOf(
            MusicIdentificationState.Listening(1, 0.4f),
            MusicIdentificationState.Matching,
            MusicIdentificationState.Matched(sampleTrack)
        )
        every { favRepo.observeIsFavourite("shazam_101", MediaCategory.MUSIC) } returns flowOf(false)

        val vm = MusicRecognitionViewModel(musicRepo, favRepo, networkMonitor)
        vm.startListening()
        advanceUntilIdle()

        assertTrue(vm.state.value is MusicIdentificationState.Matched)
        assertEquals("Midnight City", vm.selectedTrack.value?.title)
    }

    @Test
    fun `cancelListening resets state to Idle and cancels repository`() = runTest {
        val vm = MusicRecognitionViewModel(musicRepo, favRepo, networkMonitor)
        vm.cancelListening()
        advanceUntilIdle()

        assertEquals(MusicIdentificationState.Idle, vm.state.value)
        coVerify { musicRepo.cancelIdentification() }
    }

    @Test
    fun `onPermissionRevokedWhileListening surfaces Error state`() = runTest {
        val vm = MusicRecognitionViewModel(musicRepo, favRepo, networkMonitor)
        vm.onPermissionRevokedWhileListening()
        advanceUntilIdle()

        assertTrue(vm.state.value is MusicIdentificationState.Error)
    }
}
