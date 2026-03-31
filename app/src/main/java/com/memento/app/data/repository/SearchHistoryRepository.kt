package com.memento.app.data.repository

import com.memento.app.data.local.entity.SearchHistory
import kotlinx.coroutines.flow.Flow

/**
 * 搜索历史仓库接口
 */
interface SearchHistoryRepository {
    suspend fun insert(searchHistory: SearchHistory)
    suspend fun delete(query: String)
    suspend fun deleteAll()
    fun getRecentSearches(limit: Int = 20): Flow<List<SearchHistory>>
}
