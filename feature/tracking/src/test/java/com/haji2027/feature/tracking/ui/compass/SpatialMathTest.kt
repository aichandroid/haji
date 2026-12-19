package com.haji2027.feature.tracking.ui.compass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SpatialMathTest {

    @Test
    fun `calculateTargetBearing computes correct cardinal directions`() {
        // Ke arah Utara (latitude bertambah, longitude tetap)
        val bearingNorth = SpatialMath.calculateTargetBearing(0.0, 0.0, 1.0, 0.0)
        assertEquals(0f, bearingNorth, 0.5f)

        // Ke arah Timur (longitude bertambah, latitude tetap di khatulistiwa)
        val bearingEast = SpatialMath.calculateTargetBearing(0.0, 0.0, 0.0, 1.0)
        assertEquals(90f, bearingEast, 0.5f)

        // Ke arah Selatan (latitude berkurang)
        val bearingSouth = SpatialMath.calculateTargetBearing(1.0, 0.0, 0.0, 0.0)
        assertEquals(180f, bearingSouth, 0.5f)

        // Ke arah Barat (longitude berkurang)
        val bearingWest = SpatialMath.calculateTargetBearing(0.0, 1.0, 0.0, 0.0)
        assertEquals(270f, bearingWest, 0.5f)
    }

    @Test
    fun `calculateRelativeAngle normalizes angle relative to heading`() {
        // Target di Timur (90°), pengguna menghadap Utara (0°) -> Relatif 90°
        assertEquals(90f, SpatialMath.calculateRelativeAngle(90f, 0f), 0.01f)

        // Target di Utara (0°), pengguna menghadap Timur (90°) -> Relatif 270° (kiri)
        assertEquals(270f, SpatialMath.calculateRelativeAngle(0f, 90f), 0.01f)

        // Target di 30°, pengguna menghadap 350° -> Relatif 40°
        assertEquals(40f, SpatialMath.calculateRelativeAngle(30f, 350f), 0.01f)

        // Pengguna dan target sejajar
        assertEquals(0f, SpatialMath.calculateRelativeAngle(120f, 120f), 0.01f)
    }

    @Test
    fun `shortestAngleDiff computes shortest circular path correctly`() {
        // Melintasi batas 0 dan 360 derajat searah jarum jam (350 ke 10 -> +20)
        assertEquals(20f, SpatialMath.shortestAngleDiff(350f, 10f), 0.01f)

        // Melintasi batas berlawanan arah jarum jam (10 ke 350 -> -20)
        assertEquals(-20f, SpatialMath.shortestAngleDiff(10f, 350f), 0.01f)

        // Perubahan 45 derajat positif
        assertEquals(45f, SpatialMath.shortestAngleDiff(45f, 90f), 0.01f)

        // Perubahan 45 derajat negatif
        assertEquals(-45f, SpatialMath.shortestAngleDiff(90f, 45f), 0.01f)

        // Sudut sama persis
        assertEquals(0f, SpatialMath.shortestAngleDiff(180f, 180f), 0.01f)
    }

    @Test
    fun `normalizeDegrees bounds values within 0 to 360`() {
        assertEquals(10f, SpatialMath.normalizeDegrees(370f), 0.01f)
        assertEquals(330f, SpatialMath.normalizeDegrees(-30f), 0.01f)
        assertEquals(0f, SpatialMath.normalizeDegrees(720f), 0.01f)
        assertEquals(0f, SpatialMath.normalizeDegrees(0f), 0.01f)
        assertEquals(0f, SpatialMath.normalizeDegrees(-360f), 0.01f)
    }

    @Test
    fun `calculateDistanceMeters computes Haversine distance accurately`() {
        // Jarak titik yang sama adalah 0 meter
        val zeroDist = SpatialMath.calculateDistanceMeters(21.4225, 39.8262, 21.4225, 39.8262)
        assertEquals(0f, zeroDist, 0.01f)

        // Jarak 1 derajat lintang kira-kira 111 km (111,000 m - 112,000 m)
        val oneDegreeDist = SpatialMath.calculateDistanceMeters(0.0, 0.0, 1.0, 0.0)
        assertTrue(oneDegreeDist > 110_000f && oneDegreeDist < 112_000f)
    }

    @Test
    fun `calculateRadarOffset projects distance and angle into 2D coordinates`() {
        val maxDist = 500f
        val maxRadiusPx = 100f

        // Jarak 0m selalu di titik pusat (0, 0)
        val centerOffset = SpatialMath.calculateRadarOffset(45f, 0f, maxDist, maxRadiusPx)
        assertEquals(0f, centerOffset.x, 0.01f)
        assertEquals(0f, centerOffset.y, 0.01f)

        // 0° (Utara/Atas) pada 500m -> x = 0, y = -100
        val northOffset = SpatialMath.calculateRadarOffset(0f, 500f, maxDist, maxRadiusPx)
        assertEquals(0f, northOffset.x, 0.01f)
        assertEquals(-100f, northOffset.y, 0.01f)

        // 90° (Timur/Kanan) pada 250m -> x = 50, y = 0
        val eastOffset = SpatialMath.calculateRadarOffset(90f, 250f, maxDist, maxRadiusPx)
        assertEquals(50f, eastOffset.x, 0.01f)
        assertEquals(0f, eastOffset.y, 0.01f)

        // 180° (Selatan/Bawah) pada 500m -> x = 0, y = 100
        val southOffset = SpatialMath.calculateRadarOffset(180f, 500f, maxDist, maxRadiusPx)
        assertEquals(0f, southOffset.x, 0.01f)
        assertEquals(100f, southOffset.y, 0.01f)

        // 270° (Barat/Kiri) pada 500m -> x = -100, y = 0
        val westOffset = SpatialMath.calculateRadarOffset(270f, 500f, maxDist, maxRadiusPx)
        assertEquals(-100f, westOffset.x, 0.01f)
        assertEquals(0f, westOffset.y, 0.01f)

        // Pembatasan jarak lebih dari 500m (clamping ke batas luar 100px)
        val clampedOffset = SpatialMath.calculateRadarOffset(90f, 1200f, maxDist, maxRadiusPx)
        assertEquals(100f, clampedOffset.x, 0.01f)
        assertEquals(0f, clampedOffset.y, 0.01f)
    }

    @Test
    fun `formatDistance returns friendly text for meters and kilometers`() {
        assertEquals("245 m", SpatialMath.formatDistance(245.4f))
        assertEquals("500 m", SpatialMath.formatDistance(500f))
        assertEquals("1.2 km", SpatialMath.formatDistance(1200f))
        assertEquals("3.5 km", SpatialMath.formatDistance(3500f))
    }
}
