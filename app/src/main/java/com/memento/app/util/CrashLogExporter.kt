package com.memento.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 崩溃日志导出工具
 * 将 crash_logs/ 目录下的所有日志合并为一个 Markdown 文件并通过系统分享发送
 */
object CrashLogExporter {

    private const val MAX_LOG_FILES = 10

    /**
     * 获取崩溃日志文件列表（按时间从新到旧排序）
     */
    fun getLogFiles(context: Context): List<File> {
        val logDir = File(context.filesDir, "crash_logs")
        if (!logDir.exists()) return emptyList()
        return logDir.listFiles()
            ?.filter { it.extension == "txt" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    /**
     * 获取日志文件数量
     */
    fun getLogCount(context: Context): Int = getLogFiles(context).size

    /**
     * 清理超过限制的旧日志
     */
    fun enforceLimit(context: Context) {
        val files = getLogFiles(context).sortedBy { it.lastModified() }
        if (files.size > MAX_LOG_FILES) {
            files.take(files.size - MAX_LOG_FILES).forEach { it.delete() }
        }
    }

    /**
     * 合并所有日志并通过系统 ShareSheet 分享
     * @return 分享 Intent，由调用方 startActivity
     */
    fun buildShareIntent(context: Context): Intent? {
        val logFiles = getLogFiles(context)
        if (logFiles.isEmpty()) return null

        // 合并所有日志到一个 Markdown 文件
        val merged = buildString {
            appendLine("# Memento Crash Logs")
            appendLine()
            appendLine("导出时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
            appendLine("日志数量: ${logFiles.size}")
            appendLine()
            appendLine("---")

            logFiles.forEach { file ->
                appendLine()
                appendLine(file.readText())
                appendLine()
                appendLine("---")
            }
        }

        // 写入临时文件
        val shareDir = File(context.cacheDir, "shared").also { it.mkdirs() }
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val shareFile = File(shareDir, "memento_crash_logs_${sdf.format(Date())}.md")
        shareFile.writeText(merged)

        // 通过 FileProvider 生成 content:// URI
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )

        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Memento 崩溃日志")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
