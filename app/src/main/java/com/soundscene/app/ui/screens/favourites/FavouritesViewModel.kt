package com.soundscene.app.ui.screens.favourites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.FavouriteItem
import com.soundscene.app.domain.model.MediaCategory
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

enum class FavouriteFilter(val label: String) {
    ALL("All"),
    MUSIC("Songs"),
    MOVIE("Movies"),
    TV("TV Shows")
}

@HiltViewModel
class FavouritesViewModel @Inject constructor(
    private val favouritesRepository: FavouritesRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(FavouriteFilter.ALL)
    val selectedFilter: StateFlow<FavouriteFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val favourites: StateFlow<List<FavouriteItem>> = combine(
        favouritesRepository.observeAllFavourites(),
        _selectedFilter,
        _searchQuery
    ) { items, filter, query ->
        val filtered = when (filter) {
            FavouriteFilter.ALL -> items
            FavouriteFilter.MUSIC -> items.filter { it.mediaCategory == MediaCategory.MUSIC }
            FavouriteFilter.MOVIE -> items.filter { it.mediaCategory == MediaCategory.MOVIE }
            FavouriteFilter.TV -> items.filter { it.mediaCategory == MediaCategory.TV }
        }
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) filtered
        else filtered.filter {
            it.title.lowercase().contains(trimmed) || it.subtitle.lowercase().contains(trimmed)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectFilter(filter: FavouriteFilter) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun removeFavourite(id: String) {
        viewModelScope.launch {
            favouritesRepository.removeFavourite(id)
        }
    }
}
