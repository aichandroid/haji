package com.haji2027.feature.tracking.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReverseGeocoderTest {

    @Test
    fun `resolveOfflineHolySite correctly detects Masjidil Haram`() {
        // Koordinat tepat di dekat Ka'bah / Bab Malik Abdulaziz
        val result = AndroidReverseGeocoder.resolveOfflineHolySite(21.422487, 39.826206)
        assertEquals("Sekitar Masjidil Haram, Makkah", result)
    }

    @Test
    fun `resolveOfflineHolySite correctly detects Mina camp`() {
        // Koordinat kawasan perkemahan Mina
        val result = AndroidReverseGeocoder.resolveOfflineHolySite(21.413333, 39.893333)
        assertEquals("Kawasan Perkemahan Tenda Mina", result)
    }

    @Test
    fun `resolveOfflineHolySite correctly detects Jamarat Mina`() {
        // Koordinat jembatan Jamarat
        val result = AndroidReverseGeocoder.resolveOfflineHolySite(21.419800, 39.873200)
        assertEquals("Area Jamarat (Lempar Jumrah), Mina", result)
    }

    @Test
    fun `resolveOfflineHolySite correctly detects Muzdalifah valley`() {
        // Koordinat Muzdalifah
        val result = AndroidReverseGeocoder.resolveOfflineHolySite(21.385556, 39.905556)
        assertEquals("Lembah Muzdalifah", result)
    }

    @Test
    fun `resolveOfflineHolySite correctly detects Arafah Jabal Rahmah`() {
        // Koordinat Jabal Rahmah di Arafah
        val result = AndroidReverseGeocoder.resolveOfflineHolySite(21.354878, 39.984050)
        assertEquals("Padang Arafah (Jabal Rahmah)", result)
    }

    @Test
    fun `resolveOfflineHolySite correctly detects Masjid Nabawi Madinah`() {
        // Koordinat Masjid Nabawi
        val result = AndroidReverseGeocoder.resolveOfflineHolySite(24.467217, 39.611131)
        assertEquals("Sekitar Masjid Nabawi, Madinah", result)
    }

    @Test
    fun `resolveOfflineHolySite formats raw coordinates for unknown location`() {
        // Koordinat luar kota (misal Jakarta)
        val result = AndroidReverseGeocoder.resolveOfflineHolySite(-6.20000, 106.81666)
        assertTrue(result.startsWith("Koordinat: -6.20000, 106.81666"))
    }
}
