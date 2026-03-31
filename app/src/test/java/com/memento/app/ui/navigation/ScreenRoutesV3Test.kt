package com.memento.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * V3修复验证测试：验证标签名URL编码、路由生成
 * 使用java.net.URLEncoder模拟android.net.Uri.encode的行为
 */
class ScreenRoutesV3Test {

    // ===== 问题3修复验证：标签名含/时路由不被截断 =====

    @Test
    fun `TagNotes route pattern is correct`() {
        assertEquals("tag_notes/{tagId}/{tagName}", Screen.TagNotes.route)
    }

    @Test
    fun `TagNotes createRoute with simple name does not crash`() {
        val route = Screen.TagNotes.createRoute(1L, "工作")
        assertTrue(route.startsWith("tag_notes/1/"))
    }

    @Test
    fun `TagNotes createRoute with slash in name encodes properly`() {
        // 核心测试：标签名含/时，编码后不会被解析为额外的路径段
        val route = Screen.TagNotes.createRoute(1L, "工作/项目A")
        // 路由应该只有3个/分隔的部分：tag_notes, tagId, encodedTagName
        // 而不是被/项目A拆成第4段
        val slashCount = route.count { it == '/' }
        // "tag_notes/1/encoded" 有2个斜杠
        assertEquals("Route should have exactly 2 slashes (tag_notes / id / encodedName)", 2, slashCount)
    }

    @Test
    fun `TagNotes createRoute with deeply nested tag encodes properly`() {
        val route = Screen.TagNotes.createRoute(5L, "生活/旅行/2026")
        val slashCount = route.count { it == '/' }
        assertEquals(2, slashCount)
    }

    @Test
    fun `TagNotes createRoute with special chars encodes properly`() {
        val route = Screen.TagNotes.createRoute(1L, "标签 (测试) #1")
        val slashCount = route.count { it == '/' }
        assertEquals(2, slashCount)
    }

    // ===== 其他路由不受影响 =====

    @Test
    fun `MediaPreview createRoute formats correctly`() {
        assertEquals("media_preview/10/2", Screen.MediaPreview.createRoute(10L, 2))
    }

    @Test
    fun `DayNotes createRoute formats correctly`() {
        val millis = 1711872000000L
        assertEquals("day_notes/$millis", Screen.DayNotes.createRoute(millis))
    }

    @Test
    fun `Detail createRoute formats correctly`() {
        assertEquals("detail/42", Screen.Detail.createRoute(42))
    }

    // ===== 模拟编码解码往返验证 =====

    @Test
    fun `URL encoding roundtrip preserves tag names`() {
        val testNames = listOf(
            "工作", "工作/项目A", "生活/旅行/2026",
            "标签 空格", "test-tag", "a/b/c/d"
        )
        testNames.forEach { name ->
            val encoded = URLEncoder.encode(name, "UTF-8")
            val decoded = URLDecoder.decode(encoded, "UTF-8")
            assertEquals("Roundtrip should preserve: $name", name, decoded)
        }
    }
}
