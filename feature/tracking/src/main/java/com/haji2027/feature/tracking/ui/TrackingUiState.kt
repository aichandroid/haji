package com.haji2027.feature.tracking.ui

import com.haji2027.core.model.UserLocation

/**
 * Tab navigasi layar fitur pelacakan keluarga.
 */
enum class TrackingTab {
    MAIN,
    SHARE_QR,
    SCAN_QR,
    CONSENT_LIST,
    TRACKED_FAMILY,
    FAMILY_COMPASS
}

/**
 * State layar SCR-05 (Bagikan Lokasi Saya / QR Code 5 Menit).
 */
sealed interface ShareQrState {
    data object Idle : ShareQrState
    data object Loading : ShareQrState
    data class Ready(
        val tokenId: String,
        val qrPayload: String,
        val remainingSeconds: Int,
        val expiresAtEpochMs: Long
    ) : ShareQrState
    data object Expired : ShareQrState
    data class Error(val message: String) : ShareQrState
}

/**
 * State alur pemindaian / klaim QR token pasangan pelacakan.
 */
sealed interface ClaimQrState {
    data object Idle : ClaimQrState
    data object Loading : ClaimQrState
    data class Success(
        val relationId: String,
        val targetUserId: String,
        val message: String
    ) : ClaimQrState
    data class Error(val message: String) : ClaimQrState
}

/**
 * Data entitas anggota keluarga yang memiliki izin memantau lokasi jemaah (SCR-06).
 */
data class TrackerConsentItem(
    val trackerUserId: String,
    val label: String,
    val connectedSinceFormatted: String,
    val isActive: Boolean = true
)

/**
 * Data anggota keluarga yang sedang dilacak oleh jemaah (Target Pelacakan).
 * Dilengkapi dengan nama lokasi hasil Reverse Geocoding di dalam aplikasi
 * dan koordinat untuk navigasi Google Maps (Opsi A).
 */
data class TrackedPersonItem(
    val targetUserId: String,
    val name: String,
    val relationship: String,
    val latitude: Double,
    val longitude: Double,
    val locationName: String? = null,
    val isGeocoding: Boolean = false,
    val lastUpdatedEpochMs: Long = System.currentTimeMillis(),
    val distanceMeters: Float? = null,
    val accuracyMeters: Float = 5.0f
)

/**
 * State utama antarmuka fitur pelacakan keluarga Haji 2027.
 */
data class TrackingUiState(
    val currentTab: TrackingTab = TrackingTab.MAIN,
    val isServiceRunning: Boolean = false,
    val currentUserId: String? = null,
    val shareQrState: ShareQrState = ShareQrState.Idle,
    val claimQrState: ClaimQrState = ClaimQrState.Idle,
    val activeTrackers: List<TrackerConsentItem> = emptyList(),
    val trackedPersons: List<TrackedPersonItem> = emptyList(),
    val revokingTrackerId: String? = null,
    val userFeedbackMessage: String? = null,
    val activeCompassTarget: TrackedPersonItem? = null,
    val currentLocation: UserLocation? = null
)
