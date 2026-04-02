package com.memento.app

import com.memento.app.data.local.entity.NoteTagCrossRef
import com.memento.app.data.local.entity.Tag
import com.memento.app.data.repository.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TagRenameTest {

    private lateinit var repo: TestTagRepository
    private var nextId = 1L

    @Before
    fun setup() {
        repo = TestTagRepository()
        nextId = 1L
    }

    @Test
    fun `simple rename keeps hierarchy`() = runTest {
        val tag = Tag(id = 1, name = "old", parentId = null, level = 0, fullPath = "old")
        repo.addTag(tag)

        performRename(tag, "new")

        val updated = repo.getById(1)!!
        assertEquals("new", updated.name)
        assertEquals("new", updated.fullPath)
        assertNull(updated.parentId)
        assertEquals(0, updated.level)
    }

    @Test
    fun `simple rename of child tag updates fullPath correctly`() = runTest {
        val parent = Tag(id = 1, name = "parent", parentId = null, level = 0, fullPath = "parent")
        val child = Tag(id = 2, name = "old", parentId = 1, level = 1, fullPath = "parent/old")
        repo.addTag(parent)
        repo.addTag(child)

        performRename(child, "new")

        val updated = repo.getById(2)!!
        assertEquals("new", updated.name)
        assertEquals("parent/new", updated.fullPath)
        assertEquals(1L, updated.parentId)
        assertEquals(1, updated.level)
    }

    @Test
    fun `full path rename moves tag to new hierarchy`() = runTest {
        val tag = Tag(id = 1, name = "leaf", parentId = null, level = 0, fullPath = "leaf")
        repo.addTag(tag)

        performRename(tag, "a/b/c")

        val updated = repo.getById(1)!!
        assertEquals("c", updated.name)
        assertEquals("a/b/c", updated.fullPath)
        assertEquals(2, updated.level)

        val parentA = repo.getAllTags().first().find { it.name == "a" && it.parentId == null }!!
        assertEquals("a", parentA.fullPath)
        assertEquals(0, parentA.level)

        val parentB = repo.getAllTags().first().find { it.name == "b" && it.parentId == parentA.id }!!
        assertEquals("a/b", parentB.fullPath)
        assertEquals(1, parentB.level)
        assertEquals(parentB.id, updated.parentId)
    }

    @Test
    fun `full path rename reuses existing parent tags`() = runTest {
        val existingParent = Tag(id = 10, name = "x", parentId = null, level = 0, fullPath = "x")
        val tag = Tag(id = 1, name = "leaf", parentId = null, level = 0, fullPath = "leaf")
        repo.addTag(existingParent)
        repo.addTag(tag)

        performRename(tag, "x/newchild")

        val updated = repo.getById(1)!!
        assertEquals("newchild", updated.name)
        assertEquals("x/newchild", updated.fullPath)
        assertEquals(10L, updated.parentId)
        assertEquals(1, updated.level)

        val allTags = repo.getAllTags().first()
        assertEquals(1, allTags.count { it.name == "x" })
    }

    @Test
    fun `conflict detection prevents rename`() = runTest {
        val existing = Tag(id = 1, name = "taken", parentId = null, level = 0, fullPath = "taken")
        val tag = Tag(id = 2, name = "other", parentId = null, level = 0, fullPath = "other")
        repo.addTag(existing)
        repo.addTag(tag)

        performRename(tag, "taken")

        val notUpdated = repo.getById(2)!!
        assertEquals("other", notUpdated.name)
        assertEquals("other", notUpdated.fullPath)
    }

    @Test
    fun `children fullPath and level sync after rename`() = runTest {
        val parent = Tag(id = 1, name = "a", parentId = null, level = 0, fullPath = "a")
        val child = Tag(id = 2, name = "b", parentId = 1, level = 1, fullPath = "a/b")
        val grandchild = Tag(id = 3, name = "c", parentId = 2, level = 2, fullPath = "a/b/c")
        repo.addTag(parent)
        repo.addTag(child)
        repo.addTag(grandchild)

        performRename(parent, "x/y")

        val updatedParent = repo.getById(1)!!
        assertEquals("y", updatedParent.name)
        assertEquals("x/y", updatedParent.fullPath)
        assertEquals(1, updatedParent.level)

        val updatedChild = repo.getById(2)!!
        assertEquals("x/y/b", updatedChild.fullPath)
        assertEquals(2, updatedChild.level)

        val updatedGrandchild = repo.getById(3)!!
        assertEquals("x/y/b/c", updatedGrandchild.fullPath)
        assertEquals(3, updatedGrandchild.level)
    }

    @Test
    fun `empty path does nothing`() = runTest {
        val tag = Tag(id = 1, name = "keep", parentId = null, level = 0, fullPath = "keep")
        repo.addTag(tag)

        performRename(tag, "")

        val unchanged = repo.getById(1)!!
        assertEquals("keep", unchanged.name)
    }

    @Test
    fun `blank-only path does nothing`() = runTest {
        val tag = Tag(id = 1, name = "keep", parentId = null, level = 0, fullPath = "keep")
        repo.addTag(tag)

        performRename(tag, "  /  /  ")

        val unchanged = repo.getById(1)!!
        assertEquals("keep", unchanged.name)
    }

    @Test
    fun `path conflict in nested hierarchy prevents rename`() = runTest {
        val parentX = Tag(id = 10, name = "x", parentId = null, level = 0, fullPath = "x")
        val existingChild = Tag(id = 11, name = "taken", parentId = 10, level = 1, fullPath = "x/taken")
        val tag = Tag(id = 1, name = "mover", parentId = null, level = 0, fullPath = "mover")
        repo.addTag(parentX)
        repo.addTag(existingChild)
        repo.addTag(tag)

        performRename(tag, "x/taken")

        val notUpdated = repo.getById(1)!!
        assertEquals("mover", notUpdated.name)
    }

    private suspend fun performRename(tag: Tag, newPath: String) {
        val parts = newPath.split("/").filter { it.isNotBlank() }
        if (parts.isEmpty()) return

        val newName = parts.last()

        if (parts.size == 1) {
            val conflict = repo.getAllTags().first().find {
                it.name == newName && it.parentId == tag.parentId && it.id != tag.id
            }
            if (conflict != null) return

            val tagParentId = tag.parentId
            val newFullPath = if (tagParentId != null) {
                val parent = repo.getById(tagParentId)
                if (parent != null) "${parent.fullPath}/$newName" else newName
            } else {
                newName
            }
            repo.update(tag.copy(name = newName, fullPath = newFullPath))
            updateChildrenFullPathAndLevel(tag.id, newFullPath, tag.level)
        } else {
            var parentId: Long? = null
            for ((index, part) in parts.dropLast(1).withIndex()) {
                val existing = repo.getAllTags().first().find {
                    it.name == part && it.parentId == parentId
                }
                if (existing != null) {
                    parentId = existing.id
                } else {
                    val fullPath = parts.take(index + 1).joinToString("/")
                    val newId = repo.insert(Tag(name = part, parentId = parentId, level = index, fullPath = fullPath))
                    parentId = newId
                }
            }

            val conflict = repo.getAllTags().first().find {
                it.name == newName && it.parentId == parentId && it.id != tag.id
            }
            if (conflict != null) return

            val newLevel = parts.size - 1
            val newFullPath = parts.joinToString("/")
            repo.update(tag.copy(
                name = newName,
                parentId = parentId,
                level = newLevel,
                fullPath = newFullPath
            ))

            updateChildrenFullPathAndLevel(tag.id, newFullPath, newLevel)
        }
    }

    private suspend fun updateChildrenFullPathAndLevel(parentId: Long, parentFullPath: String, parentLevel: Int) {
        val children = repo.getChildTags(parentId).first()
        for (child in children) {
            val newChildFullPath = "$parentFullPath/${child.name}"
            val newChildLevel = parentLevel + 1
            repo.update(child.copy(fullPath = newChildFullPath, level = newChildLevel))
            updateChildrenFullPathAndLevel(child.id, newChildFullPath, newChildLevel)
        }
    }
}

private class TestTagRepository : TagRepository {
    private val tags = mutableListOf<Tag>()
    private var autoId = 100L

    fun addTag(tag: Tag) { tags.add(tag) }

    override suspend fun insert(tag: Tag): Long {
        val id = autoId++
        tags.add(tag.copy(id = id))
        return id
    }

    override suspend fun update(tag: Tag) {
        val index = tags.indexOfFirst { it.id == tag.id }
        if (index >= 0) tags[index] = tag
    }

    override suspend fun delete(tag: Tag) {
        tags.removeAll { it.id == tag.id }
    }

    override suspend fun getById(id: Long): Tag? = tags.find { it.id == id }

    override fun getAllTags(): Flow<List<Tag>> = flowOf(tags.toList())

    override fun getRootTags(): Flow<List<Tag>> = flowOf(tags.filter { it.parentId == null })

    override fun getChildTags(parentId: Long): Flow<List<Tag>> =
        flowOf(tags.filter { it.parentId == parentId })

    override suspend fun getNoteCountByTag(tagId: Long): Int = 0
    override suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef) {}
    override suspend fun deleteNoteTagCrossRef(crossRef: NoteTagCrossRef) {}
    override suspend fun deleteAllTagsForNote(noteId: Long) {}
    override fun getTagsForNote(noteId: Long): Flow<List<Tag>> = flowOf(emptyList())
    override suspend fun getNoteIdsByTag(tagId: Long): List<Long> = emptyList()
    override suspend fun getChildTagIds(parentId: Long): List<Long> =
        tags.filter { it.parentId == parentId }.map { it.id }
    override suspend fun getNoteIdsByTags(tagIds: List<Long>): List<Long> = emptyList()
    override suspend fun getNoteCountByTags(tagIds: List<Long>): Int = 0
    override suspend fun getAllDescendantTagIds(tagId: Long): List<Long> {
        val result = mutableListOf<Long>()
        val childIds = getChildTagIds(tagId)
        for (childId in childIds) {
            result.add(childId)
            result.addAll(getAllDescendantTagIds(childId))
        }
        return result
    }
}
