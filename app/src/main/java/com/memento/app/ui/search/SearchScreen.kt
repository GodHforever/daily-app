package com.memento.app.ui.search

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.NoteWithDetails
import com.memento.app.data.local.entity.SearchHistory
import com.memento.app.data.repository.NoteRepositoryImpl
import com.memento.app.data.repository.SearchHistoryRepositoryImpl
import com.memento.app.ui.components.NoteCard
import com.memento.app.ui.components.TimeDisplayMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<NoteWithDetails> = emptyList(),
    val history: List<SearchHistory> = emptyList(),
    val hasSearched: Boolean = false,
    val isSearching: Boolean = false
)

class SearchViewModel(context: Context) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())
    private val historyRepo = SearchHistoryRepositoryImpl(db.searchHistoryDao())

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            historyRepo.getRecentSearches().collect { history ->
                _uiState.value = _uiState.value.copy(history = history)
            }
        }
    }

    fun search(query: String) {
        if (query.isBlank()) return
        _uiState.value = _uiState.value.copy(query = query, isSearching = true, hasSearched = true)

        viewModelScope.launch {
            historyRepo.insert(SearchHistory(query.trim(), System.currentTimeMillis()))
        }

        viewModelScope.launch {
            noteRepo.searchNotes(query.trim()).collect { results ->
                _uiState.value = _uiState.value.copy(results = results, isSearching = false)
            }
        }
    }

    fun deleteHistoryItem(query: String) {
        viewModelScope.launch { historyRepo.delete(query) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { historyRepo.deleteAll() }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SearchViewModel(context) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onNoteClick: (Long) -> Unit,
    onThumbnailClick: (Long, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory(context.applicationContext))
    val state by viewModel.uiState.collectAsState()
    var queryText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("搜索") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp)
        ) {
            // 搜索栏
            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                label = { Text("搜索笔记内容") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (queryText.isNotEmpty()) {
                        IconButton(onClick = { queryText = "" }) {
                            Icon(Icons.Default.Clear, "清除")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.search(queryText) }),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // 搜索结果或历史
            if (state.hasSearched) {
                if (state.results.isEmpty() && !state.isSearching) {
                    Text(
                        "未找到相关笔记",
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.results, key = { it.note.id }) { note ->
                            NoteCard(
                                noteWithDetails = note,
                                timeDisplayMode = TimeDisplayMode.FULL,
                                onCardClick = onNoteClick,
                                onThumbnailClick = { index -> onThumbnailClick(note.note.id, index) }
                            )
                        }
                    }
                }
            } else {
                // 搜索历史
                if (state.history.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("搜索历史", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { viewModel.clearAllHistory() }) {
                            Text("清空")
                        }
                    }
                    LazyColumn {
                        items(state.history, key = { it.query }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            queryText = item.query
                                            viewModel.search(item.query)
                                        },
                                        onLongClick = { viewModel.deleteHistoryItem(item.query) }
                                    )
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    item.query,
                                    modifier = Modifier.padding(start = 12.dp),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
