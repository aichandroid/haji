package com.haji2027.feature.tracking.ui.family

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TrackedFamilyScreenTest {

    @Test
    fun `formatLastUpdatedTime returns dash when timestamp is invalid or zero`() {
        assertEquals("-", formatLastUpdatedTime(0L))
        assertEquals("-", formatLastUpdatedTime(-100L))
    }

    @Test
    fun `formatLastUpdatedTime returns Baru saja when less than 1 minute`() {
        val now = 1716000000000L
        val updateTime = now - 30_000L // 30 detik lalu
        val result = formatLastUpdatedTime(updateTime, now)
        val expectedTime = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(updateTime))

        assertEquals("Baru saja ($expectedTime)", result)
    }

    @Test
    fun `formatLastUpdatedTime returns X mnt lalu when less than 60 minutes`() {
        val now = 1716000000000L
        val updateTime = now - (15 * 60_000L) // 15 menit lalu
        val result = formatLastUpdatedTime(updateTime, now)
        val expectedTime = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(updateTime))

        assertEquals("15 mnt lalu ($expectedTime)", result)
    }

    @Test
    fun `formatLastUpdatedTime returns X jam lalu when less than 24 hours`() {
        val now = 1716000000000L
        val updateTime = now - (4 * 3600_000L) // 4 jam lalu
        val result = formatLastUpdatedTime(updateTime, now)
        val expectedTime = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(updateTime))

        assertEquals("4 jam lalu ($expectedTime)", result)
    }

    @Test
    fun `formatLastUpdatedTime returns full date and time when 24 hours or older`() {
        val now = 1716000000000L
        val updateTime = now - (48 * 3600_000L) // 2 hari lalu
        val result = formatLastUpdatedTime(updateTime, now)
        val expected = SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(Date(updateTime))

        assertEquals(expected, result)
    }

    @Test
    fun `isLocationDataStale returns true when data is older than threshold`() {
        val now = 1716000000000L
        val staleTime = now - (6 * 60_000L) // 6 menit lalu (> 5 menit)
        assertTrue(isLocationDataStale(staleTime, now))
    }

    @Test
    fun `isLocationDataStale returns false when fresh or non-positive`() {
        val now = 1716000000000L
        val freshTime = now - (2 * 60_000L) // 2 menit lalu (< 5 menit)
        assertFalse(isLocationDataStale(freshTime, now))
        assertFalse(isLocationDataStale(0L, now))
        assertFalse(isLocationDataStale(-1L, now))
    }

    @Test
    fun `isCompassNavigationAvailable returns true only when distance is 500m or less`() {
        assertFalse(isCompassNavigationAvailable(null))
        assertFalse(isCompassNavigationAvailable(500.1f))
        assertFalse(isCompassNavigationAvailable(1000f))

        assertTrue(isCompassNavigationAvailable(500f))
        assertTrue(isCompassNavigationAvailable(250f))
        assertTrue(isCompassNavigationAvailable(0f))
    }

    @Test
    fun `getCompassNavigationHelperText returns appropriate message based on distance`() {
        assertEquals(
            "Menunggu deteksi lokasi dan jarak...",
            getCompassNavigationHelperText(null)
        )
        assertEquals(
            "Navigasi panah aktif jika jarak berada di bawah 500 m",
            getCompassNavigationHelperText(500.1f)
        )
        assertEquals(
            "Navigasi panah aktif jika jarak berada di bawah 500 m",
            getCompassNavigationHelperText(750f)
        )
        assertEquals(
            null,
            getCompassNavigationHelperText(500f)
        )
        assertEquals(
            null,
            getCompassNavigationHelperText(100f)
        )
    }
}
