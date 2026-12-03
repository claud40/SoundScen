package com.soundscene.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.FavouriteItem
import com.soundscene.app.domain.model.UserProfile
import com.soundscene.app.domain.repository.AuthRepository
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.utils.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeUiState(
    val user: UserProfile = UserProfile("guest", "Guest Explorer", null, false, true, false),
    val recentDiscoveries: List<DiscoveryRecord> = emptyList(),
    val favouritesCount: Int = 0,
    val isOnline: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    authRepository: AuthRepository,
    discoveryHistoryRepository: DiscoveryHistoryRepository,
    favouritesRepository: FavouritesRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        authRepository.currentUser,
        discoveryHistoryRepository.observeAllDiscoveries(),
        favouritesRepository.observeAllFavourites(),
        networkMonitor.isOnline
    ) { user, discoveries, favourites, online ->
        HomeUiState(
            user = user,
            recentDiscoveries = discoveries.take(6),
            favouritesCount = favourites.size,
            isOnline = online
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )
}
