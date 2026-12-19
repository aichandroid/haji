package com.haji2027.feature.guide.doa

import com.haji2027.core.common.parser.DoaCatalogParser
import com.haji2027.core.model.DoaItem

/**
 * Kontrak repositori untuk memuat dan mencari kumpulan doa & dzikir haji & umrah.
 */
interface DoaCatalogRepository {
    fun getDoaList(): List<DoaItem>
    fun getDoaById(id: String): DoaItem?
    fun searchDoa(query: String, category: String? = null): List<DoaItem>
}

/**
 * Implementasi repositori katalog doa berbasis aset JSON lokal.
 * Menerima penyedia string JSON agar independen dari Android Framework dan mudah diuji pada lingkungan JVM.
 */
class AssetDoaCatalogRepository(
    private val jsonContentProvider: () -> String
) : DoaCatalogRepository {

    private var cachedDoaList: List<DoaItem>? = null

    private fun loadDoaList(): List<DoaItem> {
        return cachedDoaList ?: synchronized(this) {
            cachedDoaList ?: run {
                val json = jsonContentProvider()
                val parsed = DoaCatalogParser.parseJson(json).getOrElse { emptyList() }
                cachedDoaList = parsed
                parsed
            }
        }
    }

    override fun getDoaList(): List<DoaItem> {
        return loadDoaList()
    }

    override fun getDoaById(id: String): DoaItem? {
        return loadDoaList().firstOrNull { it.id == id }
    }

    override fun searchDoa(query: String, category: String?): List<DoaItem> {
        val all = loadDoaList()
        val normalizedQuery = query.trim().lowercase()
        val normalizedCategory = category?.trim()

        return all.filter { item ->
            val matchesCategory = when {
                normalizedCategory.isNullOrBlank() || normalizedCategory.equals("Semua", ignoreCase = true) -> true
                normalizedCategory.equals("Thawaf & Sa'i", ignoreCase = true) ->
                    item.category.equals("Thawaf", ignoreCase = true) ||
                    item.category.equals("Sa'i", ignoreCase = true) ||
                    item.category.contains("Thawaf", ignoreCase = true) ||
                    item.category.contains("Sa'i", ignoreCase = true)
                normalizedCategory.equals("Safar & Ziarah", ignoreCase = true) ->
                    item.category.contains("Safar", ignoreCase = true) ||
                    item.category.contains("Ziarah", ignoreCase = true)
                else ->
                    item.category.equals(normalizedCategory, ignoreCase = true) ||
                    item.category.contains(normalizedCategory, ignoreCase = true)
            }

            val matchesQuery = if (normalizedQuery.isEmpty()) {
                true
            } else {
                item.title.lowercase().contains(normalizedQuery) ||
                item.translationId.lowercase().contains(normalizedQuery) ||
                item.latinTransliteration.lowercase().contains(normalizedQuery) ||
                (item.notes?.lowercase()?.contains(normalizedQuery) == true) ||
                item.sourceRef.lowercase().contains(normalizedQuery)
            }

            matchesCategory && matchesQuery
        }
    }
}
