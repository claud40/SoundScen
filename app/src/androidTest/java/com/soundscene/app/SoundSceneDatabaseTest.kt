package com.soundscene.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.soundscene.app.data.local.SoundSceneDatabase
import com.soundscene.app.data.local.entity.FavouriteMediaEntity
import com.soundscene.app.data.local.entity.RecognisedMovieEntity
import com.soundscene.app.data.local.entity.RecognisedMusicEntity
import com.soundscene.app.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SoundSceneDatabaseTest {

    private lateinit var db: SoundSceneDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SoundSceneDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertAndQueryMusicMovieFavouriteAndSearchEntities() = runTest {
        val music = RecognisedMusicEntity(
            id = "m1",
            title = "Starlight",
            artist = "Muse",
            album = "Black Holes and Revelations",
            artworkUrl = null,
            releaseDate = "2006-09-04",
            genre = "Alternative Rock",
            shazamIsrc = null,
            confidence = "CONFIRMED",
            recognitionMethod = "SHAZAM_AUDIO",
            externalLinksJson = "[]",
            recognisedAtMillis = 1000L
        )
        db.recognisedMusicDao().upsert(music)
        assertEquals("Starlight", db.recognisedMusicDao().getById("m1")?.title)

        val movie = RecognisedMovieEntity(
            id = "mov_1",
            tmdbId = 157336,
            mediaCategory = "MOVIE",
            title = "Interstellar",
            director = "Christopher Nolan",
            releaseYear = "2014",
            genre = "Science Fiction",
            overview = "Space exploration",
            posterUrl = null,
            confidence = "PROBABLE",
            recognitionMethod = "MOVIE_VISUAL",
            matchReason = "Endurance spacecraft frame",
            recognisedAtMillis = 2000L
        )
        db.recognisedMovieDao().upsert(movie)
        assertEquals(1, db.recognisedMovieDao().observeAll().first().size)

        val fav = FavouriteMediaEntity(
            id = "fav_m1",
            externalId = "m1",
            mediaCategory = "MUSIC",
            title = "Starlight",
            subtitle = "Muse",
            artworkUrl = null,
            releaseYear = "2006",
            addedAtMillis = 3000L
        )
        db.favouriteMediaDao().upsert(fav)
        assertTrue(db.favouriteMediaDao().observeIsFavourite("m1", "MUSIC").first())

        db.searchHistoryDao().insert(SearchHistoryEntity(query = "Interstellar", categoryFilter = "MOVIES", searchedAtMillis = 4000L))
        assertEquals("Interstellar", db.searchHistoryDao().observeRecent().first().first().query)

        db.recognisedMusicDao().deleteById("m1")
        assertNull(db.recognisedMusicDao().getById("m1"))
    }
}
