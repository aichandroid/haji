package com.haji2027.feature.guide.doa.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haji2027.core.database.repository.UserWukufPrayerRepository
import com.haji2027.core.model.UserWukufPrayer
import com.haji2027.feature.guide.doa.TextSizeScale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State antarmuka untuk fitur kelola doa wukuf dan mode fokus bacaan Arafah.
 */
data class UserWukufPrayerUiState(
    val prayers: List<UserWukufPrayer> = emptyList(),
    val isLoading: Boolean = false,
    val loopCount: Int = 0,
    val textSizeScale: TextSizeScale = TextSizeScale.NORMAL
)

/**
 * ViewModel untuk mengelola daftar doa pribadi wukuf Arafah dan navigasi mode fokus bacaan.
 */
class UserWukufPrayerViewModel(
    private val repository: UserWukufPrayerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserWukufPrayerUiState(isLoading = true))
    val uiState: StateFlow<UserWukufPrayerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observePrayers().collect { prayers ->
                _uiState.update { it.copy(prayers = prayers, isLoading = false) }
            }
        }
    }

    fun addPrayer(title: String, content: String) {
        viewModelScope.launch {
            repository.addPrayer(title, content)
        }
    }

    fun updatePrayer(prayer: UserWukufPrayer) {
        viewModelScope.launch {
            repository.updatePrayer(prayer)
        }
    }

    fun deletePrayer(id: Long) {
        viewModelScope.launch {
            repository.deletePrayer(id)
        }
    }

    fun moveUp(id: Long) {
        viewModelScope.launch {
            repository.movePrayerUp(id)
        }
    }

    fun moveDown(id: Long) {
        viewModelScope.launch {
            repository.movePrayerDown(id)
        }
    }

    fun loadSunnahRecommendations() {
        viewModelScope.launch {
            repository.loadSunnahRecommendations()
        }
    }

    fun incrementLoopCount() {
        _uiState.update { it.copy(loopCount = it.loopCount + 1) }
    }

    fun resetLoopCount() {
        _uiState.update { it.copy(loopCount = 0) }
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
}
