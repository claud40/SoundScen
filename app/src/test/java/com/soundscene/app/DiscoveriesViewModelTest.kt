package com.soundscene.app

import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.RecognitionConfidence
import com.soundscene.app.domain.model.RecognitionMethod
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.ui.screens.discoveries.DiscoveriesViewModel
import com.soundscene.app.ui.screens.discoveries.DiscoveryFilter
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoveriesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `filtering by Music and search query narrows discoveries`() = runTest {
        val records = listOf(
            DiscoveryRecord(
                id = "1",
                mediaCategory = MediaCategory.MUSIC,
                recognitionMethod = RecognitionMethod.AUDIO_FINGERPRINT,
                confidence = RecognitionConfidence.CONFIRMED,
                title = "Time",
                subtitle = "Hans Zimmer",
                externalId = "1",
                recognisedAtMillis = 200L
            ),
            DiscoveryRecord(
                id = "2",
                mediaCategory = MediaCategory.MOVIE,
                recognitionMethod = RecognitionMethod.MOVIE_VISUAL,
                confidence = RecognitionConfidence.AI_ASSISTED_POSSIBLE,
                title = "Inception",
                subtitle = "Christopher Nolan",
                externalId = "27205",
                recognisedAtMillis = 100L
            )
        )
        val historyRepo = mockk<DiscoveryHistoryRepository>(relaxed = true) {
            every { observeAllDiscoveries() } returns flowOf(records)
        }
        val favRepo = mockk<FavouritesRepository>(relaxed = true) {
            every { observeAllFavourites() } returns flowOf(emptyList())
        }

        val vm = DiscoveriesViewModel(historyRepo, favRepo)
        val job = launch { vm.discoveries.collect() }

        vm.selectFilter(DiscoveryFilter.MUSIC)
        advanceUntilIdle()
        assertEquals(1, vm.discoveries.value.size)
        assertEquals("Time", vm.discoveries.value.first().title)

        vm.selectFilter(DiscoveryFilter.ALL)
        vm.updateSearchQuery("Inception")
        advanceUntilIdle()
        assertEquals(1, vm.discoveries.value.size)
        assertEquals("Inception", vm.discoveries.value.first().title)

        vm.clearAllHistory()
        advanceUntilIdle()
        coVerify { historyRepo.clearAllHistory() }

        job.cancel()
    }
}
