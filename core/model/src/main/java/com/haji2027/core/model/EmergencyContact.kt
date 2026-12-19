package com.haji2027.core.model

import kotlinx.serialization.Serializable

/**
 * Model data kontak darurat jemaah haji, mencakup nomor resmi Saudi/PPIH
 * serta kontak kloter & maktab yang dapat dikustomisasi offline.
 */
@Serializable
data class EmergencyContact(
    val id: String,
    val name: String,
    val role: String,
    val phoneNumber: String,
    val isPreloaded: Boolean = false,
    val category: EmergencyCategory = EmergencyCategory.KLOTER,
    val notes: String = ""
)

/**
 * Kategori kontak darurat.
 */
enum class EmergencyCategory {
    OFFICIAL, // Hotline PPIH, Poskes Makkah/Madinah, Ambulans 997, Polisi 999, Damkar 998
    KLOTER    // TPHI, TPIHI, TKHI/Dokter, Karom, Karu, Maktab
}
