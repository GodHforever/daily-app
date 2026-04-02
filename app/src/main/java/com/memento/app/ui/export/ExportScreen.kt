package com.memento.app.ui.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.Attachment
import com.memento.app.data.local.entity.NoteWithDetails
import com.memento.app.data.repository.NoteRepositoryImpl
import com.memento.app.BuildConfig
import com.memento.app.util.CrashLogExporter
import com.memento.app.util.DebugLogExporter
import com.memento.app.util.BackupManager
import com.memento.app.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ExportMode(val label: String) {
    PER_NOTE("每条笔记一个文件"),
    PER_MONTH("按月合并"),
    PER_YEAR("按年合并")
}

data class ExportUiState(
    val mode: ExportMode = ExportMode.PER_NOTE,
    val outputUri: Uri? = null,
    val isExporting: Boolean = false,
    val progress: Float = 0f,
    val progressText: String = "",
    val isComplete: Boolean = false,
    val result: String = ""
)

data class BackupUiState(
    val isBackingUp: Boolean = false,
    val progress: Float = 0f,
    val progressText: String = "",
    val isComplete: Boolean = false,
    val result: String = "",
    val isError: Boolean = false
)

data class RestoreUiState(
    val isRestoring: Boolean = false,
    val progressText: String = "",
    val isComplete: Boolean = false,
    val result: String = "",
    val isError: Boolean = false,
    val needsRestart: Boolean = false,
    val showConfirmDialog: Boolean = false,
    val pendingUri: Uri? = null
)

class ExportViewModel(private val context: Context) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())

    private val _uiState = MutableStateFlow(ExportUiState())
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    private val _restoreState = MutableStateFlow(RestoreUiState())
    val restoreState: StateFlow<RestoreUiState> = _restoreState.asStateFlow()

    var includeAttachments: Boolean = true
        private set

    fun setIncludeAttachments(include: Boolean) {
        includeAttachments = include
    }

    fun setMode(mode: ExportMode) {
        _uiState.value = _uiState.value.copy(mode = mode)
    }

    fun setOutputUri(uri: Uri) {
        _uiState.value = _uiState.value.copy(outputUri = uri)
    }

    fun startExport() {
        val uri = _uiState.value.outputUri ?: return
        _uiState.value = _uiState.value.copy(isExporting = true, progress = 0f, isComplete = false)

        viewModelScope.launch {
            try {
                Timber.d("开始导出，模式: ${_uiState.value.mode}")
                val allNotes = noteRepo.getAllNotesWithDetails().first()
                    .sortedBy { it.note.createdAt }

                if (allNotes.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        isExporting = false, isComplete = true, result = "没有笔记可导出"
                    )
                    return@launch
                }

                val dir = DocumentFile.fromTreeUri(context, uri) ?: return@launch
                val attachDir = dir.createDirectory("attachments")
                var fileCount = 0

                when (_uiState.value.mode) {
                    ExportMode.PER_NOTE -> {
                        allNotes.forEachIndexed { index, nwd ->
                            val fileName = generateFileName(nwd)
                            val file = dir.createFile("text/markdown", fileName)
                            file?.let {
                                val content = generateNoteMarkdown(nwd)
                                writeToFile(it.uri, content)
                                fileCount++
                            }
                            copyAttachments(nwd.attachments, attachDir)
                            _uiState.value = _uiState.value.copy(
                                progress = (index + 1f) / allNotes.size,
                                progressText = "导出中 (${index + 1}/${allNotes.size})"
                            )
                        }
                    }
                    ExportMode.PER_MONTH -> {
                        val groups = allNotes.groupBy {
                            val cal = Calendar.getInstance().apply { timeInMillis = it.note.createdAt }
                            "${cal.get(Calendar.YEAR)}-${String.format("%02d", cal.get(Calendar.MONTH) + 1)}"
                        }
                        groups.entries.forEachIndexed { index, (key, notes) ->
                            val file = dir.createFile("text/markdown", "$key.md")
                            file?.let {
                                val content = notes.joinToString("\n\n---\n\n") { generateNoteMarkdown(it) }
                                writeToFile(it.uri, content)
                                fileCount++
                            }
                            notes.forEach { copyAttachments(it.attachments, attachDir) }
                            _uiState.value = _uiState.value.copy(
                                progress = (index + 1f) / groups.size,
                                progressText = "导出中 (${index + 1}/${groups.size})"
                            )
                        }
                    }
                    ExportMode.PER_YEAR -> {
                        val groups = allNotes.groupBy { TimeUtils.getYear(it.note.createdAt) }
                        groups.entries.forEachIndexed { index, (year, notes) ->
                            val file = dir.createFile("text/markdown", "$year.md")
                            file?.let {
                                val content = notes.joinToString("\n\n---\n\n") { generateNoteMarkdown(it) }
                                writeToFile(it.uri, content)
                                fileCount++
                            }
                            notes.forEach { copyAttachments(it.attachments, attachDir) }
                            _uiState.value = _uiState.value.copy(
                                progress = (index + 1f) / groups.size,
                                progressText = "导出中 (${index + 1}/${groups.size})"
                            )
                        }
                    }
                }

                Timber.d("导出完成，共 $fileCount 个文件，${allNotes.size} 条笔记")
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    isComplete = true,
                    result = "导出完成！共 $fileCount 个文件，${allNotes.size} 条笔记"
                )
            } catch (e: Exception) {
                Timber.e(e, "导出失败")
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    isComplete = true,
                    result = "导出失败: ${e.message}"
                )
            }
        }
    }

    fun startBackup(outputUri: Uri) {
        _backupState.value = BackupUiState(isBackingUp = true, progressText = "准备备份...")
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupManager.exportBackup(
                    context = context,
                    outputUri = outputUri,
                    includeAttachments = includeAttachments
                ) { progress, text ->
                    _backupState.value = _backupState.value.copy(
                        progress = progress,
                        progressText = text
                    )
                }
            }
            if (result.success) {
                _backupState.value = BackupUiState(
                    isComplete = true,
                    result = "备份完成! 大小: ${BackupManager.formatFileSize(result.fileSize)}"
                )
            } else {
                _backupState.value = BackupUiState(
                    isComplete = true,
                    result = result.errorMessage ?: "备份失败",
                    isError = true
                )
            }
        }
    }

    fun onRestoreFileSelected(uri: Uri) {
        viewModelScope.launch {
            val isValid = withContext(Dispatchers.IO) {
                BackupManager.validateBackup(context, uri)
            }
            if (isValid) {
                _restoreState.value = RestoreUiState(
                    showConfirmDialog = true,
                    pendingUri = uri
                )
            } else {
                _restoreState.value = RestoreUiState(
                    isComplete = true,
                    result = "备份文件无效：未找到数据库文件",
                    isError = true
                )
            }
        }
    }

    fun confirmRestore() {
        val uri = _restoreState.value.pendingUri ?: return
        _restoreState.value = RestoreUiState(isRestoring = true, progressText = "准备恢复...")
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupManager.importBackup(context, uri) { _, text ->
                    _restoreState.value = _restoreState.value.copy(progressText = text)
                }
            }
            if (result.success) {
                _restoreState.value = RestoreUiState(
                    isComplete = true,
                    result = "恢复完成！请重启应用以加载新数据",
                    needsRestart = true
                )
            } else {
                _restoreState.value = RestoreUiState(
                    isComplete = true,
                    result = result.errorMessage ?: "恢复失败",
                    isError = true
                )
            }
        }
    }

    fun cancelRestore() {
        _restoreState.value = RestoreUiState()
    }

    private fun generateFileName(nwd: NoteWithDetails): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.getDefault())
        val dateStr = sdf.format(Date(nwd.note.createdAt))
        val title = if (nwd.note.content.isNotBlank()) {
            nwd.note.content.take(20).replace(Regex("[/\\\\:*?\"<>|]"), "_")
        } else "无标题"
        return "${dateStr}_$title.md"
    }

    private fun generateNoteMarkdown(nwd: NoteWithDetails): String {
        val sb = StringBuilder()
        val weekday = TimeUtils.getWeekday(nwd.note.createdAt)
        val sdf = SimpleDateFormat("yyyy年MM月dd日", Locale.getDefault())
        val time = TimeUtils.formatTimeOnly(nwd.note.createdAt)
        sb.appendLine("# 时间：${sdf.format(Date(nwd.note.createdAt))} $weekday $time")

        sb.appendLine("## 文字内容")
        if (nwd.note.content.isNotBlank()) {
            sb.appendLine(nwd.note.content)
        } else {
            sb.appendLine("（无文字内容）")
        }

        if (nwd.attachments.isNotEmpty()) {
            sb.appendLine("## 附件")
            nwd.attachments.forEach { att ->
                val name = File(att.filePath).name
                sb.appendLine("- [$name](attachments/$name)")
            }
        }

        if (nwd.tags.isNotEmpty()) {
            sb.appendLine("## 标签")
            nwd.tags.forEach { tag ->
                sb.appendLine("- ${tag.fullPath.ifEmpty { tag.name }}")
            }
        }

        return sb.toString()
    }

    private suspend fun writeToFile(uri: Uri, content: String) {
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
        }
    }

    private suspend fun copyAttachments(attachments: List<Attachment>, dir: DocumentFile?) {
        if (dir == null) return
        withContext(Dispatchers.IO) {
            attachments.forEach { att ->
                val srcFile = File(att.filePath)
                if (srcFile.exists()) {
                    val destFile = dir.createFile("application/octet-stream", srcFile.name)
                    destFile?.let {
                        context.contentResolver.openOutputStream(it.uri)?.use { out ->
                            srcFile.inputStream().use { inp -> inp.copyTo(out) }
                        }
                    }
                }
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ExportViewModel(context) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: ExportViewModel = viewModel(factory = ExportViewModel.Factory(context.applicationContext))
    val state by viewModel.uiState.collectAsState()
    val backupState by viewModel.backupState.collectAsState()
    val restoreState by viewModel.restoreState.collectAsState()

    val dirPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { viewModel.setOutputUri(it) }
    }

    val backupFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        uri?.let { viewModel.startBackup(it) }
    }

    val restoreFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.onRestoreFileSelected(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("导出笔记") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("导出格式", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            ExportMode.entries.forEach { mode ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    RadioButton(
                        selected = state.mode == mode,
                        onClick = { viewModel.setMode(mode) }
                    )
                    Text(mode.label, modifier = Modifier.padding(start = 8.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            // 选择导出目录
            Button(
                onClick = { dirPicker.launch(null) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.outputUri != null) "已选择目录" else "选择保存路径")
            }

            Spacer(Modifier.height(16.dp))

            // 开始导出
            Button(
                onClick = { viewModel.startExport() },
                enabled = state.outputUri != null && !state.isExporting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("开始导出")
            }

            // 进度
            if (state.isExporting) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    state.progressText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 结果
            if (state.isComplete) {
                Spacer(Modifier.height(16.dp))
                Text(
                    state.result,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (state.result.startsWith("导出失败"))
                        MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }

            // ===== 数据备份 =====
            Spacer(Modifier.height(32.dp))
            HorizontalDivider()
            Spacer(Modifier.height(16.dp))
            Text("数据备份", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "将数据库和附件打包为 .memento 备份文件",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("包含媒体附件（推荐）")
                Switch(
                    checked = viewModel.includeAttachments,
                    onCheckedChange = { viewModel.setIncludeAttachments(it) }
                )
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    val defaultName = "Memento_Backup_${sdf.format(Date())}.memento"
                    backupFilePicker.launch(defaultName)
                },
                enabled = !backupState.isBackingUp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (backupState.isBackingUp) "备份中..." else "备份数据")
            }

            if (backupState.isBackingUp) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { backupState.progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    backupState.progressText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (backupState.isComplete) {
                Spacer(Modifier.height(12.dp))
                Text(
                    backupState.result,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (backupState.isError)
                        MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }

            // ===== 数据恢复 =====
            Spacer(Modifier.height(32.dp))
            HorizontalDivider()
            Spacer(Modifier.height(16.dp))
            Text("数据恢复", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "从 .memento 备份文件恢复数据库和附件",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    restoreFilePicker.launch(arrayOf("application/octet-stream", "application/zip", "*/*"))
                },
                enabled = !restoreState.isRestoring,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (restoreState.isRestoring) "恢复中..." else "恢复数据")
            }

            if (restoreState.isRestoring) {
                Spacer(Modifier.height(12.dp))
                Text(
                    restoreState.progressText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (restoreState.isComplete) {
                Spacer(Modifier.height(12.dp))
                Text(
                    restoreState.result,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (restoreState.isError)
                        MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
                if (restoreState.needsRestart) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { restartApp(context) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("立即重启")
                    }
                }
            }

            // Confirm restore dialog
            if (restoreState.showConfirmDialog) {
                AlertDialog(
                    onDismissRequest = { viewModel.cancelRestore() },
                    title = { Text("覆盖确认") },
                    text = { Text("导入将覆盖当前所有数据，此操作不可撤销。确定继续？") },
                    confirmButton = {
                        TextButton(onClick = { viewModel.confirmRestore() }) {
                            Text("确认导入")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.cancelRestore() }) {
                            Text("取消")
                        }
                    }
                )
            }

            // ===== 崩溃日志导出 =====
            Spacer(Modifier.height(32.dp))
            Text("调试工具", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            val crashLogCount = CrashLogExporter.getLogCount(context)
            Button(
                onClick = {
                    val intent = CrashLogExporter.buildShareIntent(context)
                    if (intent != null) {
                        context.startActivity(Intent.createChooser(intent, "分享崩溃日志"))
                    }
                },
                enabled = crashLogCount > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (crashLogCount > 0) "导出崩溃日志 ($crashLogCount)"
                    else "暂无崩溃日志"
                )
            }

            Spacer(Modifier.height(8.dp))

            val debugLogCount = DebugLogExporter.getLogCount(context)
            Button(
                onClick = {
                    val intent = DebugLogExporter.buildShareIntent(context)
                    if (intent != null) {
                        context.startActivity(Intent.createChooser(intent, "分享调试日志"))
                    }
                },
                enabled = debugLogCount > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (debugLogCount > 0) "导出调试日志 ($debugLogCount)"
                    else "暂无调试日志"
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "版本: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun restartApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
    intent?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
    Runtime.getRuntime().exit(0)
}
