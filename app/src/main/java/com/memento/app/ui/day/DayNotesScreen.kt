package com.memento.app.ui.day

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.memento.app.ui.components.NoteCard
import com.memento.app.ui.components.TimeDisplayMode
import com.memento.app.util.TimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DayNotesViewModel(context: Context, dateMillis: Long) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())

    val dateLabel = TimeUtils.formatDateHeader(dateMillis)
    private val _notes = MutableStateFlow<List<NoteWithDetails>>(emptyList())
    val notes: StateFlow<List<NoteWithDetails>> = _notes.asStateFlow()

    init {
        val dayStart = TimeUtils.getStartOfDay(dateMillis)
        val dayEnd = TimeUtils.getEndOfDay(dateMillis)
        viewModelScope.launch {
            noteRepo.getNotesByDateRange(dayStart, dayEnd).collect { _notes.value = it }
        }
    }

    class Factory(private val context: Context, private val dateMillis: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = DayNotesViewModel(context, dateMillis) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayNotesScreen(
    dateMillis: Long,
    onNoteClick: (Long) -> Unit,
    onBack: () -> Unit,
    onThumbnailClick: (Long, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val viewModel: DayNotesViewModel = viewModel(factory = DayNotesViewModel.Factory(context.applicationContext, dateMillis))
    val notes by viewModel.notes.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(viewModel.dateLabel) },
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
                "该日暂无笔记",
                modifier = Modifier.padding(innerPadding).padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notes, key = { it.note.id }) { note ->
                    NoteCard(
                        noteWithDetails = note,
                        timeDisplayMode = TimeDisplayMode.TIME_ONLY,
                        onCardClick = onNoteClick,
                        onThumbnailClick = { index -> onThumbnailClick(note.note.id, index) }
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
