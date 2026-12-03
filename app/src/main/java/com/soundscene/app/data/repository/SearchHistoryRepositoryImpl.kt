package com.soundscene.app.data.repository

import com.soundscene.app.data.local.dao.SearchHistoryDao
import com.soundscene.app.data.local.entity.SearchHistoryEntity
import com.soundscene.app.domain.model.SearchHistoryItem
import com.soundscene.app.domain.repository.SearchHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchHistoryRepositoryImpl @Inject constructor(
    private val searchHistoryDao: SearchHistoryDao
) : SearchHistoryRepository {

    override fun observeRecentSearches(): Flow<List<SearchHistoryItem>> =
        searchHistoryDao.observeRecent().map { list -> list.map { it.toDomain() } }

    override suspend fun recordSearch(query: String, categoryFilter: String) =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext
            searchHistoryDao.deleteDuplicates(trimmed, categoryFilter)
            searchHistoryDao.insert(
                SearchHistoryEntity(
                    query = trimmed,
                    categoryFilter = categoryFilter,
                    searchedAtMillis = System.currentTimeMillis()
                )
            )
        }

    override suspend fun deleteSearch(id: Long) = withContext(Dispatchers.IO) {
        searchHistoryDao.deleteById(id)
    }

    override suspend fun clearSearches() = withContext(Dispatchers.IO) {
        searchHistoryDao.deleteAll()
    }
}
