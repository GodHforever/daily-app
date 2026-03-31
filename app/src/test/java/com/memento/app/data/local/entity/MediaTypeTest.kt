package com.memento.app.data.local.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * V1.1 修复验证 - 实体与媒体类型测试
 */
class MediaTypeTest {

    @Test
    fun `MediaType enum has IMAGE GIF VIDEO`() {
        val types = MediaType.values()
        assertEquals(3, types.size)
        assertNotNull(MediaType.valueOf("IMAGE"))
        assertNotNull(MediaType.valueOf("GIF"))
        assertNotNull(MediaType.valueOf("VIDEO"))
    }

    @Test
    fun `Attachment entity holds all media types`() {
        val imageAttachment = Attachment(
            id = 1, noteId = 1, filePath = "/test/photo.jpg",
            mediaType = MediaType.IMAGE, sortOrder = 0, createdAt = 0
        )
        assertEquals(MediaType.IMAGE, imageAttachment.mediaType)

        val gifAttachment = Attachment(
            id = 2, noteId = 1, filePath = "/test/anim.gif",
            mediaType = MediaType.GIF, sortOrder = 1, createdAt = 0
        )
        assertEquals(MediaType.GIF, gifAttachment.mediaType)

        val videoAttachment = Attachment(
            id = 3, noteId = 1, filePath = "/test/clip.mp4",
            mediaType = MediaType.VIDEO, sortOrder = 2, createdAt = 0
        )
        assertEquals(MediaType.VIDEO, videoAttachment.mediaType)
    }

    @Test
    fun `Tag entity supports fullPath and hierarchical structure`() {
        val parent = Tag(id = 1, name = "work", parentId = null, level = 0, fullPath = "work")
        val child = Tag(id = 2, name = "projectA", parentId = 1, level = 1, fullPath = "work/projectA")

        assertEquals("work", parent.fullPath)
        assertEquals("work/projectA", child.fullPath)
        assertEquals(1L, child.parentId)
        assertEquals(1, child.level)
    }

    @Test
    fun `Tag rename updates name and fullPath`() {
        val tag = Tag(id = 1, name = "old", parentId = null, level = 0, fullPath = "old")
        val renamed = tag.copy(name = "new", fullPath = "new")
        assertEquals("new", renamed.name)
        assertEquals("new", renamed.fullPath)
        assertEquals(tag.id, renamed.id)
    }

    @Test
    fun `NoteTagCrossRef holds noteId and tagId`() {
        val ref = NoteTagCrossRef(noteId = 10, tagId = 20)
        assertEquals(10L, ref.noteId)
        assertEquals(20L, ref.tagId)
    }
}
