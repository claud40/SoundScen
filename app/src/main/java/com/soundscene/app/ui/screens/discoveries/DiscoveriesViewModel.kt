package com.soundscene.app.ui.screens.discoveries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import com.soundscene.app.domain.repository.FavouritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DiscoveryFilter(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    MOVIES("Movies")
}

@HiltViewModel
class DiscoveriesViewModel @Inject constructor(
    private val historyRepository: DiscoveryHistoryRepository,
    private val favouritesRepository: FavouritesRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(DiscoveryFilter.ALL)
    val selectedFilter: StateFlow<DiscoveryFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val favouriteKeys: StateFlow<Set<String>> = favouritesRepository.observeAllFavourites()
        .combine(MutableStateFlow(Unit)) { list, _ ->
            list.map { "${it.mediaCategory.name}:${it.externalId}" }.toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val discoveries: StateFlow<List<DiscoveryRecord>> = combine(
        historyRepository.observeAllDiscoveries(),
        _selectedFilter,
        _searchQuery
    ) { items, filter, query ->
        val filteredByType = when (filter) {
            DiscoveryFilter.ALL -> items
            DiscoveryFilter.MUSIC -> items.filter { it.mediaCategory == MediaCategory.MUSIC }
            DiscoveryFilter.MOVIES -> items.filter {
                it.mediaCategory == MediaCategory.MOVIE || it.mediaCategory == MediaCategory.TV
            }
        }
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
            filteredByType
        } else {
            filteredByType.filter {
                it.title.lowercase().contains(trimmed) ||
                    it.subtitle.lowercase().contains(trimmed) ||
                    (it.genre?.lowercase()?.contains(trimmed) == true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectFilter(filter: DiscoveryFilter) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun deleteRecord(id: String) {
        viewModelScope.launch {
            historyRepository.deleteDiscovery(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAllHistory()
        }
    }

    fun toggleFavourite(record: DiscoveryRecord) {
        viewModelScope.launch {
            favouritesRepository.toggleFavouriteRecord(record)
        }
    }
}
