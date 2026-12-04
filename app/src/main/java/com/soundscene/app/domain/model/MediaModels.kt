package com.soundscene.app.domain.model

enum class MediaCategory(val label: String) {
    MUSIC("Music"),
    MOVIE("Movie"),
    TV("TV Show")
}

enum class RecognitionMethod(val label: String) {
    AUDIO_FINGERPRINT("Acoustic Fingerprint"),
    MOVIE_AUDIO("Audio Dialogue & Score Analysis"),
    MOVIE_VISUAL("Visual Scene Recognition"),
    MANUAL_SEARCH("Search & Explore")
}

enum class RecognitionConfidence(val label: String, val description: String) {
    CONFIRMED(
        label = "Confirmed Match",
        description = "High-confidence match verified against audio fingerprint or metadata."
    ),
    PROBABLE(
        label = "Probable Match",
        description = "Strong match supported by multiple dialogue or visual clues."
    ),
    AI_ASSISTED_POSSIBLE(
        label = "AI-Assisted Possible Match",
        description = "Suggested from visual or dialogue clues paired with TMDB metadata. Verify details before saving."
    ),
    INCONCLUSIVE(
        label = "Inconclusive",
        description = "Not enough distinct audio or visual cues to confirm a reliable match."
    )
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System Default")
}

data class ExternalListenLink(
    val provider: String,
    val url: String
)

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val previewUrl: String? = null,
    val releaseDate: String? = null,
    val genre: String? = null,
    val lyricsAttributionNote: String? = null,
    val licensedLyricsSnippet: String? = null,
    val externalLinks: List<ExternalListenLink> = emptyList(),
    val isrc: String? = null,
    val confidence: RecognitionConfidence = RecognitionConfidence.CONFIRMED,
    val recognisedAtMillis: Long = System.currentTimeMillis()
)

enum class WatchAccessType(val label: String) {
    STREAM("Stream"),
    FREE("Free"),
    RENT("Rent"),
    BUY("Buy")
}

data class WatchProvider(
    val providerId: Int,
    val providerName: String,
    val logoUrl: String? = null,
    val accessType: WatchAccessType
)

data class MovieWatchAvailability(
    val region: String,
    val watchPageUrl: String? = null,
    val providers: List<WatchProvider> = emptyList()
)

data class CastMember(
    val id: Int,
    val name: String,
    val character: String? = null,
    val profileUrl: String? = null
)

data class MovieMedia(
    val tmdbId: Int,
    val mediaCategory: MediaCategory,
    val title: String,
    val originalTitle: String? = null,
    val releaseYear: String? = null,
    val releaseDate: String? = null,
    val genres: List<String> = emptyList(),
    val overview: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val voteAverage: Double? = null,
    val runtimeMinutes: Int? = null,
    val director: String? = null,
    val cast: List<CastMember> = emptyList(),
    val trailerUrl: String? = null,
    val numberOfSeasons: Int? = null,
    val watchAvailability: MovieWatchAvailability? = null
)

data class MovieCandidate(
    val media: MovieMedia,
    val confidence: RecognitionConfidence,
    val matchReason: String,
    val visualClues: List<String> = emptyList(),
    val transcriptSnippet: String? = null
)

data class MovieRecognitionResult(
    val method: RecognitionMethod,
    val overallConfidence: RecognitionConfidence,
    val summaryNote: String,
    val transcript: String? = null,
    val detectedClues: List<String> = emptyList(),
    val candidates: List<MovieCandidate> = emptyList(),
    val recognisedAtMillis: Long = System.currentTimeMillis()
)

data class DiscoveryRecord(
    val id: String,
    val mediaCategory: MediaCategory,
    val recognitionMethod: RecognitionMethod,
    val confidence: RecognitionConfidence,
    val title: String,
    val subtitle: String,
    val artworkUrl: String? = null,
    val externalId: String,
    val releaseYear: String? = null,
    val genre: String? = null,
    val metadataSummary: String? = null,
    val recognisedAtMillis: Long
)

data class FavouriteItem(
    val id: String,
    val mediaCategory: MediaCategory,
    val title: String,
    val subtitle: String,
    val artworkUrl: String? = null,
    val externalId: String,
    val releaseYear: String? = null,
    val addedAtMillis: Long
)

data class SearchHistoryItem(
    val id: Long = 0,
    val query: String,
    val categoryFilter: String,
    val searchedAtMillis: Long
)

data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String?,
    val isEmailVerified: Boolean,
    val isGuest: Boolean,
    val cloudSyncEnabled: Boolean
)

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val onboardingCompleted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val cloudSyncEnabled: Boolean = false
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Empty(val message: String) : UiState<Nothing>
    data class Error(val message: String, val isNetworkError: Boolean = false) : UiState<Nothing>
}
