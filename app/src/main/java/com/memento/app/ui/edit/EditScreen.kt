package com.memento.app.ui.edit

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.memento.app.util.TimeUtils
import java.io.File
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun EditScreen(
    noteId: Long?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: NoteEditViewModel = viewModel(
        factory = NoteEditViewModel.Factory(context.applicationContext, noteId)
    )
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is NoteEditEvent.SaveSuccess -> onBack()
                is NoteEditEvent.Error -> {}
            }
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addAttachments(uris)
        }
    }

    var tagInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (noteId != null && noteId > 0) "编辑笔记" else "新建笔记") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                    }
                },
                actions = {
                    if (state.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        IconButton(onClick = { viewModel.save() }) {
                            Icon(Icons.Default.Save, "保存")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 时间选择
            val cal = remember(state.dateTime) {
                Calendar.getInstance().apply { timeInMillis = state.dateTime }
            }
            Text("时间", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = TimeUtils.formatFullDateTime(state.dateTime),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.clickable {
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            val newCal = Calendar.getInstance().apply {
                                timeInMillis = state.dateTime
                                set(Calendar.YEAR, year)
                                set(Calendar.MONTH, month)
                                set(Calendar.DAY_OF_MONTH, day)
                            }
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    newCal.set(Calendar.HOUR_OF_DAY, hour)
                                    newCal.set(Calendar.MINUTE, minute)
                                    viewModel.updateDateTime(newCal.timeInMillis)
                                },
                                newCal.get(Calendar.HOUR_OF_DAY),
                                newCal.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 文字输入
            OutlinedTextField(
                value = state.content,
                onValueChange = { viewModel.updateContent(it) },
                label = { Text("笔记内容") },
                modifier = Modifier.fillMaxWidth().height(200.dp),
                maxLines = 20
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 附件区域 - 支持长按拖动排序
            Text(
                "附件 (${state.attachments.size})" + if (state.attachments.size > 1) "  长按拖动排序" else "",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))

            DraggableAttachmentRow(
                attachments = state.attachments,
                onMove = { from, to -> viewModel.moveAttachment(from, to) },
                onRemove = { index -> viewModel.removeAttachment(index) }
            )

            OutlinedButton(
                onClick = { mediaPickerLauncher.launch("*/*") },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("添加图片/视频")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 标签区域
            Text("标签", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(4.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                state.selectedTags.forEach { tag ->
                    FilterChip(
                        selected = true,
                        onClick = { viewModel.toggleTag(tag) },
                        label = { Text(tag.fullPath.ifEmpty { tag.name }) },
                        trailingIcon = { Icon(Icons.Default.Close, "移除", Modifier.size(16.dp)) }
                    )
                }
            }

            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("添加标签 (用/分隔层级)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        if (tagInput.isNotBlank()) {
                            viewModel.createAndAddTag(tagInput.trim())
                            tagInput = ""
                        }
                    }
                ) {
                    Text("添加")
                }
            }

            if (state.allTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("已有标签:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    state.allTags
                        .filter { tag -> state.selectedTags.none { it.id == tag.id } }
                        .forEach { tag ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.toggleTag(tag) },
                                label = { Text(tag.fullPath.ifEmpty { tag.name }) }
                            )
                        }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DraggableAttachmentRow(
    attachments: List<AttachmentItem>,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    if (attachments.isEmpty()) return

    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val isDragging = draggedIndex >= 0
    val density = LocalDensity.current
    val itemSizePx = with(density) { 88.dp.toPx() } // 80dp item + 8dp spacing

    LazyRow(
        state = rememberLazyListState(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = !isDragging,
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(
            items = attachments,
            key = { _, item -> if (item.isNew) "new_${item.uri}" else "old_${item.id}" }
        ) { index, item ->
            val currentIndex by rememberUpdatedState(index)
            val model: Any? = if (item.isNew) item.uri else item.filePath?.let { File(it) }
            val isItemDragged = draggedIndex == index

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .zIndex(if (isItemDragged) 1f else 0f)
                    .graphicsLayer {
                        if (isItemDragged) {
                            translationX = dragOffset
                            scaleX = 1.1f
                            scaleY = 1.1f
                            shadowElevation = 8f
                        }
                    }
                    .then(
                        if (isItemDragged)
                            Modifier.shadow(8.dp, RoundedCornerShape(8.dp))
                        else Modifier
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .animateItemPlacement()
                    .pointerInput(if (item.isNew) item.uri else item.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggedIndex = currentIndex
                                dragOffset = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffset += dragAmount.x
                                val steps = (dragOffset / itemSizePx).roundToInt()
                                if (steps != 0) {
                                    val target = (draggedIndex + steps)
                                        .coerceIn(0, attachments.size - 1)
                                    if (target != draggedIndex) {
                                        onMove(draggedIndex, target)
                                        dragOffset -= steps * itemSizePx
                                        draggedIndex = target
                                    }
                                }
                            },
                            onDragEnd = {
                                draggedIndex = -1
                                dragOffset = 0f
                            },
                            onDragCancel = {
                                draggedIndex = -1
                                dragOffset = 0f
                            }
                        )
                    }
            ) {
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { onRemove(currentIndex) },
                    modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
                ) {
                    Icon(Icons.Default.Close, "删除", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
