package com.haji2027.feature.tracking.ui

import android.content.Context
import com.haji2027.core.model.UserLocation
import com.haji2027.core.network.api.TrackingApiClient
import com.haji2027.core.network.auth.AuthManager
import com.haji2027.core.network.auth.AuthState
import com.haji2027.core.network.auth.AuthUser
import com.haji2027.core.network.dto.ClaimTokenRequest
import com.haji2027.core.network.dto.ClaimTokenResponse
import com.haji2027.core.network.dto.GenerateTokenRequest
import com.haji2027.core.network.dto.GenerateTokenResponse
import com.haji2027.core.network.dto.LocationPointDto
import com.haji2027.core.network.dto.PurgeUserDataResponse
import com.haji2027.core.network.dto.RevokeAccessRequest
import com.haji2027.core.network.dto.RevokeAccessResponse
import com.haji2027.feature.tracking.domain.ReverseGeocoder
import com.haji2027.feature.tracking.service.TrackingController
import com.haji2027.feature.tracking.service.TrackingServiceStatus
import com.haji2027.feature.tracking.sync.SyncManager
import com.haji2027.feature.tracking.sync.SyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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

import kotlinx.coroutines.test.TestDispatcher

@OptIn(ExperimentalCoroutinesApi::class)
class TrackingViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var testScope: TestScope

    private lateinit var fakeApiClient: FakeTrackingApiClient
    private lateinit var fakeAuthManager: FakeAuthManager
    private lateinit var fakeController: FakeTrackingController
    private lateinit var fakeSyncManager: FakeSyncManager
    private lateinit var viewModel: TrackingViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        testScope = TestScope(testDispatcher)
        Dispatchers.setMain(testDispatcher)

        fakeApiClient = FakeTrackingApiClient()
        fakeAuthManager = FakeAuthManager()
        fakeController = FakeTrackingController()
        fakeSyncManager = FakeSyncManager()

        viewModel = TrackingViewModel(
            apiClient = fakeApiClient,
            authManager = fakeAuthManager,
            trackingController = fakeController,
            syncManager = fakeSyncManager,
            ioDispatcher = testDispatcher,
            tickerDelayMs = 1000L,
            initialTrackers = listOf(
                TrackerConsentItem(
                    trackerUserId = "tracker_fatimah_01",
                    label = "Fatimah (Anak Perempuan)",
                    connectedSinceFormatted = "18 Mei 2027",
                    isActive = true
                ),
                TrackerConsentItem(
                    trackerUserId = "tracker_dahlan_02",
                    label = "H. Ahmad Dahlan (Suami)",
                    connectedSinceFormatted = "19 Mei 2027",
                    isActive = true
                )
            ),
            initialPersons = listOf(
                TrackedPersonItem(
                    targetUserId = "target_ayah_01",
                    name = "H. Sulaiman",
                    relationship = "Ayah",
                    latitude = 21.422487,
                    longitude = 39.826206,
                    locationName = "Sekitar Masjidil Haram, Makkah",
                    distanceMeters = 320f,
                    accuracyMeters = 4.5f
                )
            )
        )
    }

    @After
    fun tearDown() {
        viewModel.stopCompassRefresh()
        Dispatchers.resetMain()
    }

    @Test
    fun `testInitialStateAndAuthentication`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(TrackingTab.MAIN, state.currentTab)
        assertEquals(2, state.activeTrackers.size)
        assertFalse(state.isServiceRunning)
        assertEquals("user_test_123", state.currentUserId)
        assertTrue(state.shareQrState is ShareQrState.Idle)
        assertTrue(state.claimQrState is ClaimQrState.Idle)
    }

    @Test
    fun `testServiceStatusFlowUpdatesUiState`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        fakeController.updateStatus(TrackingServiceStatus(isRunning = true))
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isServiceRunning)

        fakeController.updateStatus(TrackingServiceStatus(isRunning = false))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isServiceRunning)
    }

    @Test
    fun `testGenerateNewQrTokenSuccessAndCountdownExpiry`() = testScope.runTest {
        testDispatcher.scheduler.runCurrent()

        viewModel.generateNewQrToken()
        testDispatcher.scheduler.runCurrent()

        val readyState = viewModel.uiState.value.shareQrState
        assertTrue(readyState is ShareQrState.Ready)
        val ready = readyState as ShareQrState.Ready
        assertEquals("tok_abc_123", ready.tokenId)
        assertEquals(300, ready.remainingSeconds)
        assertEquals("hajj2027://pair?t=tok_abc_123&u=user_test_123", ready.qrPayload)

        // Majukan waktu 1 detik
        testDispatcher.scheduler.advanceTimeBy(1000L)
        testDispatcher.scheduler.runCurrent()

        val stateAfter1Sec = viewModel.uiState.value.shareQrState as ShareQrState.Ready
        assertEquals(299, stateAfter1Sec.remainingSeconds)

        // Majukan waktu sisa 299 detik sehingga total 300 detik
        testDispatcher.scheduler.advanceTimeBy(300_000L)
        testDispatcher.scheduler.runCurrent()

        assertTrue(viewModel.uiState.value.shareQrState is ShareQrState.Expired)
    }

    @Test
    fun `testGenerateNewQrTokenFailureSetsErrorState`() = testScope.runTest {
        fakeApiClient.shouldFailGenerate = true
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.generateNewQrToken()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value.shareQrState
        assertTrue(state is ShareQrState.Error)
        assertEquals("Koneksi gagal ke server", (state as ShareQrState.Error).message)
    }

    @Test
    fun `testClaimScannedQrSuccess`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val qrUrl = "hajj2027://pair?t=tok_xyz_999&u=user_ayah_777"
        viewModel.claimScannedQr(qrUrl, "Istri Tercinta")
        testDispatcher.scheduler.advanceUntilIdle()

        val claimState = viewModel.uiState.value.claimQrState
        assertTrue(claimState is ClaimQrState.Success)
        val success = claimState as ClaimQrState.Success
        assertEquals("rel_999", success.relationId)
        assertEquals("user_ayah_777", success.targetUserId)
        assertEquals("tok_xyz_999", fakeApiClient.lastClaimRequest?.tokenId)
        assertEquals("Istri Tercinta", fakeApiClient.lastClaimRequest?.trackerLabel)
    }

    @Test
    fun `testClaimScannedQrBlankLabelRejectedWithoutApiCall`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val qrUrl = "hajj2027://pair?t=tok_xyz_999&u=user_ayah_777"
        viewModel.claimScannedQr(qrUrl, "   ")
        testDispatcher.scheduler.advanceUntilIdle()

        val claimState = viewModel.uiState.value.claimQrState
        assertTrue(claimState is ClaimQrState.Error)
        assertEquals("Label hubungan keluarga tidak boleh kosong", (claimState as ClaimQrState.Error).message)
        assertNull(fakeApiClient.lastClaimRequest)
    }

    @Test
    fun `testClaimScannedQrInvalidQrPayloadFormatRejected`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.claimScannedQr("https://google.com", "Anak")
        testDispatcher.scheduler.advanceUntilIdle()

        val claimState = viewModel.uiState.value.claimQrState
        assertTrue(claimState is ClaimQrState.Error)
        assertTrue((claimState as ClaimQrState.Error).message.contains("Format QR tidak valid"))
        assertNull(fakeApiClient.lastClaimRequest)
    }

    @Test
    fun `testClaimScannedQrApiFailure`() = testScope.runTest {
        fakeApiClient.shouldFailClaim = true
        testDispatcher.scheduler.advanceUntilIdle()

        val qrUrl = "hajj2027://pair?t=tok_xyz_999&u=user_ayah_777"
        viewModel.claimScannedQr(qrUrl, "Anak Pertama")
        testDispatcher.scheduler.advanceUntilIdle()

        val claimState = viewModel.uiState.value.claimQrState
        assertTrue(claimState is ClaimQrState.Error)
        assertEquals("Token pairing tidak valid atau telah kedaluwarsa", (claimState as ClaimQrState.Error).message)
    }

    @Test
    fun `testRevokeConsentSuccessRemovesTracker`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.activeTrackers.size)

        viewModel.revokeConsent("tracker_fatimah_01")
        testDispatcher.scheduler.advanceUntilIdle()

        val updated = viewModel.uiState.value.activeTrackers
        assertEquals(1, updated.size)
        assertEquals("tracker_dahlan_02", updated[0].trackerUserId)
        assertEquals("Izin pelacakan berhasil dicabut.", viewModel.uiState.value.userFeedbackMessage)
    }

    @Test
    fun `testRevokeConsentFailurePreservesTrackerAndShowsError`() = testScope.runTest {
        fakeApiClient.shouldFailRevoke = true
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.revokeConsent("tracker_fatimah_01")
        testDispatcher.scheduler.advanceUntilIdle()

        val updated = viewModel.uiState.value.activeTrackers
        assertEquals(2, updated.size)
        assertTrue(viewModel.uiState.value.userFeedbackMessage?.contains("Gagal mencabut izin") == true)
    }

    @Test
    fun `testStartAndStopTrackingService`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.startTrackingService()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("user_test_123", fakeController.lastStartedUserId)
        assertTrue(fakeSyncManager.isListening)

        viewModel.stopAllTracking()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(fakeController.isStopCalled)
        assertFalse(fakeSyncManager.isListening)
    }

    @Test
    fun `testNavigationTransitionsAndBack`() = testScope.runTest {
        testDispatcher.scheduler.runCurrent()

        viewModel.navigateTo(TrackingTab.SHARE_QR)
        testDispatcher.scheduler.runCurrent()

        assertEquals(TrackingTab.SHARE_QR, viewModel.uiState.value.currentTab)
        assertTrue(viewModel.uiState.value.shareQrState is ShareQrState.Ready)

        viewModel.navigateBack()
        testDispatcher.scheduler.runCurrent()

        assertEquals(TrackingTab.MAIN, viewModel.uiState.value.currentTab)

        viewModel.navigateTo(TrackingTab.SCAN_QR)
        assertEquals(TrackingTab.SCAN_QR, viewModel.uiState.value.currentTab)

        viewModel.navigateTo(TrackingTab.CONSENT_LIST)
        assertEquals(TrackingTab.CONSENT_LIST, viewModel.uiState.value.currentTab)
    }

    @Test
    fun `testResetClaimStateAndClearFeedbackMessage`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.claimScannedQr("invalid_qr", "Anak")
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.claimQrState is ClaimQrState.Error)

        viewModel.resetClaimState()
        assertTrue(viewModel.uiState.value.claimQrState is ClaimQrState.Idle)

        viewModel.stopAllTracking()
        assertNotNull(viewModel.uiState.value.userFeedbackMessage)

        viewModel.clearFeedbackMessage()
        assertNull(viewModel.uiState.value.userFeedbackMessage)
    }

    @Test
    fun `testNavigateToTrackedFamilyTab`() = testScope.runTest {
        viewModel.navigateTo(TrackingTab.TRACKED_FAMILY)
        assertEquals(TrackingTab.TRACKED_FAMILY, viewModel.uiState.value.currentTab)
    }

    @Test
    fun `testReverseGeocoderUpdatesTrackedLocationName`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        val persons = viewModel.uiState.value.trackedPersons
        assertTrue(persons.isNotEmpty())
        assertEquals("Lokasi Uji: 21.422487, 39.826206", persons[0].locationName)
    }

    @Test
    fun `testRefreshTrackedPersonAddressUpdatesLastUpdatedEpochMs`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        val personBefore = viewModel.uiState.value.trackedPersons.first()
        val oldTimestamp = personBefore.lastUpdatedEpochMs

        viewModel.refreshTrackedPersonAddress(personBefore.targetUserId)
        testDispatcher.scheduler.advanceUntilIdle()

        val personAfter = viewModel.uiState.value.trackedPersons.first()
        assertTrue("Timestamp update should be >= oldTimestamp", personAfter.lastUpdatedEpochMs >= oldTimestamp)
    }

    @Test
    fun `testClaimScannedQrWithoutCoordinatesWaitsForGpsSignal`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        val initialCount = viewModel.uiState.value.trackedPersons.size
        viewModel.claimScannedQr("hajj2027://pair?t=tok_xyz&u=target_new_99", "Adik Kandung")
        testDispatcher.scheduler.advanceUntilIdle()

        val updatedPersons = viewModel.uiState.value.trackedPersons
        assertEquals(initialCount + 1, updatedPersons.size)
        val added = updatedPersons.find { it.targetUserId == "user_ayah_777" }
        assertNotNull(added)
        assertEquals("Adik Kandung", added?.name)
        assertEquals(0.0, added?.latitude ?: 0.0, 0.0001)
        assertEquals(0.0, added?.longitude ?: 0.0, 0.0001)
        assertEquals("Menunggu sinyal GPS...", added?.locationName)
    }

    @Test
    fun `testClaimScannedQrWithServerLocationFetchesAndGeocodes`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        fakeApiClient.mockTrackedLocation = UserLocation(
            userId = "user_ayah_777",
            latitude = 21.422487,
            longitude = 39.826206,
            accuracyMeters = 5.0f,
            updatedAtEpochMs = 1779600000000L
        )
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.claimScannedQr("hajj2027://pair?t=tok_xyz&u=target_new_99", "Adik Kandung")
        testDispatcher.scheduler.advanceUntilIdle()

        val added = viewModel.uiState.value.trackedPersons.find { it.targetUserId == "user_ayah_777" }
        assertNotNull(added)
        assertEquals(21.422487, added?.latitude ?: 0.0, 0.0001)
        assertEquals(39.826206, added?.longitude ?: 0.0, 0.0001)
        assertEquals("Lokasi Uji: 21.422487, 39.826206", added?.locationName)
    }

    @Test
    fun `testRefreshTrackedPersonAddressFetchesRealCoordinatesFromServer`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        val personBefore = viewModel.uiState.value.trackedPersons.first()
        fakeApiClient.mockTrackedLocation = UserLocation(
            userId = personBefore.targetUserId,
            latitude = 21.413333,
            longitude = 39.893333,
            accuracyMeters = 3.0f,
            updatedAtEpochMs = 1779600050000L
        )

        viewModel.refreshTrackedPersonAddress(personBefore.targetUserId)
        testDispatcher.scheduler.advanceUntilIdle()

        val personAfter = viewModel.uiState.value.trackedPersons.first()
        assertEquals(21.413333, personAfter.latitude, 0.0001)
        assertEquals(39.893333, personAfter.longitude, 0.0001)
        assertEquals("Lokasi Uji: 21.413333, 39.893333", personAfter.locationName)
        assertEquals(1779600050000L, personAfter.lastUpdatedEpochMs)
    }

    @Test
    fun `testRefreshTrackedPersonAddressFailurePreservesOriginalTimestamp`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        val personBefore = viewModel.uiState.value.trackedPersons.first()
        val originalTimestamp = personBefore.lastUpdatedEpochMs
        fakeApiClient.shouldFailGetTrackedLocation = true

        viewModel.refreshTrackedPersonAddress(personBefore.targetUserId)
        testDispatcher.scheduler.advanceUntilIdle()

        val personAfter = viewModel.uiState.value.trackedPersons.first()
        assertFalse(personAfter.isGeocoding)
        assertEquals(originalTimestamp, personAfter.lastUpdatedEpochMs)
    }

    @Test
    fun `testDeviceLocationUpdatesDistanceMetersDynamically`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        // Lokasi target: 21.422487, 39.826206
        fakeController.updateStatus(
            TrackingServiceStatus(
                isRunning = true,
                lastLocation = UserLocation(
                    userId = "my_device_user",
                    latitude = 21.423487,
                    longitude = 39.826206,
                    accuracyMeters = 3.0f,
                    updatedAtEpochMs = 1779600010000L
                )
            )
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        assertNotNull(person.distanceMeters)
        assertTrue(person.distanceMeters!! > 100f && person.distanceMeters!! < 130f)
    }

    @Test
    fun `testDeviceLocationUpdatesCoordinatesForSelfOrDemoTarget`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        // Simulasikan klaim target demo (targetUserId dari claim response adalah "user_ayah_777")
        fakeApiClient.mockTrackedLocation = UserLocation(
            userId = "user_ayah_777",
            latitude = 21.422487,
            longitude = 39.826206,
            accuracyMeters = 5f,
            updatedAtEpochMs = 1779600000000L
        )
        viewModel.claimScannedQr("hajj2027://pair?t=tok_demo&u=target_new_99", "Diri Sendiri")
        testDispatcher.scheduler.advanceUntilIdle()

        // Pancarkan GPS baru dari perangkat dengan userId yang cocok dengan target demo
        fakeController.updateStatus(
            TrackingServiceStatus(
                isRunning = true,
                lastLocation = UserLocation(
                    userId = "user_ayah_777",
                    latitude = 21.420000,
                    longitude = 39.820000,
                    accuracyMeters = 2.0f,
                    updatedAtEpochMs = 1779600099000L
                )
            )
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val selfPerson = viewModel.uiState.value.trackedPersons.find { it.targetUserId == "user_ayah_777" }
        assertNotNull(selfPerson)
        assertEquals(21.420000, selfPerson!!.latitude, 0.0001)
        assertEquals(39.820000, selfPerson.longitude, 0.0001)
        assertEquals(1779600099000L, selfPerson.lastUpdatedEpochMs)
        assertEquals(0f, selfPerson.distanceMeters ?: -1f, 0.001f)
        assertEquals("Lokasi Uji: 21.42, 39.82", selfPerson.locationName)
    }

    @Test
    fun `testClaimScannedQrWithTargetGpsCoordinates`() = testScope.runTest {
        val fakeGeocoder = FakeReverseGeocoder()
        viewModel.setReverseGeocoder(fakeGeocoder)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.claimScannedQr("hajj2027://pair?t=tok_xyz&u=target_istri_88&lat=-6.2088&lng=106.8456", "Istri Tercinta")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("target_istri_88", fakeApiClient.lastClaimRequest?.targetUserId)
        val added = viewModel.uiState.value.trackedPersons.find { it.name == "Istri Tercinta" }
        assertNotNull(added)
        assertEquals(-6.2088, added?.latitude ?: 0.0, 0.0001)
        assertEquals(106.8456, added?.longitude ?: 0.0, 0.0001)
        assertEquals("Lokasi Uji: -6.2088, 106.8456", added?.locationName)
    }

    @Test
    fun `testStartTrackingServiceStartsTrackingAndSyncManager`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.startTrackingService(null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("user_test_123", fakeController.lastStartedUserId)
        assertTrue(fakeSyncManager.isListening)
        assertEquals("Layanan pelacakan latar belakang telah aktif.", viewModel.uiState.value.userFeedbackMessage)
    }

    @Test
    fun `testRemoveTrackedPersonRemovesFromList`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val initialPersons = viewModel.uiState.value.trackedPersons
        assertTrue(initialPersons.any { it.targetUserId == "target_ayah_01" })

        viewModel.removeTrackedPerson("target_ayah_01")
        testDispatcher.scheduler.advanceUntilIdle()

        val updated = viewModel.uiState.value.trackedPersons
        assertFalse(updated.any { it.targetUserId == "target_ayah_01" })
        assertEquals("Anggota keluarga berhasil dihapus dari daftar.", viewModel.uiState.value.userFeedbackMessage)
    }

    @Test
    fun `testDefaultTrackingViewModelHasEmptyInitialLists`() = testScope.runTest {
        val cleanVm = TrackingViewModel(
            apiClient = fakeApiClient,
            authManager = fakeAuthManager,
            trackingController = fakeController,
            syncManager = fakeSyncManager,
            ioDispatcher = testDispatcher
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(cleanVm.uiState.value.activeTrackers.isEmpty())
        assertTrue(cleanVm.uiState.value.trackedPersons.isEmpty())
    }

    @Test
    fun `refreshTrackedPersonAddress never sends requestLocationPing`() = testScope.runTest {
        fakeApiClient.pingRequests.clear()
        viewModel.refreshTrackedPersonAddress("target_ayah_01")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(fakeApiClient.pingRequests.isEmpty())
    }

    @Test
    fun `requestTrackedPersonLocation sends requestLocationPing and refreshes position`() = testScope.runTest {
        fakeApiClient.pingRequests.clear()
        fakeApiClient.mockTrackedLocation = UserLocation(
            userId = "target_ayah_01",
            latitude = 21.411111,
            longitude = 39.811111,
            accuracyMeters = 3.0f,
            updatedAtEpochMs = 1779600077777L
        )

        viewModel.requestTrackedPersonLocation("target_ayah_01")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("target_ayah_01"), fakeApiClient.pingRequests)
        val person = viewModel.uiState.value.trackedPersons.first()
        assertEquals(21.411111, person.latitude, 0.0001)
        assertEquals(39.811111, person.longitude, 0.0001)
    }

    @Test
    fun `refreshTrackedLocations uses one batch call and caches for 5 minutes`() = testScope.runTest {
        fakeApiClient.familyPositionsCalls = 0
        fakeApiClient.mockFamilyPositions = mapOf(
            "target_ayah_01" to UserLocation(
                userId = "target_ayah_01",
                latitude = 21.425000,
                longitude = 39.830000,
                accuracyMeters = 2.5f,
                updatedAtEpochMs = 1779600099999L
            )
        )

        viewModel.refreshTrackedLocations()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, fakeApiClient.familyPositionsCalls)

        val updated = viewModel.uiState.value.trackedPersons.first()
        assertEquals(21.425000, updated.latitude, 0.0001)
        assertEquals(39.830000, updated.longitude, 0.0001)

        // Panggilan kedua dalam 5 menit harus dilewati (cache)
        viewModel.refreshTrackedLocations()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, fakeApiClient.familyPositionsCalls)

        // Paksa lewat cache
        viewModel.refreshTrackedLocations(force = true)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, fakeApiClient.familyPositionsCalls)
    }

    @Test
    fun `pingAllTrackedPersons sends requestLocationPing to all tracked persons`() = testScope.runTest {
        fakeApiClient.pingRequests.clear()
        viewModel.pingAllTrackedPersons()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, fakeApiClient.pingRequests.size)
        assertTrue(fakeApiClient.pingRequests.contains("target_ayah_01"))
    }

    @Test
    fun `navigateTo TRACKED_FAMILY refreshes via batch read without ping`() = testScope.runTest {
        fakeApiClient.pingRequests.clear()
        fakeApiClient.familyPositionsCalls = 0
        viewModel.navigateTo(TrackingTab.TRACKED_FAMILY)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(fakeApiClient.pingRequests.isEmpty())
        assertEquals(1, fakeApiClient.familyPositionsCalls)
    }

    @Test
    fun `openFamilyCompass sets FAMILY_COMPASS tab and activeCompassTarget`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        viewModel.openFamilyCompass(person)
        testDispatcher.scheduler.runCurrent()

        val state = viewModel.uiState.value
        assertEquals(TrackingTab.FAMILY_COMPASS, state.currentTab)
        assertEquals(person, state.activeCompassTarget)
        viewModel.stopCompassRefresh()
    }

    @Test
    fun `closeFamilyCompass resets tab to TRACKED_FAMILY and clears activeCompassTarget`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        viewModel.openFamilyCompass(person)
        testDispatcher.scheduler.runCurrent()

        assertEquals(TrackingTab.FAMILY_COMPASS, viewModel.uiState.value.currentTab)
        assertNotNull(viewModel.uiState.value.activeCompassTarget)

        viewModel.closeFamilyCompass()
        testDispatcher.scheduler.runCurrent()

        val state = viewModel.uiState.value
        assertEquals(TrackingTab.TRACKED_FAMILY, state.currentTab)
        assertNull(state.activeCompassTarget)
        viewModel.stopCompassRefresh()
    }

    @Test
    fun `navigateBack closes family compass when currently in FAMILY_COMPASS`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        viewModel.openFamilyCompass(person)
        testDispatcher.scheduler.runCurrent()

        assertEquals(TrackingTab.FAMILY_COMPASS, viewModel.uiState.value.currentTab)

        viewModel.navigateBack()
        testDispatcher.scheduler.runCurrent()

        val state = viewModel.uiState.value
        assertEquals(TrackingTab.TRACKED_FAMILY, state.currentTab)
        assertNull(state.activeCompassTarget)
        viewModel.stopCompassRefresh()
    }

    @Test
    fun `device location update updates distance of activeCompassTarget`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        viewModel.openFamilyCompass(person)
        viewModel.stopCompassRefresh()
        testDispatcher.scheduler.runCurrent()

        // Perangkat berpindah posisi GPS
        fakeController.updateStatus(
            TrackingServiceStatus(
                isRunning = true,
                lastLocation = UserLocation(
                    userId = "user_device",
                    latitude = 21.423000,
                    longitude = 39.826206,
                    accuracyMeters = 3.0f,
                    updatedAtEpochMs = 1779600010000L
                )
            )
        )
        testDispatcher.scheduler.runCurrent()

        val compassTarget = viewModel.uiState.value.activeCompassTarget
        assertNotNull(compassTarget)
        assertEquals(person.targetUserId, compassTarget!!.targetUserId)
        assertNotNull(compassTarget.distanceMeters)

        val trackedInList = viewModel.uiState.value.trackedPersons.first()
        assertEquals(trackedInList.distanceMeters, compassTarget.distanceMeters)
    }

    @Test
    fun `compass refreshes via batch positions without sending pings`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        fakeApiClient.pingRequests.clear()
        fakeApiClient.familyPositionsCalls = 0
        fakeApiClient.mockFamilyPositions = mapOf(
            person.targetUserId to UserLocation(
                userId = person.targetUserId,
                latitude = 21.425000,
                longitude = 39.830000,
                accuracyMeters = 2.5f,
                updatedAtEpochMs = 1779600099999L
            )
        )

        viewModel.openFamilyCompass(person)
        testDispatcher.scheduler.advanceTimeBy(100L)
        viewModel.stopCompassRefresh()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(fakeApiClient.pingRequests.isEmpty())
        assertTrue(fakeApiClient.familyPositionsCalls >= 1)
        val active = viewModel.uiState.value.activeCompassTarget
        assertNotNull(active)
        assertEquals(21.425000, active!!.latitude, 0.0001)
        assertEquals(39.830000, active.longitude, 0.0001)
        assertEquals(2.5f, active.accuracyMeters, 0.01f)
    }

    @Test
    fun `refreshTrackedPersonAddress updates activeCompassTarget coordinates`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        viewModel.openFamilyCompass(person)
        viewModel.stopCompassRefresh()
        testDispatcher.scheduler.runCurrent()

        fakeApiClient.mockTrackedLocation = UserLocation(
            userId = person.targetUserId,
            latitude = 21.430000,
            longitude = 39.840000,
            accuracyMeters = 3.0f,
            updatedAtEpochMs = 1779600055555L
        )

        viewModel.refreshTrackedPersonAddress(person.targetUserId)
        testDispatcher.scheduler.advanceUntilIdle()

        val active = viewModel.uiState.value.activeCompassTarget
        assertNotNull(active)
        assertEquals(21.430000, active!!.latitude, 0.0001)
        assertEquals(39.840000, active.longitude, 0.0001)
    }

    @Test
    fun `openFamilyCompass starts batch refresh loop and closeFamilyCompass stops it`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val person = viewModel.uiState.value.trackedPersons.first()
        fakeApiClient.pingRequests.clear()
        fakeApiClient.familyPositionsCalls = 0

        viewModel.openFamilyCompass(person)
        testDispatcher.scheduler.advanceTimeBy(100L)

        assertTrue(fakeApiClient.pingRequests.isEmpty())
        assertTrue(fakeApiClient.familyPositionsCalls >= 1)

        viewModel.closeFamilyCompass()
        val callsAfterClose = fakeApiClient.familyPositionsCalls
        testDispatcher.scheduler.advanceTimeBy(30_000L)

        assertEquals(callsAfterClose, fakeApiClient.familyPositionsCalls)
        assertEquals(TrackingTab.TRACKED_FAMILY, viewModel.uiState.value.currentTab)
        assertNull(viewModel.uiState.value.activeCompassTarget)
    }

    @Test
    fun `testObserveActiveTrackersUpdatesUiStateWhenNewRelationReceived`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val mockRelation = com.haji2027.core.model.TrackingRelation(
            relationId = "rel_test_123_tracker_budi",
            targetUid = "user_test_123",
            trackerUid = "tracker_budi_99",
            trackerLabel = "Budi (Anak)",
            status = com.haji2027.core.model.TrackingStatus.ACTIVE,
            pairedAtEpochMs = System.currentTimeMillis()
        )

        fakeApiClient.activeTrackersFlow.emit(listOf(mockRelation))
        testDispatcher.scheduler.advanceUntilIdle()

        val trackers = viewModel.uiState.value.activeTrackers
        assertEquals(1, trackers.size)
        assertEquals("tracker_budi_99", trackers[0].trackerUserId)
        assertEquals("Budi (Anak)", trackers[0].label)
        assertTrue(trackers[0].isActive)
    }

    @Test
    fun `testRefreshActiveTrackersManualUpdatesStateAndShowsFeedback`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        fakeApiClient.mockActiveTrackers = listOf(
            com.haji2027.core.model.TrackingRelation(
                relationId = "rel_manual_1",
                targetUid = "user_test_123",
                trackerUid = "tracker_siti_77",
                trackerLabel = "Siti (Istri)",
                status = com.haji2027.core.model.TrackingStatus.ACTIVE,
                pairedAtEpochMs = 1779600000000L
            )
        )

        viewModel.refreshActiveTrackers()
        testDispatcher.scheduler.advanceUntilIdle()

        val trackers = viewModel.uiState.value.activeTrackers
        assertEquals(1, trackers.size)
        assertEquals("tracker_siti_77", trackers[0].trackerUserId)
        assertEquals("Siti (Istri)", trackers[0].label)
        assertEquals("Daftar pemantau berhasil diperbarui.", viewModel.uiState.value.userFeedbackMessage)
    }

    @Test
    fun `testNavigateToConsentListTriggersRefreshActiveTrackers`() = testScope.runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        fakeApiClient.mockActiveTrackers = listOf(
            com.haji2027.core.model.TrackingRelation(
                relationId = "rel_consent_tab",
                targetUid = "user_test_123",
                trackerUid = "tracker_ahmad_88",
                trackerLabel = "Ahmad (Adik)",
                status = com.haji2027.core.model.TrackingStatus.ACTIVE,
                pairedAtEpochMs = 1779600000000L
            )
        )

        viewModel.navigateTo(TrackingTab.CONSENT_LIST)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(TrackingTab.CONSENT_LIST, viewModel.uiState.value.currentTab)
        val trackers = viewModel.uiState.value.activeTrackers
        assertEquals(1, trackers.size)
        assertEquals("tracker_ahmad_88", trackers[0].trackerUserId)
    }
}

// -------------------------------------------------------------
// FAKES & STUBS UNTUK PENGUJIAN UNIT
// -------------------------------------------------------------

private class FakeReverseGeocoder : ReverseGeocoder {
    override suspend fun resolveLocationName(latitude: Double, longitude: Double): String {
        return "Lokasi Uji: $latitude, $longitude"
    }
}

private class FakeTrackingApiClient : TrackingApiClient {
    var shouldFailGenerate = false
    var shouldFailClaim = false
    var shouldFailRevoke = false
    var shouldFailGetTrackedLocation = false
    var mockTrackedLocation: UserLocation? = null

    var lastClaimRequest: ClaimTokenRequest? = null
    var lastRevokeRequest: RevokeAccessRequest? = null

    override suspend fun generatePairingToken(request: GenerateTokenRequest): Result<GenerateTokenResponse> {
        return if (shouldFailGenerate) {
            Result.failure(RuntimeException("Koneksi gagal ke server"))
        } else {
            Result.success(
                GenerateTokenResponse(
                    status = "success",
                    tokenId = "tok_abc_123",
                    qrPayload = "hajj2027://pair?t=tok_abc_123&u=user_test_123",
                    expiresAtEpochMs = System.currentTimeMillis() + 300_000L,
                    validitySeconds = 300
                )
            )
        }
    }

    override suspend fun claimPairingToken(request: ClaimTokenRequest): Result<ClaimTokenResponse> {
        lastClaimRequest = request
        return if (shouldFailClaim) {
            Result.failure(RuntimeException("Token pairing tidak valid atau telah kedaluwarsa"))
        } else {
            Result.success(
                ClaimTokenResponse(
                    status = "success",
                    relationId = "rel_999",
                    targetUserId = "user_ayah_777",
                    pairedAtEpochMs = System.currentTimeMillis(),
                    message = "Hubungan pelacakan berhasil diaktifkan"
                )
            )
        }
    }

    override suspend fun revokeTrackingAccess(request: RevokeAccessRequest): Result<RevokeAccessResponse> {
        lastRevokeRequest = request
        return if (shouldFailRevoke) {
            Result.failure(RuntimeException("Gagal menghapus relasi izin pelacakan"))
        } else {
            Result.success(
                RevokeAccessResponse(
                    status = "success",
                    revokedTrackerUserId = request.trackerUserId,
                    timestampMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun purgeUserData(): Result<PurgeUserDataResponse> {
        return Result.success(PurgeUserDataResponse("success", "user_test_123", "Data purged"))
    }

    override suspend fun syncLocations(locations: List<LocationPointDto>): Result<Unit> {
        return Result.success(Unit)
    }

    val pingRequests = mutableListOf<String>()
    var familyPositionsCalls = 0
    var mockFamilyPositions: Map<String, UserLocation> = emptyMap()
    val activeTrackersFlow = MutableSharedFlow<List<com.haji2027.core.model.TrackingRelation>>()
    var mockActiveTrackers: List<com.haji2027.core.model.TrackingRelation> = emptyList()

    override fun observeActiveTrackers(targetUserId: String): Flow<List<com.haji2027.core.model.TrackingRelation>> = activeTrackersFlow
    override suspend fun getActiveTrackers(targetUserId: String): Result<List<com.haji2027.core.model.TrackingRelation>> = Result.success(mockActiveTrackers)

    override suspend fun getFamilyPositions(targetUserIds: List<String>): Result<Map<String, UserLocation>> {
        familyPositionsCalls++
        return Result.success(mockFamilyPositions)
    }

    override suspend fun requestLocationPing(targetUserId: String): Result<Unit> {
        pingRequests.add(targetUserId)
        return Result.success(Unit)
    }

    override suspend fun getTrackedLocation(targetUserId: String): Result<UserLocation> {
        if (shouldFailGetTrackedLocation) {
            return Result.failure(RuntimeException("Gagal mengambil lokasi target dari server"))
        }
        val loc = mockTrackedLocation
        return if (loc != null) {
            Result.success(loc)
        } else {
            Result.failure(RuntimeException("Lokasi belum tersedia"))
        }
    }
}

private class FakeAuthManager : AuthManager {
    private val testUser = AuthUser(uid = "user_test_123", isAnonymous = true)
    private val _authState = MutableStateFlow<AuthState>(AuthState.Authenticated(testUser))
    override val authState: StateFlow<AuthState> = _authState

    override suspend fun ensureAuthenticated(): Result<AuthUser> = Result.success(testUser)
    override suspend fun signInAnonymously(): Result<AuthUser> = Result.success(testUser)
    override suspend fun getCurrentUserId(): String? = testUser.uid
    override suspend fun getIdToken(forceRefresh: Boolean): Result<String> = Result.success("mock_bearer_token")
    override suspend fun signOut() { _authState.value = AuthState.Unauthenticated }
    override suspend fun deleteAccount(): Result<Unit> = Result.success(Unit)
}

private class FakeTrackingController : TrackingController {
    private val _status = MutableStateFlow(TrackingServiceStatus())
    override val status: StateFlow<TrackingServiceStatus> = _status

    var lastStartedUserId: String? = null
    var isStopCalled: Boolean = false

    fun updateStatus(newStatus: TrackingServiceStatus) {
        _status.value = newStatus
    }

    override fun startTracking(context: Context?, userId: String) {
        lastStartedUserId = userId
        _status.value = _status.value.copy(isRunning = true)
    }

    override fun stopTracking(context: Context?) {
        isStopCalled = true
        _status.value = _status.value.copy(isRunning = false)
    }
}

private class FakeSyncManager : SyncManager {
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    override val syncState: StateFlow<SyncState> = _syncState

    var isListening: Boolean = false

    override suspend fun enqueueLocation(location: UserLocation): Long = 1L
    override suspend fun syncPendingLocations(): Result<Int> = Result.success(0)

    override fun startListeningToTrackingService() {
        isListening = true
    }

    override fun stopListeningToTrackingService() {
        isListening = false
    }
}
