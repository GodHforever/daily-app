package com.memento.app.ui.navigation

import java.net.URLEncoder
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Today
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 定义所有导航路由
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector? = null
) {
    // 底部导航 Tab
    data object Today : Screen("today", "今天", Icons.Default.Today)
    data object Calendar : Screen("calendar", "日历", Icons.Default.CalendarMonth)
    data object Random : Screen("random", "随机", Icons.Default.Casino)
    data object Tags : Screen("tags", "标签", Icons.Default.Style)
    data object All : Screen("all", "全部", Icons.Default.List)

    // 详情页（非 Tab）
    data object Detail : Screen("detail/{noteId}", "详情") {
        fun createRoute(noteId: Long) = "detail/$noteId"
    }

    // 编辑页
    data object Edit : Screen("edit?noteId={noteId}", "编辑") {
        fun createRoute(noteId: Long? = null) =
            if (noteId != null) "edit?noteId=$noteId" else "edit"
    }

    // 搜索页
    data object Search : Screen("search", "搜索")

    // 媒体预览页
    data object MediaPreview : Screen("media_preview/{noteId}/{initialIndex}", "预览") {
        fun createRoute(noteId: Long, initialIndex: Int) = "media_preview/$noteId/$initialIndex"
    }

    // 导出页
    data object Export : Screen("export", "导出")

    // 日笔记列表页（从随机/日历等处跳转）
    data object DayNotes : Screen("day_notes/{dateMillis}", "日笔记") {
        fun createRoute(dateMillis: Long) = "day_notes/$dateMillis"
    }

    // 标签笔记列表页
    data object TagNotes : Screen("tag_notes/{tagId}/{tagName}", "标签笔记") {
        fun createRoute(tagId: Long, tagName: String) = "tag_notes/$tagId/${URLEncoder.encode(tagName, "UTF-8")}"
    }

    // 全部媒体预览页（跨笔记浏览）
    data object AllMediaPreview : Screen("all_media_preview/{globalIndex}", "全部媒体预览") {
        fun createRoute(globalIndex: Int) = "all_media_preview/$globalIndex"
    }

    companion object {
        // 底部导航项列表
        val bottomNavItems = listOf(Today, Calendar, Random, Tags, All)
    }
}
