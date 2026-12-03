package com.soundscene.app

import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.data.repository.TmdbRepositoryImpl
import com.soundscene.app.domain.model.MediaCategory
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class BackendApiAndTmdbRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var api: SoundSceneBackendApi
    private lateinit var tmdbRepository: TmdbRepositoryImpl

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(SoundSceneBackendApi::class.java)
        tmdbRepository = TmdbRepositoryImpl(api)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `searchMovies parses TMDB proxy response cleanly`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "results": [
                        {
                          "tmdb_id": 157336,
                          "media_category": "MOVIE",
                          "title": "Interstellar",
                          "release_year": "2014",
                          "genres": ["Adventure", "Drama", "Science Fiction"],
                          "overview": "A team of explorers travel through a wormhole."
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val result = tmdbRepository.searchMovies("Interstellar")
        assertTrue(result.isSuccess)
        val movies = result.getOrThrow()
        assertEquals(1, movies.size)
        assertEquals("Interstellar", movies.first().title)
        assertEquals(MediaCategory.MOVIE, movies.first().mediaCategory)
    }

    @Test
    fun `HTTP 502 error maps to readable failure without crashing`() = runTest {
        server.enqueue(MockResponse().setResponseCode(502).setBody("""{"error":"Bad gateway"}"""))

        val result = tmdbRepository.getPopularMovies()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("502") == true)
    }
}
