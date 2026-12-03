package com.soundscene.app.data.repository

import com.soundscene.app.data.local.UserPreferencesDataStore
import com.soundscene.app.data.local.dao.FavouriteMediaDao
import com.soundscene.app.data.local.entity.FavouriteMediaEntity
import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.FavouriteItem
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.repository.FavouritesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavouritesRepositoryImpl @Inject constructor(
    private val favouriteDao: FavouriteMediaDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val firestoreSyncService: FirestoreSyncService
) : FavouritesRepository {

    override fun observeAllFavourites(): Flow<List<FavouriteItem>> =
        favouriteDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeIsFavourite(externalId: String, category: MediaCategory): Flow<Boolean> =
        favouriteDao.observeIsFavourite(externalId, category.name)

    override suspend fun toggleFavouriteMusic(track: MusicTrack): Boolean =
        toggleInternal(
            externalId = track.id,
            category = MediaCategory.MUSIC,
            title = track.title,
            subtitle = track.artist,
            artworkUrl = track.artworkUrl,
            releaseYear = track.releaseDate?.take(4)
        )

    override suspend fun toggleFavouriteMovie(media: MovieMedia): Boolean =
        toggleInternal(
            externalId = media.tmdbId.toString(),
            category = media.mediaCategory,
            title = media.title,
            subtitle = media.director ?: media.genres.firstOrNull().orEmpty(),
            artworkUrl = media.posterUrl,
            releaseYear = media.releaseYear
        )

    override suspend fun toggleFavouriteRecord(record: DiscoveryRecord): Boolean =
        toggleInternal(
            externalId = record.externalId,
            category = record.mediaCategory,
            title = record.title,
            subtitle = record.subtitle,
            artworkUrl = record.artworkUrl,
            releaseYear = record.releaseYear
        )

    private suspend fun toggleInternal(
        externalId: String,
        category: MediaCategory,
        title: String,
        subtitle: String,
        artworkUrl: String?,
        releaseYear: String?
    ): Boolean = withContext(Dispatchers.IO) {
        val existing = favouriteDao.findByExternalId(externalId, category.name)
        val settings = preferencesDataStore.settingsFlow.first()
        if (existing != null) {
            favouriteDao.deleteById(existing.id)
            if (settings.cloudSyncEnabled) {
                firestoreSyncService.deleteFavourite(existing.id)
            }
            false
        } else {
            val favId = "fav_${category.name.lowercase()}_$externalId"
            val entity = FavouriteMediaEntity(
                id = favId,
                externalId = externalId,
                mediaCategory = category.name,
                title = title,
                subtitle = subtitle,
                artworkUrl = artworkUrl,
                releaseYear = releaseYear,
                addedAtMillis = System.currentTimeMillis()
            )
            favouriteDao.upsert(entity)
            if (settings.cloudSyncEnabled) {
                firestoreSyncService.ensureUserProfile(settings.themeMode, true)
                firestoreSyncService.uploadFavourite(entity.toDomain())
            }
            true
        }
    }

    override suspend fun removeFavourite(id: String) = withContext(Dispatchers.IO) {
        favouriteDao.deleteById(id)
        val settings = preferencesDataStore.settingsFlow.first()
        if (settings.cloudSyncEnabled) {
            firestoreSyncService.deleteFavourite(id)
        }
    }

    override suspend fun syncFromCloudIfSignedIn() = withContext(Dispatchers.IO) {
        val settings = preferencesDataStore.settingsFlow.first()
        if (settings.cloudSyncEnabled) {
            firestoreSyncService.ensureUserProfile(settings.themeMode, true)
        }
    }
}
