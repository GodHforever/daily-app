package com.memento.app.ui.tags

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.NoteWithDetails
import com.memento.app.data.repository.NoteRepositoryImpl
import com.memento.app.data.repository.TagRepositoryImpl
import com.memento.app.ui.components.NoteCard
import com.memento.app.ui.components.TimeDisplayMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TagNotesViewModel(context: Context, tagId: Long) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())
    private val tagRepo = TagRepositoryImpl(db.tagDao())

    private val _notes = MutableStateFlow<List<NoteWithDetails>>(emptyList())
    val notes: StateFlow<List<NoteWithDetails>> = _notes.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val allTagIds = listOf(tagId) + tagRepo.getAllDescendantTagIds(tagId)
                timber.log.Timber.d("TagNotes: tagId=$tagId, allTagIds=$allTagIds")
                val noteIds = tagRepo.getNoteIdsByTags(allTagIds)
                timber.log.Timber.d("TagNotes: noteIds=$noteIds")
                if (noteIds.isNotEmpty()) {
                    _notes.value = noteRepo.getNotesByIds(noteIds)
                    timber.log.Timber.d("TagNotes: loaded ${_notes.value.size} notes")
                }
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Failed to load notes for tag $tagId")
            }
        }
    }

    class Factory(private val context: Context, private val tagId: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TagNotesViewModel(context, tagId) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagNotesScreen(
    tagId: Long,
    tagName: String,
    onNoteClick: (Long) -> Unit,
    onJumpToDay: (Long) -> Unit,
    onBack: () -> Unit,
    onThumbnailClick: (Long, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val viewModel: TagNotesViewModel = viewModel(factory = TagNotesViewModel.Factory(context.applicationContext, tagId))
    val notes by viewModel.notes.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tagName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (notes.isEmpty()) {
            Text(
                "该标签下暂无笔记",
                modifier = Modifier.padding(innerPadding).padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notes, key = { it.note.id }) { note ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        NoteCard(
                            noteWithDetails = note,
                            timeDisplayMode = TimeDisplayMode.FULL,
                            onCardClick = onNoteClick,
                            onThumbnailClick = { index -> onThumbnailClick(note.note.id, index) },
                            modifier = Modifier.weight(1f)
                        )
                        // 跳转到当日笔记按钮
                        IconButton(onClick = { onJumpToDay(note.note.createdAt) }) {
                            Icon(Icons.Default.OpenInNew, "跳转到当日", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
