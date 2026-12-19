package com.haji2027.feature.guide.emergency

import com.haji2027.core.model.EmergencyCategory
import com.haji2027.core.model.EmergencyContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmergencyContactsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var fakeRepository: FakeEmergencyContactsRepository
    private lateinit var viewModel: EmergencyContactsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeEmergencyContactsRepository()
        viewModel = EmergencyContactsViewModel(fakeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads official and kloter contacts`() = testScope.runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(5, state.officialContacts.size)
        assertEquals(6, state.kloterContacts.size)
        assertNull(state.editingContact)
        assertNull(state.feedbackMessage)
    }

    @Test
    fun `startEditingContact and dismissEditContact updates state`() = testScope.runTest {
        advanceUntilIdle()

        val contact = viewModel.uiState.value.kloterContacts.first()
        viewModel.startEditingContact(contact)
        assertEquals(contact, viewModel.uiState.value.editingContact)

        viewModel.dismissEditContact()
        assertNull(viewModel.uiState.value.editingContact)
    }

    @Test
    fun `saveContactEdit persists data and sets feedback message`() = testScope.runTest {
        advanceUntilIdle()

        viewModel.saveContactEdit(
            id = "kloter_tphi",
            name = "H. Yusuf",
            phoneNumber = "+6281299998888",
            notes = "Ketua Kloter 10"
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.editingContact)
        assertEquals("Kontak berhasil disimpan.", state.feedbackMessage)

        val updated = state.kloterContacts.find { it.id == "kloter_tphi" }
        assertNotNull(updated)
        assertEquals("H. Yusuf", updated?.name)
        assertEquals("+6281299998888", updated?.phoneNumber)
    }

    @Test
    fun `profile editing updates jemaah profile`() = testScope.runTest {
        advanceUntilIdle()

        viewModel.startEditingProfile()
        assertTrue(viewModel.uiState.value.isEditingProfile)

        viewModel.saveProfile("Hj. Siti Aminah", "Maktab 50 Sektor 2")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isEditingProfile)
        assertEquals("Hj. Siti Aminah", state.jemaahName)
        assertEquals("Maktab 50 Sektor 2", state.maktabNo)
        assertEquals("Data jemaah berhasil disimpan.", state.feedbackMessage)
    }

    @Test
    fun `resetToDefault calls repository and notifies user`() = testScope.runTest {
        advanceUntilIdle()

        viewModel.resetToDefault()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Kontak darurat diatur ulang ke nomor bawaan.", state.feedbackMessage)
    }

    @Test
    fun `clearFeedbackMessage clears message`() = testScope.runTest {
        advanceUntilIdle()

        viewModel.resetToDefault()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.feedbackMessage)

        viewModel.clearFeedbackMessage()
        assertNull(viewModel.uiState.value.feedbackMessage)
    }
}

private class FakeEmergencyContactsRepository : EmergencyContactsRepository {
    private val contactsFlow = MutableStateFlow(DefaultEmergencyContactsRepository.DEFAULT_EMERGENCY_CONTACTS)
    private val profileFlow = MutableStateFlow(JemaahProfile())

    override fun getContacts() = contactsFlow
    override fun getJemaahProfile() = profileFlow

    override suspend fun saveContact(contact: EmergencyContact) {
        val list = contactsFlow.value.toMutableList()
        val index = list.indexOfFirst { it.id == contact.id }
        if (index != -1) list[index] = contact else list.add(contact)
        contactsFlow.value = list
    }

    override suspend fun updateContact(id: String, name: String, phoneNumber: String, notes: String) {
        contactsFlow.value = contactsFlow.value.map {
            if (it.id == id) it.copy(name = name, phoneNumber = phoneNumber, notes = notes) else it
        }
    }

    override suspend fun saveJemaahProfile(name: String, maktabNo: String) {
        profileFlow.value = JemaahProfile(name = name, maktabNo = maktabNo)
    }

    override suspend fun resetToDefault() {
        contactsFlow.value = DefaultEmergencyContactsRepository.DEFAULT_EMERGENCY_CONTACTS
    }

    override suspend fun clearAllUserData() {
        contactsFlow.value = DefaultEmergencyContactsRepository.DEFAULT_EMERGENCY_CONTACTS
        profileFlow.value = JemaahProfile()
    }
}
