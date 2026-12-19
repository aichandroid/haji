package com.haji2027.feature.guide.emergency

import android.content.Context
import android.content.SharedPreferences
import com.haji2027.core.model.EmergencyCategory
import com.haji2027.core.model.EmergencyContact
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Data profil jemaah untuk format pesan darurat WhatsApp otomatis.
 */
data class JemaahProfile(
    val name: String = "",
    val maktabNo: String = ""
)

/**
 * Kontrak repositori kontak darurat haji (offline-first).
 */
interface EmergencyContactsRepository {
    fun getContacts(): Flow<List<EmergencyContact>>
    fun getJemaahProfile(): Flow<JemaahProfile>
    suspend fun saveContact(contact: EmergencyContact)
    suspend fun updateContact(id: String, name: String, phoneNumber: String, notes: String)
    suspend fun saveJemaahProfile(name: String, maktabNo: String)
    suspend fun resetToDefault()
    suspend fun clearAllUserData()
}

/**
 * Implementasi repositori kontak darurat berbasis SharedPreferences & JSON lokal.
 */
class DefaultEmergencyContactsRepository(
    private val sharedPreferences: SharedPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : EmergencyContactsRepository {

    constructor(
        context: Context,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        ioDispatcher
    )

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val _contactsFlow = MutableStateFlow<List<EmergencyContact>>(emptyList())
    private val _profileFlow = MutableStateFlow(JemaahProfile())

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        val storedJson = sharedPreferences.getString(KEY_CONTACTS, null)
        val contacts = if (!storedJson.isNullOrBlank()) {
            try {
                json.decodeFromString<List<EmergencyContact>>(storedJson)
            } catch (_: Exception) {
                DEFAULT_EMERGENCY_CONTACTS
            }
        } else {
            DEFAULT_EMERGENCY_CONTACTS
        }
        _contactsFlow.value = contacts

        val name = sharedPreferences.getString(KEY_JEMAAH_NAME, "") ?: ""
        val maktab = sharedPreferences.getString(KEY_MAKTAB_NO, "") ?: ""
        _profileFlow.value = JemaahProfile(name = name, maktabNo = maktab)
    }

    override fun getContacts(): Flow<List<EmergencyContact>> = _contactsFlow.asStateFlow()

    override fun getJemaahProfile(): Flow<JemaahProfile> = _profileFlow.asStateFlow()

    override suspend fun saveContact(contact: EmergencyContact) = withContext(ioDispatcher) {
        val current = _contactsFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == contact.id }
        if (index != -1) {
            current[index] = contact
        } else {
            current.add(contact)
        }
        persistContacts(current)
    }

    override suspend fun updateContact(
        id: String,
        name: String,
        phoneNumber: String,
        notes: String
    ) = withContext(ioDispatcher) {
        val current = _contactsFlow.value.map { contact ->
            if (contact.id == id) {
                contact.copy(
                    name = name.trim(),
                    phoneNumber = phoneNumber.trim(),
                    notes = notes.trim()
                )
            } else {
                contact
            }
        }
        persistContacts(current)
    }

    override suspend fun saveJemaahProfile(name: String, maktabNo: String) = withContext(ioDispatcher) {
        val trimmedName = name.trim()
        val trimmedMaktab = maktabNo.trim()
        sharedPreferences.edit()
            .putString(KEY_JEMAAH_NAME, trimmedName)
            .putString(KEY_MAKTAB_NO, trimmedMaktab)
            .apply()
        _profileFlow.value = JemaahProfile(name = trimmedName, maktabNo = trimmedMaktab)
    }

    override suspend fun resetToDefault() = withContext(ioDispatcher) {
        persistContacts(DEFAULT_EMERGENCY_CONTACTS)
    }

    override suspend fun clearAllUserData() = withContext(ioDispatcher) {
        sharedPreferences.edit().clear().apply()
        _contactsFlow.value = DEFAULT_EMERGENCY_CONTACTS
        _profileFlow.value = JemaahProfile()
    }

    private fun persistContacts(contacts: List<EmergencyContact>) {
        val encoded = json.encodeToString(contacts)
        sharedPreferences.edit()
            .putString(KEY_CONTACTS, encoded)
            .apply()
        _contactsFlow.value = contacts
    }

    companion object {
        const val PREFS_NAME = "emergency_contacts_prefs"
        const val KEY_CONTACTS = "key_emergency_contacts"
        const val KEY_JEMAAH_NAME = "key_jemaah_name"
        const val KEY_MAKTAB_NO = "key_maktab_no"

        val DEFAULT_OFFICIAL_CONTACTS = listOf(
            EmergencyContact(
                id = "official_ambulance",
                name = "Ambulans Arab Saudi",
                role = "Layanan Ambulans Saudi (Hilal Ahmar)",
                phoneNumber = "997",
                isPreloaded = true,
                category = EmergencyCategory.OFFICIAL,
                notes = "Bulan Sabit Merah Saudi (Red Crescent) - Layanan Medis Darurat 24 Jam"
            ),
            EmergencyContact(
                id = "official_police",
                name = "Polisi Arab Saudi",
                role = "Layanan Kepolisian (Syurthah)",
                phoneNumber = "999",
                isPreloaded = true,
                category = EmergencyCategory.OFFICIAL,
                notes = "Keamanan, Kriminal, dan Gangguan Ketertiban Umum"
            ),
            EmergencyContact(
                id = "official_civil_defense",
                name = "Pertahanan Sipil Saudi",
                role = "Pemadam & Penyelamatan (Difa' Madani)",
                phoneNumber = "998",
                isPreloaded = true,
                category = EmergencyCategory.OFFICIAL,
                notes = "Kebakaran, Evakuasi, dan Bencana Darurat"
            ),
            EmergencyContact(
                id = "official_ppih",
                name = "Hotline Perlindungan Jemaah PPIH",
                role = "Hotline PPIH Arab Saudi",
                phoneNumber = "+966503690008",
                isPreloaded = true,
                category = EmergencyCategory.OFFICIAL,
                notes = "Layanan Informasi & Perlindungan Jemaah Haji Indonesia 24 Jam"
            ),
            EmergencyContact(
                id = "official_poskes_makkah",
                name = "Pos Kesehatan Haji Indonesia Makkah",
                role = "Poskes Makkah (KKHI)",
                phoneNumber = "+966125426000",
                isPreloaded = true,
                category = EmergencyCategory.OFFICIAL,
                notes = "Klinik Kesehatan Haji Indonesia (KKHI) Daerah Kerja Makkah"
            )
        )

        val DEFAULT_KLOTER_CONTACTS = listOf(
            EmergencyContact(
                id = "kloter_tphi",
                name = "Ketua Kloter",
                role = "Ketua Kloter (TPHI)",
                phoneNumber = "",
                isPreloaded = true,
                category = EmergencyCategory.KLOTER,
                notes = "Tim Pemandu Haji Indonesia - Pengendali Operasional Kloter"
            ),
            EmergencyContact(
                id = "kloter_tpihi",
                name = "Pembimbing Ibadah",
                role = "Pembimbing Ibadah (TPIHI)",
                phoneNumber = "",
                isPreloaded = true,
                category = EmergencyCategory.KLOTER,
                notes = "Tim Pembimbing Ibadah Haji Indonesia - Konsultasi Manasik & Fiqih"
            ),
            EmergencyContact(
                id = "kloter_tkhi",
                name = "Dokter / Paramedis Kloter",
                role = "Dokter / Paramedis Kloter (TKHI)",
                phoneNumber = "",
                isPreloaded = true,
                category = EmergencyCategory.KLOTER,
                notes = "Tim Kesehatan Haji Indonesia - Penanganan Medis Kloter"
            ),
            EmergencyContact(
                id = "kloter_karom",
                name = "Ketua Rombongan",
                role = "Ketua Rombongan (Karom)",
                phoneNumber = "",
                isPreloaded = true,
                category = EmergencyCategory.KLOTER,
                notes = "Koordinator Rombongan Jemaah"
            ),
            EmergencyContact(
                id = "kloter_karu",
                name = "Ketua Regu",
                role = "Ketua Regu (Karu)",
                phoneNumber = "",
                isPreloaded = true,
                category = EmergencyCategory.KLOTER,
                notes = "Koordinator Regu Jemaah"
            ),
            EmergencyContact(
                id = "kloter_maktab",
                name = "Maktab / Sektor",
                role = "Nomor Maktab / Sektor Pemondokan",
                phoneNumber = "",
                isPreloaded = true,
                category = EmergencyCategory.KLOTER,
                notes = "Hotel / Pemondokan Makkah & Madinah"
            )
        )

        val DEFAULT_EMERGENCY_CONTACTS = DEFAULT_OFFICIAL_CONTACTS + DEFAULT_KLOTER_CONTACTS
    }
}
