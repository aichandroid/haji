package com.haji2027.feature.guide.emergency

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haji2027.core.model.EmergencyCategory
import com.haji2027.core.model.EmergencyContact
import java.net.URLEncoder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Keadaan antarmuka layar Kontak Darurat Kloter & Maktab.
 */
data class EmergencyContactsUiState(
    val officialContacts: List<EmergencyContact> = emptyList(),
    val kloterContacts: List<EmergencyContact> = emptyList(),
    val editingContact: EmergencyContact? = null,
    val jemaahName: String = "",
    val maktabNo: String = "",
    val isEditingProfile: Boolean = false,
    val feedbackMessage: String? = null,
    val isLoading: Boolean = false
)

/**
 * ViewModel untuk mengelola kontak darurat resmi Saudi/PPIH serta kontak kloter mandiri.
 */
class EmergencyContactsViewModel(
    private val repository: EmergencyContactsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmergencyContactsUiState(isLoading = true))
    val uiState: StateFlow<EmergencyContactsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.getContacts(),
                repository.getJemaahProfile()
            ) { contacts, profile ->
                val official = contacts.filter { it.category == EmergencyCategory.OFFICIAL }
                val kloter = contacts.filter { it.category == EmergencyCategory.KLOTER }
                Pair(Pair(official, kloter), profile)
            }.collect { (contactPairs, profile) ->
                _uiState.update { current ->
                    current.copy(
                        officialContacts = contactPairs.first,
                        kloterContacts = contactPairs.second,
                        jemaahName = profile.name,
                        maktabNo = profile.maktabNo,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun startEditingContact(contact: EmergencyContact) {
        _uiState.update { it.copy(editingContact = contact) }
    }

    fun dismissEditContact() {
        _uiState.update { it.copy(editingContact = null) }
    }

    fun saveContactEdit(id: String, name: String, phoneNumber: String, notes: String) {
        viewModelScope.launch {
            repository.updateContact(id = id, name = name, phoneNumber = phoneNumber, notes = notes)
            _uiState.update {
                it.copy(
                    editingContact = null,
                    feedbackMessage = "Kontak berhasil disimpan."
                )
            }
        }
    }

    fun startEditingProfile() {
        _uiState.update { it.copy(isEditingProfile = true) }
    }

    fun dismissEditProfile() {
        _uiState.update { it.copy(isEditingProfile = false) }
    }

    fun saveProfile(name: String, maktabNo: String) {
        viewModelScope.launch {
            repository.saveJemaahProfile(name = name, maktabNo = maktabNo)
            _uiState.update {
                it.copy(
                    isEditingProfile = false,
                    feedbackMessage = "Data jemaah berhasil disimpan."
                )
            }
        }
    }

    fun resetToDefault() {
        viewModelScope.launch {
            repository.resetToDefault()
            _uiState.update {
                it.copy(feedbackMessage = "Kontak darurat diatur ulang ke nomor bawaan.")
            }
        }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun dialNumber(context: Context, phoneNumber: String) {
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
        if (cleanNumber.isBlank()) {
            _uiState.update { it.copy(feedbackMessage = "Nomor telepon belum diisi.") }
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            _uiState.update { it.copy(feedbackMessage = "Gagal membuka menu panggilan.") }
        }
    }

    fun sendWhatsAppMessage(
        context: Context,
        phoneNumber: String,
        jemaahName: String = _uiState.value.jemaahName,
        maktabNo: String = _uiState.value.maktabNo
    ) {
        var clean = phoneNumber.replace(Regex("[^0-9+]"), "")
        if (clean.isBlank()) {
            _uiState.update { it.copy(feedbackMessage = "Nomor WhatsApp belum diisi.") }
            return
        }

        if (clean.startsWith("+")) {
            clean = clean.substring(1)
        } else if (clean.startsWith("08")) {
            clean = "62" + clean.substring(1)
        } else if (clean.startsWith("05")) {
            clean = "966" + clean.substring(1)
        }

        val nameText = if (jemaahName.isNotBlank()) jemaahName else "[Nama]"
        val maktabText = if (maktabNo.isNotBlank()) maktabNo else "[Nomor Maktab]"
        val message = "Assalamu'alaikum. Saya jemaah atas nama $nameText, Maktab $maktabText. Saya membutuhkan bantuan darurat dari petugas/rombongan. Mohon segera dihubungi. Terima kasih."

        try {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$clean?text=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            _uiState.update { it.copy(feedbackMessage = "Gagal membuka aplikasi WhatsApp.") }
        }
    }
}
