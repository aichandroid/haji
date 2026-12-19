package com.haji2027.feature.tracking.ui.compass

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Utilitas komputasi trigonometri bola besar (Great Circle) dan navigasi radar spasial keluarga.
 * Mendukung perhitungan sudut bantalan (bearing), sudut relatif pandang, interpolasi sudut terpendek,
 * jarak Haversine, serta proyeksi titik koordinat pada kanvas radar.
 */
object SpatialMath {

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    /**
     * Menghitung arah bantalan awal (Initial Great Circle Bearing) dari posisi pelacak ke target.
     * Mengembalikan derajat dalam rentang tertutup [0.0, 360.0).
     * 0° = Utara, 90° = Timur, 180° = Selatan, 270° = Barat.
     */
    fun calculateTargetBearing(
        currentLat: Double,
        currentLng: Double,
        targetLat: Double,
        targetLng: Double
    ): Float {
        val lat1 = Math.toRadians(currentLat)
        val lat2 = Math.toRadians(targetLat)
        val dLng = Math.toRadians(targetLng - currentLng)

        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)

        val bearingRad = atan2(y, x)
        val bearingDeg = Math.toDegrees(bearingRad).toFloat()
        return normalizeDegrees(bearingDeg)
    }

    /**
     * Menghitung sudut panah antarmuka relatif terhadap arah hadap perangkat (heading azimuth).
     * Nilai 0° menandakan target berada lurus di depan pengguna.
     */
    fun calculateRelativeAngle(
        targetBearing: Float,
        headingAzimuth: Float
    ): Float {
        return normalizeDegrees(targetBearing - headingAzimuth)
    }

    /**
     * Menghitung selisih sudut terpendek antara dua sudut lingkaran [-180.0, 180.0].
     * Mencegah jarum kompas melompat putar 360° saat melewati titik batas 0°/360°.
     */
    fun shortestAngleDiff(from: Float, to: Float): Float {
        val diff = (to - from) % 360f
        return when {
            diff > 180f -> diff - 360f
            diff < -180f -> diff + 360f
            else -> diff
        }
    }

    /**
     * Menormalkan derajat agar selalu berada di dalam rentang [0.0, 360.0).
     */
    fun normalizeDegrees(degrees: Float): Float {
        val normalized = degrees % 360f
        return if (normalized < 0f) normalized + 360f else normalized
    }

    /**
     * Menghitung jarak garis lurus antara dua titik koordinat menggunakan formula Haversine (meter).
     */
    fun calculateDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Float {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2).pow(2.0) +
                cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return (EARTH_RADIUS_METERS * c).toFloat()
    }

    /**
     * Memproyeksikan posisi target pada kanvas radar 2D relatif terhadap titik pusat (0, 0).
     * Jarak dibatasi hingga [maxDistanceMeters] (default 500m).
     *
     * Sudut 0° mengarah ke atas layar (-Y kanvas), 90° ke kanan (+X),
     * 180° ke bawah (+Y), dan 270° ke kiri (-X).
     */
    fun calculateRadarOffset(
        relativeAngle: Float,
        distanceMeters: Float,
        maxDistanceMeters: Float = 500f,
        maxRadiusPx: Float
    ): Offset {
        val effectiveMax = if (maxDistanceMeters <= 0f) 500f else maxDistanceMeters
        val clampedDistance = distanceMeters.coerceIn(0f, effectiveMax)
        val ratio = clampedDistance / effectiveMax
        val r = ratio * maxRadiusPx

        val rad = Math.toRadians(relativeAngle.toDouble())
        val x = (r * sin(rad)).toFloat()
        val y = (-r * cos(rad)).toFloat()
        return Offset(x, y)
    }

    /**
     * Memformat jarak meter ke bentuk teks ramah lansia.
     */
    fun formatDistance(distanceMeters: Float): String {
        return if (distanceMeters < 1000f) {
            "${distanceMeters.toInt()} m"
        } else {
            val km = distanceMeters / 1000f
            String.format(Locale.US, "%.1f km", km)
        }
    }
}
