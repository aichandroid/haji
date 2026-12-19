package com.haji2027.feature.guide.detail

import com.haji2027.feature.guide.detail.components.ManasikCounterLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test untuk logika penghitungan counter Tawaf dan Sa'i serta detil tempat penghitungan.
 */
class ManasikCounterLogicTest {

    @Test
    fun `max count is 7 for both Tawaf and Sai`() {
        assertEquals(7, ManasikCounterLogic.MAX_COUNT)
    }

    @Test
    fun `sai lap details verify all 7 paths and ending locations correctly`() {
        // Lintasan 1: Shafa -> Marwah (Selesai di Marwah)
        val lap1 = ManasikCounterLogic.getSaiLapDetail(1)
        assertNotNull(lap1)
        assertEquals(1, lap1!!.lap)
        assertEquals("Bukit Shafa", lap1.fromLocation)
        assertEquals("Bukit Marwah", lap1.toLocation)
        assertEquals("📍 Selesai di Bukit Marwah", lap1.locationBadgeText)
        assertTrue(lap1.isMarwah)

        // Lintasan 2: Marwah -> Shafa (Selesai di Shafa)
        val lap2 = ManasikCounterLogic.getSaiLapDetail(2)
        assertNotNull(lap2)
        assertEquals(2, lap2!!.lap)
        assertEquals("Bukit Marwah", lap2.fromLocation)
        assertEquals("Bukit Shafa", lap2.toLocation)
        assertEquals("📍 Selesai di Bukit Shafa", lap2.locationBadgeText)
        assertFalse(lap2.isMarwah)

        // Lintasan 3: Shafa -> Marwah (Selesai di Marwah)
        val lap3 = ManasikCounterLogic.getSaiLapDetail(3)
        assertNotNull(lap3)
        assertEquals(3, lap3!!.lap)
        assertEquals("Bukit Shafa", lap3.fromLocation)
        assertEquals("Bukit Marwah", lap3.toLocation)
        assertEquals("📍 Selesai di Bukit Marwah", lap3.locationBadgeText)
        assertTrue(lap3.isMarwah)

        // Lintasan 4: Marwah -> Shafa (Selesai di Shafa)
        val lap4 = ManasikCounterLogic.getSaiLapDetail(4)
        assertNotNull(lap4)
        assertEquals(4, lap4!!.lap)
        assertEquals("Bukit Marwah", lap4.fromLocation)
        assertEquals("Bukit Shafa", lap4.toLocation)
        assertEquals("📍 Selesai di Bukit Shafa", lap4.locationBadgeText)
        assertFalse(lap4.isMarwah)

        // Lintasan 5: Shafa -> Marwah (Selesai di Marwah)
        val lap5 = ManasikCounterLogic.getSaiLapDetail(5)
        assertNotNull(lap5)
        assertEquals(5, lap5!!.lap)
        assertEquals("Bukit Shafa", lap5.fromLocation)
        assertEquals("Bukit Marwah", lap5.toLocation)
        assertEquals("📍 Selesai di Bukit Marwah", lap5.locationBadgeText)
        assertTrue(lap5.isMarwah)

        // Lintasan 6: Marwah -> Shafa (Selesai di Shafa)
        val lap6 = ManasikCounterLogic.getSaiLapDetail(6)
        assertNotNull(lap6)
        assertEquals(6, lap6!!.lap)
        assertEquals("Bukit Marwah", lap6.fromLocation)
        assertEquals("Bukit Shafa", lap6.toLocation)
        assertEquals("📍 Selesai di Bukit Shafa", lap6.locationBadgeText)
        assertFalse(lap6.isMarwah)

        // Lintasan 7: Shafa -> Marwah (Selesai di Marwah - Selesai Sa'i!)
        val lap7 = ManasikCounterLogic.getSaiLapDetail(7)
        assertNotNull(lap7)
        assertEquals(7, lap7!!.lap)
        assertEquals("Bukit Shafa", lap7.fromLocation)
        assertEquals("Bukit Marwah", lap7.toLocation)
        assertEquals("📍 Selesai di Bukit Marwah (Sa'i Selesai!)", lap7.locationBadgeText)
        assertTrue(lap7.isMarwah)
    }

    @Test
    fun `sai lap details return null for invalid lap numbers`() {
        assertNull(ManasikCounterLogic.getSaiLapDetail(0))
        assertNull(ManasikCounterLogic.getSaiLapDetail(-1))
        assertNull(ManasikCounterLogic.getSaiLapDetail(8))
        assertNull(ManasikCounterLogic.getSaiLapDetail(100))
    }

    @Test
    fun `sai odd laps end at Marwah and even laps end at Shafa`() {
        val oddLaps = listOf(1, 3, 5, 7)
        for (lap in oddLaps) {
            val detail = ManasikCounterLogic.getSaiLapDetail(lap)
            assertNotNull("Lap $lap should exist", detail)
            assertTrue("Lap $lap must end at Marwah", detail!!.isMarwah)
            assertEquals("Bukit Marwah", detail.toLocation)
            assertTrue("Lap $lap badge must indicate Marwah", detail.locationBadgeText.contains("Bukit Marwah"))
        }

        val evenLaps = listOf(2, 4, 6)
        for (lap in evenLaps) {
            val detail = ManasikCounterLogic.getSaiLapDetail(lap)
            assertNotNull("Lap $lap should exist", detail)
            assertFalse("Lap $lap must end at Shafa", detail!!.isMarwah)
            assertEquals("Bukit Shafa", detail.toLocation)
            assertTrue("Lap $lap badge must indicate Shafa", detail.locationBadgeText.contains("Bukit Shafa"))
        }
    }

    @Test
    fun `tawaf and sai initial and completion instructions are valid`() {
        assertTrue(ManasikCounterLogic.TAWAF_INITIAL_INFO.contains("Hajar Aswad"))
        assertTrue(ManasikCounterLogic.TAWAF_INITIAL_INFO.contains("Ka'bah"))
        assertTrue(ManasikCounterLogic.TAWAF_COMPLETION_INFO.contains("7 putaran Tawaf selesai"))
        assertTrue(ManasikCounterLogic.TAWAF_COMPLETION_INFO.contains("Maqam Ibrahim"))

        assertTrue(ManasikCounterLogic.SAI_INITIAL_INFO.contains("Bukit Shafa"))
        assertTrue(ManasikCounterLogic.SAI_COMPLETION_INFO.contains("7 lintasan Sa'i selesai"))
        assertTrue(ManasikCounterLogic.SAI_COMPLETION_INFO.contains("Tahalul"))
    }

    @Test
    fun `activity detection classifies activities accurately`() {
        // Tawaf Umrah: Tawaf only
        assertTrue(
            ManasikCounterLogic.isTawafActivity(
                "act_tawaf_umrah",
                "Tawaf Umrah (Tujuh Putaran Mengelilingi Ka'bah)"
            )
        )
        assertFalse(
            ManasikCounterLogic.isSaiActivity(
                "act_tawaf_umrah",
                "Tawaf Umrah (Tujuh Putaran Mengelilingi Ka'bah)"
            )
        )

        // Sa'i Umrah: Sa'i only
        assertFalse(
            ManasikCounterLogic.isTawafActivity(
                "act_sai_umrah",
                "Sa'i Antara Safa dan Marwah (Tujuh Perjalanan)"
            )
        )
        assertTrue(
            ManasikCounterLogic.isSaiActivity(
                "act_sai_umrah",
                "Sa'i Antara Safa dan Marwah (Tujuh Perjalanan)"
            )
        )

        // Tawaf Ifadah dan Sa'i: Both
        assertTrue(
            ManasikCounterLogic.isTawafActivity(
                "act_tawaf_ifadah_sai",
                "Tawaf Ifadah dan Sa'i Haji (Tahalul Sempurna)"
            )
        )
        assertTrue(
            ManasikCounterLogic.isSaiActivity(
                "act_tawaf_ifadah_sai",
                "Tawaf Ifadah dan Sa'i Haji (Tahalul Sempurna)"
            )
        )

        // Penutup (Tawaf Ifadah Tunda & Wada): Both
        assertTrue(
            ManasikCounterLogic.isTawafActivity(
                "act_penutup_wada_madinah",
                "Tawaf Ifadah Tunda, Tawaf Wada, dan Ziarah Madinah"
            )
        )
        assertTrue(
            ManasikCounterLogic.isSaiActivity(
                "act_penutup_wada_madinah",
                "Tawaf Ifadah Tunda, Tawaf Wada, dan Ziarah Madinah",
                stepsText = "Tawaf Ifadah dan Sa'i Haji"
            )
        )

        // Salat Sunah Tawaf: Neither
        assertFalse(
            ManasikCounterLogic.isTawafActivity(
                "act_salat_tawaf_zamzam",
                "Salat Dua Rakaat Setelah Tawaf dan Minum Air Zamzam"
            )
        )
        assertFalse(
            ManasikCounterLogic.isSaiActivity(
                "act_salat_tawaf_zamzam",
                "Salat Dua Rakaat Setelah Tawaf dan Minum Air Zamzam"
            )
        )

        // Other activities (e.g. Wukuf, Mabit): Neither
        assertFalse(
            ManasikCounterLogic.isTawafActivity(
                "act_wukuf_arafah",
                "Pelaksanaan Wukuf Inti Haji dan Doa"
            )
        )
        assertFalse(
            ManasikCounterLogic.isSaiActivity(
                "act_wukuf_arafah",
                "Pelaksanaan Wukuf Inti Haji dan Doa"
            )
        )
    }
}
