package com.memento.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.memento.app.data.local.entity.Attachment
import com.memento.app.data.local.entity.MediaType
import com.memento.app.data.local.entity.NoteWithDetails
import com.memento.app.util.TimeUtils
import java.io.File

/**
 * 时间显示模式
 */
enum class TimeDisplayMode {
    FULL,       // "2026/3/30 周一 21:59"
    TIME_ONLY   // "21:59"
}

/**
 * 笔记卡片组件
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    noteWithDetails: NoteWithDetails,
    timeDisplayMode: TimeDisplayMode = TimeDisplayMode.FULL,
    onCardClick: (Long) -> Unit = {},
    onThumbnailClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val note = noteWithDetails.note
    val attachments = noteWithDetails.attachments
    val tags = noteWithDetails.tags

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCardClick(note.id) },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // 时间
            Text(
                text = when (timeDisplayMode) {
                    TimeDisplayMode.FULL -> TimeUtils.formatFullDateTime(note.createdAt)
                    TimeDisplayMode.TIME_ONLY -> TimeUtils.formatTimeOnly(note.createdAt)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 文字（最多3行）
            if (note.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 缩略图网格
            if (attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                ThumbnailGrid(
                    attachments = attachments,
                    maxDisplay = 9,
                    onThumbnailClick = onThumbnailClick
                )
            }

            // 标签
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.forEach { tag ->
                        TagChip(text = tag.fullPath.ifEmpty { tag.name })
                    }
                }
            }
        }
    }
}

/**
 * 缩略图网格
 */
@Composable
fun ThumbnailGrid(
    attachments: List<Attachment>,
    maxDisplay: Int = 9,
    onThumbnailClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val totalCount = attachments.size
    val displayCount = minOf(totalCount, maxDisplay)
    val displayAttachments = attachments.take(displayCount)

    val columns = when {
        totalCount == 1 -> 1
        totalCount == 2 -> 2
        else -> 3
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        displayAttachments.chunked(columns).forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row.forEachIndexed { colIndex, attachment ->
                    val index = rowIndex * columns + colIndex
                    val isLastAndOverflow = index == maxDisplay - 1 && totalCount > maxDisplay

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (totalCount == 1) Modifier.aspectRatio(1.5f)
                                else Modifier.aspectRatio(1f)
                            )
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onThumbnailClick(index) }
                    ) {
                        AsyncImage(
                            model = File(attachment.filePath),
                            contentDescription = null,
                            contentScale = if (totalCount == 1) ContentScale.Fit else ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // 视频播放图标
                        if (attachment.mediaType == MediaType.VIDEO) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("▶", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                            }
                        }

                        // GIF 角标
                        if (attachment.mediaType == MediaType.GIF) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("GIF", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // +N 覆盖层
                        if (isLastAndOverflow) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "+${totalCount - maxDisplay}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                }
                // 补齐空位
                repeat(columns - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * 标签气泡
 */
@Composable
fun TagChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.secondaryContainer,
                RoundedCornerShape(16.dp)
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

/**
 * 删除确认对话框
 */
@Composable
fun DeleteConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认删除") },
        text = { Text("确定要删除这条笔记吗？删除后不可恢复。") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) {
                Text("删除", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
