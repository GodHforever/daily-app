package com.memento.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 笔记实体
 */
@Entity(
    tableName = "notes",
    indices = [Index("createdAt")]
)
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
)
