package com.memento.app.ui.random

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RandomUiState(
    val note: NoteWithDetails? = null,
    val isEmpty: Boolean = false,
    val isLoading: Boolean = true
)

class RandomViewModel(context: Context) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())

    private val _uiState = MutableStateFlow(RandomUiState())
    val uiState: StateFlow<RandomUiState> = _uiState.asStateFlow()

    init { loadRandom() }

    fun loadRandom() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val notes = noteRepo.getRandomNotes(1)
            _uiState.value = RandomUiState(
                note = notes.firstOrNull(),
                isEmpty = notes.isEmpty(),
                isLoading = false
            )
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RandomViewModel(context) as T
    }
}

@Composable
fun RandomScreen(
    onNoteClick: (Long) -> Unit,
    onViewDayNotes: (Long) -> Unit = {},
    onThumbnailClick: (Long, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val viewModel: RandomViewModel = viewModel(factory = RandomViewModel.Factory(context.applicationContext))
    val state by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            state.isLoading -> Text("加载中...")
            state.isEmpty -> Text("暂无笔记", style = MaterialTheme.typography.titleLarge)
            state.note != null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NoteCard(
                        noteWithDetails = state.note!!,
                        timeDisplayMode = TimeDisplayMode.FULL,
                        onCardClick = onNoteClick,
                        onThumbnailClick = { index ->
                            onThumbnailClick(state.note!!.note.id, index)
                        },
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    )

                    Spacer(Modifier.height(24.dp))

                    Button(onClick = { viewModel.loadRandom() }, modifier = Modifier.fillMaxWidth()) {
                        Text("换一个")
                    }

                    Spacer(Modifier.height(8.dp))

                    // Bug #7: 跳转到当日笔记列表而非详情页
                    OutlinedButton(
                        onClick = { onViewDayNotes(state.note!!.note.createdAt) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("查看当日全部笔记")
                    }
                }
            }
        }
    }
}
