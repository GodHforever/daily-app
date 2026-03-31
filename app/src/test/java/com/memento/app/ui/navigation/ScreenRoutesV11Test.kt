package com.memento.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * V1.1 修复验证 - 路由契约测试
 */
class ScreenRoutesV11Test {

    @Test
    fun `MediaPreview route contains noteId and initialIndex params`() {
        assertTrue(Screen.MediaPreview.route.contains("{noteId}"))
        assertTrue(Screen.MediaPreview.route.contains("{initialIndex}"))
    }

    @Test
    fun `MediaPreview createRoute formats correctly`() {
        assertEquals("media_preview/42/0", Screen.MediaPreview.createRoute(42, 0))
        assertEquals("media_preview/1/3", Screen.MediaPreview.createRoute(1, 3))
    }

    @Test
    fun `DayNotes route contains dateMillis param`() {
        assertTrue(Screen.DayNotes.route.contains("{dateMillis}"))
    }

    @Test
    fun `DayNotes createRoute formats correctly`() {
        val millis = 1711800000000L
        assertEquals("day_notes/$millis", Screen.DayNotes.createRoute(millis))
    }

    @Test
    fun `TagNotes route contains tagId and tagName params`() {
        assertTrue(Screen.TagNotes.route.contains("{tagId}"))
        assertTrue(Screen.TagNotes.route.contains("{tagName}"))
    }

    @Test
    fun `TagNotes createRoute formats correctly`() {
        assertEquals("tag_notes/5/work", Screen.TagNotes.createRoute(5, "work"))
    }

    @Test
    fun `all routes are unique`() {
        val allRoutes = listOf(
            Screen.Today.route,
            Screen.Calendar.route,
            Screen.Random.route,
            Screen.Tags.route,
            Screen.All.route,
            Screen.Detail.route,
            Screen.Edit.route,
            Screen.Search.route,
            Screen.MediaPreview.route,
            Screen.Export.route,
            Screen.DayNotes.route,
            Screen.TagNotes.route
        )
        assertEquals(allRoutes.size, allRoutes.toSet().size)
    }
}
