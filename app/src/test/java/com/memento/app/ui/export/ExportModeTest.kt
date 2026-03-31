package com.memento.app.ui.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportModeTest {

    @Test
    fun `ExportMode has three options`() {
        assertEquals(3, ExportMode.entries.size)
    }

    @Test
    fun `ExportMode PER_NOTE label`() {
        assertEquals("每条笔记一个文件", ExportMode.PER_NOTE.label)
    }

    @Test
    fun `ExportMode PER_MONTH label`() {
        assertEquals("按月合并", ExportMode.PER_MONTH.label)
    }

    @Test
    fun `ExportMode PER_YEAR label`() {
        assertEquals("按年合并", ExportMode.PER_YEAR.label)
    }

    @Test
    fun `ExportUiState default values`() {
        val state = ExportUiState()
        assertEquals(ExportMode.PER_NOTE, state.mode)
        assertEquals(null, state.outputUri)
        assertEquals(false, state.isExporting)
        assertEquals(0f, state.progress, 0.001f)
        assertEquals("", state.progressText)
        assertEquals(false, state.isComplete)
        assertEquals("", state.result)
    }

    @Test
    fun `ExportUiState copy updates mode`() {
        val state = ExportUiState()
        val updated = state.copy(mode = ExportMode.PER_YEAR)
        assertEquals(ExportMode.PER_YEAR, updated.mode)
    }

    @Test
    fun `ExportUiState copy updates progress`() {
        val state = ExportUiState()
        val updated = state.copy(isExporting = true, progress = 0.5f, progressText = "导出中 (5/10)")
        assertTrue(updated.isExporting)
        assertEquals(0.5f, updated.progress, 0.001f)
        assertEquals("导出中 (5/10)", updated.progressText)
    }
}
