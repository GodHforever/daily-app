package com.memento.app.ui.edit

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.Attachment
import com.memento.app.data.local.entity.MediaType
import com.memento.app.data.local.entity.Note
import com.memento.app.data.local.entity.NoteTagCrossRef
import com.memento.app.data.local.entity.Tag
import com.memento.app.data.repository.AttachmentRepositoryImpl
import com.memento.app.data.repository.NoteRepositoryImpl
import com.memento.app.data.repository.TagRepositoryImpl
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.util.UUID

data class AttachmentItem(
    val id: Long = 0,
    val uri: Uri? = null,
    val filePath: String? = null,
    val mediaType: MediaType = MediaType.IMAGE,
    val isNew: Boolean = true
)

data class NoteEditUiState(
    val noteId: Long = 0,
    val content: String = "",
    val dateTime: Long = System.currentTimeMillis(),
    val attachments: List<AttachmentItem> = emptyList(),
    val selectedTags: List<Tag> = emptyList(),
    val allTags: List<Tag> = emptyList(),
    val isSaving: Boolean = false,
    val isLoading: Boolean = false
)

sealed class NoteEditEvent {
    data object SaveSuccess : NoteEditEvent()
    data class Error(val message: String) : NoteEditEvent()
}

class NoteEditViewModel(
    private val context: Context,
    private val noteId: Long?
) : ViewModel() {

    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())
    private val attachmentRepo = AttachmentRepositoryImpl(db.attachmentDao())
    private val tagRepo = TagRepositoryImpl(db.tagDao())

    private val _uiState = MutableStateFlow(NoteEditUiState())
    val uiState: StateFlow<NoteEditUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<NoteEditEvent>()
    val events = _events.asSharedFlow()

    init {
        loadAllTags()
        if (noteId != null && noteId > 0) {
            loadNote(noteId)
        }
    }

    private fun loadAllTags() {
        viewModelScope.launch {
            tagRepo.getAllTags().collect { tags ->
                _uiState.value = _uiState.value.copy(allTags = tags)
            }
        }
    }

    private fun loadNote(id: Long) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val noteWithDetails = noteRepo.getWithDetailsById(id)
            if (noteWithDetails != null) {
                _uiState.value = _uiState.value.copy(
                    noteId = noteWithDetails.note.id,
                    content = noteWithDetails.note.content,
                    dateTime = noteWithDetails.note.createdAt,
                    attachments = noteWithDetails.attachments.map {
                        AttachmentItem(
                            id = it.id,
                            filePath = it.filePath,
                            mediaType = it.mediaType,
                            isNew = false
                        )
                    },
                    selectedTags = noteWithDetails.tags,
                    isLoading = false
                )
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun updateContent(content: String) {
        _uiState.value = _uiState.value.copy(content = content)
    }

    fun updateDateTime(millis: Long) {
        _uiState.value = _uiState.value.copy(dateTime = millis)
    }

    fun addAttachments(uris: List<Uri>) {
        val newItems = uris.map { uri ->
            val mimeType = context.contentResolver.getType(uri) ?: ""
            val mediaType = when {
                mimeType.contains("gif") -> MediaType.GIF
                mimeType.startsWith("video") -> MediaType.VIDEO
                else -> MediaType.IMAGE
            }
            AttachmentItem(uri = uri, mediaType = mediaType, isNew = true)
        }
        _uiState.value = _uiState.value.copy(
            attachments = _uiState.value.attachments + newItems
        )
    }

    fun removeAttachment(index: Int) {
        val list = _uiState.value.attachments.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _uiState.value = _uiState.value.copy(attachments = list)
        }
    }

    fun moveAttachment(from: Int, to: Int) {
        val list = _uiState.value.attachments.toMutableList()
        if (from in list.indices && to in list.indices && from != to) {
            val item = list.removeAt(from)
            list.add(to, item)
            _uiState.value = _uiState.value.copy(attachments = list)
        }
    }

    fun toggleTag(tag: Tag) {
        val current = _uiState.value.selectedTags
        _uiState.value = if (current.any { it.id == tag.id }) {
            _uiState.value.copy(selectedTags = current.filter { it.id != tag.id })
        } else {
            _uiState.value.copy(selectedTags = current + tag)
        }
    }

    fun createAndAddTag(path: String) {
        viewModelScope.launch {
            val parts = path.split("/").filter { it.isNotBlank() }
            if (parts.isEmpty()) return@launch

            var parentId: Long? = null
            var lastTag: Tag? = null

            for ((index, part) in parts.withIndex()) {
                // 查找是否已存在
                val existing = tagRepo.getAllTags().first().find {
                    it.name == part && it.parentId == parentId
                }
                if (existing != null) {
                    parentId = existing.id
                    lastTag = existing
                } else {
                    val fullPath = parts.take(index + 1).joinToString("/")
                    val newTag = Tag(
                        name = part,
                        parentId = parentId,
                        level = index,
                        fullPath = fullPath
                    )
                    val newId = tagRepo.insert(newTag)
                    parentId = newId
                    lastTag = newTag.copy(id = newId)
                }
            }

            lastTag?.let { tag ->
                val current = _uiState.value.selectedTags
                if (current.none { it.id == tag.id }) {
                    _uiState.value = _uiState.value.copy(selectedTags = current + tag)
                }
            }
        }
    }

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            try {
                val state = _uiState.value
                val now = System.currentTimeMillis()

                // 保存或更新笔记
                val savedNoteId = if (state.noteId > 0) {
                    val note = Note(
                        id = state.noteId,
                        content = state.content,
                        createdAt = state.dateTime,
                        updatedAt = now
                    )
                    noteRepo.update(note)
                    Timber.d("更新笔记: id=${state.noteId}")
                    state.noteId
                } else {
                    val note = Note(
                        content = state.content,
                        createdAt = state.dateTime,
                        updatedAt = now
                    )
                    val id = noteRepo.insert(note)
                    Timber.d("新建笔记: id=$id")
                    id
                }

                // 处理附件
                // 删除旧附件（编辑模式）
                if (state.noteId > 0) {
                    attachmentRepo.deleteByNoteId(savedNoteId)
                }

                // 保存所有附件
                state.attachments.forEachIndexed { index, item ->
                    val filePath = if (item.isNew && item.uri != null) {
                        copyAttachmentToInternal(item.uri, item.mediaType)
                    } else {
                        item.filePath ?: return@forEachIndexed
                    }

                    val attachment = Attachment(
                        noteId = savedNoteId,
                        filePath = filePath,
                        mediaType = item.mediaType,
                        sortOrder = index,
                        createdAt = now
                    )
                    attachmentRepo.insert(attachment)
                }

                // 处理标签关联
                tagRepo.deleteAllTagsForNote(savedNoteId)
                state.selectedTags.forEach { tag ->
                    tagRepo.insertNoteTagCrossRef(NoteTagCrossRef(savedNoteId, tag.id))
                }

                Timber.d("笔记保存完成: id=$savedNoteId, 附件数=${state.attachments.size}, 标签数=${state.selectedTags.size}")
                _events.emit(NoteEditEvent.SaveSuccess)
            } catch (e: Exception) {
                Timber.e(e, "保存笔记失败")
                _events.emit(NoteEditEvent.Error("保存失败: ${e.message}"))
            } finally {
                _uiState.value = _uiState.value.copy(isSaving = false)
            }
        }
    }

    private fun copyAttachmentToInternal(uri: Uri, mediaType: MediaType): String {
        val dir = File(context.filesDir, "attachments").also { it.mkdirs() }
        val ext = when (mediaType) {
            MediaType.IMAGE -> "jpg"
            MediaType.GIF -> "gif"
            MediaType.VIDEO -> "mp4"
        }
        val file = File(dir, "${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return file.absolutePath
    }

    class Factory(
        private val context: Context,
        private val noteId: Long?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoteEditViewModel(context, noteId) as T
        }
    }
}
