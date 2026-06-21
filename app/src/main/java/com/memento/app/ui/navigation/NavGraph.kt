package com.memento.app.ui.navigation

import java.net.URLDecoder
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.Attachment
import com.memento.app.data.repository.NoteRepositoryImpl
import com.memento.app.ui.all.AllScreen
import com.memento.app.ui.calendar.CalendarScreen
import com.memento.app.ui.components.MediaPreviewScreen
import com.memento.app.ui.day.DayNotesScreen
import com.memento.app.ui.detail.DetailScreen
import com.memento.app.ui.edit.EditScreen
import com.memento.app.ui.export.ExportScreen
import com.memento.app.ui.random.RandomScreen
import com.memento.app.ui.search.SearchScreen
import com.memento.app.ui.tags.TagNotesScreen
import com.memento.app.ui.tags.TagsScreen
import com.memento.app.ui.today.TodayScreen

@Composable
fun MementoNavHost() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = Screen.bottomNavItems.any { it.route == currentRoute }

    Scaffold(
        bottomBar = { if (showBottomBar) BottomNavBar(navController = navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Today.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Today.route) {
                TodayScreen(
                    onNoteClick = { navController.navigate(Screen.Detail.createRoute(it)) },
                    onAddClick = { navController.navigate(Screen.Edit.createRoute()) },
                    onSearchClick = { navController.navigate(Screen.Search.route) },
                    onExportClick = { navController.navigate(Screen.Export.route) },
                    onThumbnailClick = { noteId, index -> navController.navigate(Screen.MediaPreview.createRoute(noteId, index)) }
                )
            }
            composable(Screen.Calendar.route) {
                CalendarScreen(
                    onNoteClick = { navController.navigate(Screen.Detail.createRoute(it)) },
                    onThumbnailClick = { noteId, index -> navController.navigate(Screen.MediaPreview.createRoute(noteId, index)) },
                    onDayClick = { dateMillis -> navController.navigate(Screen.DayNotes.createRoute(dateMillis)) }
                )
            }
            composable(Screen.Random.route) {
                RandomScreen(
                    onNoteClick = { navController.navigate(Screen.Detail.createRoute(it)) },
                    onViewDayNotes = { navController.navigate(Screen.DayNotes.createRoute(it)) },
                    onThumbnailClick = { noteId, index -> navController.navigate(Screen.MediaPreview.createRoute(noteId, index)) }
                )
            }
            composable(Screen.Tags.route) {
                TagsScreen(
                    onNoteClick = { navController.navigate(Screen.Detail.createRoute(it)) },
                    onTagClick = { tagId, tagName -> navController.navigate(Screen.TagNotes.createRoute(tagId, tagName)) }
                )
            }
            composable(Screen.All.route) {
                AllScreen(
                    onNoteClick = { navController.navigate(Screen.Detail.createRoute(it)) },
                    onMediaPreviewClick = { noteId, index -> navController.navigate(Screen.MediaPreview.createRoute(noteId, index)) },
                    onAllMediaPreviewClick = { globalIndex -> navController.navigate(Screen.AllMediaPreview.createRoute(globalIndex)) }
                )
            }

            composable(
                route = Screen.Detail.route,
                arguments = listOf(navArgument("noteId") { type = NavType.LongType })
            ) {
                val noteId = it.arguments?.getLong("noteId") ?: 0L
                DetailScreen(
                    noteId = noteId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Screen.Edit.createRoute(id)) },
                    onMediaPreview = { id, index -> navController.navigate(Screen.MediaPreview.createRoute(id, index)) },
                    onTagClick = { tagId, tagName -> navController.navigate(Screen.TagNotes.createRoute(tagId, tagName)) }
                )
            }

            composable(
                route = Screen.Edit.route,
                arguments = listOf(navArgument("noteId") { type = NavType.LongType; defaultValue = -1L })
            ) {
                val noteId = it.arguments?.getLong("noteId") ?: -1L
                EditScreen(noteId = if (noteId == -1L) null else noteId, onBack = { navController.popBackStack() })
            }

            composable(Screen.Search.route) {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onNoteClick = { navController.navigate(Screen.Detail.createRoute(it)) },
                    onThumbnailClick = { noteId, index -> navController.navigate(Screen.MediaPreview.createRoute(noteId, index)) }
                )
            }

            composable(Screen.Export.route) {
                ExportScreen(onBack = { navController.popBackStack() })
            }

            // 媒体预览页
            composable(
                route = Screen.MediaPreview.route,
                arguments = listOf(
                    navArgument("noteId") { type = NavType.LongType },
                    navArgument("initialIndex") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                val initialIndex = backStackEntry.arguments?.getInt("initialIndex") ?: 0
                val context = LocalContext.current
                var attachments by remember { mutableStateOf<List<Attachment>>(emptyList()) }
                LaunchedEffect(noteId) {
                    val db = MementoDatabase.getInstance(context.applicationContext)
                    val repo = NoteRepositoryImpl(db.noteDao())
                    val noteWithDetails = repo.getWithDetailsById(noteId)
                    attachments = noteWithDetails?.attachments ?: emptyList()
                }
                if (attachments.isNotEmpty()) {
                    MediaPreviewScreen(
                        attachments = attachments,
                        initialIndex = initialIndex,
                        onDismiss = { navController.popBackStack() }
                    )
                }
            }

            composable(
                route = Screen.DayNotes.route,
                arguments = listOf(navArgument("dateMillis") { type = NavType.LongType })
            ) {
                val dateMillis = it.arguments?.getLong("dateMillis") ?: 0L
                DayNotesScreen(
                    dateMillis = dateMillis,
                    onNoteClick = { noteId -> navController.navigate(Screen.Detail.createRoute(noteId)) },
                    onBack = { navController.popBackStack() },
                    onThumbnailClick = { noteId, index -> navController.navigate(Screen.MediaPreview.createRoute(noteId, index)) }
                )
            }

            composable(
                route = Screen.TagNotes.route,
                arguments = listOf(
                    navArgument("tagId") { type = NavType.LongType },
                    navArgument("tagName") { type = NavType.StringType }
                )
            ) {
                val tagId = it.arguments?.getLong("tagId") ?: 0L
                val tagName = URLDecoder.decode(it.arguments?.getString("tagName") ?: "", "UTF-8")
                TagNotesScreen(
                    tagId = tagId,
                    tagName = tagName,
                    onNoteClick = { noteId -> navController.navigate(Screen.Detail.createRoute(noteId)) },
                    onJumpToDay = { dateMillis -> navController.navigate(Screen.DayNotes.createRoute(dateMillis)) },
                    onBack = { navController.popBackStack() },
                    onThumbnailClick = { noteId, index -> navController.navigate(Screen.MediaPreview.createRoute(noteId, index)) }
                )
            }

            // 全部媒体预览页（跨笔记浏览）
            composable(
                route = Screen.AllMediaPreview.route,
                arguments = listOf(navArgument("globalIndex") { type = NavType.IntType })
            ) { backStackEntry ->
                val globalIndex = backStackEntry.arguments?.getInt("globalIndex") ?: 0
                val context = LocalContext.current
                var previewItems by remember { mutableStateOf<List<com.memento.app.ui.components.MediaPreviewItem>>(emptyList()) }
                LaunchedEffect(Unit) {
                    val db = MementoDatabase.getInstance(context.applicationContext)
                    val repo = NoteRepositoryImpl(db.noteDao())
                    repo.getAllNotesWithDetails().collect { notes ->
                        val filtered = notes.filter { it.attachments.isNotEmpty() }
                        val grouped = filtered
                            .groupBy { com.memento.app.util.TimeUtils.formatShortDate(it.note.createdAt) }
                            .flatMap { (_, notesOnDate) ->
                                notesOnDate.sortedByDescending { it.note.createdAt }
                            }
                            .sortedByDescending { it.note.createdAt }
                        previewItems = grouped.flatMap { nwd ->
                            nwd.attachments.sortedBy { it.sortOrder }.map { attachment ->
                                com.memento.app.ui.components.MediaPreviewItem(
                                    attachment = attachment,
                                    noteContent = nwd.note.content,
                                    noteDate = com.memento.app.util.TimeUtils.formatShortDate(nwd.note.createdAt)
                                )
                            }
                        }
                    }
                }
                if (previewItems.isNotEmpty()) {
                    com.memento.app.ui.components.FullMediaPreviewScreen(
                        items = previewItems,
                        initialIndex = globalIndex,
                        onDismiss = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
