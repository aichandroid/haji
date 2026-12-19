package com.haji2027.core.model

/**
 * Model domain untuk doa pribadi jemaah pada saat Wukuf di Arafah.
 *
 * @property id Identifier unik doa (0 jika baru/belum disimpan).
 * @property title Judul doa atau hajat pribadi jemaah.
 * @property content Isi teks doa (bahasa Arab, transliterasi, atau bahasa Indonesia).
 * @property sortOrder Urutan tampilan doa (0-indexed).
 * @property createdAtEpochMs Waktu pembuatan dalam milidetik epoch.
 */
data class UserWukufPrayer(
    val id: Long = 0,
    val title: String,
    val content: String,
    val sortOrder: Int,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
