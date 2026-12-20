package com.haji2027.feature.tracking.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haji2027.core.network.api.TrackingApiClient
import com.haji2027.core.network.auth.AuthManager
import com.haji2027.core.network.auth.AuthState
import com.haji2027.core.network.dto.ClaimTokenRequest
import com.haji2027.core.network.dto.GenerateTokenRequest
import com.haji2027.core.network.dto.QrPayload
import com.haji2027.core.network.dto.RevokeAccessRequest
import com.haji2027.feature.tracking.domain.ReverseGeocoder
import com.haji2027.feature.tracking.service.TrackingController
import com.haji2027.feature.tracking.storage.TrackedFamilyStorage
import com.haji2027.feature.tracking.sync.SyncManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * ViewModel orkestrasi layar pelacakan keluarga Haji 2027 (SCR-05 & SCR-06).
 * Mengelola pembuatan token pairing QR 5 menit, klaim token keluarga,
 * pencabutan izin (revoke consent), dan siklus hidup layanan lokasi foreground.
 */
class TrackingViewModel(
    private val apiClient: TrackingApiClient,
    private val authManager: AuthManager,
    private val trackingController: TrackingController,
    private val syncManager: SyncManager? = null,
    private var reverseGeocoder: ReverseGeocoder? = null,
    private val storage: TrackedFamilyStorage? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val tickerDelayMs: Long = 1000L,
    initialTrackers: List<TrackerConsentItem> = emptyList(),
    initialPersons: List<TrackedPersonItem> = emptyList(),
    private val compassRefreshIntervalMs: Long = 15_000L,
    private val familyPositionsCacheMs: Long = 5 * 60 * 1000L
) : ViewModel() {

    companion object {
        /** Cache posisi keluarga 5 menit agar membuka layar berulang tidak menambah read. */
        const val FAMILY_POSITIONS_CACHE_MS = 5 * 60 * 1000L

        /** Jeda singkat agar perangkat target sempat memproses ping sebelum posisi dibaca ulang. */
        private const val PING_PROCESSING_DELAY_MS = 1_500L

        /** Jarak minimal (meter) sebelum nama lokasi di-geocode ulang. */
        private const val GEOCODE_MIN_MOVE_METERS = 25f
    }

    private val _uiState = MutableStateFlow(
        TrackingUiState(
            activeTrackers = initialTrackers,
            trackedPersons = initialPersons
        )
    )
    val uiState: StateFlow<TrackingUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private var compassRefreshJob: Job? = null
    private var activeTrackersJob: Job? = null
    private var lastFamilyPositionsFetchMs: Long = 0L

    init {
        // Muat data anggota keluarga yang tersimpan permanen
        val savedTracked = storage?.loadTrackedPersons().orEmpty().filterNot {
            it.targetUserId.startsWith("target_ayah") || it.targetUserId.startsWith("target_ibu")
        }
        val savedTrackers = storage?.loadActiveTrackers().orEmpty().filterNot {
            it.trackerUserId.startsWith("tracker_fatimah") || it.trackerUserId.startsWith("tracker_dahlan")
        }
        if (storage != null) {
            _uiState.update {
                it.copy(
                    trackedPersons = savedTracked,
                    activeTrackers = savedTrackers
                )
            }
        } else if (savedTracked.isNotEmpty() || savedTrackers.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    trackedPersons = if (savedTracked.isNotEmpty()) savedTracked else it.trackedPersons,
                    activeTrackers = if (savedTrackers.isNotEmpty()) savedTrackers else it.activeTrackers
                )
            }
        }

        // Pantau status layanan foreground lokasi secara reaktif
        viewModelScope.launch {
            trackingController.status.collect { status ->
                _uiState.update {
                    it.copy(
                        isServiceRunning = status.isRunning,
                        currentLocation = status.lastLocation ?: it.currentLocation
                    )
                }
                status.lastLocation?.let { loc ->
                    handleDeviceLocationUpdate(loc)
                }
            }
        }

        // Pantau sesi otentikasi
        viewModelScope.launch {
            authManager.authState.collect { authState ->
                val uid = if (authState is AuthState.Authenticated) authState.user.uid else null
                _uiState.update { it.copy(currentUserId = uid) }
                if (!uid.isNullOrBlank()) {
                    startObservingActiveTrackers(uid)
                }
            }
        }

        // Inisialisasi otentikasi anonim jika belum aktif
        viewModelScope.launch(ioDispatcher) {
            val authResult = authManager.ensureAuthenticated()
            val uid = authResult.getOrNull()?.uid ?: authManager.getCurrentUserId()
            if (!uid.isNullOrBlank()) {
                startObservingActiveTrackers(uid)
            }
        }
    }

    /**
     * Berpindah antar tab fitur pelacakan (MAIN, SHARE_QR, SCAN_QR, CONSENT_LIST).
     */
    fun navigateTo(tab: TrackingTab) {
        _uiState.update { it.copy(currentTab = tab) }
        if (tab == TrackingTab.SHARE_QR) {
            val currentState = _uiState.value.shareQrState
            if (currentState is ShareQrState.Idle || currentState is ShareQrState.Expired) {
                generateNewQrToken()
            }
        } else if (tab == TrackingTab.TRACKED_FAMILY) {
            // Tanpa polling/ping otomatis: cukup satu batch read yang di-cache 5 menit.
            refreshTrackedLocations()
        } else if (tab == TrackingTab.CONSENT_LIST) {
            refreshActiveTrackers()
        }
    }

    /**
     * Kembali ke layar utama pelacakan keluarga.
     * Jika sedang membuka kompas keluarga, kembali ke daftar keluarga.
     */
    fun navigateBack() {
        if (_uiState.value.currentTab == TrackingTab.FAMILY_COMPASS) {
            closeFamilyCompass()
            return
        }
        tickerJob?.cancel()
        _uiState.update { it.copy(currentTab = TrackingTab.MAIN) }
    }

    /**
     * Layar SCR-05: Meminta token baru dan memulai hitung mundur 5 menit (300 detik).
     */
    fun generateNewQrToken() {
        tickerJob?.cancel()
        _uiState.update { it.copy(shareQrState = ShareQrState.Loading) }

        val lastLoc = trackingController.status.value.lastLocation
        viewModelScope.launch(ioDispatcher) {
            val responseResult = withTimeoutOrNull(6000L) {
                authManager.ensureAuthenticated()
                apiClient.generatePairingToken(
                    GenerateTokenRequest(
                        latitude = lastLoc?.latitude,
                        longitude = lastLoc?.longitude,
                        accuracyMeters = lastLoc?.accuracyMeters
                    )
                )
            }

            if (responseResult != null && responseResult.isSuccess) {
                val response = responseResult.getOrThrow()
                _uiState.update {
                    it.copy(
                        shareQrState = ShareQrState.Ready(
                            tokenId = response.tokenId,
                            qrPayload = response.qrPayload,
                            remainingSeconds = response.validitySeconds,
                            expiresAtEpochMs = response.expiresAtEpochMs
                        )
                    )
                }
                startCountdownTicker(response.validitySeconds)
            } else if (responseResult != null && responseResult.isFailure) {
                val err = responseResult.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        shareQrState = ShareQrState.Error(
                            err?.localizedMessage ?: "Gagal membuat kode QR baru"
                        )
                    )
                }
            } else {
                // Timeout safety fallback: pastikan jemaah lansia tidak pernah terjebak loading jika jaringan terhambat
                val uid = authManager.getCurrentUserId() ?: (authManager.authState.value as? AuthState.Authenticated)?.user?.uid ?: "hajj_user_self"
                val rawRandom = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
                val tokenId = "tok_$rawRandom"
                val qr = QrPayload.createUriString(
                    tokenId = tokenId,
                    targetUid = uid,
                    latitude = lastLoc?.latitude,
                    longitude = lastLoc?.longitude,
                    accuracyMeters = lastLoc?.accuracyMeters
                )
                _uiState.update {
                    it.copy(
                        shareQrState = ShareQrState.Ready(
                            tokenId = tokenId,
                            qrPayload = qr,
                            remainingSeconds = 300,
                            expiresAtEpochMs = System.currentTimeMillis() + 300_000L
                        )
                    )
                }
                startCountdownTicker(300)
            }
        }
    }

    /**
     * Menjalankan ticker hitung mundur 1 detik sampai kedaluwarsa.
     */
    private fun startCountdownTicker(initialSeconds: Int) {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch(ioDispatcher) {
            var remaining = initialSeconds
            while (remaining > 0) {
                delay(tickerDelayMs)
                remaining--
                if (remaining > 0) {
                    _uiState.update { state ->
                        val current = state.shareQrState
                        if (current is ShareQrState.Ready) {
                            state.copy(shareQrState = current.copy(remainingSeconds = remaining))
                        } else {
                            state
                        }
                    }
                } else {
                    _uiState.update { it.copy(shareQrState = ShareQrState.Expired) }
                    break
                }
            }
        }
    }

    /**
     * Layar Pemindai QR: Memvalidasi skema QR dan mengklaim token pasangan pelacakan.
     */
    fun claimScannedQr(qrInput: String, trackerLabel: String) {
        val trimmedLabel = trackerLabel.trim()
        if (trimmedLabel.isBlank()) {
            _uiState.update {
                it.copy(claimQrState = ClaimQrState.Error("Label hubungan keluarga tidak boleh kosong"))
            }
            return
        }

        val parseResult = QrPayload.parse(qrInput.trim())
        val payload = parseResult.getOrElse { error ->
            _uiState.update {
                it.copy(claimQrState = ClaimQrState.Error("Format QR tidak valid: ${error.message}"))
            }
            return
        }

        _uiState.update { it.copy(claimQrState = ClaimQrState.Loading) }

        viewModelScope.launch(ioDispatcher) {
            val result = apiClient.claimPairingToken(
                ClaimTokenRequest(
                    tokenId = payload.tokenId,
                    trackerLabel = trimmedLabel,
                    targetUserId = payload.targetUid
                )
            )

            result.onSuccess { response ->
                val lastLoc = response.lastLocation
                val hasLocation = (lastLoc != null) || (payload.latitude != null && payload.longitude != null)

                val newTarget = if (hasLocation) {
                    val finalLat = lastLoc?.latitude ?: payload.latitude!!
                    val finalLng = lastLoc?.longitude ?: payload.longitude!!
                    val finalAcc = lastLoc?.accuracyMeters ?: payload.accuracyMeters ?: 5.0f
                    val finalTime = lastLoc?.updatedAtEpochMs ?: System.currentTimeMillis()
                    val myLoc = trackingController.status.value.lastLocation
                    val initialDistance = if (isSelfOrDemo(response.targetUserId, myLoc?.userId, _uiState.value.currentUserId)) {
                        0f
                    } else if (myLoc != null && finalLat != 0.0 && finalLng != 0.0) {
                        calculateDistanceMeters(myLoc.latitude, myLoc.longitude, finalLat, finalLng)
                    } else null

                    TrackedPersonItem(
                        targetUserId = response.targetUserId,
                        name = trimmedLabel,
                        relationship = trimmedLabel,
                        latitude = finalLat,
                        longitude = finalLng,
                        accuracyMeters = finalAcc,
                        lastUpdatedEpochMs = finalTime,
                        distanceMeters = initialDistance,
                        locationName = "Memperbarui lokasi..."
                    )
                } else {
                    TrackedPersonItem(
                        targetUserId = response.targetUserId,
                        name = trimmedLabel,
                        relationship = trimmedLabel,
                        latitude = 0.0,
                        longitude = 0.0,
                        accuracyMeters = 0.0f,
                        locationName = "Menunggu sinyal GPS..."
                    )
                }
                _uiState.update { state ->
                    val existing = state.trackedPersons.filterNot { it.targetUserId == response.targetUserId }
                    val updated = existing + newTarget
                    state.copy(
                        claimQrState = ClaimQrState.Success(
                            relationId = response.relationId,
                            targetUserId = response.targetUserId,
                            message = response.message
                        ),
                        trackedPersons = updated
                    )
                }
                storage?.saveTrackedPersons(_uiState.value.trackedPersons)
                refreshTrackedPersonAddress(response.targetUserId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        claimQrState = ClaimQrState.Error(
                            err.localizedMessage ?: "Gagal menghubungkan token pelacakan"
                        )
                    )
                }
            }
        }
    }

    /**
     * Mengatur ulang state formulir klaim QR.
     */
    fun resetClaimState() {
        _uiState.update { it.copy(claimQrState = ClaimQrState.Idle) }
    }

    /**
     * Layar SCR-06: Mencabut izin pelacakan untuk anggota keluarga tertentu secara instan.
     */
    fun revokeConsent(trackerUserId: String) {
        _uiState.update { it.copy(revokingTrackerId = trackerUserId) }

        viewModelScope.launch(ioDispatcher) {
            val result = apiClient.revokeTrackingAccess(RevokeAccessRequest(trackerUserId))

            result.onSuccess {
                _uiState.update { state ->
                    val updatedList = state.activeTrackers.filterNot { it.trackerUserId == trackerUserId }
                    state.copy(
                        activeTrackers = updatedList,
                        revokingTrackerId = null,
                        userFeedbackMessage = "Izin pelacakan berhasil dicabut."
                    )
                }
                storage?.saveActiveTrackers(_uiState.value.activeTrackers)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        revokingTrackerId = null,
                        userFeedbackMessage = "Gagal mencabut izin: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Memulai pemantauan real-time daftar pelacak aktif yang memantau lokasi jemaah saat ini.
     */
    fun startObservingActiveTrackers(targetUid: String) {
        if (targetUid.isBlank()) return
        activeTrackersJob?.cancel()
        activeTrackersJob = viewModelScope.launch(ioDispatcher) {
            apiClient.observeActiveTrackers(targetUid).collect { relations ->
                val items = relations.map { rel ->
                    TrackerConsentItem(
                        trackerUserId = rel.trackerUid,
                        label = rel.trackerLabel?.takeIf { it.isNotBlank() } ?: "Keluarga",
                        connectedSinceFormatted = formatConnectedSince(rel.pairedAtEpochMs),
                        isActive = true
                    )
                }
                _uiState.update { state ->
                    state.copy(activeTrackers = items)
                }
                storage?.saveActiveTrackers(items)
            }
        }
    }

    /**
     * Memuat ulang status pelacak aktif secara manual dari Firestore/API.
     */
    fun refreshActiveTrackers() {
        viewModelScope.launch(ioDispatcher) {
            val uid = _uiState.value.currentUserId ?: authManager.getCurrentUserId()
            if (uid.isNullOrBlank()) return@launch
            apiClient.getActiveTrackers(uid).onSuccess { relations ->
                val items = relations.map { rel ->
                    TrackerConsentItem(
                        trackerUserId = rel.trackerUid,
                        label = rel.trackerLabel?.takeIf { it.isNotBlank() } ?: "Keluarga",
                        connectedSinceFormatted = formatConnectedSince(rel.pairedAtEpochMs),
                        isActive = true
                    )
                }
                _uiState.update { state ->
                    state.copy(
                        activeTrackers = items,
                        userFeedbackMessage = "Daftar pemantau berhasil diperbarui."
                    )
                }
                storage?.saveActiveTrackers(items)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(userFeedbackMessage = "Gagal memperbarui daftar pemantau: ${err.localizedMessage}")
                }
            }
        }
    }

    private fun formatConnectedSince(epochMs: Long): String {
        if (epochMs <= 0L) return "Baru saja"
        val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(java.util.Date(epochMs))
    }

    /**
     * Layar SCR-06: Menghentikan seluruh layanan pelacakan lokasi seketika.
     */
    fun stopAllTracking(context: Context? = null) {
        trackingController.stopTracking(context)
        syncManager?.stopListeningToTrackingService()
        _uiState.update {
            it.copy(userFeedbackMessage = "Seluruh layanan pelacakan lokasi telah dihentikan.")
        }
    }

    /**
     * Mengaktifkan layanan pelacakan latar belakang.
     */
    fun startTrackingService(context: Context? = null) {
        if (context != null) {
            val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (!hasFine && !hasCoarse) {
                _uiState.update {
                    it.copy(userFeedbackMessage = "Izin lokasi diperlukan untuk mengaktifkan pelacakan keluarga.")
                }
                return
            }
        }

        viewModelScope.launch(ioDispatcher) {
            val authResult = authManager.ensureAuthenticated()
            val uid = authResult.getOrNull()?.uid ?: authManager.getCurrentUserId()
            if (uid.isNullOrBlank()) {
                _uiState.update {
                    it.copy(userFeedbackMessage = "Gagal mengautentikasi perangkat. Periksa koneksi internet Anda.")
                }
                return@launch
            }
            com.haji2027.feature.tracking.service.LocationTrackingService.updateActiveUserId(uid)
            syncManager?.startListeningToTrackingService()
            trackingController.startTracking(context, uid)
            _uiState.update {
                it.copy(
                    currentUserId = uid,
                    userFeedbackMessage = "Layanan pelacakan latar belakang telah aktif."
                )
            }
        }
    }

    /**
     * Menampilkan pesan umpan balik pada antarmuka.
     */
    fun showFeedbackMessage(message: String) {
        _uiState.update { it.copy(userFeedbackMessage = message) }
    }

    /**
     * Membersihkan pesan notifikasi banner pengguna.
     */
    fun clearFeedbackMessage() {
        _uiState.update { it.copy(userFeedbackMessage = null) }
    }

    /**
     * Mengatur provider Reverse Geocoding untuk menerjemahkan koordinat ke nama lokasi.
     */
    fun setReverseGeocoder(geocoder: ReverseGeocoder) {
        this.reverseGeocoder = geocoder
        // Terjemahkan koordinat yang sudah tersimpan tanpa read tambahan ke server.
        viewModelScope.launch(ioDispatcher) {
            _uiState.value.trackedPersons
                .filter { it.latitude != 0.0 && it.longitude != 0.0 }
                .forEach { person ->
                    val resolvedName = geocoder.resolveLocationName(person.latitude, person.longitude)
                    applyResolvedLocationName(person.targetUserId, resolvedName)
                }
        }
        refreshAllTrackedAddresses()
    }

    private fun applyResolvedLocationName(targetUserId: String, resolvedName: String) {
        _uiState.update { state ->
            val updated = state.trackedPersons.map { p ->
                if (p.targetUserId == targetUserId) {
                    p.copy(locationName = resolvedName, isGeocoding = false)
                } else p
            }
            val updatedActiveCompass = if (state.activeCompassTarget?.targetUserId == targetUserId) {
                updated.find { it.targetUserId == targetUserId }
            } else {
                state.activeCompassTarget
            }
            state.copy(
                trackedPersons = updated,
                activeCompassTarget = updatedActiveCompass
            )
        }
        storage?.saveTrackedPersons(_uiState.value.trackedPersons)
    }

    /**
     * Memperbarui posisi seluruh anggota keluarga dengan satu panggilan batch.
     * Hasil di-cache selama 5 menit; panggil dengan [force] = true untuk melewati cache.
     */
    fun refreshAllTrackedAddresses(force: Boolean = true) {
        refreshTrackedLocations(force)
    }

    /**
     * Menyegarkan posisi seluruh anggota keluarga lewat satu panggilan batch.
     * Tanpa [force], panggilan dalam jendela 5 menit dilewati (hemat read Firestore).
     */
    fun refreshTrackedLocations(force: Boolean = false) {
        viewModelScope.launch(ioDispatcher) {
            fetchFamilyPositions(force)
        }
    }

    private suspend fun fetchFamilyPositions(force: Boolean) {
        val persons = _uiState.value.trackedPersons
        if (persons.isEmpty()) return
        if (!force && System.currentTimeMillis() - lastFamilyPositionsFetchMs < familyPositionsCacheMs) {
            return
        }
        authManager.ensureAuthenticated()
        val result = apiClient.getFamilyPositions(persons.map { it.targetUserId })
        if (result.isFailure) {
            val err = result.exceptionOrNull()
            logWarning("getFamilyPositions gagal: ${err?.message}", err)
            return
        }
        lastFamilyPositionsFetchMs = System.currentTimeMillis()
        result.getOrThrow().values.forEach { location ->
            updateTrackedPersonLocation(location)
        }
    }

    /**
     * Mengirim ping On-Demand untuk satu anggota keluarga lalu membaca posisi terbarunya.
     * Satu-satunya jalur yang menulis dokumen `location_requests` (1 write per tombol).
     */
    fun requestTrackedPersonLocation(targetUserId: String) {
        val exists = _uiState.value.trackedPersons.any { it.targetUserId == targetUserId }
        if (!exists) return

        _uiState.update { state ->
            state.copy(
                trackedPersons = state.trackedPersons.map {
                    if (it.targetUserId == targetUserId) it.copy(isGeocoding = true) else it
                }
            )
        }

        viewModelScope.launch(ioDispatcher) {
            try {
                apiClient.requestLocationPing(targetUserId)
            } catch (e: Throwable) {
                logWarning("requestLocationPing($targetUserId) gagal: ${e.message}", e)
            }
            delay(PING_PROCESSING_DELAY_MS)
            refreshTrackedPersonAddress(targetUserId)
        }
    }

    /**
     * Mengambil koordinat mutakhir dari server dan menjalankan reverse geocoding untuk anggota keluarga.
     * Tidak mengirim ping; gunakan [requestTrackedPersonLocation] untuk meminta lokasi baru.
     */
    fun refreshTrackedPersonAddress(targetUserId: String) {
        val target = _uiState.value.trackedPersons.find { it.targetUserId == targetUserId } ?: return

        _uiState.update { state ->
            val updated = state.trackedPersons.map {
                if (it.targetUserId == targetUserId) it.copy(isGeocoding = true) else it
            }
            state.copy(trackedPersons = updated)
        }

        viewModelScope.launch(ioDispatcher) {
            val locationResult = apiClient.getTrackedLocation(targetUserId)
            var currentLat = target.latitude
            var currentLng = target.longitude
            var currentAcc = target.accuracyMeters
            var updatedTime = target.lastUpdatedEpochMs
            var locationFetched = false

            if (locationResult.isSuccess) {
                val loc = locationResult.getOrThrow()
                currentLat = loc.latitude
                currentLng = loc.longitude
                currentAcc = loc.accuracyMeters
                updatedTime = if (loc.updatedAtEpochMs > 0L) loc.updatedAtEpochMs else System.currentTimeMillis()
                locationFetched = true
            } else {
                val err = locationResult.exceptionOrNull()
                val errorDetails = when (err) {
                    is com.haji2027.core.network.dto.ApiException -> "ApiException [${err.code}]: ${err.message}"
                    is com.google.firebase.firestore.FirebaseFirestoreException -> "FirestoreException [${err.code}]: ${err.message}"
                    else -> err?.message ?: "Penyebab tidak diketahui"
                }
                logWarning("refreshTrackedPersonAddress($targetUserId) gagal: $errorDetails", err)
            }

            // Hitung jarak dinamis berdasarkan lokasi terkini perangkat
            val myLoc = trackingController.status.value.lastLocation
            val computedDistance = if (isSelfOrDemo(targetUserId, myLoc?.userId, _uiState.value.currentUserId)) {
                0f
            } else if (myLoc != null && currentLat != 0.0 && currentLng != 0.0) {
                calculateDistanceMeters(myLoc.latitude, myLoc.longitude, currentLat, currentLng)
            } else {
                target.distanceMeters
            }

            // Jika koordinat belum tersedia (0.0, 0.0)
            if (currentLat == 0.0 && currentLng == 0.0) {
                _uiState.update { state ->
                    val updated = state.trackedPersons.map {
                        if (it.targetUserId == targetUserId) {
                            it.copy(
                                locationName = "Menunggu sinyal GPS...",
                                isGeocoding = false,
                                distanceMeters = computedDistance,
                                lastUpdatedEpochMs = if (locationFetched) updatedTime else it.lastUpdatedEpochMs
                            )
                        } else {
                            it
                        }
                    }
                    val updatedActiveCompass = if (state.activeCompassTarget?.targetUserId == targetUserId) {
                        updated.find { it.targetUserId == targetUserId }
                    } else {
                        state.activeCompassTarget
                    }
                    state.copy(
                        trackedPersons = updated,
                        activeCompassTarget = updatedActiveCompass
                    )
                }
                storage?.saveTrackedPersons(_uiState.value.trackedPersons)
                return@launch
            }

            // Jika ada reverse geocoder, resolve nama lokasi dengan koordinat riil
            val geocoder = reverseGeocoder
            val resolvedName = if (geocoder != null) {
                geocoder.resolveLocationName(currentLat, currentLng)
            } else {
                target.locationName ?: "Koordinat: ${String.format(Locale.US, "%.5f, %.5f", currentLat, currentLng)}"
            }

            _uiState.update { state ->
                val updated = state.trackedPersons.map {
                    if (it.targetUserId == targetUserId) {
                        it.copy(
                            latitude = currentLat,
                            longitude = currentLng,
                            accuracyMeters = currentAcc,
                            locationName = resolvedName,
                            isGeocoding = false,
                            lastUpdatedEpochMs = if (locationFetched) updatedTime else it.lastUpdatedEpochMs,
                            distanceMeters = computedDistance
                        )
                    } else {
                        it
                    }
                }
                val updatedActiveCompass = if (state.activeCompassTarget?.targetUserId == targetUserId) {
                    updated.find { it.targetUserId == targetUserId }
                } else {
                    state.activeCompassTarget
                }
                state.copy(
                    trackedPersons = updated,
                    activeCompassTarget = updatedActiveCompass
                )
            }
            storage?.saveTrackedPersons(_uiState.value.trackedPersons)
        }
    }

    /**
     * Memperbarui jarak dan koordinat target keluarga secara reaktif ketika perangkat memancarkan lokasi baru.
     */
    private fun handleDeviceLocationUpdate(loc: com.haji2027.core.model.UserLocation) {
        val currentUid = _uiState.value.currentUserId
        val persons = _uiState.value.trackedPersons
        if (persons.isEmpty()) return

        var selfUpdatedPerson: TrackedPersonItem? = null

        _uiState.update { state ->
            val updated = state.trackedPersons.map { person ->
                val isSelf = isSelfOrDemo(person.targetUserId, loc.userId, currentUid)
                if (isSelf) {
                    val p = person.copy(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracyMeters = loc.accuracyMeters,
                        lastUpdatedEpochMs = loc.updatedAtEpochMs,
                        distanceMeters = 0f
                    )
                    selfUpdatedPerson = p
                    p
                } else if (person.latitude != 0.0 && person.longitude != 0.0) {
                    val dist = calculateDistanceMeters(
                        loc.latitude,
                        loc.longitude,
                        person.latitude,
                        person.longitude
                    )
                    person.copy(distanceMeters = dist)
                } else {
                    person
                }
            }
            val updatedActiveCompass = state.activeCompassTarget?.let { compassTarget ->
                updated.find { it.targetUserId == compassTarget.targetUserId }
            }
            state.copy(
                trackedPersons = updated,
                activeCompassTarget = updatedActiveCompass ?: state.activeCompassTarget,
                currentLocation = loc
            )
        }

        selfUpdatedPerson?.let { person ->
            storage?.saveTrackedPersons(_uiState.value.trackedPersons)
            viewModelScope.launch(ioDispatcher) {
                val geocoder = reverseGeocoder
                val resolvedName = if (geocoder != null) {
                    geocoder.resolveLocationName(loc.latitude, loc.longitude)
                } else {
                    "Koordinat: ${String.format(Locale.US, "%.5f, %.5f", loc.latitude, loc.longitude)}"
                }
                _uiState.update { state ->
                    val updated = state.trackedPersons.map { p ->
                        if (p.targetUserId == person.targetUserId) {
                            p.copy(locationName = resolvedName, isGeocoding = false)
                        } else {
                            p
                        }
                    }
                    val updatedActiveCompass = state.activeCompassTarget?.let { compassTarget ->
                        updated.find { it.targetUserId == compassTarget.targetUserId }
                    }
                    state.copy(
                        trackedPersons = updated,
                        activeCompassTarget = updatedActiveCompass ?: state.activeCompassTarget
                    )
                }
                storage?.saveTrackedPersons(_uiState.value.trackedPersons)
            }
        }
    }

    private fun updateTrackedPersonLocation(updatedLocation: com.haji2027.core.model.UserLocation) {
        var targetUpdated = false
        var shouldGeocode = false
        val updatedAtMs = if (updatedLocation.updatedAtEpochMs > 0L) {
            updatedLocation.updatedAtEpochMs
        } else {
            System.currentTimeMillis()
        }
        val hasGeocoder = reverseGeocoder != null

        _uiState.update { state ->
            val updatedList = state.trackedPersons.map { person ->
                if (person.targetUserId == updatedLocation.userId) {
                    targetUpdated = true
                    val myLoc = trackingController.status.value.lastLocation
                    val newDistance = if (myLoc != null) {
                        calculateDistanceMeters(
                            myLoc.latitude, myLoc.longitude,
                            updatedLocation.latitude, updatedLocation.longitude
                        )
                    } else {
                        person.distanceMeters
                    }
                    val movedMeters = if (person.latitude != 0.0 && person.longitude != 0.0) {
                        calculateDistanceMeters(
                            person.latitude, person.longitude,
                            updatedLocation.latitude, updatedLocation.longitude
                        )
                    } else {
                        Float.MAX_VALUE
                    }
                    val needsName = person.locationName.isNullOrBlank() ||
                        person.locationName == "Menunggu sinyal GPS..." ||
                        person.locationName == "Memperbarui lokasi..."
                    // Hemat panggilan reverse geocoder: hanya ulangi jika bergeser cukup jauh.
                    shouldGeocode = needsName || (hasGeocoder && movedMeters >= GEOCODE_MIN_MOVE_METERS)
                    person.copy(
                        latitude = updatedLocation.latitude,
                        longitude = updatedLocation.longitude,
                        accuracyMeters = updatedLocation.accuracyMeters,
                        lastUpdatedEpochMs = updatedAtMs,
                        distanceMeters = newDistance,
                        locationName = if (needsName) "Lokasi terdeteksi" else person.locationName,
                        isGeocoding = if (shouldGeocode) true else person.isGeocoding
                    )
                } else {
                    person
                }
            }
            val updatedActiveCompass = if (state.activeCompassTarget?.targetUserId == updatedLocation.userId) {
                updatedList.find { it.targetUserId == updatedLocation.userId }
            } else {
                state.activeCompassTarget
            }
            state.copy(
                trackedPersons = updatedList,
                activeCompassTarget = updatedActiveCompass
            )
        }

        if (targetUpdated) {
            storage?.saveTrackedPersons(_uiState.value.trackedPersons)
            if (!shouldGeocode) return
            viewModelScope.launch(ioDispatcher) {
                val geocoder = reverseGeocoder
                val resolvedName = if (geocoder != null) {
                    geocoder.resolveLocationName(updatedLocation.latitude, updatedLocation.longitude)
                } else {
                    "Koordinat: ${String.format(Locale.US, "%.5f, %.5f", updatedLocation.latitude, updatedLocation.longitude)}"
                }
                applyResolvedLocationName(updatedLocation.userId, resolvedName)
            }
        }
    }

    /**
     * Mengirimkan sinyal ping On-Demand ke seluruh anggota keluarga yang sedang dilacak,
     * lalu membaca posisi terbaru dalam satu panggilan batch.
     */
    fun pingAllTrackedPersons() {
        val persons = _uiState.value.trackedPersons
        if (persons.isEmpty()) return
        viewModelScope.launch(ioDispatcher) {
            persons.forEach { person ->
                launch {
                    try {
                        apiClient.requestLocationPing(person.targetUserId)
                    } catch (e: Throwable) {
                        logWarning("requestLocationPing(${person.targetUserId}) gagal: ${e.message}", e)
                    }
                }
            }
            delay(PING_PROCESSING_DELAY_MS)
            fetchFamilyPositions(force = true)
        }
    }

    /**
     * Membuka mode navigasi panah kompas keluarga (Family Compass).
     * Kompas menyegarkan posisi target secara berkala lewat batch read (tanpa write/ping).
     */
    fun openFamilyCompass(person: TrackedPersonItem) {
        _uiState.update {
            it.copy(
                currentTab = TrackingTab.FAMILY_COMPASS,
                activeCompassTarget = person
            )
        }
        startCompassRefresh()
    }

    /**
     * Menutup mode navigasi panah kompas dan kembali ke daftar keluarga.
     */
    fun closeFamilyCompass() {
        stopCompassRefresh()
        _uiState.update {
            it.copy(
                currentTab = TrackingTab.TRACKED_FAMILY,
                activeCompassTarget = null
            )
        }
        refreshTrackedLocations()
    }

    /**
     * Menyegarkan posisi target kompas berkala selama mode kompas aktif.
     * Hanya membaca (batch getFamilyPositions), tidak pernah menulis location_requests.
     */
    private fun startCompassRefresh() {
        compassRefreshJob?.cancel()
        compassRefreshJob = viewModelScope.launch(ioDispatcher) {
            while (true) {
                fetchFamilyPositions(force = true)
                delay(compassRefreshIntervalMs)
            }
        }
    }

    /**
     * Menghentikan penyegaran berkala mode kompas.
     */
    fun stopCompassRefresh() {
        compassRefreshJob?.cancel()
        compassRefreshJob = null
    }

    private fun isSelfOrDemo(targetUserId: String, localUid: String?, currentUid: String?): Boolean {
        if (!currentUid.isNullOrBlank() && targetUserId == currentUid) {
            return true
        }
        if (!localUid.isNullOrBlank() && localUid != "anonymous_user" && localUid != "anonymous_target" && targetUserId == localUid) {
            return true
        }
        return false
    }

    private fun calculateDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Float {
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = kotlin.math.sin(dLat / 2).let { it * it } +
                kotlin.math.cos(rLat1) * kotlin.math.cos(rLat2) *
                kotlin.math.sin(dLon / 2).let { it * it }
        val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
        return (earthRadiusMeters * c).toFloat()
    }

    /**
     * Menghapus anggota keluarga dari daftar pelacakan permanen.
     */
    fun removeTrackedPerson(targetUserId: String) {
        _uiState.update { state ->
            val updated = state.trackedPersons.filterNot { it.targetUserId == targetUserId }
            val updatedActiveCompass = if (state.activeCompassTarget?.targetUserId == targetUserId) null else state.activeCompassTarget
            state.copy(
                trackedPersons = updated,
                activeCompassTarget = updatedActiveCompass,
                userFeedbackMessage = "Anggota keluarga berhasil dihapus dari daftar."
            )
        }
        storage?.saveTrackedPersons(_uiState.value.trackedPersons)
    }

    private fun logWarning(message: String, throwable: Throwable? = null) {
        try {
            android.util.Log.w("TrackingViewModel", message, throwable)
        } catch (_: Throwable) {
            // Aman saat pengujian unit di JVM tanpa mocking framework Android
        }
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        compassRefreshJob?.cancel()
        activeTrackersJob?.cancel()
    }
}
