package com.haji2027.feature.tracking.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Locale

/**
 * Utilitas integrasi Google Maps (Opsi A) untuk fitur pelacakan keluarga Haji 2027.
 * Mendukung navigasi jalan kaki langsung (walking mode) dan penandaan pin berlabel nama orang.
 */
object GoogleMapsNavigationHelper {

    private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    /**
     * Membuka Google Maps dengan mode Navigasi Jalan Kaki (Turn-by-Turn Walking Navigation)
     * langsung menuju ke koordinat anggota keluarga yang dilacak.
     *
     * @param context Context Android untuk memulai Activity
     * @param latitude Lintang orang yang dilacak
     * @param longitude Bujur orang yang dilacak
     * @param personName Nama orang yang dilacak untuk pemberitahuan pengguna
     */
    fun openWalkingNavigation(
        context: Context,
        latitude: Double,
        longitude: Double,
        personName: String? = null
    ) {
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lngStr = String.format(Locale.US, "%.6f", longitude)

        // 1. Coba Google Maps Walking Navigation Intent (google.navigation:q=lat,lng&mode=w)
        val navUri = Uri.parse("google.navigation:q=$latStr,$lngStr&mode=w")
        val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage(GOOGLE_MAPS_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(navIntent)
        } catch (_: ActivityNotFoundException) {
            // 2. Fallback: URL Universal Google Maps Directions Mode Jalan Kaki
            val webUri = Uri.parse(
                "https://www.google.com/maps/dir/?api=1&destination=$latStr,$lngStr&travelmode=walking"
            )
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webIntent)
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Tidak dapat membuka peta: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Menandai (Pin) nama orang yang dilacak di peta Google Maps.
     * Menggunakan skema geo:0,0?q=lat,lng(Nama Orang) sehingga pin di Google Maps
     * memiliki label nama orang tersebut.
     *
     * @param context Context Android
     * @param latitude Lintang orang yang dilacak
     * @param longitude Bujur orang yang dilacak
     * @param personName Nama atau label hubungan orang yang dilacak (misal: "Ayah - H. Sulaiman")
     */
    fun openPinWithPersonName(
        context: Context,
        latitude: Double,
        longitude: Double,
        personName: String
    ) {
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lngStr = String.format(Locale.US, "%.6f", longitude)
        val encodedLabel = Uri.encode(personName)

        // Skema geo URI dengan marker berlabel nama orang
        val geoUri = Uri.parse("geo:0,0?q=$latStr,$lngStr($encodedLabel)")
        val pinIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage(GOOGLE_MAPS_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(pinIntent)
        } catch (_: ActivityNotFoundException) {
            // Fallback: Web Search Google Maps
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latStr,$lngStr")
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webIntent)
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Tidak dapat membuka peta: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
