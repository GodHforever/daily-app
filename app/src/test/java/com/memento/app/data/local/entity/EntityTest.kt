package com.memento.app.data.local.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntityTest {

    @Test
    fun `Note default id is 0`() {
        val note = Note(content = "test", createdAt = 1000L, updatedAt = 2000L)
        assertEquals(0L, note.id)
        assertEquals("test", note.content)
        assertEquals(1000L, note.createdAt)
        assertEquals(2000L, note.updatedAt)
    }

    @Test
    fun `Note with explicit id`() {
        val note = Note(id = 42, content = "hello", createdAt = 100L, updatedAt = 200L)
        assertEquals(42L, note.id)
    }

    @Test
    fun `Note supports empty content`() {
        val note = Note(content = "", createdAt = 0L, updatedAt = 0L)
        assertEquals("", note.content)
    }

    @Test
    fun `Attachment has correct media type`() {
        val att = Attachment(
            noteId = 1L,
            filePath = "/path/to/image.jpg",
            mediaType = MediaType.IMAGE,
            sortOrder = 0,
            createdAt = 1000L
        )
        assertEquals(MediaType.IMAGE, att.mediaType)
        assertEquals(1L, att.noteId)
        assertEquals(0, att.sortOrder)
    }

    @Test
    fun `Attachment GIF media type`() {
        val att = Attachment(
            noteId = 1L,
            filePath = "/path/to/anim.gif",
            mediaType = MediaType.GIF,
            sortOrder = 1,
            createdAt = 1000L
        )
        assertEquals(MediaType.GIF, att.mediaType)
    }

    @Test
    fun `Attachment VIDEO media type`() {
        val att = Attachment(
            noteId = 1L,
            filePath = "/path/to/video.mp4",
            mediaType = MediaType.VIDEO,
            sortOrder = 2,
            createdAt = 1000L
        )
        assertEquals(MediaType.VIDEO, att.mediaType)
    }

    @Test
    fun `MediaType enum has three values`() {
        val values = MediaType.entries
        assertEquals(3, values.size)
        assertTrue(values.contains(MediaType.IMAGE))
        assertTrue(values.contains(MediaType.GIF))
        assertTrue(values.contains(MediaType.VIDEO))
    }

    @Test
    fun `Tag default values`() {
        val tag = Tag(name = "test")
        assertEquals(0L, tag.id)
        assertNull(tag.parentId)
        assertEquals(0, tag.level)
        assertEquals("", tag.fullPath)
    }

    @Test
    fun `Tag with hierarchy`() {
        val tag = Tag(
            id = 3,
            name = "丙",
            parentId = 2,
            level = 2,
            fullPath = "甲/乙/丙"
        )
        assertEquals("丙", tag.name)
        assertEquals(2L, tag.parentId)
        assertEquals(2, tag.level)
        assertEquals("甲/乙/丙", tag.fullPath)
    }

    @Test
    fun `NoteTagCrossRef holds composite key`() {
        val crossRef = NoteTagCrossRef(noteId = 10, tagId = 20)
        assertEquals(10L, crossRef.noteId)
        assertEquals(20L, crossRef.tagId)
    }

    @Test
    fun `SearchHistory uses query as primary key`() {
        val history = SearchHistory(query = "test search", lastUsedAt = 5000L)
        assertEquals("test search", history.query)
        assertEquals(5000L, history.lastUsedAt)
    }

    @Test
    fun `NoteWithDetails default empty lists`() {
        val note = Note(id = 1, content = "test", createdAt = 100L, updatedAt = 200L)
        val nwd = NoteWithDetails(note = note)
        assertTrue(nwd.attachments.isEmpty())
        assertTrue(nwd.tags.isEmpty())
    }

    @Test
    fun `NoteWithDetails with attachments and tags`() {
        val note = Note(id = 1, content = "test", createdAt = 100L, updatedAt = 200L)
        val attachments = listOf(
            Attachment(id = 1, noteId = 1, filePath = "/a.jpg", mediaType = MediaType.IMAGE, sortOrder = 0, createdAt = 100L),
            Attachment(id = 2, noteId = 1, filePath = "/b.mp4", mediaType = MediaType.VIDEO, sortOrder = 1, createdAt = 100L)
        )
        val tags = listOf(
            Tag(id = 1, name = "tag1", fullPath = "tag1"),
            Tag(id = 2, name = "tag2", parentId = 1, level = 1, fullPath = "tag1/tag2")
        )
        val nwd = NoteWithDetails(note = note, attachments = attachments, tags = tags)
        assertEquals(2, nwd.attachments.size)
        assertEquals(2, nwd.tags.size)
        assertEquals("tag1/tag2", nwd.tags[1].fullPath)
    }
}
