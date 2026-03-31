package com.memento.app.ui.today

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
import java.util.Calendar

data class YearGroup(
    val year: Int,
    val weekday: String,
    val notes: List<NoteWithDetails>
)

data class TodayUiState(
    val todayLabel: String = "",
    val todayNotes: List<NoteWithDetails> = emptyList(),
    val onThisDayGroups: List<YearGroup> = emptyList(),
    val isLoading: Boolean = true
)

class TodayViewModel(context: Context) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())

    private val _uiState = MutableStateFlow(TodayUiState())
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        val now = System.currentTimeMillis()
        val todayStart = TimeUtils.getStartOfDay(now)
        val todayEnd = TimeUtils.getEndOfDay(now)
        val todayLabel = TimeUtils.formatDateHeader(now)
        val monthDay = TimeUtils.getMonthDay(now)
        val currentYear = TimeUtils.getYear(now)

        _uiState.value = _uiState.value.copy(todayLabel = todayLabel)

        viewModelScope.launch {
            noteRepo.getNotesByDateRange(todayStart, todayEnd).collect { notes ->
                _uiState.value = _uiState.value.copy(todayNotes = notes, isLoading = false)
            }
        }

        viewModelScope.launch {
            noteRepo.getNotesOnThisDay(monthDay).collect { allNotes ->
                val groups = allNotes
                    .filter { TimeUtils.getYear(it.note.createdAt) != currentYear }
                    .groupBy { TimeUtils.getYear(it.note.createdAt) }
                    .entries
                    .sortedByDescending { it.key }
                    .map { (year, notes) ->
                        // 计算那年今天是星期几
                        val cal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, Calendar.getInstance().get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, Calendar.getInstance().get(Calendar.DAY_OF_MONTH))
                        }
                        YearGroup(year, TimeUtils.getWeekday(cal.timeInMillis), notes)
                    }
                _uiState.value = _uiState.value.copy(onThisDayGroups = groups)
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TodayViewModel(context) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    onNoteClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    onSearchClick: () -> Unit,
    onExportClick: () -> Unit = {},
    onThumbnailClick: (Long, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val viewModel: TodayViewModel = viewModel(factory = TodayViewModel.Factory(context.applicationContext))
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Memento") },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Default.Search, "搜索")
                    }
                    IconButton(onClick = onExportClick) {
                        Icon(Icons.Default.MoreVert, "更多")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, "添加笔记")
            }
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 今日笔记标题
                item {
                    Text(
                        text = state.todayLabel,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                if (state.todayNotes.isEmpty()) {
                    item {
                        Text(
                            "暂无今日笔记",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(state.todayNotes, key = { it.note.id }) { note ->
                        NoteCard(
                            noteWithDetails = note,
                            timeDisplayMode = TimeDisplayMode.TIME_ONLY,
                            onCardClick = onNoteClick,
                            onThumbnailClick = { index -> onThumbnailClick(note.note.id, index) }
                        )
                    }
                }

                // 那年今日（始终显示标题）
                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "那年今日",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                if (state.onThisDayGroups.isEmpty()) {
                    item {
                        Text(
                            "暂无历史回忆",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    state.onThisDayGroups.forEach { group ->
                        item {
                            Text(
                                "${group.year}年 ${group.weekday}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        items(group.notes, key = { it.note.id }) { note ->
                            NoteCard(
                                noteWithDetails = note,
                                timeDisplayMode = TimeDisplayMode.TIME_ONLY,
                                onCardClick = onNoteClick,
                                onThumbnailClick = { index -> onThumbnailClick(note.note.id, index) }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}
