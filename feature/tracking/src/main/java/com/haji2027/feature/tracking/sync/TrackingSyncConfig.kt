package com.haji2027.feature.tracking.sync

/**
 * Konfigurasi agregasi unggahan telemetri lokasi ke Cloud Firestore.
 *
 * Tujuan: membatasi konsumsi kuota write Firestore menjadi maksimal
 * 1 write per jemaah per 5 menit, terlepas dari interval sampling GPS.
 *
 * Estimasi beban (1 write / 5 menit / jemaah):
 * - 288 write/hari/jemaah
 * - Kuota gratis Firestore 20.000 write/hari ≈ 69 jemaah aktif penuh
 * - 200 jemaah ≈ 57.600 write/hari, 500 jemaah ≈ 144.000 write/hari (Blaze)
 */
object TrackingSyncConfig {
    /** Jendela agregasi: minimal jarak antar unggahan Firestore per jemaah. */
    const val UPLOAD_AGGREGATION_WINDOW_MS: Long = 300_000L // 5 menit

    /** Sampling GPS lokal tetap adaptif: 30 dtk saat bergerak, 5 menit saat diam. */
    const val GPS_SAMPLING_MOVING_MS: Long = 30_000L
    const val GPS_SAMPLING_STATIONARY_MS: Long = 300_000L

    /** Heartbeat lokal saat perangkat tidak menerima update GPS. */
    const val STATIONARY_HEARTBEAT_MS: Long = 120_000L

    /** Perkiraan write Firestore per jemaah per hari pada jendela 5 menit. */
    const val ESTIMATED_WRITES_PER_DAY_PER_USER: Int = 288
}
