package com.memento.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 搜索历史记录
 */
@Entity(tableName = "search_history")
data class SearchHistory(
    @PrimaryKey
    val query: String,
    val lastUsedAt: Long
)
