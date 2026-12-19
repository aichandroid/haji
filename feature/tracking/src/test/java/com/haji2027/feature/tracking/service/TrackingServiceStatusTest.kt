package com.haji2027.feature.tracking.service

import com.haji2027.core.model.UserLocation
import com.haji2027.feature.tracking.domain.MovementMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingServiceStatusTest {

    @Test
    fun `default TrackingServiceStatus has expected initial values`() {
        val status = TrackingServiceStatus()

        assertFalse(status.isRunning)
        assertEquals(MovementMode.MOVING, status.movementMode)
        assertNull(status.lastLocation)
        assertEquals(0L, status.startedAtEpochMs)
        assertEquals(0L, status.totalUpdatesCount)
    }

    @Test
    fun `TrackingServiceStatus copy updates values accurately`() {
        val loc = UserLocation(
            userId = "usr_ayah_123",
            latitude = 21.4225,
            longitude = 39.8262,
            accuracyMeters = 4.5f,
            updatedAtEpochMs = 1779600000000L
        )

        val status = TrackingServiceStatus().copy(
            isRunning = true,
            movementMode = MovementMode.STATIONARY,
            lastLocation = loc,
            startedAtEpochMs = 1779600000000L,
            totalUpdatesCount = 10L
        )

        assertTrue(status.isRunning)
        assertEquals(MovementMode.STATIONARY, status.movementMode)
        assertEquals(loc, status.lastLocation)
        assertEquals(10L, status.totalUpdatesCount)
    }

    @Test
    fun `TrackingController exposes status flow`() {
        val controller: TrackingController = DefaultTrackingController()
        assertEquals(LocationTrackingService.serviceStatus.value, controller.status.value)
    }

    @Test
    fun `updateActiveUserId updates active user ID`() {
        LocationTrackingService.updateActiveUserId("usr_jemaah_123")
        val service = LocationTrackingService()
        assertEquals("usr_jemaah_123", service.resolveActiveUserId())
    }

    @Test
    fun `onNewLocationReceived dispatches to locationListener`() {
        LocationTrackingService.updateActiveUserId("usr_ayah_999")
        val service = LocationTrackingService()
        var receivedLocation: UserLocation? = null
        LocationTrackingService.locationListener = { loc ->
            receivedLocation = loc
        }

        val testTime = 1779600000000L
        service.onNewLocationReceived(
            lat = 21.4225,
            lng = 39.8262,
            accuracy = 3.5f,
            speed = 1.0f,
            timestamp = testTime
        )

        assertNotNull(receivedLocation)
        assertEquals("usr_ayah_999", receivedLocation?.userId)
        assertEquals(21.4225, receivedLocation?.latitude ?: 0.0, 0.0001)
        assertEquals(39.8262, receivedLocation?.longitude ?: 0.0, 0.0001)
        assertEquals(testTime, receivedLocation?.updatedAtEpochMs)

        LocationTrackingService.locationListener = null
    }

    @Test
    fun `onNewLocationReceived dispatches to syncManagerProvider when locationListener is null`() = kotlinx.coroutines.runBlocking {
        LocationTrackingService.updateActiveUserId("usr_ibu_888")
        val service = LocationTrackingService()
        LocationTrackingService.locationListener = null

        var enqueuedLoc: UserLocation? = null
        val fakeSyncManager = object : com.haji2027.feature.tracking.sync.SyncManager {
            override val syncState = kotlinx.coroutines.flow.MutableStateFlow<com.haji2027.feature.tracking.sync.SyncState>(
                com.haji2027.feature.tracking.sync.SyncState.Idle
            )
            override suspend fun enqueueLocation(location: UserLocation): Long {
                enqueuedLoc = location
                return 1L
            }
            override suspend fun syncPendingLocations(): Result<Int> = Result.success(1)
            override fun startListeningToTrackingService() {}
            override fun stopListeningToTrackingService() {}
        }

        LocationTrackingService.syncManagerProvider = { fakeSyncManager }

        val testTime = 1779600010000L
        service.onNewLocationReceived(
            lat = 21.4230,
            lng = 39.8265,
            accuracy = 4.0f,
            speed = 0f,
            timestamp = testTime
        )

        kotlinx.coroutines.delay(100L)

        assertNotNull(enqueuedLoc)
        assertEquals("usr_ibu_888", enqueuedLoc?.userId)
        assertEquals(21.4230, enqueuedLoc?.latitude ?: 0.0, 0.0001)
        assertEquals(testTime, enqueuedLoc?.updatedAtEpochMs)

        LocationTrackingService.syncManagerProvider = null
    }

    @Test
    fun `checkAndEmitHeartbeat emits new location when stationary threshold reached`() {
        LocationTrackingService.updateActiveUserId("usr_stationary_777")
        val service = LocationTrackingService()
        val receivedList = mutableListOf<UserLocation>()
        LocationTrackingService.locationListener = { loc ->
            receivedList.add(loc)
        }

        val initialTime = System.currentTimeMillis() - 150_000L // 2.5 menit lalu
        service.onNewLocationReceived(
            lat = 21.4225,
            lng = 39.8262,
            accuracy = 5.0f,
            speed = 0f,
            timestamp = initialTime
        )

        assertEquals(1, receivedList.size)

        // Jalankan checkAndEmitHeartbeat
        service.checkAndEmitHeartbeat()

        assertEquals(2, receivedList.size)
        val heartbeatLoc = receivedList[1]
        assertEquals("usr_stationary_777", heartbeatLoc.userId)
        assertEquals(21.4225, heartbeatLoc.latitude, 0.0001)
        assertEquals(39.8262, heartbeatLoc.longitude, 0.0001)
        assertTrue(heartbeatLoc.updatedAtEpochMs > initialTime)

        LocationTrackingService.locationListener = null
    }

    @Test
    fun `setupLocationRequestListener handles null firestore and cleans up listener safely`() {
        val service = LocationTrackingService()
        service.firestoreProvider = { null }
        service.setupLocationRequestListener("anonymous_target")
        service.setupLocationRequestListener("usr_valid_123")
        service.fetchAndEmitInstantLocation()
        service.removeLocationRequestListener()
    }
}
