package com.memento.app.data.repository

import com.memento.app.data.local.entity.NoteTagCrossRef
import com.memento.app.data.local.entity.Tag
import kotlinx.coroutines.flow.Flow

/**
 * 标签仓库接口
 */
interface TagRepository {
    suspend fun insert(tag: Tag): Long
    suspend fun update(tag: Tag)
    suspend fun delete(tag: Tag)
    suspend fun getById(id: Long): Tag?
    fun getAllTags(): Flow<List<Tag>>
    fun getRootTags(): Flow<List<Tag>>
    fun getChildTags(parentId: Long): Flow<List<Tag>>
    suspend fun getNoteCountByTag(tagId: Long): Int
    suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef)
    suspend fun deleteNoteTagCrossRef(crossRef: NoteTagCrossRef)
    suspend fun deleteAllTagsForNote(noteId: Long)
    fun getTagsForNote(noteId: Long): Flow<List<Tag>>
    suspend fun getNoteIdsByTag(tagId: Long): List<Long>
    suspend fun getChildTagIds(parentId: Long): List<Long>
    suspend fun getNoteIdsByTags(tagIds: List<Long>): List<Long>
    suspend fun getNoteCountByTags(tagIds: List<Long>): Int
    suspend fun getAllDescendantTagIds(tagId: Long): List<Long>
}
