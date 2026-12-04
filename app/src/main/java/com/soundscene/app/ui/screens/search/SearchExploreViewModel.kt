package com.soundscene.app.ui.screens.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.SearchHistoryItem
import com.soundscene.app.domain.model.UiState
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import com.soundscene.app.domain.repository.MusicRecognitionRepository
import com.soundscene.app.domain.repository.SearchHistoryRepository
import com.soundscene.app.domain.repository.TmdbRepository
import com.soundscene.app.utils.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SearchCategoryTab(val label: String) {
    MOVIES("Movies"),
    TV("TV Shows"),
    MUSIC("Music")
}

data class SearchResultsBundle(
    val movies: List<MovieMedia> = emptyList(),
    val music: List<MusicTrack> = emptyList()
)

@HiltViewModel
class SearchExploreViewModel @Inject constructor(
    private val tmdbRepository: TmdbRepository,
    private val musicRepository: MusicRecognitionRepository,
    private val searchHistoryRepository: SearchHistoryRepository,
    private val discoveryHistoryRepository: DiscoveryHistoryRepository,
    networkMonitor: NetworkMonitor,
    savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val initialRouteTab = resolveTab(savedStateHandle.get<String>("tab").orEmpty())
        ?: SearchCategoryTab.MOVIES
    private val initialRouteQuery = savedStateHandle.get<String>("query").orEmpty().trim()

    private val _query = MutableStateFlow(initialRouteQuery)
    val query: StateFlow<String> = _query.asStateFlow()

    private val _activeTab = MutableStateFlow(initialRouteTab)
    val activeTab: StateFlow<SearchCategoryTab> = _activeTab.asStateFlow()

    private val _searchState = MutableStateFlow<UiState<SearchResultsBundle>>(UiState.Idle)
    val searchState: StateFlow<UiState<SearchResultsBundle>> = _searchState.asStateFlow()

    private val _trendingState = MutableStateFlow<UiState<List<MovieMedia>>>(UiState.Idle)
    val trendingState: StateFlow<UiState<List<MovieMedia>>> = _trendingState.asStateFlow()

    private val _popularState = MutableStateFlow<UiState<List<MovieMedia>>>(UiState.Idle)
    val popularState: StateFlow<UiState<List<MovieMedia>>> = _popularState.asStateFlow()

    private val _featuredMusicState = MutableStateFlow<UiState<List<MusicTrack>>>(UiState.Idle)
    val featuredMusicState: StateFlow<UiState<List<MusicTrack>>> = _featuredMusicState.asStateFlow()

    val recentSearches: StateFlow<List<SearchHistoryItem>> =
        searchHistoryRepository.observeRecentSearches()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private var appliedInitialRouteKey: String? = null

    init {
        if (initialRouteQuery.isNotEmpty()) {
            appliedInitialRouteKey = "${initialRouteTab.name}::$initialRouteQuery"
            executeSearch(initialRouteQuery)
        } else if (initialRouteTab == SearchCategoryTab.MUSIC) {
            loadMusicExploreFeed()
        } else {
            loadExploreFeeds()
        }
    }

    fun loadExploreFeeds(force: Boolean = false) {
        if (!force && _trendingState.value is UiState.Success && _popularState.value is UiState.Success) {
            return
        }
        viewModelScope.launch {
            _trendingState.value = UiState.Loading
            tmdbRepository.getTrendingMovies()
                .onSuccess { list ->
                    _trendingState.value = if (list.isEmpty()) UiState.Empty("No trending movies available.") else UiState.Success(list)
                }
                .onFailure { err ->
                    _trendingState.value = UiState.Error(err.message ?: "Failed to load trending movies.")
                }
        }
        viewModelScope.launch {
            _popularState.value = UiState.Loading
            tmdbRepository.getPopularMovies()
                .onSuccess { list ->
                    _popularState.value = if (list.isEmpty()) UiState.Empty("No popular movies available.") else UiState.Success(list)
                }
                .onFailure { err ->
                    _popularState.value = UiState.Error(err.message ?: "Failed to load popular movies.")
                }
        }
    }

    fun loadMusicExploreFeed(force: Boolean = false) {
        if (!force && (_featuredMusicState.value is UiState.Success || _featuredMusicState.value is UiState.Loading)) {
            return
        }
        viewModelScope.launch {
            _featuredMusicState.value = UiState.Loading
            musicRepository.searchMusic("top hits")
                .onSuccess { tracks ->
                    _featuredMusicState.value = if (tracks.isEmpty()) {
                        UiState.Empty("Search by song title or artist above.")
                    } else {
                        UiState.Success(tracks)
                    }
                }
                .onFailure { err ->
                    _featuredMusicState.value = UiState.Error(err.message ?: "Failed to load popular music.")
                }
        }
    }

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
        if (newQuery.isBlank()) {
            _searchState.value = UiState.Idle
        }
    }

    fun applyInitialNavigation(initialQuery: String, initialTab: String) {
        val normalizedTab = resolveTab(initialTab)
        val trimmed = initialQuery.trim()
        val routeKey = "${(normalizedTab ?: _activeTab.value).name}::$trimmed"
        if (appliedInitialRouteKey == routeKey) return
        appliedInitialRouteKey = routeKey

        if (normalizedTab != null) {
            _activeTab.value = normalizedTab
        }
        if (trimmed.isNotEmpty()) {
            executeSearch(trimmed)
        } else if (_activeTab.value == SearchCategoryTab.MUSIC) {
            _searchState.value = UiState.Idle
            loadMusicExploreFeed()
        } else {
            _searchState.value = UiState.Idle
            loadExploreFeeds()
        }
    }

    fun selectTab(tab: SearchCategoryTab) {
        _activeTab.value = tab
        if (_query.value.isNotBlank()) {
            executeSearch()
        } else if (tab == SearchCategoryTab.MUSIC) {
            loadMusicExploreFeed()
        } else {
            loadExploreFeeds()
        }
    }

    fun executeRecentSearch(item: SearchHistoryItem) {
        resolveTab(item.categoryFilter)?.let { categoryTab ->
            _activeTab.value = categoryTab
        }
        executeSearch(item.query)
    }

    fun executeSearch(explicitQuery: String? = null) {
        val q = (explicitQuery ?: _query.value).trim()
        if (explicitQuery != null) _query.value = q
        if (q.isEmpty()) {
            _searchState.value = UiState.Idle
            if (_activeTab.value == SearchCategoryTab.MUSIC) {
                loadMusicExploreFeed()
            } else {
                loadExploreFeeds()
            }
            return
        }

        val tab = _activeTab.value
        viewModelScope.launch {
            searchHistoryRepository.recordSearch(q, tab.name)
            _searchState.value = UiState.Loading

            when (tab) {
                SearchCategoryTab.MOVIES -> {
                    tmdbRepository.searchMovies(q)
                        .onSuccess { movies ->
                            _searchState.value = if (movies.isEmpty()) {
                                UiState.Empty("No movies found for \"$q\".")
                            } else {
                                UiState.Success(SearchResultsBundle(movies = movies))
                            }
                        }
                        .onFailure { err ->
                            _searchState.value = UiState.Error(err.message ?: "Movie search failed.")
                        }
                }
                SearchCategoryTab.TV -> {
                    tmdbRepository.searchTvShows(q)
                        .onSuccess { shows ->
                            _searchState.value = if (shows.isEmpty()) {
                                UiState.Empty("No TV shows found for \"$q\".")
                            } else {
                                UiState.Success(SearchResultsBundle(movies = shows))
                            }
                        }
                        .onFailure { err ->
                            _searchState.value = UiState.Error(err.message ?: "TV search failed.")
                        }
                }
                SearchCategoryTab.MUSIC -> {
                    musicRepository.searchMusic(q)
                        .onSuccess { tracks ->
                            _searchState.value = if (tracks.isEmpty()) {
                                UiState.Empty("No songs or artists found for \"$q\".")
                            } else {
                                UiState.Success(SearchResultsBundle(music = tracks))
                            }
                        }
                        .onFailure { err ->
                            _searchState.value = UiState.Error(err.message ?: "Music search failed.")
                        }
                }
            }
        }
    }

    fun clearSearch() {
        _query.value = ""
        _searchState.value = UiState.Idle
        if (_activeTab.value == SearchCategoryTab.MUSIC) {
            loadMusicExploreFeed()
        } else {
            loadExploreFeeds()
        }
    }

    fun deleteRecentSearch(id: Long) {
        viewModelScope.launch {
            searchHistoryRepository.deleteSearch(id)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            searchHistoryRepository.clearSearches()
        }
    }

    suspend fun saveAndOpenMusicTrack(track: MusicTrack): String {
        discoveryHistoryRepository.saveMusicDiscovery(track)
        return track.id
    }

    private fun resolveTab(rawTab: String): SearchCategoryTab? {
        val cleaned = rawTab.trim().uppercase()
        if (cleaned.isEmpty()) return null
        return runCatching { SearchCategoryTab.valueOf(cleaned) }.getOrNull()
    }
}
