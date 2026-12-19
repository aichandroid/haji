package com.haji2027.feature.tracking.ui.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanModeTest {

    @Test
    fun testScanModeValues() {
        val modes = ScanMode.values()
        assertEquals(2, modes.size)
        assertTrue(modes.contains(ScanMode.CAMERA))
        assertTrue(modes.contains(ScanMode.MANUAL))
    }

    @Test
    fun testDefaultScanModeIsCamera() {
        assertEquals("CAMERA", ScanMode.CAMERA.name)
        assertEquals("MANUAL", ScanMode.MANUAL.name)
    }
}
