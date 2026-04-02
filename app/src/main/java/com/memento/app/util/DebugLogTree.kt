package com.memento.app.util

import android.util.Log
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DebugLogTree(private val logDir: File) : Timber.Tree() {

    private val maxLogFiles = 10
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    private val fileDateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

    init {
        logDir.mkdirs()
        enforceLimit()
    }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        try {
            val fileName = "debug_${fileDateFormat.format(Date())}.log"
            val logFile = File(logDir, fileName)
            val level = when (priority) {
                Log.VERBOSE -> "V"
                Log.DEBUG -> "D"
                Log.INFO -> "I"
                Log.WARN -> "W"
                Log.ERROR -> "E"
                Log.ASSERT -> "A"
                else -> "?"
            }
            val line = "${dateFormat.format(Date())} $level/$tag: $message\n"
            logFile.appendText(line)
            if (t != null) {
                logFile.appendText("  ${t.javaClass.name}: ${t.message}\n")
            }
            enforceLimit()
        } catch (_: Exception) {
            // 日志写入失败不应影响应用
        }
    }

    private fun enforceLimit() {
        val files = logDir.listFiles()
            ?.filter { it.extension == "log" }
            ?.sortedBy { it.lastModified() }
            ?: return
        if (files.size > maxLogFiles) {
            files.take(files.size - maxLogFiles).forEach { it.delete() }
        }
    }
}
