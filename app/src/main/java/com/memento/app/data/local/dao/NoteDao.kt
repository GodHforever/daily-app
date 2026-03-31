package com.memento.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.memento.app.data.local.entity.Note
import com.memento.app.data.local.entity.NoteWithDetails
import kotlinx.coroutines.flow.Flow

/**
 * 笔记数据访问对象
 */
@Dao
interface NoteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): Note?

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getWithDetailsById(id: Long): NoteWithDetails?

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun getAllNotes(): Flow<List<Note>>

    @Transaction
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun getAllNotesWithDetails(): Flow<List<NoteWithDetails>>

    // 按日期范围查询（用于日历视图）
    @Transaction
    @Query("SELECT * FROM notes WHERE createdAt >= :startTime AND createdAt < :endTime ORDER BY createdAt DESC")
    fun getNotesByDateRange(startTime: Long, endTime: Long): Flow<List<NoteWithDetails>>

    // 搜索笔记内容
    @Transaction
    @Query("SELECT * FROM notes WHERE content LIKE '%' || :keyword || '%' ORDER BY createdAt DESC")
    fun searchNotes(keyword: String): Flow<List<NoteWithDetails>>

    // 随机获取笔记
    @Transaction
    @Query("SELECT * FROM notes ORDER BY RANDOM() LIMIT :count")
    suspend fun getRandomNotes(count: Int): List<NoteWithDetails>

    // 那年今日：获取历史上同月同日的笔记
    @Transaction
    @Query("""
        SELECT * FROM notes
        WHERE strftime('%m-%d', createdAt / 1000, 'unixepoch', 'localtime') = :monthDay
        ORDER BY createdAt DESC
    """)
    fun getNotesOnThisDay(monthDay: String): Flow<List<NoteWithDetails>>

    // 获取笔记总数
    @Query("SELECT COUNT(*) FROM notes")
    suspend fun getNoteCount(): Int

    // 按ID列表查询笔记
    @Transaction
    @Query("SELECT * FROM notes WHERE id IN (:noteIds) ORDER BY createdAt DESC")
    suspend fun getNotesByIds(noteIds: List<Long>): List<NoteWithDetails>
}
