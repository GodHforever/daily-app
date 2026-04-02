package com.memento.app

import com.memento.app.ui.export.BackupUiState
import com.memento.app.ui.export.RestoreUiState
import com.memento.app.util.BackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory

class BackupManagerTest {

    @Test
    fun `formatFileSize formats bytes correctly`() {
        assertEquals("0 B", BackupManager.formatFileSize(0))
        assertEquals("512 B", BackupManager.formatFileSize(512))
        assertEquals("1023 B", BackupManager.formatFileSize(1023))
    }

    @Test
    fun `formatFileSize formats kilobytes correctly`() {
        assertEquals("1.0 KB", BackupManager.formatFileSize(1024))
        assertEquals("1.5 KB", BackupManager.formatFileSize(1536))
        assertEquals("999.0 KB", BackupManager.formatFileSize(999 * 1024L))
    }

    @Test
    fun `formatFileSize formats megabytes correctly`() {
        assertEquals("1.0 MB", BackupManager.formatFileSize(1024 * 1024L))
        assertEquals("12.3 MB", BackupManager.formatFileSize((12.3 * 1024 * 1024).toLong()))
    }

    @Test
    fun `formatFileSize formats gigabytes correctly`() {
        assertEquals("1.0 GB", BackupManager.formatFileSize(1024L * 1024 * 1024))
        assertEquals("2.5 GB", BackupManager.formatFileSize((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun `ZIP file contains database files`() {
        val tempDir = createTempDirectory("backup_test").toFile()
        try {
            // Create mock database files
            val dbFile = File(tempDir, "memento_database").apply { writeText("db_content") }
            val shmFile = File(tempDir, "memento_database-shm").apply { writeText("shm_content") }
            val walFile = File(tempDir, "memento_database-wal").apply { writeText("wal_content") }

            // Create ZIP
            val zipFile = File(tempDir, "test_backup.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                listOf(dbFile, shmFile, walFile).forEach { file ->
                    zip.putNextEntry(ZipEntry(file.name))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }

            // Verify ZIP contents
            val entryNames = mutableListOf<String>()
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entryNames.add(entry.name)
                    entry = zis.nextEntry
                }
            }

            assertEquals(3, entryNames.size)
            assertTrue(entryNames.contains("memento_database"))
            assertTrue(entryNames.contains("memento_database-shm"))
            assertTrue(entryNames.contains("memento_database-wal"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `ZIP file includes attachments when enabled`() {
        val tempDir = createTempDirectory("backup_test").toFile()
        try {
            val dbFile = File(tempDir, "memento_database").apply { writeText("db") }
            val attachDir = File(tempDir, "attachments").apply { mkdirs() }
            File(attachDir, "img_001.jpg").writeText("image1")
            File(attachDir, "img_002.jpg").writeText("image2")

            val zipFile = File(tempDir, "test_backup.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                // Add database
                zip.putNextEntry(ZipEntry(dbFile.name))
                FileInputStream(dbFile).use { it.copyTo(zip) }
                zip.closeEntry()
                // Add attachments
                attachDir.listFiles()?.forEach { file ->
                    zip.putNextEntry(ZipEntry("attachments/${file.name}"))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }

            val entryNames = mutableListOf<String>()
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entryNames.add(entry.name)
                    entry = zis.nextEntry
                }
            }

            assertEquals(3, entryNames.size)
            assertTrue(entryNames.contains("memento_database"))
            assertTrue(entryNames.contains("attachments/img_001.jpg"))
            assertTrue(entryNames.contains("attachments/img_002.jpg"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `ZIP file excludes attachments when disabled`() {
        val tempDir = createTempDirectory("backup_test").toFile()
        try {
            val dbFile = File(tempDir, "memento_database").apply { writeText("db") }

            val zipFile = File(tempDir, "test_backup.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                zip.putNextEntry(ZipEntry(dbFile.name))
                FileInputStream(dbFile).use { it.copyTo(zip) }
                zip.closeEntry()
                // No attachments added — simulating includeAttachments = false
            }

            val entryNames = mutableListOf<String>()
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entryNames.add(entry.name)
                    entry = zis.nextEntry
                }
            }

            assertEquals(1, entryNames.size)
            assertTrue(entryNames.contains("memento_database"))
            assertFalse(entryNames.any { it.startsWith("attachments/") })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `ZIP preserves file content correctly`() {
        val tempDir = createTempDirectory("backup_test").toFile()
        try {
            val content = "test database content with special chars: 你好世界"
            val dbFile = File(tempDir, "memento_database").apply { writeText(content) }

            val zipFile = File(tempDir, "test_backup.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                zip.putNextEntry(ZipEntry(dbFile.name))
                FileInputStream(dbFile).use { it.copyTo(zip) }
                zip.closeEntry()
            }

            // Read back and verify
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                val entry = zis.nextEntry
                assertEquals("memento_database", entry?.name)
                val readContent = zis.readBytes().toString(Charsets.UTF_8)
                assertEquals(content, readContent)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `ZIP handles missing shm and wal files`() {
        val tempDir = createTempDirectory("backup_test").toFile()
        try {
            // Only main db file exists, no -shm or -wal
            val dbFile = File(tempDir, "memento_database").apply { writeText("db") }
            val shmFile = File(tempDir, "memento_database-shm") // does not exist
            val walFile = File(tempDir, "memento_database-wal") // does not exist

            val zipFile = File(tempDir, "test_backup.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                listOf(dbFile, shmFile, walFile).forEach { file ->
                    if (file.exists()) {
                        zip.putNextEntry(ZipEntry(file.name))
                        FileInputStream(file).use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }

            val entryNames = mutableListOf<String>()
            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entryNames.add(entry.name)
                    entry = zis.nextEntry
                }
            }

            assertEquals(1, entryNames.size)
            assertTrue(entryNames.contains("memento_database"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `BackupUiState default values`() {
        val state = BackupUiState()
        assertFalse(state.isBackingUp)
        assertEquals(0f, state.progress, 0.001f)
        assertEquals("", state.progressText)
        assertFalse(state.isComplete)
        assertEquals("", state.result)
        assertFalse(state.isError)
    }

    @Test
    fun `BackupUiState copy updates correctly`() {
        val state = BackupUiState()
        val inProgress = state.copy(isBackingUp = true, progress = 0.5f, progressText = "备份中...")
        assertTrue(inProgress.isBackingUp)
        assertEquals(0.5f, inProgress.progress, 0.001f)

        val completed = BackupUiState(isComplete = true, result = "备份完成! 大小: 12.3 MB")
        assertTrue(completed.isComplete)
        assertFalse(completed.isError)
        assertEquals("备份完成! 大小: 12.3 MB", completed.result)

        val failed = BackupUiState(isComplete = true, result = "备份失败", isError = true)
        assertTrue(failed.isError)
    }

    @Test
    fun `validateBackupZip returns true for valid backup`() {
        val tempDir = createTempDirectory("restore_test").toFile()
        try {
            val zipFile = File(tempDir, "valid.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                zip.putNextEntry(ZipEntry("memento_database"))
                zip.write("fake_db_content".toByteArray())
                zip.closeEntry()
            }

            assertTrue(BackupManager.validateBackupZip(zipFile))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `validateBackupZip returns false for ZIP without database`() {
        val tempDir = createTempDirectory("restore_test").toFile()
        try {
            val zipFile = File(tempDir, "invalid.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                zip.putNextEntry(ZipEntry("some_other_file.txt"))
                zip.write("not a database".toByteArray())
                zip.closeEntry()
            }

            assertFalse(BackupManager.validateBackupZip(zipFile))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `validateBackupZip returns false for non-ZIP file`() {
        val tempDir = createTempDirectory("restore_test").toFile()
        try {
            val notAZip = File(tempDir, "notazip.memento")
            notAZip.writeText("this is not a zip file")

            assertFalse(BackupManager.validateBackupZip(notAZip))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `validateBackupZip returns true for backup with attachments`() {
        val tempDir = createTempDirectory("restore_test").toFile()
        try {
            val zipFile = File(tempDir, "with_attachments.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                zip.putNextEntry(ZipEntry("memento_database"))
                zip.write("fake_db".toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("attachments/img_001.jpg"))
                zip.write("fake_image".toByteArray())
                zip.closeEntry()
            }

            assertTrue(BackupManager.validateBackupZip(zipFile))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `validateBackupZip returns false for empty ZIP`() {
        val tempDir = createTempDirectory("restore_test").toFile()
        try {
            val zipFile = File(tempDir, "empty.memento")
            ZipOutputStream(FileOutputStream(zipFile)).use { /* empty zip */ }

            assertFalse(BackupManager.validateBackupZip(zipFile))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `RestoreUiState default values`() {
        val state = RestoreUiState()
        assertFalse(state.isRestoring)
        assertEquals("", state.progressText)
        assertFalse(state.isComplete)
        assertEquals("", state.result)
        assertFalse(state.isError)
        assertFalse(state.needsRestart)
        assertFalse(state.showConfirmDialog)
        assertEquals(null, state.pendingUri)
    }

    @Test
    fun `RestoreUiState copy updates correctly`() {
        val state = RestoreUiState()
        val restoring = state.copy(isRestoring = true, progressText = "恢复中 - 正在解压...")
        assertTrue(restoring.isRestoring)
        assertEquals("恢复中 - 正在解压...", restoring.progressText)

        val completed = RestoreUiState(
            isComplete = true,
            result = "恢复完成！请重启应用以加载新数据",
            needsRestart = true
        )
        assertTrue(completed.isComplete)
        assertTrue(completed.needsRestart)
        assertFalse(completed.isError)

        val failed = RestoreUiState(
            isComplete = true,
            result = "备份文件无效",
            isError = true
        )
        assertTrue(failed.isError)
        assertFalse(failed.needsRestart)

        val confirming = RestoreUiState(showConfirmDialog = true)
        assertTrue(confirming.showConfirmDialog)
    }
}
