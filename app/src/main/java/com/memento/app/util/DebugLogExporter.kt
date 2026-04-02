package com.memento.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebugLogExporter {

    fun getLogFiles(context: Context): List<File> {
        val logDir = File(context.filesDir, "debug_logs")
        if (!logDir.exists()) return emptyList()
        return logDir.listFiles()
            ?.filter { it.extension == "log" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun getLogCount(context: Context): Int = getLogFiles(context).size

    fun buildShareIntent(context: Context): Intent? {
        val logFiles = getLogFiles(context)
        if (logFiles.isEmpty()) return null

        val merged = buildString {
            appendLine("# Memento Debug Logs")
            appendLine()
            appendLine("导出时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
            appendLine("日志文件数: ${logFiles.size}")
            appendLine()
            appendLine("---")

            logFiles.forEach { file ->
                appendLine()
                appendLine("## ${file.name}")
                appendLine("```")
                appendLine(file.readText().trimEnd())
                appendLine("```")
                appendLine()
                appendLine("---")
            }
        }

        val shareDir = File(context.cacheDir, "shared").also { it.mkdirs() }
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val shareFile = File(shareDir, "memento_debug_logs_${sdf.format(Date())}.md")
        shareFile.writeText(merged)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )

        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Memento 调试日志")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
