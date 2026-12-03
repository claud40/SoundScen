package com.soundscene.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recognised_music",
    indices = [Index(value = ["recognisedAtMillis"])]
)
data class RecognisedMusicEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUrl: String?,
    val releaseDate: String?,
    val genre: String?,
    val shazamIsrc: String?,
    val confidence: String,
    val recognitionMethod: String,
    val externalLinksJson: String,
    val recognisedAtMillis: Long
)

@Entity(
    tableName = "recognised_movies",
    indices = [Index(value = ["recognisedAtMillis"])]
)
data class RecognisedMovieEntity(
    @PrimaryKey val id: String,
    val tmdbId: Int,
    val mediaCategory: String, // MOVIE or TV
    val title: String,
    val director: String?,
    val releaseYear: String?,
    val genre: String?,
    val overview: String,
    val posterUrl: String?,
    val confidence: String,
    val recognitionMethod: String,
    val matchReason: String?,
    val recognisedAtMillis: Long
)

@Entity(
    tableName = "favourite_media",
    indices = [Index(value = ["externalId", "mediaCategory"], unique = true)]
)
data class FavouriteMediaEntity(
    @PrimaryKey val id: String,
    val externalId: String,
    val mediaCategory: String, // MUSIC, MOVIE, TV
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val releaseYear: String?,
    val addedAtMillis: Long
)

@Entity(
    tableName = "search_history",
    indices = [Index(value = ["searchedAtMillis"])]
)
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val categoryFilter: String,
    val searchedAtMillis: Long
)
