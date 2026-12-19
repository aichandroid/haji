package com.haji2027.feature.guide.emergency

import android.content.SharedPreferences
import com.haji2027.core.model.EmergencyCategory
import com.haji2027.core.model.EmergencyContact
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmergencyContactsRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var fakePrefs: FakeSharedPreferences
    private lateinit var repository: DefaultEmergencyContactsRepository

    @Before
    fun setup() {
        fakePrefs = FakeSharedPreferences()
        repository = DefaultEmergencyContactsRepository(
            sharedPreferences = fakePrefs,
            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun `initial setup preloads official and kloter emergency contacts`() = testScope.runTest {
        val contacts = repository.getContacts().first()

        assertFalse(contacts.isEmpty())
        val official = contacts.filter { it.category == EmergencyCategory.OFFICIAL }
        val kloter = contacts.filter { it.category == EmergencyCategory.KLOTER }

        assertEquals(5, official.size)
        assertEquals(6, kloter.size)

        // Verifikasi nomor resmi darurat Saudi
        val ambulance = official.find { it.phoneNumber == "997" }
        assertNotNull(ambulance)
        assertEquals("official_ambulance", ambulance?.id)

        val police = official.find { it.phoneNumber == "999" }
        assertNotNull(police)
        assertEquals("official_police", police?.id)

        val civilDefense = official.find { it.phoneNumber == "998" }
        assertNotNull(civilDefense)

        val ppih = official.find { it.id == "official_ppih" }
        assertNotNull(ppih)
        assertEquals("+966503690008", ppih?.phoneNumber)

        // Verifikasi slot template kloter
        val tphi = kloter.find { it.id == "kloter_tphi" }
        assertNotNull(tphi)
        assertEquals("", tphi?.phoneNumber)
    }

    @Test
    fun `updateContact persists changes and emits updated list`() = testScope.runTest {
        repository.updateContact(
            id = "kloter_tphi",
            name = "H. Ahmad Fauzi",
            phoneNumber = "+6281234567890",
            notes = "Ketua Kloter JKS-12"
        )

        val contacts = repository.getContacts().first()
        val updatedTphi = contacts.find { it.id == "kloter_tphi" }

        assertNotNull(updatedTphi)
        assertEquals("H. Ahmad Fauzi", updatedTphi?.name)
        assertEquals("+6281234567890", updatedTphi?.phoneNumber)
        assertEquals("Ketua Kloter JKS-12", updatedTphi?.notes)
    }

    @Test
    fun `saveContact adds new custom contact or replaces existing`() = testScope.runTest {
        val customContact = EmergencyContact(
            id = "custom_hotel_frontdesk",
            name = "Resepsionis Hotel Al Kiswah",
            role = "Hotel Makkah",
            phoneNumber = "+966125000111",
            isPreloaded = false,
            category = EmergencyCategory.KLOTER,
            notes = "Lantai 1 Tower 3"
        )

        repository.saveContact(customContact)

        val contacts = repository.getContacts().first()
        val saved = contacts.find { it.id == "custom_hotel_frontdesk" }
        assertNotNull(saved)
        assertEquals("+966125000111", saved?.phoneNumber)
    }

    @Test
    fun `saveJemaahProfile stores and retrieves pilgrim name and maktab`() = testScope.runTest {
        repository.saveJemaahProfile("Fulan bin Fulan", "Maktab 48 Sektor 4")

        val profile = repository.getJemaahProfile().first()
        assertEquals("Fulan bin Fulan", profile.name)
        assertEquals("Maktab 48 Sektor 4", profile.maktabNo)
    }

    @Test
    fun `resetToDefault clears customized numbers back to initial state`() = testScope.runTest {
        repository.updateContact(
            id = "kloter_tkhi",
            name = "dr. Siti",
            phoneNumber = "+62811111111",
            notes = "Dokter Kloter"
        )
        var contacts = repository.getContacts().first()
        assertEquals("+62811111111", contacts.find { it.id == "kloter_tkhi" }?.phoneNumber)

        repository.resetToDefault()

        contacts = repository.getContacts().first()
        val resetTkhi = contacts.find { it.id == "kloter_tkhi" }
        assertEquals("", resetTkhi?.phoneNumber)
        assertEquals("Dokter / Paramedis Kloter", resetTkhi?.name)
    }

    @Test
    fun `fallback to default when stored JSON is corrupted`() = testScope.runTest {
        fakePrefs.edit().putString(DefaultEmergencyContactsRepository.KEY_CONTACTS, "INVALID_CORRUPTED_JSON").apply()

        val newRepo = DefaultEmergencyContactsRepository(fakePrefs, testDispatcher)
        val contacts = newRepo.getContacts().first()

        assertEquals(11, contacts.size)
    }
}

/**
 * Fake in-memory SharedPreferences untuk pengujian unit pure JVM.
 */
class FakeSharedPreferences : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = HashMap(map)
    override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (map[key] as? Set<String>)?.toMutableSet() ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)
    override fun edit(): SharedPreferences.Editor = FakeEditor(map)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    private class FakeEditor(private val backingMap: MutableMap<String, Any?>) : SharedPreferences.Editor {
        private val tempMap = mutableMapOf<String, Any?>()
        private val removedKeys = mutableSetOf<String>()
        private var clear = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor {
            if (key != null) tempMap[key] = value
            return this
        }
        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
            if (key != null) tempMap[key] = values
            return this
        }
        override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
            if (key != null) tempMap[key] = value
            return this
        }
        override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
            if (key != null) tempMap[key] = value
            return this
        }
        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
            if (key != null) tempMap[key] = value
            return this
        }
        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
            if (key != null) tempMap[key] = value
            return this
        }
        override fun remove(key: String?): SharedPreferences.Editor {
            if (key != null) removedKeys.add(key)
            return this
        }
        override fun clear(): SharedPreferences.Editor {
            clear = true
            return this
        }
        override fun commit(): Boolean {
            apply()
            return true
        }
        override fun apply() {
            if (clear) backingMap.clear()
            removedKeys.forEach { backingMap.remove(it) }
            backingMap.putAll(tempMap)
        }
    }
}
