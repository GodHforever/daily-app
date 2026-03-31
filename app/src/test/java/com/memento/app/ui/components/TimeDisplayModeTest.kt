package com.memento.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * V1.1 修复验证 - NoteCard TimeDisplayMode 测试
 */
class TimeDisplayModeTest {

    @Test
    fun `TimeDisplayMode has FULL and TIME_ONLY`() {
        val modes = TimeDisplayMode.values()
        assertEquals(2, modes.size)
        assertEquals(TimeDisplayMode.FULL, TimeDisplayMode.valueOf("FULL"))
        assertEquals(TimeDisplayMode.TIME_ONLY, TimeDisplayMode.valueOf("TIME_ONLY"))
    }
}
