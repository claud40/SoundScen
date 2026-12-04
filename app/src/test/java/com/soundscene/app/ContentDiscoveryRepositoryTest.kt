package com.soundscene.app

import com.soundscene.app.data.discovery.ContentDiscoveryRepositoryImpl
import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.data.remote.dto.MovieDiscoveryResponseDto
import com.soundscene.app.data.remote.dto.MusicDiscoveryResponseDto
import com.soundscene.app.data.remote.dto.MusicDiscoverySourceDto
import com.soundscene.app.data.remote.dto.WatchProviderDto
import com.soundscene.app.domain.discovery.MovieWatchCapability
import com.soundscene.app.domain.discovery.MusicPlaybackCapability
import com.soundscene.app.domain.discovery.MusicSourceKind
import com.soundscene.app.domain.model.ExternalLink
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MovieWatchAvailability
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.RecognitionConfidence
import com.soundscene.app.domain.model.WatchAccessType
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentDiscoveryRepositoryTest {

    private val backendApi: SoundSceneBackendApi = mockk()
    private val repository = ContentDiscoveryRepositoryImpl(backendApi)

    private fun baseTrack(
        previewUrl: String? = null,
        externalLinks: List<ExternalLink> = emptyList()
    ) = MusicTrack(
        id = "track_1",
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        previewUrl = previewUrl,
        externalLinks = externalLinks,
        confidence = RecognitionConfidence.CONFIRMED
    )

    private fun baseMovie(
        trailerUrl: String? = null,
        watchAvailability: MovieWatchAvailability? = null
    ) = MovieMedia(
        tmdbId = 157336,
        title = "Interstellar",
        overview = "Sci-fi exploration.",
        releaseYear = "2014",
        mediaCategory = MediaCategory.MOVIE,
        trailerUrl = trailerUrl,
        watchAvailability = watchAvailability
    )

    @Test
    fun `discoverMusicSources returns DIRECT_PREVIEW when verified HTTPS preview is present`() = runTest {
        coEvery {
            backendApi.discoverMusicSources("Midnight City", "M83", "Hurry Up, We're Dreaming")
        } returns MusicDiscoveryResponseDto(
            title = "Midnight City",
            artist = "M83",
            previewUrl = "https://audio-ssl.itunes.apple.com/preview.m4a",
            playbackCapability = "DIRECT_PREVIEW",
            sources = listOf(
                MusicDiscoverySourceDto(
                    provider = "Apple Music Preview",
                    url = "https://audio-ssl.itunes.apple.com/preview.m4a",
                    kind = "PREVIEW"
                ),
                MusicDiscoverySourceDto(
                    provider = "Apple Music",
                    url = "https://music.apple.com/track/1",
                    kind = "STREAM"
                )
            ),
            availabilityNote = "Verified preview available."
        )

        val result = repository.discoverMusicSources(baseTrack())

        assertEquals(MusicPlaybackCapability.DIRECT_PREVIEW, result.capability)
        assertEquals("https://audio-ssl.itunes.apple.com/preview.m4a", result.previewUrl)
        assertTrue(result.sources.any { it.kind == MusicSourceKind.PREVIEW })
        assertTrue(result.sources.any { it.kind == MusicSourceKind.STREAM && it.provider == "Apple Music" })
    }

    @Test
    fun `discoverMusicSources returns EXTERNAL_STREAM_ONLY when preview missing but streaming links exist`() = runTest {
        coEvery {
            backendApi.discoverMusicSources(any(), any(), any())
        } returns MusicDiscoveryResponseDto(
            title = "Midnight City",
            artist = "M83",
            previewUrl = null,
            playbackCapability = "EXTERNAL_STREAM_ONLY",
            sources = emptyList(),
            availabilityNote = "External links only."
        )

        val track = baseTrack(
            externalLinks = listOf(
                ExternalLink(provider = "Spotify", url = "https://open.spotify.com/track/123")
            )
        )
        val result = repository.discoverMusicSources(track)

        assertEquals(MusicPlaybackCapability.EXTERNAL_STREAM_ONLY, result.capability)
        assertNull(result.previewUrl)
        assertEquals(1, result.sources.size)
        assertEquals("Spotify", result.sources.first().provider)
    }

    @Test
    fun `discoverMusicSources returns UNAVAILABLE when neither preview nor streaming links exist`() = runTest {
        coEvery {
            backendApi.discoverMusicSources(any(), any(), any())
        } throws RuntimeException("Network unavailable")

        val result = repository.discoverMusicSources(baseTrack())

        assertEquals(MusicPlaybackCapability.UNAVAILABLE, result.capability)
        assertNull(result.previewUrl)
        assertTrue(result.sources.isEmpty())
    }

    @Test
    fun `discoverMovieSources returns STREAMING_OR_RENT_AVAILABLE when TMDB returns providers`() = runTest {
        coEvery {
            backendApi.discoverMovieSources("MOVIE", 157336, "US")
        } returns MovieDiscoveryResponseDto(
            tmdbId = 157336,
            category = "MOVIE",
            title = "Interstellar",
            region = "US",
            watchCapability = "STREAMING_OR_RENT_AVAILABLE",
            watchPageUrl = "https://www.themoviedb.org/movie/157336/watch",
            trailerUrl = "https://www.youtube.com/watch?v=zSWdZVtXT7E",
            providers = listOf(
                WatchProviderDto(
                    providerId = 8,
                    providerName = "Netflix",
                    logoUrl = "https://image.tmdb.org/t/p/w92/netflix.jpg",
                    accessType = "STREAM"
                )
            ),
            availabilityNote = "Streaming on Netflix."
        )

        val result = repository.discoverMovieSources(baseMovie(), "US")

        assertEquals(MovieWatchCapability.STREAMING_OR_RENT_AVAILABLE, result.capability)
        assertEquals(1, result.providers.size)
        assertEquals("Netflix", result.providers.first().providerName)
        assertEquals(WatchAccessType.STREAM, result.providers.first().accessType)
    }

    @Test
    fun `discoverMovieSources returns TRAILER_ONLY when no providers exist but trailer does`() = runTest {
        coEvery {
            backendApi.discoverMovieSources("MOVIE", 157336, "US")
        } returns MovieDiscoveryResponseDto(
            tmdbId = 157336,
            category = "MOVIE",
            title = "Interstellar",
            region = "US",
            watchCapability = "TRAILER_ONLY",
            watchPageUrl = null,
            trailerUrl = "https://www.youtube.com/watch?v=zSWdZVtXT7E",
            providers = emptyList(),
            availabilityNote = "Trailer only."
        )

        val result = repository.discoverMovieSources(
            baseMovie(trailerUrl = "https://www.youtube.com/watch?v=zSWdZVtXT7E"),
            "US"
        )

        assertEquals(MovieWatchCapability.TRAILER_ONLY, result.capability)
        assertTrue(result.providers.isEmpty())
        assertEquals("https://www.youtube.com/watch?v=zSWdZVtXT7E", result.trailerUrl)
    }

    @Test
    fun `discoverMovieSources returns UNAVAILABLE when no providers, watch page, or trailer exist`() = runTest {
        coEvery {
            backendApi.discoverMovieSources("MOVIE", 157336, "US")
        } throws RuntimeException("Offline")

        val result = repository.discoverMovieSources(baseMovie(), "US")

        assertEquals(MovieWatchCapability.UNAVAILABLE, result.capability)
        assertTrue(result.providers.isEmpty())
        assertNull(result.trailerUrl)
        assertNull(result.watchPageUrl)
    }
}
