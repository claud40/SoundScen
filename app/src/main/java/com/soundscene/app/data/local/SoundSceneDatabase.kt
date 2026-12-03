package com.soundscene.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.soundscene.app.data.local.dao.FavouriteMediaDao
import com.soundscene.app.data.local.dao.RecognisedMovieDao
import com.soundscene.app.data.local.dao.RecognisedMusicDao
import com.soundscene.app.data.local.dao.SearchHistoryDao
import com.soundscene.app.data.local.entity.FavouriteMediaEntity
import com.soundscene.app.data.local.entity.RecognisedMovieEntity
import com.soundscene.app.data.local.entity.RecognisedMusicEntity
import com.soundscene.app.data.local.entity.SearchHistoryEntity

@Database(
    entities = [
        RecognisedMusicEntity::class,
        RecognisedMovieEntity::class,
        FavouriteMediaEntity::class,
        SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SoundSceneDatabase : RoomDatabase() {
    abstract fun recognisedMusicDao(): RecognisedMusicDao
    abstract fun recognisedMovieDao(): RecognisedMovieDao
    abstract fun favouriteMediaDao(): FavouriteMediaDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        const val DATABASE_NAME = "soundscene.db"

        /**
         * Example forward migration template for future schema versions.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Future additive schema changes go here without destructive fallback.
            }
        }
    }
}
