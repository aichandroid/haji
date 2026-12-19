package com.haji2027.feature.tracking.domain

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Kontrak layanan Reverse Geocoding untuk menerjemahkan koordinat GPS (latitude, longitude)
 * menjadi nama tempat atau alamat yang manusiawi di dalam aplikasi Panduan Haji.
 */
interface ReverseGeocoder {
    /**
     * Menerjemahkan koordinat menjadi nama lokasi / alamat ramah pengguna.
     */
    suspend fun resolveLocationName(latitude: Double, longitude: Double): String
}

/**
 * Implementasi standar [ReverseGeocoder] menggunakan [android.location.Geocoder]
 * dengan mekanisme fallback pengenalan area ibadah Tanah Suci (Makkah, Mina, Muzdalifah, Arafah, Madinah)
 * saat perangkat offline atau layanan geocoder sistem tidak merespons.
 */
class AndroidReverseGeocoder(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val locale: Locale = Locale("id", "ID")
) : ReverseGeocoder {

    override suspend fun resolveLocationName(latitude: Double, longitude: Double): String = withContext(ioDispatcher) {
        try {
            val formatted = withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, locale)
                    val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine<Address?> { continuation ->
                            geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    continuation.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    continuation.resume(null)
                                }
                            })
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                    }

                    formatAddress(address)
                } else {
                    null
                }
            }

            if (!formatted.isNullOrBlank()) {
                return@withContext formatted
            }
        } catch (_: Throwable) {
            // Abaikan kesalahan jaringan/geocoder dan beralih ke resolver offline
        }

        // Fallback cerdas offline untuk kawasan utama ibadah haji
        resolveOfflineHolySite(latitude, longitude)
    }

    companion object {
        const val GEOCODER_TIMEOUT_MS = 5000L
        /**
         * Memformat objek [Address] menjadi teks lokasi ringkas dan informatif.
         */
        fun formatAddress(address: Address?): String? {
            if (address == null) return null

            val parts = mutableListOf<String>()

            // 1. Nama tempat spesifik / gedung / hotel
            val feature = address.featureName
            if (!feature.isNullOrBlank() && feature != address.thoroughfare && feature != address.subThoroughfare) {
                parts.add(feature)
            }

            // 2. Nama jalan
            val street = address.thoroughfare
            if (!street.isNullOrBlank()) {
                val streetNumber = address.subThoroughfare
                if (!streetNumber.isNullOrBlank()) {
                    parts.add("$street No. $streetNumber")
                } else {
                    parts.add(street)
                }
            }

            // 3. Kelurahan / sub-distrik
            val subLocality = address.subLocality
            if (!subLocality.isNullOrBlank() && !parts.contains(subLocality)) {
                parts.add(subLocality)
            }

            // 4. Kota (Makkah, Madinah, Jeddah, dsb.)
            val locality = address.locality ?: address.subAdminArea ?: address.adminArea
            if (!locality.isNullOrBlank() && !parts.contains(locality)) {
                parts.add(locality)
            }

            return if (parts.isNotEmpty()) {
                parts.joinToString(", ")
            } else {
                address.getAddressLine(0)
            }
        }

        /**
         * Mengenali koordinat area inti manasik haji secara offline berdasarkan radius geografis.
         */
        fun resolveOfflineHolySite(latitude: Double, longitude: Double): String {
            // Titik acuan penting di Tanah Suci (area spesifik didahulukan sebelum kawasan luas)
            val holySites = listOf(
                HolySite("Sekitar Masjidil Haram, Makkah", 21.422487, 39.826206, 1500.0),
                HolySite("Area Jamarat (Lempar Jumrah), Mina", 21.419800, 39.873200, 1000.0),
                HolySite("Kawasan Perkemahan Tenda Mina", 21.413333, 39.893333, 3000.0),
                HolySite("Lembah Muzdalifah", 21.385556, 39.905556, 2500.0),
                HolySite("Padang Arafah (Jabal Rahmah)", 21.354878, 39.984050, 3500.0),
                HolySite("Sekitar Masjid Nabawi, Madinah", 24.467217, 39.611131, 1500.0)
            )

            for (site in holySites) {
                val dist = calculateDistanceMeters(latitude, longitude, site.lat, site.lng)
                if (dist <= site.radiusMeters) {
                    return site.name
                }
            }

            return "Koordinat: ${String.format(Locale.US, "%.5f, %.5f", latitude, longitude)}"
        }

        private fun calculateDistanceMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            val earthRadius = 6371000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                    sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return earthRadius * c
        }

        private data class HolySite(
            val name: String,
            val lat: Double,
            val lng: Double,
            val radiusMeters: Double
        )
    }
}
