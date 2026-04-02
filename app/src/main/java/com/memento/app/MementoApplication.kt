package com.memento.app

import android.app.Application
import android.os.Build
import coil.Coil
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.VideoFrameDecoder
import com.memento.app.util.DebugLogTree
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MementoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            Timber.plant(DebugLogTree(File(filesDir, "debug_logs")))
        }
        Timber.d("Memento 应用启动")

        // 配置 Coil 图片加载器，支持 GIF 动画和视频缩略图
        val imageLoader = ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
                add(VideoFrameDecoder.Factory())
            }
            .build()
        Coil.setImageLoader(imageLoader)

        // 全局崩溃日志
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val logDir = File(filesDir, "crash_logs").also { it.mkdirs() }

                // 限制最多10个日志文件，超过删除最早的
                val existingLogs = logDir.listFiles()
                    ?.filter { it.extension == "txt" }
                    ?.sortedBy { it.lastModified() }
                    ?: emptyList()
                if (existingLogs.size >= 10) {
                    existingLogs.take(existingLogs.size - 9).forEach { it.delete() }
                }

                // 收集堆栈链
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val stackTrace = sw.toString()
                Timber.e(throwable, "应用崩溃")

                // 结构化日志格式（AI友好）
                val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                val now = Date()
                val logFile = File(logDir, "crash_${sdf.format(now)}.txt")
                val log = buildString {
                    appendLine("# CRASH REPORT")
                    appendLine()
                    appendLine("## Meta")
                    appendLine("- timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.getDefault()).format(now)}")
                    appendLine("- thread: ${thread.name} (id=${thread.id})")
                    appendLine("- app_version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("- package: ${BuildConfig.APPLICATION_ID}")
                    appendLine("- android_api: ${android.os.Build.VERSION.SDK_INT}")
                    appendLine("- android_version: ${android.os.Build.VERSION.RELEASE}")
                    appendLine("- device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                    appendLine("- product: ${android.os.Build.PRODUCT}")
                    appendLine("- hardware: ${android.os.Build.HARDWARE}")
                    appendLine("- abi: ${android.os.Build.SUPPORTED_ABIS.joinToString()}")
                    appendLine()
                    appendLine("## Exception")
                    appendLine("- class: ${throwable.javaClass.name}")
                    appendLine("- message: ${throwable.message}")
                    if (throwable.cause != null) {
                        appendLine("- caused_by: ${throwable.cause?.javaClass?.name}: ${throwable.cause?.message}")
                    }
                    appendLine()
                    appendLine("## Stack Trace")
                    appendLine("```")
                    appendLine(stackTrace.trimEnd())
                    appendLine("```")
                    appendLine()
                    appendLine("## Runtime")
                    val rt = Runtime.getRuntime()
                    appendLine("- max_memory: ${rt.maxMemory() / 1024 / 1024}MB")
                    appendLine("- total_memory: ${rt.totalMemory() / 1024 / 1024}MB")
                    appendLine("- free_memory: ${rt.freeMemory() / 1024 / 1024}MB")
                }
                logFile.writeText(log)
            } catch (_: Exception) {}
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
