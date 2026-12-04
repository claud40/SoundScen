package com.soundscene.app

import androidx.lifecycle.SavedStateHandle
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.RecognitionConfidence
import com.soundscene.app.domain.model.SearchHistoryItem
import com.soundscene.app.domain.model.UiState
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import com.soundscene.app.domain.repository.MusicRecognitionRepository
import com.soundscene.app.domain.repository.SearchHistoryRepository
import com.soundscene.app.domain.repository.TmdbRepository
import com.soundscene.app.ui.screens.search.SearchCategoryTab
import com.soundscene.app.ui.screens.search.SearchExploreViewModel
import com.soundscene.app.utils.NetworkMonitor
import io.mockk.coEvery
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
class SearchExploreViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var tmdbRepo: TmdbRepository
    private lateinit var musicRepo: MusicRecognitionRepository
    private lateinit var searchHistoryRepo: SearchHistoryRepository
    private lateinit var discoveryHistoryRepo: DiscoveryHistoryRepository
    private lateinit var networkMonitor: NetworkMonitor

    private val sampleTrack = MusicTrack(
        id = "itunes_101",
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        genre = "Electronic",
        confidence = RecognitionConfidence.CONFIRMED
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        tmdbRepo = mockk(relaxed = true)
        musicRepo = mockk(relaxed = true)
        searchHistoryRepo = mockk(relaxed = true) {
            every { observeRecentSearches() } returns flowOf(emptyList())
        }
        discoveryHistoryRepo = mockk(relaxed = true)
        networkMonitor = mockk {
            every { isOnline } returns flowOf(true)
        }

        coEvery { musicRepo.searchMusic(any()) } returns Result.success(listOf(sampleTrack))
        coEvery { tmdbRepo.getTrendingMovies() } returns Result.success(emptyList())
        coEvery { tmdbRepo.getPopularMovies() } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening search with MUSIC tab loads music feed and never queries movies`() = runTest {
        val vm = SearchExploreViewModel(
            tmdbRepository = tmdbRepo,
            musicRepository = musicRepo,
            searchHistoryRepository = searchHistoryRepo,
            discoveryHistoryRepository = discoveryHistoryRepo,
            networkMonitor = networkMonitor,
            savedStateHandle = SavedStateHandle(mapOf("tab" to "MUSIC", "query" to ""))
        )
        advanceUntilIdle()

        assertEquals(SearchCategoryTab.MUSIC, vm.activeTab.value)
        assertTrue(vm.featuredMusicState.value is UiState.Success)
        coVerify(exactly = 1) { musicRepo.searchMusic("top hits") }
        coVerify(exactly = 0) { tmdbRepo.getTrendingMovies() }
        coVerify(exactly = 0) { tmdbRepo.getPopularMovies() }
    }

    @Test
    fun `searching from music route searches music repository instead of movies`() = runTest {
        val vm = SearchExploreViewModel(
            tmdbRepository = tmdbRepo,
            musicRepository = musicRepo,
            searchHistoryRepository = searchHistoryRepo,
            discoveryHistoryRepository = discoveryHistoryRepo,
            networkMonitor = networkMonitor,
            savedStateHandle = SavedStateHandle(mapOf("tab" to "MUSIC", "query" to "Midnight City"))
        )
        advanceUntilIdle()

        assertEquals(SearchCategoryTab.MUSIC, vm.activeTab.value)
        val result = vm.searchState.value
        assertTrue(result is UiState.Success)
        assertEquals("Midnight City", (result as UiState.Success).data.music.first().title)
        coVerify(exactly = 1) { musicRepo.searchMusic("Midnight City") }
        coVerify(exactly = 0) { tmdbRepo.searchMovies(any()) }
    }

    @Test
    fun `tapping recent music search switches to MUSIC tab and queries music`() = runTest {
        val vm = SearchExploreViewModel(
            tmdbRepository = tmdbRepo,
            musicRepository = musicRepo,
            searchHistoryRepository = searchHistoryRepo,
            discoveryHistoryRepository = discoveryHistoryRepo,
            networkMonitor = networkMonitor,
            savedStateHandle = SavedStateHandle(mapOf("tab" to "MOVIES", "query" to ""))
        )
        advanceUntilIdle()

        vm.executeRecentSearch(
            SearchHistoryItem(
                id = 7L,
                query = "Blinding Lights",
                categoryFilter = "MUSIC",
                searchedAtMillis = 1234L
            )
        )
        advanceUntilIdle()

        assertEquals(SearchCategoryTab.MUSIC, vm.activeTab.value)
        coVerify(exactly = 1) { musicRepo.searchMusic("Blinding Lights") }
        coVerify(exactly = 0) { tmdbRepo.searchMovies("Blinding Lights") }
    }
}
