package com.soundscene.app.domain.repository

import android.net.Uri
import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.FavouriteItem
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MovieRecognitionResult
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.SearchHistoryItem
import com.soundscene.app.domain.model.ThemeMode
import com.soundscene.app.domain.model.UserProfile
import com.soundscene.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

sealed interface MusicIdentificationState {
    data object Idle : MusicIdentificationState
    data class Listening(val elapsedSeconds: Int, val amplitudeLevel: Float) : MusicIdentificationState
    data object Matching : MusicIdentificationState
    data class Matched(val track: MusicTrack) : MusicIdentificationState
    data class NoMatch(val message: String) : MusicIdentificationState
    data class ConfigurationRequired(val reason: String, val setupGuidePath: String) : MusicIdentificationState
    data class Error(val message: String, val isNetworkError: Boolean = false) : MusicIdentificationState
}

interface MusicRecognitionRepository {
    val isShazamSdkAvailable: Boolean
    fun identifyMusic(): Flow<MusicIdentificationState>
    suspend fun cancelIdentification()
    suspend fun searchMusic(query: String): Result<List<MusicTrack>>
    suspend fun getTrackById(id: String): MusicTrack?
}

interface MovieRecognitionRepository {
    suspend fun recognizeMovieFromAudio(wavBytes: ByteArray): Result<MovieRecognitionResult>
    suspend fun recognizeMovieFromImages(imageUris: List<Uri>): Result<MovieRecognitionResult>
}

interface TmdbRepository {
    suspend fun searchMovies(query: String): Result<List<MovieMedia>>
    suspend fun searchTvShows(query: String): Result<List<MovieMedia>>
    suspend fun getPopularMovies(): Result<List<MovieMedia>>
    suspend fun getTrendingMovies(): Result<List<MovieMedia>>
    suspend fun getMovieDetails(tmdbId: Int): Result<MovieMedia>
    suspend fun getTvDetails(tmdbId: Int): Result<MovieMedia>
    suspend fun getMovieRecommendations(tmdbId: Int): Result<List<MovieMedia>>
}

interface DiscoveryHistoryRepository {
    fun observeAllDiscoveries(): Flow<List<DiscoveryRecord>>
    fun observeDiscoveriesByCategory(category: MediaCategory): Flow<List<DiscoveryRecord>>
    suspend fun saveMusicDiscovery(track: MusicTrack)
    suspend fun saveMovieDiscovery(result: MovieRecognitionResult, selectedIndex: Int = 0)
    suspend fun getDiscoveryById(id: String): DiscoveryRecord?
    suspend fun deleteDiscovery(id: String)
    suspend fun clearAllHistory()
    suspend fun syncFromCloudIfSignedIn()
}

interface FavouritesRepository {
    fun observeAllFavourites(): Flow<List<FavouriteItem>>
    fun observeIsFavourite(externalId: String, category: MediaCategory): Flow<Boolean>
    suspend fun toggleFavouriteMusic(track: MusicTrack): Boolean
    suspend fun toggleFavouriteMovie(media: MovieMedia): Boolean
    suspend fun toggleFavouriteRecord(record: DiscoveryRecord): Boolean
    suspend fun removeFavourite(id: String)
    suspend fun syncFromCloudIfSignedIn()
}

interface SearchHistoryRepository {
    fun observeRecentSearches(): Flow<List<SearchHistoryItem>>
    suspend fun recordSearch(query: String, categoryFilter: String)
    suspend fun deleteSearch(id: Long)
    suspend fun clearSearches()
}

interface AuthRepository {
    val currentUser: Flow<UserProfile>
    val isFirebaseConfigured: Boolean
    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile>
    suspend fun registerWithEmail(displayName: String, email: String, password: String): Result<UserProfile>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<UserProfile>
    suspend fun sendEmailVerification(): Result<Unit>
    suspend fun reloadUser(): Result<UserProfile>
    suspend fun signOut()
}

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean)
    suspend fun setCloudSyncEnabled(enabled: Boolean)
}
