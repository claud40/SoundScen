package com.soundscene.app.di

import com.soundscene.app.data.repository.AuthRepositoryImpl
import com.soundscene.app.data.repository.DiscoveryHistoryRepositoryImpl
import com.soundscene.app.data.repository.FavouritesRepositoryImpl
import com.soundscene.app.data.repository.MovieRecognitionRepositoryImpl
import com.soundscene.app.data.repository.MusicRecognitionRepositoryImpl
import com.soundscene.app.data.repository.SearchHistoryRepositoryImpl
import com.soundscene.app.data.repository.SettingsRepositoryImpl
import com.soundscene.app.data.repository.TmdbRepositoryImpl
import com.soundscene.app.domain.repository.AuthRepository
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.domain.repository.MovieRecognitionRepository
import com.soundscene.app.domain.repository.MusicRecognitionRepository
import com.soundscene.app.domain.repository.SearchHistoryRepository
import com.soundscene.app.domain.repository.SettingsRepository
import com.soundscene.app.domain.repository.TmdbRepository
import com.soundscene.app.recognition.music.BackendMusicFingerprintEngine
import com.soundscene.app.recognition.music.MusicFingerprintEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMusicFingerprintEngine(
        impl: BackendMusicFingerprintEngine
    ): MusicFingerprintEngine

    @Binds
    @Singleton
    abstract fun bindMusicRecognitionRepository(
        impl: MusicRecognitionRepositoryImpl
    ): MusicRecognitionRepository

    @Binds
    @Singleton
    abstract fun bindMovieRecognitionRepository(
        impl: MovieRecognitionRepositoryImpl
    ): MovieRecognitionRepository

    @Binds
    @Singleton
    abstract fun bindTmdbRepository(impl: TmdbRepositoryImpl): TmdbRepository

    @Binds
    @Singleton
    abstract fun bindDiscoveryHistoryRepository(
        impl: DiscoveryHistoryRepositoryImpl
    ): DiscoveryHistoryRepository

    @Binds
    @Singleton
    abstract fun bindFavouritesRepository(
        impl: FavouritesRepositoryImpl
    ): FavouritesRepository

    @Binds
    @Singleton
    abstract fun bindSearchHistoryRepository(
        impl: SearchHistoryRepositoryImpl
    ): SearchHistoryRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
