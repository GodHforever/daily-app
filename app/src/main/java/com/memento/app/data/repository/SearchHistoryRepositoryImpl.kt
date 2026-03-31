package com.memento.app.data.repository

import com.memento.app.data.local.dao.SearchHistoryDao
import com.memento.app.data.local.entity.SearchHistory
import kotlinx.coroutines.flow.Flow

/**
 * 搜索历史仓库实现
 */
class SearchHistoryRepositoryImpl(
    private val searchHistoryDao: SearchHistoryDao
) : SearchHistoryRepository {

    override suspend fun insert(searchHistory: SearchHistory) =
        searchHistoryDao.insert(searchHistory)

    override suspend fun delete(query: String) = searchHistoryDao.delete(query)

    override suspend fun deleteAll() = searchHistoryDao.deleteAll()

    override fun getRecentSearches(limit: Int): Flow<List<SearchHistory>> =
        searchHistoryDao.getRecentSearches(limit)
}
