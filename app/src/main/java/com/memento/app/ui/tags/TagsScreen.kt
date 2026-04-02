package com.memento.app.ui.tags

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.Tag
import com.memento.app.data.repository.TagRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber

data class TagWithCount(val tag: Tag, val noteCount: Int)

data class TagsUiState(
    val tags: List<TagWithCount> = emptyList(),
    val isLoading: Boolean = true,
    val mergeConflict: MergeConflict? = null
)

data class MergeConflict(
    val sourceTag: Tag,
    val targetTag: Tag,
    val newPath: String
)

class TagsViewModel(context: Context) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val tagRepo = TagRepositoryImpl(db.tagDao())

    private val _uiState = MutableStateFlow(TagsUiState())
    val uiState: StateFlow<TagsUiState> = _uiState.asStateFlow()

    init { loadTags() }

    private fun loadTags() {
        viewModelScope.launch {
            tagRepo.getAllTags().collect { tags ->
                val withCounts = tags.map { tag ->
                    val count = try {
                        val allTagIds = listOf(tag.id) + tagRepo.getAllDescendantTagIds(tag.id)
                        val c = tagRepo.getNoteCountByTags(allTagIds)
                        Timber.d("Tag[${tag.fullPath}] allTagIds=$allTagIds count=$c")
                        c
                    } catch (e: Exception) {
                        0
                    }
                    TagWithCount(tag, count)
                }
                _uiState.value = TagsUiState(tags = withCounts, isLoading = false)
            }
        }
    }

    fun createTag(path: String) {
        viewModelScope.launch {
            val parts = path.split("/").filter { it.isNotBlank() }
            if (parts.isEmpty()) return@launch
            var parentId: Long? = null
            for ((index, part) in parts.withIndex()) {
                val existing = tagRepo.getAllTags().first().find {
                    it.name == part && it.parentId == parentId
                }
                if (existing != null) {
                    parentId = existing.id
                } else {
                    val fullPath = parts.take(index + 1).joinToString("/")
                    val newId = tagRepo.insert(Tag(name = part, parentId = parentId, level = index, fullPath = fullPath))
                    parentId = newId
                }
            }
        }
    }

    fun renameTag(tag: Tag, newPath: String) {
        viewModelScope.launch {
            val parts = newPath.split("/").filter { it.isNotBlank() }
            if (parts.isEmpty()) return@launch

            val newName = parts.last()

            // Always resolve target parentId from the full path
            var targetParentId: Long? = null
            for ((index, part) in parts.dropLast(1).withIndex()) {
                val existing = tagRepo.getAllTags().first().find {
                    it.name == part && it.parentId == targetParentId
                }
                if (existing != null) {
                    targetParentId = existing.id
                } else {
                    val fullPath = parts.take(index + 1).joinToString("/")
                    val newId = tagRepo.insert(Tag(name = part, parentId = targetParentId, level = index, fullPath = fullPath))
                    targetParentId = newId
                }
            }

            // Check for conflict at target location
            val conflict = tagRepo.getAllTags().first().find {
                it.name == newName && it.parentId == targetParentId && it.id != tag.id
            }
            if (conflict != null) {
                // Expose merge conflict to UI
                _uiState.value = _uiState.value.copy(
                    mergeConflict = MergeConflict(sourceTag = tag, targetTag = conflict, newPath = newPath)
                )
                return@launch
            }

            // Perform rename/move
            val newLevel = parts.size - 1
            val newFullPath = parts.joinToString("/")
            tagRepo.update(tag.copy(
                name = newName,
                parentId = targetParentId,
                level = newLevel,
                fullPath = newFullPath
            ))
            updateChildrenFullPathAndLevel(tag.id, newFullPath, newLevel)
        }
    }

    fun confirmMerge() {
        val conflict = _uiState.value.mergeConflict ?: return
        viewModelScope.launch {
            val source = conflict.sourceTag
            val target = conflict.targetTag

            // Transfer all note associations from source to target
            val sourceNoteIds = tagRepo.getNoteIdsByTag(source.id)
            val targetNoteIds = tagRepo.getNoteIdsByTag(target.id)
            for (noteId in sourceNoteIds) {
                if (noteId !in targetNoteIds) {
                    tagRepo.insertNoteTagCrossRef(
                        com.memento.app.data.local.entity.NoteTagCrossRef(noteId = noteId, tagId = target.id)
                    )
                }
            }

            // Move source's children under target
            val sourceChildren = tagRepo.getChildTags(source.id).first()
            for (child in sourceChildren) {
                val newChildFullPath = "${target.fullPath}/${child.name}"
                tagRepo.update(child.copy(
                    parentId = target.id,
                    fullPath = newChildFullPath,
                    level = target.level + 1
                ))
                updateChildrenFullPathAndLevel(child.id, newChildFullPath, target.level + 1)
            }

            // Delete source tag
            tagRepo.delete(source)

            _uiState.value = _uiState.value.copy(mergeConflict = null)
        }
    }

    fun cancelMerge() {
        _uiState.value = _uiState.value.copy(mergeConflict = null)
    }

    private suspend fun updateChildrenFullPathAndLevel(parentId: Long, parentFullPath: String, parentLevel: Int) {
        val children = tagRepo.getChildTags(parentId).first()
        for (child in children) {
            val newChildFullPath = "$parentFullPath/${child.name}"
            val newChildLevel = parentLevel + 1
            tagRepo.update(child.copy(fullPath = newChildFullPath, level = newChildLevel))
            updateChildrenFullPathAndLevel(child.id, newChildFullPath, newChildLevel)
        }
    }

    fun deleteTag(tag: Tag) {
        viewModelScope.launch { tagRepo.delete(tag) }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TagsViewModel(context) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TagsScreen(
    onNoteClick: (Long) -> Unit,
    onTagClick: (Long, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val viewModel: TagsViewModel = viewModel(factory = TagsViewModel.Factory(context.applicationContext))
    val state by viewModel.uiState.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var tagToDelete by remember { mutableStateOf<Tag?>(null) }
    var tagToRename by remember { mutableStateOf<Tag?>(null) }
    var contextMenuTag by remember { mutableStateOf<Tag?>(null) }

    // 创建标签对话框
    if (showCreateDialog) {
        var input by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("新建标签") },
            text = {
                OutlinedTextField(
                    value = input, onValueChange = { input = it },
                    label = { Text("标签名 (用/分隔层级)") }, singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (input.isNotBlank()) { viewModel.createTag(input.trim()); showCreateDialog = false }
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("取消") } }
        )
    }

    // 重命名对话框
    tagToRename?.let { tag ->
        var input by remember { mutableStateOf(tag.fullPath.ifEmpty { tag.name }) }
        AlertDialog(
            onDismissRequest = { tagToRename = null },
            title = { Text("重命名标签") },
            text = {
                OutlinedTextField(
                    value = input, onValueChange = { input = it },
                    label = { Text("新标签路径 (用/分隔层级)") }, singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (input.isNotBlank()) { viewModel.renameTag(tag, input.trim()); tagToRename = null }
                }) { Text("确认") }
            },
            dismissButton = { TextButton(onClick = { tagToRename = null }) { Text("取消") } }
        )
    }

    // 删除确认
    tagToDelete?.let { tag ->
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text("确认删除") },
            text = { Text("确定要删除标签「${tag.fullPath.ifEmpty { tag.name }}」及其所有子标签吗？") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteTag(tag); tagToDelete = null }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { tagToDelete = null }) { Text("取消") } }
        )
    }

    // 合并确认
    state.mergeConflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelMerge() },
            title = { Text("标签已存在") },
            text = {
                Text("目标标签「${conflict.targetTag.fullPath}」已存在。是否将「${conflict.sourceTag.fullPath}」的所有笔记和子标签合并到目标标签？")
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmMerge() }) { Text("合并") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelMerge() }) { Text("取消") }
            }
        )
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("标签") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, "新建标签")
            }
        }
    ) { innerPadding ->
        if (state.tags.isEmpty() && !state.isLoading) {
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("暂无标签", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(state.tags, key = { it.tag.id }) { item ->
                    val indent = item.tag.level * 24
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    // Bug #4: 点击标签跳转到标签笔记列表
                                    onTagClick(item.tag.id, item.tag.fullPath.ifEmpty { item.tag.name })
                                },
                                onLongClick = { contextMenuTag = item.tag }
                            )
                            .padding(start = indent.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.tag.fullPath.ifEmpty { item.tag.name },
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "(${item.noteCount})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            Icons.Default.ChevronRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 长按菜单
                        DropdownMenu(
                            expanded = contextMenuTag == item.tag,
                            onDismissRequest = { contextMenuTag = null }
                        ) {
                            DropdownMenuItem(
                                text = { Text("重命名") },
                                onClick = { tagToRename = item.tag; contextMenuTag = null }
                            )
                            DropdownMenuItem(
                                text = { Text("删除", color = MaterialTheme.colorScheme.error) },
                                onClick = { tagToDelete = item.tag; contextMenuTag = null }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}
