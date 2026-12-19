package com.haji2027.feature.guide.doa.user

import com.haji2027.core.database.repository.UserWukufPrayerRepository
import com.haji2027.core.model.UserWukufPrayer
import com.haji2027.feature.guide.doa.TextSizeScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UserWukufPrayerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var fakeRepository: FakeUserWukufPrayerRepository
    private lateinit var viewModel: UserWukufPrayerViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeUserWukufPrayerRepository()
        viewModel = UserWukufPrayerViewModel(fakeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads prayers from repository with default values`() = testScope.runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.loopCount)
        assertEquals(TextSizeScale.NORMAL, state.textSizeScale)
        assertTrue(state.prayers.isEmpty())
    }

    @Test
    fun `addPrayer delegates to repository and updates uiState`() = testScope.runTest {
        advanceUntilIdle()

        viewModel.addPrayer(
            title = "Doa Ampunan",
            content = "Rabbighfir lii wa liwaalidayya..."
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.prayers.size)
        assertEquals("Doa Ampunan", state.prayers[0].title)
        assertEquals("Rabbighfir lii wa liwaalidayya...", state.prayers[0].content)
    }

    @Test
    fun `updatePrayer modifies existing prayer`() = testScope.runTest {
        advanceUntilIdle()
        viewModel.addPrayer("Doa Awal", "Konten Awal")
        advanceUntilIdle()

        val existing = viewModel.uiState.value.prayers.first()
        val updated = existing.copy(title = "Doa Terupdate", content = "Konten Terupdate")
        viewModel.updatePrayer(updated)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.prayers.size)
        assertEquals("Doa Terupdate", state.prayers[0].title)
        assertEquals("Konten Terupdate", state.prayers[0].content)
    }

    @Test
    fun `deletePrayer removes prayer from list`() = testScope.runTest {
        advanceUntilIdle()
        viewModel.addPrayer("Doa 1", "Konten 1")
        advanceUntilIdle()

        val prayerId = viewModel.uiState.value.prayers.first().id
        viewModel.deletePrayer(prayerId)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.prayers.isEmpty())
    }

    @Test
    fun `moveUp and moveDown reorders prayers correctly`() = testScope.runTest {
        advanceUntilIdle()
        viewModel.addPrayer("Doa 1", "Konten 1")
        advanceUntilIdle()
        viewModel.addPrayer("Doa 2", "Konten 2")
        advanceUntilIdle()

        val prayer2Id = viewModel.uiState.value.prayers[1].id
        viewModel.moveUp(prayer2Id)
        advanceUntilIdle()

        assertEquals("Doa 2", viewModel.uiState.value.prayers[0].title)
        assertEquals("Doa 1", viewModel.uiState.value.prayers[1].title)

        val prayer1Id = viewModel.uiState.value.prayers[1].id
        viewModel.moveDown(viewModel.uiState.value.prayers[0].id)
        advanceUntilIdle()

        assertEquals("Doa 1", viewModel.uiState.value.prayers[0].title)
        assertEquals("Doa 2", viewModel.uiState.value.prayers[1].title)
    }

    @Test
    fun `loadSunnahRecommendations populates prayers from sunnah template`() = testScope.runTest {
        advanceUntilIdle()
        viewModel.loadSunnahRecommendations()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.prayers.isEmpty())
        assertTrue(state.prayers.any { it.title.contains("Tahlil") })
    }

    @Test
    fun `incrementLoopCount and resetLoopCount modify loopCount properly`() = testScope.runTest {
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.loopCount)

        viewModel.incrementLoopCount()
        assertEquals(1, viewModel.uiState.value.loopCount)

        viewModel.incrementLoopCount()
        assertEquals(2, viewModel.uiState.value.loopCount)

        viewModel.resetLoopCount()
        assertEquals(0, viewModel.uiState.value.loopCount)
    }

    @Test
    fun `toggleTextSize toggles between NORMAL and LARGE`() = testScope.runTest {
        advanceUntilIdle()
        assertEquals(TextSizeScale.NORMAL, viewModel.uiState.value.textSizeScale)

        viewModel.toggleTextSize()
        assertEquals(TextSizeScale.LARGE, viewModel.uiState.value.textSizeScale)

        viewModel.toggleTextSize()
        assertEquals(TextSizeScale.NORMAL, viewModel.uiState.value.textSizeScale)
    }

    private class FakeUserWukufPrayerRepository : UserWukufPrayerRepository {
        private val prayersFlow = MutableStateFlow<List<UserWukufPrayer>>(emptyList())
        private var idCounter = 1L

        override fun observePrayers(): Flow<List<UserWukufPrayer>> = prayersFlow

        override suspend fun getPrayers(): List<UserWukufPrayer> = prayersFlow.value

        override suspend fun addPrayer(title: String, content: String): Long {
            val current = prayersFlow.value
            val nextSortOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val newId = idCounter++
            val item = UserWukufPrayer(
                id = newId,
                title = title,
                content = content,
                sortOrder = nextSortOrder
            )
            prayersFlow.value = current + item
            return newId
        }

        override suspend fun updatePrayer(prayer: UserWukufPrayer) {
            prayersFlow.value = prayersFlow.value.map {
                if (it.id == prayer.id) prayer else it
            }
        }

        override suspend fun deletePrayer(id: Long) {
            val remaining = prayersFlow.value.filter { it.id != id }
            prayersFlow.value = remaining.mapIndexed { index, item ->
                item.copy(sortOrder = index)
            }
        }

        override suspend fun movePrayerUp(id: Long) {
            val list = prayersFlow.value.toMutableList()
            val index = list.indexOfFirst { it.id == id }
            if (index > 0) {
                val item = list.removeAt(index)
                list.add(index - 1, item)
                prayersFlow.value = list.mapIndexed { idx, it -> it.copy(sortOrder = idx) }
            }
        }

        override suspend fun movePrayerDown(id: Long) {
            val list = prayersFlow.value.toMutableList()
            val index = list.indexOfFirst { it.id == id }
            if (index in 0 until list.lastIndex) {
                val item = list.removeAt(index)
                list.add(index + 1, item)
                prayersFlow.value = list.mapIndexed { idx, it -> it.copy(sortOrder = idx) }
            }
        }

        override suspend fun loadSunnahRecommendations() {
            val current = prayersFlow.value
            val sunnah = listOf(
                UserWukufPrayer(
                    id = idCounter++,
                    title = "Tahlil Arafah",
                    content = "Laa ilaaha illallaah wahdahu laa syariikalah...",
                    sortOrder = current.size
                )
            )
            prayersFlow.value = current + sunnah
        }
    }
}
