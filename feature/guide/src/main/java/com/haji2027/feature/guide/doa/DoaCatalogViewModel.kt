package com.haji2027.feature.guide.doa

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel untuk mengelola pencarian, penyaringan kategori, dan ekspansi doa pada katalog doa.
 */
class DoaCatalogViewModel(
    private val repository: DoaCatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DoaCatalogUiState())
    val uiState: StateFlow<DoaCatalogUiState> = _uiState.asStateFlow()

    init {
        loadDoaList()
    }

    fun loadDoaList() {
        val current = _uiState.value
        val list = repository.searchDoa(current.searchQuery, current.selectedCategory)
        _uiState.update { it.copy(doaList = list) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val list = repository.searchDoa(query, _uiState.value.selectedCategory)
        _uiState.update { it.copy(doaList = list) }
    }

    fun onCategorySelect(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        val list = repository.searchDoa(_uiState.value.searchQuery, category)
        _uiState.update { it.copy(doaList = list) }
    }

    fun toggleTextSize() {
        _uiState.update { current ->
            val nextScale = if (current.textSizeScale == TextSizeScale.NORMAL) {
                TextSizeScale.LARGE
            } else {
                TextSizeScale.NORMAL
            }
            current.copy(textSizeScale = nextScale)
        }
    }

    fun toggleExpandDoa(doaId: String) {
        _uiState.update { current ->
            val nextId = if (current.expandedDoaId == doaId) null else doaId
            current.copy(expandedDoaId = nextId)
        }
    }
}
