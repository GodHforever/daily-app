package com.memento.app

import com.memento.app.data.local.entity.NoteTagCrossRef
import com.memento.app.data.local.entity.Tag
import com.memento.app.data.repository.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TagHierarchyTest {

    private lateinit var repo: FakeTagRepository

    @Before
    fun setup() {
        repo = FakeTagRepository()
    }

    @Test
    fun `leaf tag has no descendants`() = runTest {
        repo.addTag(Tag(id = 1, name = "leaf", level = 2, fullPath = "a/b/leaf"))
        val descendants = repo.getAllDescendantTagIds(1)
        assertTrue(descendants.isEmpty())
    }

    @Test
    fun `parent with one child`() = runTest {
        repo.addTag(Tag(id = 1, name = "parent", level = 0, fullPath = "parent"))
        repo.addTag(Tag(id = 2, name = "child", parentId = 1, level = 1, fullPath = "parent/child"))
        val descendants = repo.getAllDescendantTagIds(1)
        assertEquals(listOf(2L), descendants)
    }

    @Test
    fun `three level hierarchy returns all descendants`() = runTest {
        repo.addTag(Tag(id = 1, name = "L0", level = 0, fullPath = "L0"))
        repo.addTag(Tag(id = 2, name = "L1", parentId = 1, level = 1, fullPath = "L0/L1"))
        repo.addTag(Tag(id = 3, name = "L2", parentId = 2, level = 2, fullPath = "L0/L1/L2"))
        val descendants = repo.getAllDescendantTagIds(1)
        assertEquals(listOf(2L, 3L), descendants)
    }

    @Test
    fun `parent with multiple children`() = runTest {
        repo.addTag(Tag(id = 1, name = "parent", level = 0, fullPath = "parent"))
        repo.addTag(Tag(id = 2, name = "child1", parentId = 1, level = 1, fullPath = "parent/child1"))
        repo.addTag(Tag(id = 3, name = "child2", parentId = 1, level = 1, fullPath = "parent/child2"))
        val descendants = repo.getAllDescendantTagIds(1)
        assertEquals(setOf(2L, 3L), descendants.toSet())
    }

    @Test
    fun `complex tree with branches`() = runTest {
        // L0(1) -> L1a(2), L1b(3)
        // L1a(2) -> L2a(4)
        // L1b(3) -> L2b(5), L2c(6)
        repo.addTag(Tag(id = 1, name = "L0", level = 0, fullPath = "L0"))
        repo.addTag(Tag(id = 2, name = "L1a", parentId = 1, level = 1, fullPath = "L0/L1a"))
        repo.addTag(Tag(id = 3, name = "L1b", parentId = 1, level = 1, fullPath = "L0/L1b"))
        repo.addTag(Tag(id = 4, name = "L2a", parentId = 2, level = 2, fullPath = "L0/L1a/L2a"))
        repo.addTag(Tag(id = 5, name = "L2b", parentId = 3, level = 2, fullPath = "L0/L1b/L2b"))
        repo.addTag(Tag(id = 6, name = "L2c", parentId = 3, level = 2, fullPath = "L0/L1b/L2c"))

        val descendants = repo.getAllDescendantTagIds(1)
        assertEquals(setOf(2L, 3L, 4L, 5L, 6L), descendants.toSet())
    }

    @Test
    fun `mid-level tag only returns its subtree`() = runTest {
        repo.addTag(Tag(id = 1, name = "L0", level = 0, fullPath = "L0"))
        repo.addTag(Tag(id = 2, name = "L1a", parentId = 1, level = 1, fullPath = "L0/L1a"))
        repo.addTag(Tag(id = 3, name = "L1b", parentId = 1, level = 1, fullPath = "L0/L1b"))
        repo.addTag(Tag(id = 4, name = "L2a", parentId = 2, level = 2, fullPath = "L0/L1a/L2a"))

        val descendants = repo.getAllDescendantTagIds(2)
        assertEquals(listOf(4L), descendants)
    }

    @Test
    fun `getNoteIdsByTags deduplicates`() = runTest {
        repo.addCrossRef(NoteTagCrossRef(noteId = 1, tagId = 10))
        repo.addCrossRef(NoteTagCrossRef(noteId = 1, tagId = 20))
        repo.addCrossRef(NoteTagCrossRef(noteId = 2, tagId = 10))
        val noteIds = repo.getNoteIdsByTags(listOf(10, 20))
        assertEquals(setOf(1L, 2L), noteIds.toSet())
    }

    @Test
    fun `getNoteCountByTags deduplicates`() = runTest {
        repo.addCrossRef(NoteTagCrossRef(noteId = 1, tagId = 10))
        repo.addCrossRef(NoteTagCrossRef(noteId = 1, tagId = 20))
        repo.addCrossRef(NoteTagCrossRef(noteId = 2, tagId = 20))
        val count = repo.getNoteCountByTags(listOf(10, 20))
        assertEquals(2, count)
    }

    @Test
    fun `nonexistent tag has no descendants`() = runTest {
        val descendants = repo.getAllDescendantTagIds(999)
        assertTrue(descendants.isEmpty())
    }
}

private class FakeTagRepository : TagRepository {
    private val tags = mutableListOf<Tag>()
    private val crossRefs = mutableListOf<NoteTagCrossRef>()

    fun addTag(tag: Tag) { tags.add(tag) }
    fun addCrossRef(ref: NoteTagCrossRef) { crossRefs.add(ref) }

    override suspend fun getChildTagIds(parentId: Long): List<Long> =
        tags.filter { it.parentId == parentId }.map { it.id }

    override suspend fun getNoteIdsByTags(tagIds: List<Long>): List<Long> =
        crossRefs.filter { it.tagId in tagIds }.map { it.noteId }.distinct()

    override suspend fun getNoteCountByTags(tagIds: List<Long>): Int =
        crossRefs.filter { it.tagId in tagIds }.map { it.noteId }.distinct().size

    override suspend fun getAllDescendantTagIds(tagId: Long): List<Long> {
        val result = mutableListOf<Long>()
        val childIds = getChildTagIds(tagId)
        for (childId in childIds) {
            result.add(childId)
            result.addAll(getAllDescendantTagIds(childId))
        }
        return result
    }

    // Unused methods - minimal stubs
    override suspend fun insert(tag: Tag): Long = 0
    override suspend fun update(tag: Tag) {}
    override suspend fun delete(tag: Tag) {}
    override suspend fun getById(id: Long): Tag? = tags.find { it.id == id }
    override fun getAllTags(): Flow<List<Tag>> = flowOf(tags)
    override fun getRootTags(): Flow<List<Tag>> = flowOf(tags.filter { it.parentId == null })
    override fun getChildTags(parentId: Long): Flow<List<Tag>> = flowOf(tags.filter { it.parentId == parentId })
    override suspend fun getNoteCountByTag(tagId: Long): Int = crossRefs.count { it.tagId == tagId }
    override suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef) {}
    override suspend fun deleteNoteTagCrossRef(crossRef: NoteTagCrossRef) {}
    override suspend fun deleteAllTagsForNote(noteId: Long) {}
    override fun getTagsForNote(noteId: Long): Flow<List<Tag>> = flowOf(emptyList())
    override suspend fun getNoteIdsByTag(tagId: Long): List<Long> = crossRefs.filter { it.tagId == tagId }.map { it.noteId }
}
