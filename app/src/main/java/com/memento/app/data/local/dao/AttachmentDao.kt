package com.memento.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.memento.app.data.local.entity.Attachment
import kotlinx.coroutines.flow.Flow

/**
 * 附件数据访问对象
 */
@Dao
interface AttachmentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attachment: Attachment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(attachments: List<Attachment>)

    @Delete
    suspend fun delete(attachment: Attachment)

    @Query("DELETE FROM attachments WHERE noteId = :noteId")
    suspend fun deleteByNoteId(noteId: Long)

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY sortOrder ASC")
    fun getByNoteId(noteId: Long): Flow<List<Attachment>>

    // 获取日期范围内每个笔记的第一张媒体（用于卡片缩略图）
    @Query("""
        SELECT a.* FROM attachments a
        INNER JOIN notes n ON a.noteId = n.id
        WHERE n.createdAt >= :startTime AND n.createdAt < :endTime
        AND a.sortOrder = (
            SELECT MIN(a2.sortOrder) FROM attachments a2 WHERE a2.noteId = a.noteId
        )
        ORDER BY n.createdAt ASC
    """)
    fun getFirstMediaInDateRange(startTime: Long, endTime: Long): Flow<List<Attachment>>
}
