package com.memento.app.ui.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.Attachment
import com.memento.app.data.local.entity.Note
import com.memento.app.data.local.entity.Tag
import com.memento.app.data.repository.NoteRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

data class NoteDetailUiState(
    val note: Note? = null,
    val attachments: List<Attachment> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val isLoading: Boolean = true,
    val showDeleteConfirmation: Boolean = false,
    val isDeleted: Boolean = false
)

class NoteDetailViewModel(
    context: Context,
    private val noteId: Long
) : ViewModel() {

    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())

    private val _uiState = MutableStateFlow(NoteDetailUiState())
    val uiState: StateFlow<NoteDetailUiState> = _uiState.asStateFlow()

    init {
        loadNote()
    }

    fun loadNote() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val noteWithDetails = noteRepo.getWithDetailsById(noteId)
            if (noteWithDetails != null) {
                _uiState.value = _uiState.value.copy(
                    note = noteWithDetails.note,
                    attachments = noteWithDetails.attachments.sortedBy { it.sortOrder },
                    tags = noteWithDetails.tags,
                    isLoading = false
                )
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun showDeleteConfirmation() {
        _uiState.value = _uiState.value.copy(showDeleteConfirmation = true)
    }

    fun dismissDeleteConfirmation() {
        _uiState.value = _uiState.value.copy(showDeleteConfirmation = false)
    }

    fun deleteNote() {
        viewModelScope.launch {
            val note = _uiState.value.note ?: return@launch
            noteRepo.delete(note)
            Timber.d("删除笔记: id=${note.id}")
            _uiState.value = _uiState.value.copy(
                showDeleteConfirmation = false,
                isDeleted = true
            )
        }
    }

    class Factory(
        private val context: Context,
        private val noteId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoteDetailViewModel(context, noteId) as T
        }
    }
}
