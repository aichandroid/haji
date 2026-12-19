package com.haji2027.feature.guide.doa

import com.haji2027.core.model.DoaItem

/**
 * State antarmuka untuk Layar Kumpulan Doa & Zikir Haji dan Umrah.
 */
data class DoaCatalogUiState(
    val searchQuery: String = "",
    val selectedCategory: String = "Semua",
    val textSizeScale: TextSizeScale = TextSizeScale.NORMAL,
    val doaList: List<DoaItem> = emptyList(),
    val expandedDoaId: String? = null,
    val isLoading: Boolean = false,
    val categories: List<String> = listOf(
        "Semua",
        "Ihram & Niat",
        "Thawaf & Sa'i",
        "Arafah & Mina",
        "Safar & Ziarah"
    )
)
