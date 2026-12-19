package com.haji2027.feature.guide.doa

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DoaCatalogViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var repository: AssetDoaCatalogRepository
    private lateinit var viewModel: DoaCatalogViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val assetFile = File("../../app/src/main/assets/doa_hajj_umrah.json")
            .takeIf { it.exists() }
            ?: File("app/src/main/assets/doa_hajj_umrah.json")

        repository = AssetDoaCatalogRepository {
            assetFile.readText()
        }

        viewModel = DoaCatalogViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads all doas with default normal font and no expanded item`() = testScope.runTest {
        val state = viewModel.uiState.value

        assertEquals("", state.searchQuery)
        assertEquals("Semua", state.selectedCategory)
        assertEquals(TextSizeScale.NORMAL, state.textSizeScale)
        assertNull(state.expandedDoaId)
        assertFalse(state.doaList.isEmpty())
        assertTrue(state.doaList.size >= 20)
    }

    @Test
    fun `onSearchQueryChange updates query and filters doa list accurately`() = testScope.runTest {
        viewModel.onSearchQueryChange("Arafah")

        val state = viewModel.uiState.value
        assertEquals("Arafah", state.searchQuery)
        assertFalse(state.doaList.isEmpty())
        assertTrue(state.doaList.any { it.id == "doa_arafah" })

        // Pencarian teks transliterasi latin
        viewModel.onSearchQueryChange("labbaika")
        val stateLatin = viewModel.uiState.value
        assertFalse(stateLatin.doaList.isEmpty())
        assertTrue(stateLatin.doaList.any { it.id == "doa_talbiyah" })
    }

    @Test
    fun `onCategorySelect updates category and filters doa list`() = testScope.runTest {
        viewModel.onCategorySelect("Thawaf & Sa'i")

        val state = viewModel.uiState.value
        assertEquals("Thawaf & Sa'i", state.selectedCategory)
        assertFalse(state.doaList.isEmpty())
        assertTrue(state.doaList.all { it.category == "Thawaf" || it.category == "Sa'i" })

        // Kembalikan ke Semua
        viewModel.onCategorySelect("Semua")
        val stateAll = viewModel.uiState.value
        assertEquals("Semua", stateAll.selectedCategory)
        assertEquals(repository.getDoaList().size, stateAll.doaList.size)
    }

    @Test
    fun `toggleTextSize switches between normal and large elderly font`() = testScope.runTest {
        assertEquals(TextSizeScale.NORMAL, viewModel.uiState.value.textSizeScale)

        viewModel.toggleTextSize()
        assertEquals(TextSizeScale.LARGE, viewModel.uiState.value.textSizeScale)

        viewModel.toggleTextSize()
        assertEquals(TextSizeScale.NORMAL, viewModel.uiState.value.textSizeScale)
    }

    @Test
    fun `toggleExpandDoa toggles expansion state for inline reading`() = testScope.runTest {
        assertNull(viewModel.uiState.value.expandedDoaId)

        // Expand satu doa
        viewModel.toggleExpandDoa("doa_talbiyah")
        assertEquals("doa_talbiyah", viewModel.uiState.value.expandedDoaId)

        // Klik doa yang sama -> collapse
        viewModel.toggleExpandDoa("doa_talbiyah")
        assertNull(viewModel.uiState.value.expandedDoaId)

        // Klik doa lain -> berganti doa yang expanded
        viewModel.toggleExpandDoa("doa_arafah")
        assertEquals("doa_arafah", viewModel.uiState.value.expandedDoaId)

        viewModel.toggleExpandDoa("doa_zamzam")
        assertEquals("doa_zamzam", viewModel.uiState.value.expandedDoaId)
    }
}
