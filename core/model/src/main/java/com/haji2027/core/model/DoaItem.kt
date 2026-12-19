package com.haji2027.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Model data doa dan dzikir manasik haji dan umroh shahih sesuai sunnah.
 */
@Serializable
data class DoaItem(
    @SerialName("id") val id: String,
    @SerialName("category") val category: String,
    @SerialName("title") val title: String,
    @SerialName("arabic_text") val arabicText: String,
    @SerialName("latin_transliteration") val latinTransliteration: String,
    @SerialName("translation_id") val translationId: String,
    @SerialName("source_ref") val sourceRef: String,
    @SerialName("notes") val notes: String? = null
)
