package com.memento.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.memento.app.data.local.entity.NoteTagCrossRef
import com.memento.app.data.local.entity.Tag
import kotlinx.coroutines.flow.Flow

/**
 * 标签数据访问对象
 */
@Dao
interface TagDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: Tag): Long

    @Update
    suspend fun update(tag: Tag)

    @Delete
    suspend fun delete(tag: Tag)

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getById(id: Long): Tag?

    // 获取所有标签（树形结构用）
    @Query("SELECT * FROM tags ORDER BY fullPath ASC")
    fun getAllTags(): Flow<List<Tag>>

    // 获取顶级标签
    @Query("SELECT * FROM tags WHERE parentId IS NULL ORDER BY name ASC")
    fun getRootTags(): Flow<List<Tag>>

    // 获取子标签
    @Query("SELECT * FROM tags WHERE parentId = :parentId ORDER BY name ASC")
    fun getChildTags(parentId: Long): Flow<List<Tag>>

    // 按标签查笔记数
    @Query("""
        SELECT COUNT(DISTINCT noteId) FROM note_tag_cross_ref WHERE tagId = :tagId
    """)
    suspend fun getNoteCountByTag(tagId: Long): Int

    // 插入笔记-标签关联
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef)

    // 删除笔记-标签关联
    @Delete
    suspend fun deleteNoteTagCrossRef(crossRef: NoteTagCrossRef)

    // 删除笔记的所有标签关联
    @Query("DELETE FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun deleteAllTagsForNote(noteId: Long)

    // 获取笔记的所有标签
    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN note_tag_cross_ref ref ON t.id = ref.tagId
        WHERE ref.noteId = :noteId
        ORDER BY t.fullPath ASC
    """)
    fun getTagsForNote(noteId: Long): Flow<List<Tag>>

    // 获取标签关联的所有笔记ID
    @Query("SELECT DISTINCT noteId FROM note_tag_cross_ref WHERE tagId = :tagId")
    suspend fun getNoteIdsByTag(tagId: Long): List<Long>

    // 删除子标签的所有笔记关联
    @Query("DELETE FROM note_tag_cross_ref WHERE tagId IN (SELECT id FROM tags WHERE parentId = :parentId)")
    suspend fun deleteChildTagCrossRefs(parentId: Long)

    // 获取直接子标签ID列表
    @Query("SELECT id FROM tags WHERE parentId = :parentId")
    suspend fun getChildTagIds(parentId: Long): List<Long>

    // 批量查询多个标签关联的笔记ID（去重）
    @Query("SELECT DISTINCT noteId FROM note_tag_cross_ref WHERE tagId IN (:tagIds)")
    suspend fun getNoteIdsByTags(tagIds: List<Long>): List<Long>

    // 批量统计多个标签关联的笔记数（去重）
    @Query("SELECT COUNT(DISTINCT noteId) FROM note_tag_cross_ref WHERE tagId IN (:tagIds)")
    suspend fun getNoteCountByTags(tagIds: List<Long>): Int
}
