package com.haji2027.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 4 Tab Navigasi Utama Aplikasi Panduan Haji 2027.
 * Didesain khusus untuk aksesibilitas jemaah lansia (WCAG AAA, target sentuh >= 56dp).
 */
enum class AppTab(
    val title: String,
    val icon: ImageVector,
    val contentDescription: String
) {
    GUIDE(
        title = "Panduan",
        icon = Icons.Default.AutoStories,
        contentDescription = "Panduan Manasik dan Doa Hari Ini"
    ),
    PLACES(
        title = "Tempat Saya",
        icon = Icons.Default.NearMe,
        contentDescription = "Tandai Tempat dan Kompas Spasial"
    ),
    TRACKING(
        title = "Lacak",
        icon = Icons.Default.People,
        contentDescription = "Pelacakan Keluarga dan Izin Privasi"
    ),
    SETTINGS(
        title = "Pengaturan",
        icon = Icons.Default.Settings,
        contentDescription = "Pengaturan, Unduhan OTA dan Privasi"
    )
}

/**
 * Rute navigasi internal untuk pilar fitur Panduan.
 */
sealed interface GuideRoute {
    data object Home : GuideRoute
    data object Stages : GuideRoute
    data class Detail(val stepId: String) : GuideRoute
    data class Doa(val doaId: String? = null) : GuideRoute
    data object DoaCatalog : GuideRoute
    data object EmergencyContacts : GuideRoute
    data object UserDoaList : GuideRoute
    data object UserDoaFocus : GuideRoute
}

/**
 * Menghasilkan kunci unik state untuk setiap rute panduan yang digunakan
 * oleh SaveableStateHolder untuk menjaga posisi scroll dan state komposisi.
 */
fun getGuideRouteKey(route: GuideRoute): String = when (route) {
    is GuideRoute.Home -> "guide_home"
    is GuideRoute.Stages -> "guide_stages"
    is GuideRoute.Detail -> "guide_detail_${route.stepId}"
    is GuideRoute.Doa -> "guide_doa_${route.doaId ?: "default"}"
    is GuideRoute.DoaCatalog -> "guide_doa_catalog"
    is GuideRoute.EmergencyContacts -> "guide_emergency"
    is GuideRoute.UserDoaList -> "guide_user_doa_list"
    is GuideRoute.UserDoaFocus -> "guide_user_doa_focus"
}

/**
 * Rute navigasi internal untuk pilar fitur Tempat Saya & Kompas.
 */
sealed interface PlacesRoute {
    data object List : PlacesRoute
    data class Compass(val placeId: String) : PlacesRoute
}
