package com.memento.app.ui.all

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.Attachment
import com.memento.app.data.local.entity.MediaType
import com.memento.app.data.local.entity.NoteWithDetails
import com.memento.app.data.repository.NoteRepositoryImpl
import com.memento.app.util.TimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

data class MediaItem(
    val noteId: Long,
    val indexInNote: Int,
    val attachment: Attachment,
    val noteContent: String = "",
    val noteDate: String = ""
)

data class DateMediaGroup(
    val dateLabel: String,
    val items: List<MediaItem>
)

class AllMediaViewModel(context: Context) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())

    private val _groups = MutableStateFlow<List<DateMediaGroup>>(emptyList())
    val groups: StateFlow<List<DateMediaGroup>> = _groups.asStateFlow()

    private val _allMediaItems = MutableStateFlow<List<MediaItem>>(emptyList())
    val allMediaItems: StateFlow<List<MediaItem>> = _allMediaItems.asStateFlow()

    init { loadMedia() }

    private fun loadMedia() {
        viewModelScope.launch {
            noteRepo.getAllNotesWithDetails().collect { notes ->
                val filtered = notes.filter { it.attachments.isNotEmpty() }
                Timber.d("AllMedia: ${filtered.size} notes with attachments, ${notes.size} total")

                val groupsWithTime = filtered
                    .groupBy { TimeUtils.formatShortDate(it.note.createdAt) }
                    .map { (dateLabel, notesOnDate) ->
                        val sortedNotes = notesOnDate.sortedByDescending { it.note.createdAt }
                        DateMediaGroup(
                            dateLabel = dateLabel,
                            items = sortedNotes.flatMap { nwd ->
                                nwd.attachments.sortedBy { it.sortOrder }.mapIndexed { index, attachment ->
                                    MediaItem(
                                        noteId = nwd.note.id,
                                        indexInNote = index,
                                        attachment = attachment,
                                        noteContent = nwd.note.content,
                                        noteDate = TimeUtils.formatShortDate(nwd.note.createdAt)
                                    )
                                }
                            }
                        ) to sortedNotes.first().note.createdAt
                    }
                    .sortedByDescending { it.second }

                _groups.value = groupsWithTime.map { it.first }
                _allMediaItems.value = groupsWithTime.flatMap { it.first.items }
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AllMediaViewModel(context) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AllScreen(
    onNoteClick: (Long) -> Unit,
    onMediaPreviewClick: (Long, Int) -> Unit = { _, _ -> },
    onAllMediaPreviewClick: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: AllMediaViewModel = viewModel(factory = AllMediaViewModel.Factory(context.applicationContext))
    val groups by viewModel.groups.collectAsState()
    val allMediaItems by viewModel.allMediaItems.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("全部") }) }
    ) { innerPadding ->
        if (groups.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("暂无媒体", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(groups, key = { it.dateLabel }) { group ->
                    Column {
                        Text(
                            text = group.dateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            maxItemsInEachRow = 3
                        ) {
                            group.items.forEach { item ->
                                val globalIndex = allMediaItems.indexOf(item)
                                Box(
                                    modifier = Modifier
                                        .width(((LocalContext.current.resources.displayMetrics.widthPixels / LocalContext.current.resources.displayMetrics.density - 16) / 3).dp)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onAllMediaPreviewClick(globalIndex.coerceAtLeast(0)) }
                                ) {
                                    AsyncImage(
                                        model = File(item.attachment.filePath),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (item.attachment.mediaType == MediaType.VIDEO) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("▶", color = Color.White, style = MaterialTheme.typography.titleLarge)
                                        }
                                    }
                                    if (item.attachment.mediaType == MediaType.GIF) {
                                        Box(
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp)
                                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                                .padding(horizontal = 3.dp, vertical = 1.dp)
                                        ) {
                                            Text("GIF", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}
