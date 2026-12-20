package com.haji2027.core.network.api

import com.haji2027.core.network.auth.AuthManager
import com.haji2027.core.network.auth.AuthState
import com.haji2027.core.network.auth.AuthUser
import com.haji2027.core.network.dto.ApiErrorCode
import com.haji2027.core.network.dto.ApiException
import com.haji2027.core.network.dto.ClaimTokenRequest
import com.haji2027.core.network.dto.GenerateTokenRequest
import com.haji2027.core.network.dto.LocationPointDto
import com.haji2027.core.network.dto.RevokeAccessRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TrackingApiClientTest {

    private lateinit var fakeAuthManager: FakeAuthManager
    private lateinit var fakeFunctionsCaller: FakeFunctionsCaller
    private lateinit var apiClient: DefaultTrackingApiClient

    @Before
    fun setup() {
        fakeAuthManager = FakeAuthManager()
        fakeFunctionsCaller = FakeFunctionsCaller()
        apiClient = DefaultTrackingApiClient(fakeAuthManager, fakeFunctionsCaller)
        DefaultTrackingApiClient.clearLocalCache()
    }

    @Test
    fun `generatePairingToken calls Cloud Functions and returns valid response`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "status" to "SUCCESS",
            "token_id" to "tok_9f8c2e1b4a7d",
            "qr_payload" to "hajj2027://pair?t=tok_9f8c2e1b4a7d&u=usr_ayah_123",
            "expires_at_epoch_ms" to 1779600300000L,
            "validity_seconds" to 300
        )

        val result = apiClient.generatePairingToken(GenerateTokenRequest(1779600000000L))

        assertTrue(result.isSuccess)
        val response = result.getOrThrow()
        assertEquals("tok_9f8c2e1b4a7d", response.tokenId)
        assertEquals(300, response.validitySeconds)
        assertEquals("generatePairingToken", fakeFunctionsCaller.lastCalledFunction)
    }

    @Test
    fun `claimPairingToken calls Cloud Functions and returns relation id`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "status" to "SUCCESS",
            "relation_id" to "rel_usr_ayah_123_usr_fatimah_456",
            "target_user_id" to "usr_ayah_123",
            "paired_at_epoch_ms" to 1779600050000L,
            "message" to "Penyambungan keluarga berhasil. Lokasi mulai dipantau."
        )

        val result = apiClient.claimPairingToken(
            ClaimTokenRequest("tok_9f8c2e1b4a7d", "Fatimah (Anak)")
        )

        assertTrue(result.isSuccess)
        val response = result.getOrThrow()
        assertEquals("rel_usr_ayah_123_usr_fatimah_456", response.relationId)
        assertEquals("usr_ayah_123", response.targetUserId)
        assertEquals("claimPairingToken", fakeFunctionsCaller.lastCalledFunction)
    }

    @Test
    fun `revokeTrackingAccess calls Cloud Functions and returns confirmation`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "status" to "SUCCESS",
            "revoked_tracker_user_id" to "usr_fatimah_456",
            "timestamp_ms" to 1779600100000L
        )

        val result = apiClient.revokeTrackingAccess(RevokeAccessRequest("usr_fatimah_456"))

        assertTrue(result.isSuccess)
        val response = result.getOrThrow()
        assertEquals("usr_fatimah_456", response.revokedTrackerUserId)
        assertEquals("revokeTrackingAccess", fakeFunctionsCaller.lastCalledFunction)
    }

    @Test
    fun `purgeUserData calls Cloud Functions and triggers account deletion`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "status" to "SUCCESS",
            "purged_user_id" to "usr_ayah_123",
            "message" to "Seluruh data Anda telah dihapus secara permanen dari server."
        )

        val result = apiClient.purgeUserData()

        assertTrue(result.isSuccess)
        val response = result.getOrThrow()
        assertEquals("usr_ayah_123", response.purgedUserId)
        assertTrue(fakeAuthManager.isDeleteAccountCalled)
    }

    @Test
    fun `api returns error_code throws ApiException with proper code`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "error_code" to "TOKEN_EXPIRED",
            "message" to "Kode QR telah kedaluwarsa. Silakan minta kerabat menampilkan kode QR baru."
        )

        val result = apiClient.claimPairingToken(
            ClaimTokenRequest("tok_expired", "Anak")
        )

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is ApiException)
        val apiException = exception as ApiException
        assertEquals(ApiErrorCode.TOKEN_EXPIRED, apiException.code)
        assertEquals(410, apiException.httpStatus)
        assertTrue(apiException.message.contains("kedaluwarsa"))
    }

    @Test
    fun `syncLocations sends batch without error`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf("status" to "SUCCESS")

        val result = apiClient.syncLocations(
            listOf(
                LocationPointDto("usr_1", 21.42, 39.82, 5f, 1000L)
            )
        )

        assertTrue(result.isSuccess)
        assertEquals("syncLocations", fakeFunctionsCaller.lastCalledFunction)
    }

    @Test
    fun `getTrackedLocation calls Cloud Functions and returns UserLocation`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "status" to "SUCCESS",
            "target_user_id" to "usr_target_123",
            "latitude" to 21.4225,
            "longitude" to 39.8262,
            "accuracy_meters" to 4.5f,
            "updated_at_epoch_ms" to 1779600000000L
        )

        val result = apiClient.getTrackedLocation("usr_target_123")

        assertTrue(result.isSuccess)
        val loc = result.getOrThrow()
        assertEquals("usr_target_123", loc.userId)
        assertEquals(21.4225, loc.latitude, 0.0001)
        assertEquals(39.8262, loc.longitude, 0.0001)
        assertEquals(4.5f, loc.accuracyMeters, 0.01f)
        assertEquals("getTrackedLocation", fakeFunctionsCaller.lastCalledFunction)
    }

    @Test
    fun `getTrackedLocation throws ApiException when server returns error`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "error_code" to "TRACKING_ACCESS_REVOKED",
            "message" to "Akses pelacakan telah dicabut."
        )

        val result = apiClient.getTrackedLocation("usr_target_123")

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is ApiException)
        assertEquals(ApiErrorCode.TRACKING_ACCESS_REVOKED, (exception as ApiException).code)
    }

    @Test
    fun `claimPairingToken extracts lastLocation if returned by Cloud Functions`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "status" to "SUCCESS",
            "relation_id" to "rel_123",
            "target_user_id" to "usr_ayah_123",
            "paired_at_epoch_ms" to 1779600050000L,
            "message" to "Penyambungan keluarga berhasil.",
            "last_location" to mapOf(
                "latitude" to 21.4225,
                "longitude" to 39.8262,
                "accuracy_meters" to 5.0,
                "updated_at_epoch_ms" to 1779600000000L
            )
        )

        val result = apiClient.claimPairingToken(
            ClaimTokenRequest("tok_123", "Fatimah")
        )

        assertTrue(result.isSuccess)
        val response = result.getOrThrow()
        assertNotNull(response.lastLocation)
        assertEquals(21.4225, response.lastLocation!!.latitude, 0.0001)
        assertEquals(39.8262, response.lastLocation!!.longitude, 0.0001)
    }

    @Test
    fun `syncLocations caches coordinates and getTrackedLocation falls back to local cache when offline`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf("status" to "SUCCESS")

        // 1. Simpan koordinat via syncLocations
        val syncResult = apiClient.syncLocations(
            listOf(
                LocationPointDto(
                    userId = "usr_jemaah_888",
                    latitude = 21.4230,
                    longitude = 39.8260,
                    accuracyMeters = 3.5f,
                    timestampEpochMs = 1779600050000L
                )
            )
        )
        assertTrue(syncResult.isSuccess)

        // 2. Simulasikan kegagalan panggilan Cloud Functions (offline / jaringan terputus)
        fakeFunctionsCaller.shouldFail = true

        val fallbackResult = apiClient.getTrackedLocation("usr_jemaah_888")
        assertTrue(fallbackResult.isSuccess)

        val location = fallbackResult.getOrThrow()
        assertEquals("usr_jemaah_888", location.userId)
        assertEquals(21.4230, location.latitude, 0.0001)
        assertEquals(39.8260, location.longitude, 0.0001)
        assertEquals(3.5f, location.accuracyMeters, 0.01f)
        assertEquals(1779600050000L, location.updatedAtEpochMs)
    }

    @Test
    fun `generatePairingToken falls back to local token generation when Cloud Functions unreachable`() = runBlocking {
        fakeFunctionsCaller.shouldFail = true

        val genResult = apiClient.generatePairingToken(
            GenerateTokenRequest(
                clientTimestampMs = 1779600000000L,
                latitude = 21.4225,
                longitude = 39.8262,
                accuracyMeters = 4.0f
            )
        )
        assertTrue(genResult.isSuccess)
        val response = genResult.getOrThrow()
        assertTrue(response.tokenId.startsWith("tok_"))
        assertTrue(response.qrPayload.contains(response.tokenId))
        assertTrue(response.qrPayload.contains("usr_ayah_123"))
    }

    @Test
    fun `claimPairingToken rejects self-tracking when Cloud Functions unreachable`() = runBlocking {
        fakeFunctionsCaller.shouldFail = true

        val claimResult = apiClient.claimPairingToken(
            ClaimTokenRequest(
                tokenId = "tok_test_123",
                trackerLabel = "Anak",
                targetUserId = "usr_ayah_123" // Sama dengan caller UID di FakeAuthManager
            )
        )
        assertTrue(claimResult.isFailure)
        assertEquals("Tidak dapat melacak perangkat sendiri", claimResult.exceptionOrNull()?.message)
    }

    @Test
    fun `claimPairingToken connects relation using QR target UID when Cloud Functions unreachable`() = runBlocking {
        fakeFunctionsCaller.shouldFail = true

        val claimResult = apiClient.claimPairingToken(
            ClaimTokenRequest(
                tokenId = "tok_test_123",
                trackerLabel = "Anak",
                targetUserId = "usr_target_ibu_456"
            )
        )
        assertTrue(claimResult.isSuccess)
        val response = claimResult.getOrThrow()
        assertEquals("usr_target_ibu_456", response.targetUserId)
        assertEquals("rel_usr_target_ibu_456_usr_ayah_123", response.relationId)
    }

    @Test
    fun `getTrackedLocation does not fall back to other users or own device telemetry`() = runBlocking {
        fakeFunctionsCaller.shouldFail = true

        // Simulasikan perangkat memancarkan koordinat GPS via syncLocations dengan UID pemancar
        apiClient.syncLocations(
            listOf(
                LocationPointDto(
                    userId = "local_device_emitter",
                    latitude = 21.4240,
                    longitude = 39.8270,
                    accuracyMeters = 3.0f,
                    timestampEpochMs = 1779600100000L
                )
            )
        )

        // Target yang dilacak adalah target lain yang belum pernah ada koordinatnya
        val result = apiClient.getTrackedLocation("target_demo_family_member")

        // Memastikan tidak ada data silang (lokasi perangkat sendiri tidak tertukar menjadi target)
        assertTrue(result.isFailure)
    }

    @Test
    fun `getFamilyPositions calls Cloud Functions batch endpoint and maps positions`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf(
            "status" to "SUCCESS",
            "positions" to listOf(
                mapOf(
                    "target_user_id" to "usr_ayah_123",
                    "latitude" to 21.4225,
                    "longitude" to 39.8262,
                    "accuracy_meters" to 4.0,
                    "updated_at_epoch_ms" to 1779600000000L
                )
            )
        )

        val result = apiClient.getFamilyPositions(listOf("usr_ayah_123"))

        assertTrue(result.isSuccess)
        val positions = result.getOrThrow()
        assertEquals("getFamilyPositions", fakeFunctionsCaller.lastCalledFunction)
        assertEquals(listOf("usr_ayah_123"), fakeFunctionsCaller.lastCalledData?.get("target_user_ids"))
        val ayah = positions["usr_ayah_123"]
        assertNotNull(ayah)
        assertEquals(21.4225, ayah?.latitude ?: 0.0, 0.0001)
        assertEquals(39.8262, ayah?.longitude ?: 0.0, 0.0001)
        assertEquals(4.0f, ayah?.accuracyMeters ?: 0f, 0.01f)
    }

    @Test
    fun `getFamilyPositions falls back to local cache when Cloud Functions unreachable`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf("status" to "SUCCESS")
        apiClient.syncLocations(
            listOf(
                LocationPointDto(
                    userId = "usr_ayah_123",
                    latitude = 21.4230,
                    longitude = 39.8260,
                    accuracyMeters = 3.5f,
                    timestampEpochMs = 1779600050000L
                )
            )
        )

        fakeFunctionsCaller.shouldFail = true
        val result = apiClient.getFamilyPositions(listOf("usr_ayah_123"))

        assertTrue(result.isSuccess)
        val cached = result.getOrThrow()["usr_ayah_123"]
        assertNotNull(cached)
        assertEquals(21.4230, cached?.latitude ?: 0.0, 0.0001)
        assertEquals(39.8260, cached?.longitude ?: 0.0, 0.0001)
    }

    @Test
    fun `generatePairingToken fails when unauthenticated`() = runBlocking {
        fakeAuthManager.shouldFailAuth = true

        val genResult = apiClient.generatePairingToken(GenerateTokenRequest(1779600000000L))
        assertTrue(genResult.isFailure)
    }

    @Test
    fun `syncLocations replaces anonymous_target or empty userId with authenticated UID`() = runBlocking {
        fakeFunctionsCaller.mockResponse = mapOf("status" to "SUCCESS")

        val result = apiClient.syncLocations(
            listOf(
                LocationPointDto(
                    userId = "anonymous_target",
                    latitude = 21.4230,
                    longitude = 39.8260,
                    accuracyMeters = 3.5f,
                    timestampEpochMs = 1779600050000L
                ),
                LocationPointDto(
                    userId = "",
                    latitude = 21.4235,
                    longitude = 39.8265,
                    accuracyMeters = 4.0f,
                    timestampEpochMs = 1779600060000L
                )
            )
        )

        assertTrue(result.isSuccess)
        val cachedLoc = DefaultTrackingApiClient.localTelemetryCache["usr_ayah_123"]
        assertNotNull(cachedLoc)
        assertEquals("usr_ayah_123", cachedLoc?.userId)
        assertEquals(21.4235, cachedLoc?.latitude ?: 0.0, 0.0001)

        @Suppress("UNCHECKED_CAST")
        val sentList = fakeFunctionsCaller.lastCalledData?.get("locations") as? List<Map<String, Any?>>
        assertNotNull(sentList)
        assertEquals(2, sentList?.size)
        assertEquals("usr_ayah_123", sentList?.get(0)?.get("user_id"))
        assertEquals("usr_ayah_123", sentList?.get(1)?.get("user_id"))
    }

    @Test
    fun `requestLocationPing returns success gracefully when offline or firestore unavailable`() = runBlocking {
        val result = apiClient.requestLocationPing("usr_target_999")
        assertTrue(result.isSuccess)
    }

    @Test
    fun `getActiveTrackers returns empty list when firestore is null`() = runBlocking {
        val result = apiClient.getActiveTrackers("usr_ayah_123")
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().isEmpty())
    }

    @Test
    fun `getActiveTrackers returns empty list when targetUserId is blank`() = runBlocking {
        val result = apiClient.getActiveTrackers("   ")
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().isEmpty())
    }

    private class FakeAuthManager : AuthManager {
        val user = AuthUser("usr_ayah_123", isAnonymous = true, idToken = "id_token_123")
        private val _authState = MutableStateFlow<AuthState>(AuthState.Authenticated(user))
        override val authState: StateFlow<AuthState> = _authState

        var isDeleteAccountCalled: Boolean = false
        var shouldFailAuth: Boolean = false

        override suspend fun ensureAuthenticated(): Result<AuthUser> =
            if (shouldFailAuth) Result.failure(Exception("Auth offline")) else Result.success(user)
        override suspend fun signInAnonymously(): Result<AuthUser> = Result.success(user)
        override suspend fun getCurrentUserId(): String? = if (shouldFailAuth) null else user.uid
        override suspend fun getIdToken(forceRefresh: Boolean): Result<String> = Result.success(user.idToken ?: "")
        override suspend fun signOut() {
            _authState.value = AuthState.Unauthenticated
        }
        override suspend fun deleteAccount(): Result<Unit> {
            isDeleteAccountCalled = true
            _authState.value = AuthState.Unauthenticated
            return Result.success(Unit)
        }
    }

    private class FakeFunctionsCaller : FunctionsCaller {
        var mockResponse: Map<String, Any?> = emptyMap()
        var lastCalledFunction: String? = null
        var lastCalledData: Map<String, Any?>? = null
        var shouldFail: Boolean = false

        override suspend fun call(functionName: String, data: Map<String, Any?>): Result<Map<String, Any?>> {
            lastCalledFunction = functionName
            lastCalledData = data
            if (shouldFail) {
                return Result.failure(Exception("Cloud Functions unreachable / offline"))
            }
            return Result.success(mockResponse)
        }
    }
}
