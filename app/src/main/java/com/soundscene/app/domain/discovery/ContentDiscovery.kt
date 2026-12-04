package com.soundscene.app.domain.discovery

import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.WatchProvider

enum class MusicPlaybackCapability {
    DIRECT_PREVIEW,
    EXTERNAL_STREAM_ONLY,
    UNAVAILABLE
}

enum class MusicSourceKind {
    PREVIEW,
    STREAM
}

data class MusicListenSource(
    val provider: String,
    val url: String,
    val kind: MusicSourceKind
)

data class MusicContentDiscovery(
    val title: String,
    val artist: String,
    val previewUrl: String?,
    val capability: MusicPlaybackCapability,
    val sources: List<MusicListenSource>,
    val availabilityNote: String
)

enum class MovieWatchCapability {
    STREAMING_OR_RENT_AVAILABLE,
    TRAILER_ONLY,
    UNAVAILABLE
}

data class MovieContentDiscovery(
    val tmdbId: Int,
    val category: MediaCategory,
    val title: String,
    val region: String,
    val capability: MovieWatchCapability,
    val watchPageUrl: String?,
    val trailerUrl: String?,
    val providers: List<WatchProvider>,
    val availabilityNote: String,
    val attribution: String = "Watch data powered by TMDB & JustWatch"
)

sealed interface ContentDiscoveryState<out T> {
    data object Idle : ContentDiscoveryState<Nothing>
    data object Checking : ContentDiscoveryState<Nothing>
    data class Ready<T>(val data: T) : ContentDiscoveryState<T>
    data class Offline(val message: String, val fallback: T? = null) : ContentDiscoveryState<T>
}

interface ContentDiscoveryRepository {
    suspend fun discoverMusicSources(track: MusicTrack): MusicContentDiscovery

    suspend fun discoverMovieSources(
        media: MovieMedia,
        region: String = "US"
    ): MovieContentDiscovery
}
