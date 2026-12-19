package com.haji2027.core.database.repository

import com.haji2027.core.database.dao.UserWukufPrayerDao
import com.haji2027.core.database.entity.UserWukufPrayerEntity
import com.haji2027.core.model.UserWukufPrayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UserWukufPrayerRepositoryTest {

    private lateinit var fakeDao: FakeUserWukufPrayerDao
    private lateinit var repository: UserWukufPrayerRepository

    @Before
    fun setup() {
        fakeDao = FakeUserWukufPrayerDao()
        repository = DefaultUserWukufPrayerRepository(fakeDao)
    }

    @Test
    fun `addPrayer assigns ascending sortOrder and persists prayer`() = runBlocking {
        val id1 = repository.addPrayer("Doa Pengampunan", "Ya Allah ampunilah dosaku")
        val id2 = repository.addPrayer("Doa Orang Tua", "Rabbighfirli waliwalidayya")

        val prayers = repository.getPrayers()
        assertEquals(2, prayers.size)

        assertEquals(id1, prayers[0].id)
        assertEquals("Doa Pengampunan", prayers[0].title)
        assertEquals(0, prayers[0].sortOrder)

        assertEquals(id2, prayers[1].id)
        assertEquals("Doa Orang Tua", prayers[1].title)
        assertEquals(1, prayers[1].sortOrder)

        val flowPrayers = repository.observePrayers().first()
        assertEquals(2, flowPrayers.size)
        assertEquals("Doa Pengampunan", flowPrayers[0].title)
    }

    @Test
    fun `updatePrayer modifies existing prayer content`() = runBlocking {
        val id = repository.addPrayer("Judul Awal", "Isi Awal")
        val initial = repository.getPrayers().first { it.id == id }

        val updated = initial.copy(title = "Judul Baru", content = "Isi Baru")
        repository.updatePrayer(updated)

        val retrieved = repository.getPrayers().first { it.id == id }
        assertEquals("Judul Baru", retrieved.title)
        assertEquals("Isi Baru", retrieved.content)
    }

    @Test
    fun `deletePrayer removes item and normalizes sortOrder without gaps`() = runBlocking {
        val id1 = repository.addPrayer("Doa 1", "Konten 1")
        val id2 = repository.addPrayer("Doa 2", "Konten 2")
        val id3 = repository.addPrayer("Doa 3", "Konten 3")

        repository.deletePrayer(id2)

        val remaining = repository.getPrayers()
        assertEquals(2, remaining.size)
        assertEquals(id1, remaining[0].id)
        assertEquals(0, remaining[0].sortOrder)
        assertEquals(id3, remaining[1].id)
        assertEquals(1, remaining[1].sortOrder)
    }

    @Test
    fun `movePrayerUp swaps with previous prayer`() = runBlocking {
        val id1 = repository.addPrayer("Doa 1", "Konten 1")
        val id2 = repository.addPrayer("Doa 2", "Konten 2")
        val id3 = repository.addPrayer("Doa 3", "Konten 3")

        // Pindahkan Doa 2 ke atas
        repository.movePrayerUp(id2)

        val reordered = repository.getPrayers()
        assertEquals(id2, reordered[0].id)
        assertEquals(0, reordered[0].sortOrder)
        assertEquals(id1, reordered[1].id)
        assertEquals(1, reordered[1].sortOrder)
        assertEquals(id3, reordered[2].id)
        assertEquals(2, reordered[2].sortOrder)
    }

    @Test
    fun `movePrayerUp on topmost item does nothing`() = runBlocking {
        val id1 = repository.addPrayer("Doa 1", "Konten 1")
        val id2 = repository.addPrayer("Doa 2", "Konten 2")

        repository.movePrayerUp(id1)

        val prayers = repository.getPrayers()
        assertEquals(id1, prayers[0].id)
        assertEquals(id2, prayers[1].id)
    }

    @Test
    fun `movePrayerDown swaps with next prayer`() = runBlocking {
        val id1 = repository.addPrayer("Doa 1", "Konten 1")
        val id2 = repository.addPrayer("Doa 2", "Konten 2")
        val id3 = repository.addPrayer("Doa 3", "Konten 3")

        // Pindahkan Doa 2 ke bawah
        repository.movePrayerDown(id2)

        val reordered = repository.getPrayers()
        assertEquals(id1, reordered[0].id)
        assertEquals(0, reordered[0].sortOrder)
        assertEquals(id3, reordered[1].id)
        assertEquals(1, reordered[1].sortOrder)
        assertEquals(id2, reordered[2].id)
        assertEquals(2, reordered[2].sortOrder)
    }

    @Test
    fun `movePrayerDown on bottommost item does nothing`() = runBlocking {
        val id1 = repository.addPrayer("Doa 1", "Konten 1")
        val id2 = repository.addPrayer("Doa 2", "Konten 2")

        repository.movePrayerDown(id2)

        val prayers = repository.getPrayers()
        assertEquals(id1, prayers[0].id)
        assertEquals(id2, prayers[1].id)
    }

    @Test
    fun `loadSunnahRecommendations adds 3 main arafah prayers when database is empty`() = runBlocking {
        repository.loadSunnahRecommendations()

        val prayers = repository.getPrayers()
        assertEquals(3, prayers.size)

        val titles = prayers.map { it.title }
        assertTrue(titles.contains("Tahlil Arafah"))
        assertTrue(titles.contains("Sayyidul Istighfar"))
        assertTrue(titles.contains("Doa Sapu Jagad"))

        // Memanggil kembali tidak menambah duplikasi
        repository.loadSunnahRecommendations()
        assertEquals(3, repository.getPrayers().size)
    }

    @Test
    fun `loadSunnahRecommendations skips already existing sunnah prayer`() = runBlocking {
        // Pengguna sudah menambahkan Tahlil Arafah manual
        repository.addPrayer("Tahlil Arafah", "Lafaz tauhid pribadi")

        repository.loadSunnahRecommendations()

        val prayers = repository.getPrayers()
        assertEquals(3, prayers.size)

        val tahlilPrayers = prayers.filter { it.title.equals("Tahlil Arafah", ignoreCase = true) }
        assertEquals(1, tahlilPrayers.size)
        assertEquals("Lafaz tauhid pribadi", tahlilPrayers.first().content)
    }

    @Test
    fun `entity toDomain and fromDomain conversion preserves all fields`() {
        val domain = UserWukufPrayer(
            id = 42L,
            title = "Doa Khusus",
            content = "Isi doa khusyuk",
            sortOrder = 3,
            createdAtEpochMs = 1715000000000L
        )

        val entity = UserWukufPrayerEntity.fromDomain(domain)
        assertEquals(42L, entity.id)
        assertEquals("Doa Khusus", entity.title)
        assertEquals("Isi doa khusyuk", entity.content)
        assertEquals(3, entity.sortOrder)
        assertEquals(1715000000000L, entity.createdAtEpochMs)

        val restored = entity.toDomain()
        assertEquals(domain, restored)
    }

    private class FakeUserWukufPrayerDao : UserWukufPrayerDao {
        private val state = MutableStateFlow<Map<Long, UserWukufPrayerEntity>>(emptyMap())
        private var autoId = 1L

        override fun getAllPrayersFlow(): Flow<List<UserWukufPrayerEntity>> {
            return state.map { map ->
                map.values.sortedWith(compareBy({ it.sortOrder }, { it.id }))
            }
        }

        override suspend fun getAllPrayers(): List<UserWukufPrayerEntity> {
            return state.value.values.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        }

        override suspend fun insertPrayer(prayer: UserWukufPrayerEntity): Long {
            val assignedId = if (prayer.id == 0L) autoId++ else prayer.id
            val entityToSave = prayer.copy(id = assignedId)
            val current = state.value.toMutableMap()
            current[assignedId] = entityToSave
            state.value = current
            return assignedId
        }

        override suspend fun insertPrayers(prayers: List<UserWukufPrayerEntity>): List<Long> {
            return prayers.map { insertPrayer(it) }
        }

        override suspend fun updatePrayer(prayer: UserWukufPrayerEntity) {
            val current = state.value.toMutableMap()
            current[prayer.id] = prayer
            state.value = current
        }

        override suspend fun deletePrayer(prayer: UserWukufPrayerEntity) {
            deletePrayerById(prayer.id)
        }

        override suspend fun deletePrayerById(id: Long) {
            val current = state.value.toMutableMap()
            current.remove(id)
            state.value = current
        }

        override suspend fun clearAll() {
            state.value = emptyMap()
        }

        override suspend fun updateOrder(prayers: List<UserWukufPrayerEntity>) {
            val current = state.value.toMutableMap()
            prayers.forEach { current[it.id] = it }
            state.value = current
        }
    }
}
