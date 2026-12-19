package com.haji2027.feature.tracking.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.haji2027.core.model.UserLocation
import com.haji2027.feature.tracking.domain.MovementClassifier
import com.haji2027.feature.tracking.domain.MovementMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Android Foreground Service bertipe lokasi (Android 14+ / API 34+).
 * Berjalan di latar belakang untuk mengirimkan koordinat pelacakan keluarga secara persisten
 * dengan interval adaptif (30 dtk saat bergerak, 5 menit saat istirahat) guna menghemat baterai.
 *
 * Selaras dengan FR-TRACK-004, FR-TRACK-005, NFR-BAT-001, dan Section 17.5 SYSTEM_DESIGN_DOCUMENT.md.
 */
class LocationTrackingService : Service() {

    companion object {
        const val ACTION_START_TRACKING = "com.haji2027.tracking.ACTION_START_TRACKING"
        const val ACTION_STOP_TRACKING = "com.haji2027.tracking.ACTION_STOP_TRACKING"
        const val EXTRA_USER_ID = "com.haji2027.tracking.EXTRA_USER_ID"
        const val STATIONARY_HEARTBEAT_INTERVAL_MS = 120_000L // 2 menit

        private val _serviceStatus = MutableStateFlow(TrackingServiceStatus())
        val serviceStatus: StateFlow<TrackingServiceStatus> = _serviceStatus.asStateFlow()

        // Listener hook untuk sinkronisasi antrean telemetri (TASK-15)
        var locationListener: ((UserLocation) -> Unit)? = null
        var syncManagerProvider: (() -> com.haji2027.feature.tracking.sync.SyncManager?)? = null
        private var currentActiveUserId: String = "anonymous_target"

        fun updateActiveUserId(userId: String) {
            if (userId.isNotBlank() && userId != "anonymous_target") {
                currentActiveUserId = userId
            }
        }

        fun start(context: Context, userId: String? = null) {
            val resolvedId = if (!userId.isNullOrBlank() && userId != "anonymous_target") {
                userId
            } else {
                resolveFirebaseAuthUid() ?: currentActiveUserId
            }
            if (resolvedId.isNotBlank() && resolvedId != "anonymous_target") {
                currentActiveUserId = resolvedId
            }
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_START_TRACKING
                if (resolvedId != "anonymous_target") putExtra(EXTRA_USER_ID, resolvedId)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: SecurityException) {
                // Izin tidak mencukupi untuk memulai Foreground Service
            } catch (_: Throwable) {
                // ForegroundServiceStartNotAllowedException atau batasan background OS
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_STOP_TRACKING
            }
            context.startService(intent)
        }

        internal fun resolveFirebaseAuthUid(): String? {
            return try {
                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            } catch (_: Throwable) {
                null
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var notificationHelper: TrackingNotificationHelper
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val movementClassifier = MovementClassifier()

    private var activeUserId: String = "anonymous_target"
    private var currentLocationCallback: LocationCallback? = null
    private var currentIntervalMs: Long = MovementClassifier.DEFAULT_MOVING_INTERVAL_MS
    private var heartbeatJob: kotlinx.coroutines.Job? = null
    private var lastLocationReceivedTimeMs: Long = 0L
    private var lastKnownLocation: UserLocation? = null
    private var locationRequestListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var lastHandledPingTimestamp: Long = 0L

    var firestoreProvider: () -> com.google.firebase.firestore.FirebaseFirestore? = {
        try {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    internal fun resolveActiveUserId(): String {
        if (activeUserId.isNotBlank() && activeUserId != "anonymous_target") {
            return activeUserId
        }
        if (currentActiveUserId.isNotBlank() && currentActiveUserId != "anonymous_target") {
            activeUserId = currentActiveUserId
            return activeUserId
        }
        val fbUid = resolveFirebaseAuthUid()
        if (!fbUid.isNullOrBlank()) {
            activeUserId = fbUid
            currentActiveUserId = fbUid
            return activeUserId
        }
        return activeUserId
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper = TrackingNotificationHelper(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_TRACKING

        when (action) {
            ACTION_START_TRACKING -> {
                // Periksa kepemilikan izin lokasi sebelum memulai FGS (Android 14+ / API 34+ requirement)
                val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                if (!hasFine && !hasCoarse) {
                    val notification = notificationHelper.buildNotification(MovementMode.STATIONARY)
                    val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    } else {
                        0
                    }
                    try {
                        ServiceCompat.startForeground(
                            this,
                            TrackingNotificationHelper.NOTIFICATION_ID,
                            notification,
                            serviceType
                        )
                    } catch (_: Throwable) {}
                    stopLocationTracking()
                    return START_NOT_STICKY
                }

                val userId = intent?.getStringExtra(EXTRA_USER_ID) ?: currentActiveUserId
                if (!userId.isNullOrBlank() && userId != "anonymous_target") {
                    activeUserId = userId
                } else {
                    resolveActiveUserId()
                }
                startLocationTracking()
                return START_STICKY
            }
            ACTION_STOP_TRACKING -> {
                stopLocationTracking()
                return START_NOT_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    private fun startLocationTracking() {
        val notification = notificationHelper.buildNotification(movementClassifier.getCurrentMode())

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }

        try {
            ServiceCompat.startForeground(
                this,
                TrackingNotificationHelper.NOTIFICATION_ID,
                notification,
                serviceType
            )
        } catch (_: SecurityException) {
            stopSelf()
            return
        } catch (_: Throwable) {
            stopSelf()
            return
        }

        _serviceStatus.update {
            it.copy(
                isRunning = true,
                startedAtEpochMs = if (it.startedAtEpochMs == 0L) System.currentTimeMillis() else it.startedAtEpochMs
            )
        }

        // Ambil lokasi terakhir dari cache sistem agar koordinat awal segera tersedia
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    onNewLocationReceived(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        accuracy = loc.accuracy,
                        speed = if (loc.hasSpeed()) loc.speed else null,
                        timestamp = loc.time
                    )
                }
            }
        } catch (_: SecurityException) {
            // Abaikan jika izin belum aktif
        }

        val resolvedUid = resolveActiveUserId()
        setupLocationRequestListener(resolvedUid)

        startHeartbeatJob()
        requestAdaptiveLocationUpdates(MovementClassifier.DEFAULT_MOVING_INTERVAL_MS, MovementClassifier.DEFAULT_MIN_DISPLACEMENT_METERS)
    }

    private fun requestAdaptiveLocationUpdates(intervalMs: Long, minDisplacementMeters: Float) {
        removeLocationUpdates()

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .setMinUpdateDistanceMeters(0f)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                onNewLocationReceived(
                    lat = location.latitude,
                    lng = location.longitude,
                    accuracy = location.accuracy,
                    speed = if (location.hasSpeed()) location.speed else null,
                    timestamp = location.time
                )
            }
        }

        currentLocationCallback = callback
        currentIntervalMs = intervalMs

        if (::fusedLocationClient.isInitialized) {
            try {
                fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    callback,
                    Looper.getMainLooper()
                )
            } catch (_: SecurityException) {
                // Izin dicabut oleh pengguna saat runtime
                stopLocationTracking()
            }
        }
    }

    internal fun onNewLocationReceived(
        lat: Double,
        lng: Double,
        accuracy: Float,
        speed: Float?,
        timestamp: Long
    ) {
        val now = if (timestamp > 0) timestamp else System.currentTimeMillis()
        lastLocationReceivedTimeMs = now

        // Evaluasi mode mobilitas adaptif
        val evaluation = movementClassifier.onLocationSample(
            latitude = lat,
            longitude = lng,
            speedMps = speed,
            timestampMs = now
        )

        val resolvedUid = resolveActiveUserId()
        if (locationRequestListener == null) {
            setupLocationRequestListener(resolvedUid)
        }

        val userLocation = UserLocation(
            userId = resolvedUid,
            latitude = lat,
            longitude = lng,
            accuracyMeters = accuracy,
            updatedAtEpochMs = now
        )
        lastKnownLocation = userLocation

        // Teruskan sampel ke listener telemetri (TASK-15 Offline Queue)
        if (locationListener != null) {
            locationListener?.invoke(userLocation)
        } else {
            val sm = syncManagerProvider?.invoke()
            if (sm != null) {
                serviceScope.launch {
                    sm.enqueueLocation(userLocation)
                }
            } else {
                android.util.Log.w(
                    "LocationTrackingService",
                    "locationListener dan syncManagerProvider bernilai NULL; sampel lokasi tidak diteruskan ke antrean"
                )
            }
        }

        // Perbarui state publik
        _serviceStatus.update {
            it.copy(
                movementMode = evaluation.mode,
                lastLocation = userLocation,
                totalUpdatesCount = it.totalUpdatesCount + 1
            )
        }

        // Perbarui notifikasi status bar
        if (::notificationHelper.isInitialized) {
            val timeStr = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(now))
            notificationHelper.updateNotification(
                movementMode = evaluation.mode,
                lastUpdatedText = "Update: $timeStr"
            )
        }

        // Jika interval yang direkomendasikan berbeda dari interval aktif saat ini, sesuaikan
        if (evaluation.intervalMs != currentIntervalMs) {
            requestAdaptiveLocationUpdates(
                intervalMs = evaluation.intervalMs,
                minDisplacementMeters = evaluation.minDistanceMeters
            )
        }
    }

    private fun startHeartbeatJob() {
        heartbeatJob?.cancel()
        heartbeatJob = serviceScope.launch {
            while (isActive) {
                delay(30_000L) // Periksa setiap 30 detik
                checkAndEmitHeartbeat()
            }
        }
    }

    private fun stopHeartbeatJob() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    internal fun checkAndEmitHeartbeat() {
        val lastLoc = lastKnownLocation ?: return
        val now = System.currentTimeMillis()
        val timeSinceLast = now - lastLocationReceivedTimeMs
        // Jika perangkat diam selama > 2 menit dan tidak ada pergerakan GPS baru, picu heartbeat
        if (timeSinceLast >= STATIONARY_HEARTBEAT_INTERVAL_MS) {
            onNewLocationReceived(
                lat = lastLoc.latitude,
                lng = lastLoc.longitude,
                accuracy = lastLoc.accuracyMeters,
                speed = 0f,
                timestamp = now
            )
        }
    }

    private fun removeLocationUpdates() {
        currentLocationCallback?.let {
            if (::fusedLocationClient.isInitialized) {
                fusedLocationClient.removeLocationUpdates(it)
            }
            currentLocationCallback = null
        }
    }

    internal fun setupLocationRequestListener(userId: String) {
        if (userId.isBlank() || userId == "anonymous_target" || userId == "anonymous_user") {
            return
        }
        if (locationRequestListener != null) return

        val fs = firestoreProvider() ?: return
        try {
            locationRequestListener = fs.collection("location_requests")
                .document(userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        return@addSnapshotListener
                    }
                    if (snapshot != null && snapshot.exists()) {
                        val requestedAt = snapshot.getLong("requested_at_epoch_ms") ?: 0L
                        val now = System.currentTimeMillis()
                        if (requestedAt > 0L && (now - requestedAt) in 0..60_000L && requestedAt > lastHandledPingTimestamp) {
                            lastHandledPingTimestamp = requestedAt
                            try {
                                android.util.Log.i(
                                    "LocationTrackingService",
                                    "Menerima permintaan lokasi On-Demand dari pemantau. Memperbarui koordinat GPS instan..."
                                )
                            } catch (_: Throwable) {}
                            fetchAndEmitInstantLocation()
                        }
                    }
                }
        } catch (_: Throwable) {
            // Abaikan jika Firestore gagal diakses atau belum diinisialisasi
        }
    }

    internal fun fetchAndEmitInstantLocation() {
        if (!::fusedLocationClient.isInitialized) return
        try {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        onNewLocationReceived(
                            lat = loc.latitude,
                            lng = loc.longitude,
                            accuracy = loc.accuracy,
                            speed = if (loc.hasSpeed()) loc.speed else null,
                            timestamp = System.currentTimeMillis()
                        )
                    } else {
                        try {
                            fusedLocationClient.lastLocation.addOnSuccessListener { fallbackLoc ->
                                if (fallbackLoc != null) {
                                    onNewLocationReceived(
                                        lat = fallbackLoc.latitude,
                                        lng = fallbackLoc.longitude,
                                        accuracy = fallbackLoc.accuracy,
                                        speed = if (fallbackLoc.hasSpeed()) fallbackLoc.speed else null,
                                        timestamp = System.currentTimeMillis()
                                    )
                                }
                            }
                        } catch (_: SecurityException) {}
                    }
                }
                .addOnFailureListener {
                    try {
                        fusedLocationClient.lastLocation.addOnSuccessListener { fallbackLoc ->
                            if (fallbackLoc != null) {
                                onNewLocationReceived(
                                    lat = fallbackLoc.latitude,
                                    lng = fallbackLoc.longitude,
                                    accuracy = fallbackLoc.accuracy,
                                    speed = if (fallbackLoc.hasSpeed()) fallbackLoc.speed else null,
                                    timestamp = System.currentTimeMillis()
                                )
                            }
                        }
                    } catch (_: SecurityException) {}
                }
        } catch (_: SecurityException) {
            // Izin lokasi belum diberikan
        }
    }

    internal fun removeLocationRequestListener() {
        try {
            locationRequestListener?.remove()
        } catch (_: Throwable) {}
        locationRequestListener = null
    }

    private fun stopLocationTracking() {
        stopHeartbeatJob()
        removeLocationUpdates()
        removeLocationRequestListener()
        _serviceStatus.update {
            it.copy(
                isRunning = false,
                movementMode = MovementMode.MOVING
            )
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        removeLocationRequestListener()
        stopLocationTracking()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
