package com.soundscene.app.data.repository

import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.repository.TmdbRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TmdbRepositoryImpl @Inject constructor(
    private val backendApi: SoundSceneBackendApi
) : TmdbRepository {

    override suspend fun searchMovies(query: String): Result<List<MovieMedia>> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.searchMovies(query.trim()).results.map { it.toDomain() }
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }

    override suspend fun searchTvShows(query: String): Result<List<MovieMedia>> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.searchTvShows(query.trim()).results.map { it.toDomain() }
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }

    override suspend fun getPopularMovies(): Result<List<MovieMedia>> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.getPopularMovies().results.map { it.toDomain() }
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }

    override suspend fun getTrendingMovies(): Result<List<MovieMedia>> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.getTrendingMovies().results.map { it.toDomain() }
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }

    override suspend fun getMovieDetails(tmdbId: Int): Result<MovieMedia> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.getMovieDetails(tmdbId).toDomain()
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }

    override suspend fun getTvDetails(tmdbId: Int): Result<MovieMedia> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.getTvDetails(tmdbId).toDomain()
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }

    override suspend fun getMovieRecommendations(tmdbId: Int): Result<List<MovieMedia>> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.getMovieRecommendations(tmdbId).results.map { it.toDomain() }
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }
}
