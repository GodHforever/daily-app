package com.memento.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTest {

    @Test
    fun `bottom nav items count is 5`() {
        assertEquals(5, Screen.bottomNavItems.size)
    }

    @Test
    fun `bottom nav items have icons`() {
        Screen.bottomNavItems.forEach { screen ->
            assertTrue("${screen.title} should have an icon", screen.icon != null)
        }
    }

    @Test
    fun `bottom nav items routes are unique`() {
        val routes = Screen.bottomNavItems.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun `Detail createRoute formats correctly`() {
        assertEquals("detail/42", Screen.Detail.createRoute(42))
        assertEquals("detail/1", Screen.Detail.createRoute(1))
    }

    @Test
    fun `Edit createRoute without noteId`() {
        assertEquals("edit", Screen.Edit.createRoute())
        assertEquals("edit", Screen.Edit.createRoute(null))
    }

    @Test
    fun `Edit createRoute with noteId`() {
        assertEquals("edit?noteId=42", Screen.Edit.createRoute(42))
    }

    @Test
    fun `non-tab screens have no icon`() {
        assertNull(Screen.Detail.icon)
        assertNull(Screen.Edit.icon)
        assertNull(Screen.Search.icon)
        assertNull(Screen.Export.icon)
    }

    @Test
    fun `screen titles are Chinese`() {
        assertEquals("今天", Screen.Today.title)
        assertEquals("日历", Screen.Calendar.title)
        assertEquals("随机", Screen.Random.title)
        assertEquals("标签", Screen.Tags.title)
        assertEquals("全部", Screen.All.title)
    }
}
