package com.memento.app.data.repository

import com.memento.app.data.local.dao.TagDao
import com.memento.app.data.local.entity.NoteTagCrossRef
import com.memento.app.data.local.entity.Tag
import kotlinx.coroutines.flow.Flow

/**
 * 标签仓库实现
 */
class TagRepositoryImpl(
    private val tagDao: TagDao
) : TagRepository {

    override suspend fun insert(tag: Tag): Long = tagDao.insert(tag)

    override suspend fun update(tag: Tag) = tagDao.update(tag)

    override suspend fun delete(tag: Tag) = tagDao.delete(tag)

    override suspend fun getById(id: Long): Tag? = tagDao.getById(id)

    override fun getAllTags(): Flow<List<Tag>> = tagDao.getAllTags()

    override fun getRootTags(): Flow<List<Tag>> = tagDao.getRootTags()

    override fun getChildTags(parentId: Long): Flow<List<Tag>> = tagDao.getChildTags(parentId)

    override suspend fun getNoteCountByTag(tagId: Long): Int = tagDao.getNoteCountByTag(tagId)

    override suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef) =
        tagDao.insertNoteTagCrossRef(crossRef)

    override suspend fun deleteNoteTagCrossRef(crossRef: NoteTagCrossRef) =
        tagDao.deleteNoteTagCrossRef(crossRef)

    override suspend fun deleteAllTagsForNote(noteId: Long) =
        tagDao.deleteAllTagsForNote(noteId)

    override fun getTagsForNote(noteId: Long): Flow<List<Tag>> = tagDao.getTagsForNote(noteId)

    override suspend fun getNoteIdsByTag(tagId: Long): List<Long> = tagDao.getNoteIdsByTag(tagId)

    override suspend fun getChildTagIds(parentId: Long): List<Long> = tagDao.getChildTagIds(parentId)

    override suspend fun getNoteIdsByTags(tagIds: List<Long>): List<Long> = tagDao.getNoteIdsByTags(tagIds)

    override suspend fun getNoteCountByTags(tagIds: List<Long>): Int = tagDao.getNoteCountByTags(tagIds)

    override suspend fun getAllDescendantTagIds(tagId: Long): List<Long> {
        val result = mutableListOf<Long>()
        val childIds = tagDao.getChildTagIds(tagId)
        for (childId in childIds) {
            result.add(childId)
            result.addAll(getAllDescendantTagIds(childId))
        }
        return result
    }
}
