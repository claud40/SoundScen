package com.soundscene.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.soundscene.app.data.local.entity.FavouriteMediaEntity
import com.soundscene.app.data.local.entity.RecognisedMovieEntity
import com.soundscene.app.data.local.entity.RecognisedMusicEntity
import com.soundscene.app.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecognisedMusicDao {
    @Query("SELECT * FROM recognised_music ORDER BY recognisedAtMillis DESC")
    fun observeAll(): Flow<List<RecognisedMusicEntity>>

    @Query("SELECT * FROM recognised_music WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecognisedMusicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecognisedMusicEntity)

    @Query("DELETE FROM recognised_music WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM recognised_music")
    suspend fun deleteAll()
}

@Dao
interface RecognisedMovieDao {
    @Query("SELECT * FROM recognised_movies ORDER BY recognisedAtMillis DESC")
    fun observeAll(): Flow<List<RecognisedMovieEntity>>

    @Query("SELECT * FROM recognised_movies WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecognisedMovieEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecognisedMovieEntity)

    @Query("DELETE FROM recognised_movies WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM recognised_movies")
    suspend fun deleteAll()
}

@Dao
interface FavouriteMediaDao {
    @Query("SELECT * FROM favourite_media ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<FavouriteMediaEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favourite_media WHERE externalId = :externalId AND mediaCategory = :category)")
    fun observeIsFavourite(externalId: String, category: String): Flow<Boolean>

    @Query("SELECT * FROM favourite_media WHERE externalId = :externalId AND mediaCategory = :category LIMIT 1")
    suspend fun findByExternalId(externalId: String, category: String): FavouriteMediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavouriteMediaEntity)

    @Query("DELETE FROM favourite_media WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM favourite_media WHERE externalId = :externalId AND mediaCategory = :category")
    suspend fun deleteByExternalId(externalId: String, category: String)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAtMillis DESC LIMIT 15")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query AND categoryFilter = :categoryFilter")
    suspend fun deleteDuplicates(query: String, categoryFilter: String)

    @Query("DELETE FROM search_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM search_history")
    suspend fun deleteAll()
}
