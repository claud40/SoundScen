package com.soundscene.app.data.repository

import com.soundscene.app.data.local.UserPreferencesDataStore
import com.soundscene.app.data.local.dao.RecognisedMovieDao
import com.soundscene.app.data.local.dao.RecognisedMusicDao
import com.soundscene.app.data.local.entity.RecognisedMovieEntity
import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieRecognitionResult
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiscoveryHistoryRepositoryImpl @Inject constructor(
    private val musicDao: RecognisedMusicDao,
    private val movieDao: RecognisedMovieDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val firestoreSyncService: FirestoreSyncService
) : DiscoveryHistoryRepository {

    override fun observeAllDiscoveries(): Flow<List<DiscoveryRecord>> {
        return combine(
            musicDao.observeAll(),
            movieDao.observeAll()
        ) { musicList, movieList ->
            (musicList.map { it.toDiscoveryRecord() } + movieList.map { it.toDiscoveryRecord() })
                .sortedByDescending { it.recognisedAtMillis }
        }
    }

    override fun observeDiscoveriesByCategory(category: MediaCategory): Flow<List<DiscoveryRecord>> {
        return when (category) {
            MediaCategory.MUSIC -> musicDao.observeAll().map { list ->
                list.map { it.toDiscoveryRecord() }
            }
            MediaCategory.MOVIE, MediaCategory.TV -> movieDao.observeAll().map { list ->
                list.filter {
                    if (category == MediaCategory.TV) it.mediaCategory == MediaCategory.TV.name
                    else it.mediaCategory == MediaCategory.MOVIE.name || it.mediaCategory == MediaCategory.TV.name
                }.map { it.toDiscoveryRecord() }
            }
        }
    }

    override suspend fun saveMusicDiscovery(track: MusicTrack) = withContext(Dispatchers.IO) {
        val entity = track.toEntity()
        musicDao.upsert(entity)
        val settings = preferencesDataStore.settingsFlow.first()
        if (settings.cloudSyncEnabled) {
            firestoreSyncService.ensureUserProfile(settings.themeMode, true)
            firestoreSyncService.uploadDiscovery(entity.toDiscoveryRecord())
        }
    }

    override suspend fun saveMovieDiscovery(
        result: MovieRecognitionResult,
        selectedIndex: Int
    ) = withContext(Dispatchers.IO) {
        val candidate = result.candidates.getOrNull(selectedIndex) ?: return@withContext
        val media = candidate.media
        val id = "mov_${media.tmdbId}_${UUID.randomUUID().toString().take(8)}"
        val entity = RecognisedMovieEntity(
            id = id,
            tmdbId = media.tmdbId,
            mediaCategory = media.mediaCategory.name,
            title = media.title,
            director = media.director,
            releaseYear = media.releaseYear,
            genre = media.genres.firstOrNull(),
            overview = media.overview,
            posterUrl = media.posterUrl,
            confidence = candidate.confidence.name,
            recognitionMethod = result.method.name,
            matchReason = candidate.matchReason,
            recognisedAtMillis = result.recognisedAtMillis
        )
        movieDao.upsert(entity)
        val settings = preferencesDataStore.settingsFlow.first()
        if (settings.cloudSyncEnabled) {
            firestoreSyncService.ensureUserProfile(settings.themeMode, true)
            firestoreSyncService.uploadDiscovery(entity.toDiscoveryRecord())
        }
    }

    override suspend fun getDiscoveryById(id: String): DiscoveryRecord? = withContext(Dispatchers.IO) {
        musicDao.getById(id)?.toDiscoveryRecord() ?: movieDao.getById(id)?.toDiscoveryRecord()
    }

    override suspend fun deleteDiscovery(id: String) = withContext(Dispatchers.IO) {
        musicDao.deleteById(id)
        movieDao.deleteById(id)
        val settings = preferencesDataStore.settingsFlow.first()
        if (settings.cloudSyncEnabled) {
            firestoreSyncService.deleteDiscovery(id)
        }
    }

    override suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        musicDao.deleteAll()
        movieDao.deleteAll()
    }

    override suspend fun syncFromCloudIfSignedIn() = withContext(Dispatchers.IO) {
        val settings = preferencesDataStore.settingsFlow.first()
        if (settings.cloudSyncEnabled) {
            firestoreSyncService.ensureUserProfile(settings.themeMode, true)
        }
    }
}
