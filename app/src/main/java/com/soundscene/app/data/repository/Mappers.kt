package com.soundscene.app.data.repository

import com.soundscene.app.data.local.entity.FavouriteMediaEntity
import com.soundscene.app.data.local.entity.RecognisedMovieEntity
import com.soundscene.app.data.local.entity.RecognisedMusicEntity
import com.soundscene.app.data.local.entity.SearchHistoryEntity
import com.soundscene.app.data.remote.dto.CastMemberDto
import com.soundscene.app.data.remote.dto.MovieCandidateDto
import com.soundscene.app.data.remote.dto.MovieMediaDto
import com.soundscene.app.data.remote.dto.MovieRecognitionResponseDto
import com.soundscene.app.data.remote.dto.MovieWatchAvailabilityDto
import com.soundscene.app.data.remote.dto.MusicTrackDto
import com.soundscene.app.data.remote.dto.WatchProviderDto
import com.soundscene.app.domain.model.CastMember
import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.ExternalListenLink
import com.soundscene.app.domain.model.FavouriteItem
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieCandidate
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MovieRecognitionResult
import com.soundscene.app.domain.model.MovieWatchAvailability
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.RecognitionConfidence
import com.soundscene.app.domain.model.RecognitionMethod
import com.soundscene.app.domain.model.SearchHistoryItem
import com.soundscene.app.domain.model.WatchAccessType
import com.soundscene.app.domain.model.WatchProvider
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@Serializable
data class ExternalLinkSerialized(val provider: String, val url: String)

private val mapperJson = Json { ignoreUnknownKeys = true }

fun CastMemberDto.toDomain(): CastMember = CastMember(
    id = id,
    name = name,
    character = character,
    profileUrl = profileUrl
)

fun WatchProviderDto.toDomain(): WatchProvider = WatchProvider(
    providerId = providerId,
    providerName = providerName,
    logoUrl = logoUrl,
    accessType = runCatching { WatchAccessType.valueOf(accessType.uppercase()) }
        .getOrDefault(WatchAccessType.STREAM)
)

fun MovieWatchAvailabilityDto.toDomain(): MovieWatchAvailability = MovieWatchAvailability(
    region = region,
    watchPageUrl = watchPageUrl,
    providers = providers.map { it.toDomain() }
)

fun MovieMediaDto.toDomain(): MovieMedia = MovieMedia(
    tmdbId = tmdbId,
    mediaCategory = if (mediaCategory.uppercase() == "TV") MediaCategory.TV else MediaCategory.MOVIE,
    title = title,
    originalTitle = originalTitle,
    releaseYear = releaseYear,
    releaseDate = releaseDate,
    genres = genres,
    overview = overview,
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    voteAverage = voteAverage,
    runtimeMinutes = runtimeMinutes,
    director = director,
    cast = cast.map { it.toDomain() },
    trailerUrl = trailerUrl,
    numberOfSeasons = numberOfSeasons,
    watchAvailability = watchAvailability?.toDomain()
)

fun parseConfidence(value: String): RecognitionConfidence =
    runCatching { RecognitionConfidence.valueOf(value.uppercase()) }
        .getOrDefault(RecognitionConfidence.INCONCLUSIVE)

fun parseMethod(value: String): RecognitionMethod = when {
    value.equals("SHAZAM_AUDIO", ignoreCase = true) -> RecognitionMethod.AUDIO_FINGERPRINT
    else -> runCatching { RecognitionMethod.valueOf(value.uppercase()) }
        .getOrDefault(RecognitionMethod.MOVIE_VISUAL)
}

fun MovieCandidateDto.toDomain(): MovieCandidate = MovieCandidate(
    media = media.toDomain(),
    confidence = parseConfidence(confidence),
    matchReason = matchReason,
    visualClues = visualClues,
    transcriptSnippet = transcriptSnippet
)

fun MovieRecognitionResponseDto.toDomain(): MovieRecognitionResult = MovieRecognitionResult(
    method = parseMethod(method),
    overallConfidence = parseConfidence(overallConfidence),
    summaryNote = summaryNote,
    transcript = transcript,
    detectedClues = detectedClues,
    candidates = candidates.map { it.toDomain() }
)

fun MusicTrackDto.toDomain(): MusicTrack = MusicTrack(
    id = id,
    title = title,
    artist = artist,
    album = album,
    artworkUrl = artworkUrl,
    previewUrl = previewUrl,
    releaseDate = releaseDate,
    genre = genre,
    externalLinks = externalLinks.map { ExternalListenLink(it.provider, it.url) },
    isrc = isrc,
    confidence = RecognitionConfidence.CONFIRMED
)

fun MusicTrack.toEntity(method: RecognitionMethod = RecognitionMethod.AUDIO_FINGERPRINT): RecognisedMusicEntity {
    val serializedLinks = mapperJson.encodeToString(
        externalLinks.map { ExternalLinkSerialized(it.provider, it.url) }
    )
    return RecognisedMusicEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        releaseDate = releaseDate,
        genre = genre,
        isrc = isrc,
        confidence = confidence.name,
        recognitionMethod = method.name,
        externalLinksJson = serializedLinks,
        recognisedAtMillis = recognisedAtMillis
    )
}

fun RecognisedMusicEntity.toMusicTrack(): MusicTrack {
    val links = runCatching {
        mapperJson.decodeFromString<List<ExternalLinkSerialized>>(externalLinksJson)
            .map { ExternalListenLink(it.provider, it.url) }
    }.getOrDefault(emptyList())

    return MusicTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        releaseDate = releaseDate,
        genre = genre,
        externalLinks = links,
        isrc = isrc,
        confidence = parseConfidence(confidence),
        recognisedAtMillis = recognisedAtMillis
    )
}

fun RecognisedMusicEntity.toDiscoveryRecord(): DiscoveryRecord = DiscoveryRecord(
    id = id,
    mediaCategory = MediaCategory.MUSIC,
    recognitionMethod = parseMethod(recognitionMethod),
    confidence = parseConfidence(confidence),
    title = title,
    subtitle = artist,
    artworkUrl = artworkUrl,
    externalId = id,
    releaseYear = releaseDate?.take(4),
    genre = genre,
    metadataSummary = album,
    recognisedAtMillis = recognisedAtMillis
)

fun RecognisedMovieEntity.toDiscoveryRecord(): DiscoveryRecord = DiscoveryRecord(
    id = id,
    mediaCategory = if (mediaCategory == MediaCategory.TV.name) MediaCategory.TV else MediaCategory.MOVIE,
    recognitionMethod = parseMethod(recognitionMethod),
    confidence = parseConfidence(confidence),
    title = title,
    subtitle = director ?: releaseYear.orEmpty(),
    artworkUrl = posterUrl,
    externalId = tmdbId.toString(),
    releaseYear = releaseYear,
    genre = genre,
    metadataSummary = matchReason ?: overview,
    recognisedAtMillis = recognisedAtMillis
)

fun FavouriteMediaEntity.toDomain(): FavouriteItem = FavouriteItem(
    id = id,
    mediaCategory = runCatching { MediaCategory.valueOf(mediaCategory) }.getOrDefault(MediaCategory.MOVIE),
    title = title,
    subtitle = subtitle,
    artworkUrl = artworkUrl,
    externalId = externalId,
    releaseYear = releaseYear,
    addedAtMillis = addedAtMillis
)

fun SearchHistoryEntity.toDomain(): SearchHistoryItem = SearchHistoryItem(
    id = id,
    query = query,
    categoryFilter = categoryFilter,
    searchedAtMillis = searchedAtMillis
)

fun Throwable.toReadableNetworkError(): String = when (this) {
    is UnknownHostException -> "No internet connection or backend server unreachable."
    is SocketTimeoutException -> "The request timed out. Please try again."
    is HttpException -> when (code()) {
        400 -> "Invalid request sent to the server."
        401, 403 -> "Authentication error while reaching SoundScene services."
        404 -> "The requested media could not be found."
        429 -> "Rate limit reached. Please wait a moment and try again."
        in 500..599 -> "SoundScene backend service is temporarily unavailable (${code()})."
        else -> "Server returned an unexpected error (${code()})."
    }
    is IOException -> "Network connection interrupted. Please check your connection."
    else -> message ?: "An unexpected error occurred."
}
