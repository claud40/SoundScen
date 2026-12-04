package com.soundscene.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ApiErrorDto(
    val error: String = "Request failed",
    val code: String? = null,
    val details: String? = null
)

@Serializable
data class HealthResponseDto(
    val status: String,
    val services: Map<String, JsonElement> = emptyMap()
)

@Serializable
data class CastMemberDto(
    val id: Int,
    val name: String,
    val character: String? = null,
    @SerialName("profile_url") val profileUrl: String? = null
)

@Serializable
data class WatchProviderDto(
    @SerialName("provider_id") val providerId: Int,
    @SerialName("provider_name") val providerName: String,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("access_type") val accessType: String = "STREAM"
)

@Serializable
data class MovieWatchAvailabilityDto(
    val region: String = "US",
    @SerialName("watch_page_url") val watchPageUrl: String? = null,
    val providers: List<WatchProviderDto> = emptyList()
)

@Serializable
data class MovieMediaDto(
    @SerialName("tmdb_id") val tmdbId: Int,
    @SerialName("media_category") val mediaCategory: String = "MOVIE",
    val title: String,
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("release_year") val releaseYear: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val genres: List<String> = emptyList(),
    val overview: String = "",
    @SerialName("poster_url") val posterUrl: String? = null,
    @SerialName("backdrop_url") val backdropUrl: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("runtime_minutes") val runtimeMinutes: Int? = null,
    val director: String? = null,
    val cast: List<CastMemberDto> = emptyList(),
    @SerialName("trailer_url") val trailerUrl: String? = null,
    @SerialName("number_of_seasons") val numberOfSeasons: Int? = null,
    @SerialName("watch_availability") val watchAvailability: MovieWatchAvailabilityDto? = null
)

@Serializable
data class MovieListResponseDto(
    val results: List<MovieMediaDto> = emptyList(),
    val attribution: String = "Powered by TMDB"
)

@Serializable
data class MovieAudioRecognitionRequestDto(
    @SerialName("audio_base64") val audioBase64: String,
    @SerialName("mime_type") val mimeType: String = "audio/wav",
    @SerialName("duration_seconds") val durationSeconds: Int = 8
)

@Serializable
data class VisualFramePayloadDto(
    @SerialName("image_base64") val imageBase64: String,
    @SerialName("mime_type") val mimeType: String = "image/jpeg"
)

@Serializable
data class MovieVisualRecognitionRequestDto(
    val frames: List<VisualFramePayloadDto>
)

@Serializable
data class MovieCandidateDto(
    val media: MovieMediaDto,
    val confidence: String,
    @SerialName("match_reason") val matchReason: String,
    @SerialName("visual_clues") val visualClues: List<String> = emptyList(),
    @SerialName("transcript_snippet") val transcriptSnippet: String? = null
)

@Serializable
data class MovieRecognitionResponseDto(
    val method: String,
    @SerialName("overall_confidence") val overallConfidence: String,
    @SerialName("summary_note") val summaryNote: String,
    val transcript: String? = null,
    @SerialName("detected_clues") val detectedClues: List<String> = emptyList(),
    val candidates: List<MovieCandidateDto> = emptyList()
)

@Serializable
data class MusicRecognitionRequestDto(
    @SerialName("audio_base64") val audioBase64: String,
    @SerialName("mime_type") val mimeType: String = "audio/wav",
    @SerialName("duration_seconds") val durationSeconds: Int = 8
)

@Serializable
data class MusicRecognitionResponseDto(
    val status: String,
    val configured: Boolean = true,
    val provider: String? = null,
    val confidence: String = "CONFIRMED",
    val track: MusicTrackDto? = null,
    val message: String? = null
)

@Serializable
data class ExternalLinkDto(
    val provider: String,
    val url: String
)

@Serializable
data class MusicTrackDto(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    @SerialName("artwork_url") val artworkUrl: String? = null,
    @SerialName("preview_url") val previewUrl: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val genre: String? = null,
    @SerialName("external_links") val externalLinks: List<ExternalLinkDto> = emptyList(),
    @SerialName("isrc") val isrc: String? = null
)

@Serializable
data class MusicSearchResponseDto(
    val results: List<MusicTrackDto> = emptyList(),
    val notice: String? = null
)

@Serializable
data class MusicDiscoverySourceDto(
    val provider: String,
    val url: String,
    val kind: String = "STREAM"
)

@Serializable
data class MusicDiscoveryResponseDto(
    val title: String,
    val artist: String,
    val album: String? = null,
    @SerialName("artwork_url") val artworkUrl: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val genre: String? = null,
    @SerialName("preview_url") val previewUrl: String? = null,
    @SerialName("playback_capability") val playbackCapability: String = "UNAVAILABLE",
    val sources: List<MusicDiscoverySourceDto> = emptyList(),
    @SerialName("availability_note") val availabilityNote: String = ""
)

@Serializable
data class MovieDiscoveryResponseDto(
    @SerialName("tmdb_id") val tmdbId: Int,
    @SerialName("media_category") val mediaCategory: String = "MOVIE",
    val title: String,
    val region: String = "US",
    @SerialName("watch_capability") val watchCapability: String = "UNAVAILABLE",
    @SerialName("watch_page_url") val watchPageUrl: String? = null,
    @SerialName("trailer_url") val trailerUrl: String? = null,
    val providers: List<WatchProviderDto> = emptyList(),
    @SerialName("availability_note") val availabilityNote: String = "",
    val attribution: String = "Watch data powered by TMDB & JustWatch"
)
