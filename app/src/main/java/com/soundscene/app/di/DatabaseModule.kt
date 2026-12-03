package com.soundscene.app.di

import android.content.Context
import androidx.room.Room
import com.soundscene.app.data.local.SoundSceneDatabase
import com.soundscene.app.data.local.dao.FavouriteMediaDao
import com.soundscene.app.data.local.dao.RecognisedMovieDao
import com.soundscene.app.data.local.dao.RecognisedMusicDao
import com.soundscene.app.data.local.dao.SearchHistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSoundSceneDatabase(
        @ApplicationContext context: Context
    ): SoundSceneDatabase {
        return Room.databaseBuilder(
            context,
            SoundSceneDatabase::class.java,
            SoundSceneDatabase.DATABASE_NAME
        )
            .addMigrations(SoundSceneDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides
    fun provideRecognisedMusicDao(db: SoundSceneDatabase): RecognisedMusicDao =
        db.recognisedMusicDao()

    @Provides
    fun provideRecognisedMovieDao(db: SoundSceneDatabase): RecognisedMovieDao =
        db.recognisedMovieDao()

    @Provides
    fun provideFavouriteMediaDao(db: SoundSceneDatabase): FavouriteMediaDao =
        db.favouriteMediaDao()

    @Provides
    fun provideSearchHistoryDao(db: SoundSceneDatabase): SearchHistoryDao =
        db.searchHistoryDao()
}
