package com.soundscene.app.data.discovery

import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.data.repository.toDomain
import com.soundscene.app.domain.discovery.ContentDiscoveryRepository
import com.soundscene.app.domain.discovery.MovieContentDiscovery
import com.soundscene.app.domain.discovery.MovieWatchCapability
import com.soundscene.app.domain.discovery.MusicContentDiscovery
import com.soundscene.app.domain.discovery.MusicListenSource
import com.soundscene.app.domain.discovery.MusicPlaybackCapability
import com.soundscene.app.domain.discovery.MusicSourceKind
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MusicTrack
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContentDiscoveryRepositoryImpl @Inject constructor(
    private val backendApi: SoundSceneBackendApi
) : ContentDiscoveryRepository {

    override suspend fun discoverMusicSources(track: MusicTrack): MusicContentDiscovery {
        val remote = runCatching {
            backendApi.discoverMusicSources(
                title = track.title,
                artist = track.artist,
                album = track.album
            )
        }.getOrNull()

        val previewUrl = sanitizeHttpsUrl(remote?.previewUrl) ?: sanitizeHttpsUrl(track.previewUrl)
        val mergedSources = mutableListOf<MusicListenSource>()

        if (previewUrl != null) {
            mergedSources.add(
                MusicListenSource(
                    provider = "30s Audio Preview",
                    url = previewUrl,
                    kind = MusicSourceKind.PREVIEW
                )
            )
        }

        // Preserve verified links from track recognition first (e.g., Spotify, Deezer, YouTube Music)
        track.externalLinks.forEach { link ->
            val safe = sanitizeHttpsUrl(link.url) ?: return@forEach
            if (mergedSources.none { it.url == safe }) {
                mergedSources.add(
                    MusicListenSource(
                        provider = link.provider,
                        url = safe,
                        kind = MusicSourceKind.STREAM
                    )
                )
            }
        }

        // Add any additional verified streaming sources discovered on backend
        remote?.sources.orEmpty().forEach { src ->
            val safe = sanitizeHttpsUrl(src.url) ?: return@forEach
            val kind = if (src.kind.equals("PREVIEW", ignoreCase = true)) {
                MusicSourceKind.PREVIEW
            } else {
                MusicSourceKind.STREAM
            }
            if (kind == MusicSourceKind.STREAM && mergedSources.none { it.url == safe }) {
                mergedSources.add(
                    MusicListenSource(
                        provider = src.provider,
                        url = safe,
                        kind = MusicSourceKind.STREAM
                    )
                )
            }
        }

        val streamSources = mergedSources.filter { it.kind == MusicSourceKind.STREAM }
        val capability = when {
            previewUrl != null -> MusicPlaybackCapability.DIRECT_PREVIEW
            streamSources.isNotEmpty() -> MusicPlaybackCapability.EXTERNAL_STREAM_ONLY
            else -> MusicPlaybackCapability.UNAVAILABLE
        }

        val note = when (capability) {
            MusicPlaybackCapability.DIRECT_PREVIEW ->
                "Verified 30-second audio preview ready to play, plus supported streaming sources."
            MusicPlaybackCapability.EXTERNAL_STREAM_ONLY ->
                "Direct in-app playback is unavailable. Open a supported music source below to listen."
            MusicPlaybackCapability.UNAVAILABLE ->
                "No playable audio preview or verified streaming source was found for this song."
        }

        return MusicContentDiscovery(
            title = track.title,
            artist = track.artist,
            previewUrl = previewUrl,
            capability = capability,
            sources = mergedSources,
            availabilityNote = note
        )
    }

    override suspend fun discoverMovieSources(
        media: MovieMedia,
        region: String
    ): MovieContentDiscovery {
        val cleanRegion = region.trim().uppercase().takeIf { it.matches(Regex("^[A-Z]{2}$")) } ?: "US"
        val remote = runCatching {
            backendApi.discoverMovieSources(
                category = if (media.mediaCategory == MediaCategory.TV) "TV" else "MOVIE",
                tmdbId = media.tmdbId,
                region = cleanRegion
            )
        }.getOrNull()

        val providers = remote?.providers?.map { it.toDomain() }
            ?: media.watchAvailability?.providers.orEmpty()
        val watchPageUrl = sanitizeHttpsUrl(remote?.watchPageUrl)
            ?: sanitizeHttpsUrl(media.watchAvailability?.watchPageUrl)
        val trailerUrl = sanitizeHttpsUrl(remote?.trailerUrl)
            ?: sanitizeHttpsUrl(media.trailerUrl)

        val capability = when {
            providers.isNotEmpty() -> MovieWatchCapability.STREAMING_OR_RENT_AVAILABLE
            trailerUrl != null || watchPageUrl != null -> MovieWatchCapability.TRAILER_ONLY
            else -> MovieWatchCapability.UNAVAILABLE
        }

        val resolvedRegion = remote?.region ?: media.watchAvailability?.region ?: cleanRegion
        val note = when (capability) {
            MovieWatchCapability.STREAMING_OR_RENT_AVAILABLE ->
                "Watch sources verified via TMDB for region $resolvedRegion."
            MovieWatchCapability.TRAILER_ONLY -> if (trailerUrl != null) {
                "No streaming providers are listed for $resolvedRegion. Official trailer is available."
            } else {
                "Open TMDB Watch Options to check regional availability."
            }
            MovieWatchCapability.UNAVAILABLE ->
                "No verified streaming, rental, or trailer watch source was found for this title."
        }

        return MovieContentDiscovery(
            tmdbId = media.tmdbId,
            category = media.mediaCategory,
            title = media.title,
            region = resolvedRegion,
            capability = capability,
            watchPageUrl = watchPageUrl,
            trailerUrl = trailerUrl,
            providers = providers,
            availabilityNote = note
        )
    }

    private fun sanitizeHttpsUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        return if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else null
    }
}
