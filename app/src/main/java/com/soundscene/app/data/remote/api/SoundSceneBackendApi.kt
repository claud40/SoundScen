package com.soundscene.app.data.remote.api

import com.soundscene.app.data.remote.dto.HealthResponseDto
import com.soundscene.app.data.remote.dto.MovieAudioRecognitionRequestDto
import com.soundscene.app.data.remote.dto.MovieListResponseDto
import com.soundscene.app.data.remote.dto.MovieMediaDto
import com.soundscene.app.data.remote.dto.MovieRecognitionResponseDto
import com.soundscene.app.data.remote.dto.MovieVisualRecognitionRequestDto
import com.soundscene.app.data.remote.dto.MusicRecognitionRequestDto
import com.soundscene.app.data.remote.dto.MusicRecognitionResponseDto
import com.soundscene.app.data.remote.dto.MusicSearchResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SoundSceneBackendApi {
    @GET("api/v1/health")
    suspend fun getHealth(): HealthResponseDto

    @GET("api/v1/tmdb/search/movie")
    suspend fun searchMovies(@Query("query") query: String): MovieListResponseDto

    @GET("api/v1/tmdb/search/tv")
    suspend fun searchTvShows(@Query("query") query: String): MovieListResponseDto

    @GET("api/v1/tmdb/movies/popular")
    suspend fun getPopularMovies(): MovieListResponseDto

    @GET("api/v1/tmdb/movies/trending")
    suspend fun getTrendingMovies(): MovieListResponseDto

    @GET("api/v1/tmdb/movie/{id}")
    suspend fun getMovieDetails(@Path("id") tmdbId: Int): MovieMediaDto

    @GET("api/v1/tmdb/tv/{id}")
    suspend fun getTvDetails(@Path("id") tmdbId: Int): MovieMediaDto

    @GET("api/v1/tmdb/movie/{id}/recommendations")
    suspend fun getMovieRecommendations(@Path("id") tmdbId: Int): MovieListResponseDto

    @POST("api/v1/recognize/movie/audio")
    suspend fun recognizeMovieFromAudio(
        @Body request: MovieAudioRecognitionRequestDto
    ): MovieRecognitionResponseDto

    @POST("api/v1/recognize/movie/visual")
    suspend fun recognizeMovieFromVisual(
        @Body request: MovieVisualRecognitionRequestDto
    ): MovieRecognitionResponseDto

    @POST("api/v1/recognize/music")
    suspend fun recognizeMusic(
        @Body request: MusicRecognitionRequestDto
    ): Response<MusicRecognitionResponseDto>

    @GET("api/v1/music/search")
    suspend fun searchMusic(@Query("query") query: String): MusicSearchResponseDto
}
