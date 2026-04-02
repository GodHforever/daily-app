package com.memento.app.util

import android.content.Context
import android.net.Uri
import com.memento.app.data.local.MementoDatabase
import timber.log.Timber
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupManager {

    data class BackupResult(
        val success: Boolean,
        val fileSize: Long = 0L,
        val errorMessage: String? = null
    )

    fun exportBackup(
        context: Context,
        outputUri: Uri,
        includeAttachments: Boolean,
        onProgress: (Float, String) -> Unit
    ): BackupResult {
        try {
            onProgress(0f, "备份中 - 正在关闭数据库...")

            // Step 1: Close database to ensure consistency
            MementoDatabase.closeDatabase()

            // Step 2: Locate database files
            val dbFile = context.getDatabasePath("memento_database")
            val dbShmFile = File(dbFile.parent, "memento_database-shm")
            val dbWalFile = File(dbFile.parent, "memento_database-wal")

            if (!dbFile.exists()) {
                reopenDatabase(context)
                return BackupResult(false, errorMessage = "数据库文件不存在")
            }

            // Step 3: Collect attachment files if needed
            val attachmentDir = File(context.filesDir, "attachments")
            val attachmentFiles = if (includeAttachments && attachmentDir.exists()) {
                attachmentDir.listFiles()?.toList() ?: emptyList()
            } else {
                emptyList()
            }

            // Calculate total work units for progress
            val dbFilesCount = listOf(dbFile, dbShmFile, dbWalFile).count { it.exists() }
            val totalItems = dbFilesCount + attachmentFiles.size
            var completedItems = 0

            onProgress(0f, "备份中 - 正在打包数据库...")

            // Step 4: Create ZIP and write files
            val outputStream = context.contentResolver.openOutputStream(outputUri)
                ?: run {
                    reopenDatabase(context)
                    return BackupResult(false, errorMessage = "无法打开输出文件")
                }

            ZipOutputStream(outputStream).use { zip ->
                // Write database files
                if (dbFile.exists()) {
                    addFileToZip(zip, dbFile, dbFile.name)
                    completedItems++
                    onProgress(completedItems.toFloat() / totalItems, "备份中 - 正在打包数据库...")
                }
                if (dbShmFile.exists()) {
                    addFileToZip(zip, dbShmFile, dbShmFile.name)
                    completedItems++
                    onProgress(completedItems.toFloat() / totalItems, "备份中 - 正在打包数据库...")
                }
                if (dbWalFile.exists()) {
                    addFileToZip(zip, dbWalFile, dbWalFile.name)
                    completedItems++
                    onProgress(completedItems.toFloat() / totalItems, "备份中 - 正在打包数据库...")
                }

                // Write attachment files
                if (includeAttachments && attachmentFiles.isNotEmpty()) {
                    attachmentFiles.forEachIndexed { index, file ->
                        addFileToZip(zip, file, "attachments/${file.name}")
                        completedItems++
                        onProgress(
                            completedItems.toFloat() / totalItems,
                            "备份中 - 正在打包附件 (${index + 1}/${attachmentFiles.size})"
                        )
                    }
                }
            }

            // Step 5: Get file size
            val fileSize = getFileSize(context, outputUri)

            // Step 6: Reopen database
            reopenDatabase(context)

            onProgress(1f, "备份完成")
            Timber.d("备份完成，文件大小: $fileSize bytes")
            return BackupResult(true, fileSize)

        } catch (e: Exception) {
            Timber.e(e, "备份失败")
            reopenDatabase(context)
            return BackupResult(false, errorMessage = "备份失败: ${e.message}")
        }
    }

    private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
        val entry = ZipEntry(entryName)
        zip.putNextEntry(entry)
        FileInputStream(file).use { input ->
            input.copyTo(zip)
        }
        zip.closeEntry()
    }

    private fun reopenDatabase(context: Context) {
        try {
            MementoDatabase.getInstance(context)
        } catch (e: Exception) {
            Timber.e(e, "重新打开数据库失败")
        }
    }

    private fun getFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use {
                it.statSize
            } ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
            bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
            else -> "%.1f GB".format(bytes / (1024.0 * 1024 * 1024))
        }
    }

    data class RestoreResult(
        val success: Boolean,
        val errorMessage: String? = null
    )

    fun validateBackup(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val zis = ZipInputStream(inputStream)
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "memento_database") {
                        return true
                    }
                    entry = zis.nextEntry
                }
                false
            } ?: false
        } catch (e: Exception) {
            Timber.e(e, "验证备份文件失败")
            false
        }
    }

    fun validateBackupZip(zipFile: File): Boolean {
        return try {
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "memento_database") {
                        return@use true
                    }
                    entry = zis.nextEntry
                }
                false
            }
        } catch (e: Exception) {
            Timber.e(e, "验证备份文件失败")
            false
        }
    }

    fun importBackup(
        context: Context,
        uri: Uri,
        onProgress: (Float, String) -> Unit
    ): RestoreResult {
        val tempDir = File(context.cacheDir, "restore_temp")
        try {
            onProgress(0f, "恢复中 - 正在解压...")

            // Step 1: Create temp directory
            if (tempDir.exists()) tempDir.deleteRecursively()
            tempDir.mkdirs()

            // Step 2: Extract ZIP to temp directory
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                ZipInputStream(inputStream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val outFile = File(tempDir, entry.name)
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                zis.copyTo(fos)
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
            } ?: return RestoreResult(false, errorMessage = "无法读取备份文件")

            onProgress(0.3f, "恢复中 - 正在验证数据...")

            // Step 3: Validate extracted database file
            val tempDbFile = File(tempDir, "memento_database")
            if (!tempDbFile.exists()) {
                return RestoreResult(false, errorMessage = "备份文件无效：缺少数据库文件")
            }

            try {
                SQLiteDatabase.openDatabase(
                    tempDbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                ).close()
            } catch (e: Exception) {
                return RestoreResult(false, errorMessage = "备份文件损坏：数据库无法打开")
            }

            onProgress(0.5f, "恢复中 - 正在替换数据...")

            // Step 4: Close Room database
            MementoDatabase.closeDatabase()

            // Step 5: Atomic replacement
            val dbFile = context.getDatabasePath("memento_database")
            val dbShmFile = File(dbFile.parent!!, "memento_database-shm")
            val dbWalFile = File(dbFile.parent!!, "memento_database-wal")
            val dbBakFile = File(dbFile.parent!!, "memento_database.bak")
            val dbShmBakFile = File(dbFile.parent!!, "memento_database-shm.bak")
            val dbWalBakFile = File(dbFile.parent!!, "memento_database-wal.bak")

            try {
                // Backup current database files
                if (dbFile.exists()) dbFile.copyTo(dbBakFile, overwrite = true)
                if (dbShmFile.exists()) dbShmFile.copyTo(dbShmBakFile, overwrite = true)
                if (dbWalFile.exists()) dbWalFile.copyTo(dbWalBakFile, overwrite = true)

                // Replace with new files
                tempDbFile.copyTo(dbFile, overwrite = true)

                val tempShmFile = File(tempDir, "memento_database-shm")
                val tempWalFile = File(tempDir, "memento_database-wal")
                if (tempShmFile.exists()) {
                    tempShmFile.copyTo(dbShmFile, overwrite = true)
                } else {
                    dbShmFile.delete()
                }
                if (tempWalFile.exists()) {
                    tempWalFile.copyTo(dbWalFile, overwrite = true)
                } else {
                    dbWalFile.delete()
                }

                onProgress(0.7f, "恢复中 - 正在恢复附件...")

                // Restore attachments if present
                val tempAttachDir = File(tempDir, "attachments")
                if (tempAttachDir.exists() && tempAttachDir.isDirectory) {
                    val attachDir = File(context.filesDir, "attachments")
                    if (attachDir.exists()) attachDir.deleteRecursively()
                    attachDir.mkdirs()
                    tempAttachDir.listFiles()?.forEach { file ->
                        file.copyTo(File(attachDir, file.name), overwrite = true)
                    }
                }

                onProgress(0.9f, "恢复中 - 正在清理...")

            } catch (e: Exception) {
                // Rollback from backup
                Timber.e(e, "数据替换失败，正在回滚...")
                try {
                    if (dbBakFile.exists()) dbBakFile.copyTo(dbFile, overwrite = true)
                    if (dbShmBakFile.exists()) dbShmBakFile.copyTo(dbShmFile, overwrite = true)
                    if (dbWalBakFile.exists()) dbWalBakFile.copyTo(dbWalFile, overwrite = true)
                } catch (rollbackErr: Exception) {
                    Timber.e(rollbackErr, "回滚也失败了")
                }
                reopenDatabase(context)
                return RestoreResult(false, errorMessage = "数据替换失败: ${e.message}")
            }

            // Step 6: Cleanup temp and backup files
            tempDir.deleteRecursively()
            dbBakFile.delete()
            dbShmBakFile.delete()
            dbWalBakFile.delete()

            onProgress(1f, "恢复完成")
            Timber.d("数据恢复完成")

            // Do NOT reopen database here - app needs restart
            return RestoreResult(true)

        } catch (e: Exception) {
            Timber.e(e, "数据恢复失败")
            tempDir.deleteRecursively()
            reopenDatabase(context)
            return RestoreResult(false, errorMessage = "恢复失败: ${e.message}")
        }
    }
}
