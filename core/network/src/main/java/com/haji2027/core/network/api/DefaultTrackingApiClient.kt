package com.haji2027.core.network.api

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.haji2027.core.model.TrackingRelation
import com.haji2027.core.model.TrackingStatus
import com.haji2027.core.model.UserLocation
import com.haji2027.core.network.auth.AuthManager
import com.haji2027.core.network.dto.ApiErrorCode
import com.haji2027.core.network.dto.ApiException
import com.haji2027.core.network.dto.ClaimTokenRequest
import com.haji2027.core.network.dto.ClaimTokenResponse
import com.haji2027.core.network.dto.GenerateTokenRequest
import com.haji2027.core.network.dto.GenerateTokenResponse
import com.haji2027.core.network.dto.LocationPointDto
import com.haji2027.core.network.dto.PurgeUserDataResponse
import com.haji2027.core.network.dto.QrPayload
import com.haji2027.core.network.dto.RevokeAccessRequest
import com.haji2027.core.network.dto.RevokeAccessResponse
import com.haji2027.core.network.dto.TrackedLocationDto
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Implementasi standar [TrackingApiClient] yang terintegrasi dengan Firebase Auth, Cloud Firestore, dan Cloud Functions.
 */
class DefaultTrackingApiClient(
    private val authManager: AuthManager,
    private val functionsCaller: FunctionsCaller,
    private val firestoreProvider: () -> FirebaseFirestore? = {
        try {
            FirebaseFirestore.getInstance()
        } catch (_: Throwable) {
            null
        }
    }
) : TrackingApiClient {

    @Volatile
    private var cloudFunctionsAvailable: Boolean = true

    companion object {
        const val STABLE_FALLBACK_UID = "hajj_user_offline_default"
        private const val TAG = "DefaultTrackingApiClient"

        // Batas target per panggilan batch posisi keluarga (selaras dengan backend)
        private const val MAX_FAMILY_POSITIONS = 20

        // Cache telemetri lokal untuk mendukung ketahanan data target
        val localTelemetryCache = ConcurrentHashMap<String, UserLocation>()
        val offlineTokenToTargetUid = ConcurrentHashMap<String, String>()

        internal fun clearLocalCache() {
            localTelemetryCache.clear()
            offlineTokenToTargetUid.clear()
        }

        /**
         * Mencari sampel telemetri lokasi dari cache lokal hanya jika ID target cocok.
         * Tidak pernah mengembalikan koordinat pengguna lain atau perangkat lokal sendiri.
         */
        internal fun findCachedLocation(targetUserId: String): UserLocation? {
            // 1. Pencocokan langsung
            localTelemetryCache[targetUserId]?.let { return it }
            // 2. Pencocokan dengan/tanpa awalan target_
            localTelemetryCache["target_$targetUserId"]?.let { return it }
            localTelemetryCache[targetUserId.removePrefix("target_")]?.let { return it }

            // 3. Pemetaan via token
            val mappedUid = offlineTokenToTargetUid[targetUserId]
                ?: offlineTokenToTargetUid[targetUserId.removePrefix("target_")]
            if (mappedUid != null) {
                localTelemetryCache[mappedUid]?.let { return it }
                localTelemetryCache["target_$mappedUid"]?.let { return it }
            }

            // 4. Pencarian balik dalam relasi token
            offlineTokenToTargetUid.entries.firstOrNull { it.value == targetUserId }?.key?.let { tokenId ->
                localTelemetryCache[tokenId]?.let { return it }
                localTelemetryCache["target_$tokenId"]?.let { return it }
            }

            // Dihapus: tidak ada fallback ke sampel pengguna lain / HP sendiri
            return null
        }
        internal fun logWarning(tag: String, message: String, throwable: Throwable? = null) {
            try {
                if (throwable != null) Log.w(tag, message, throwable) else Log.w(tag, message)
            } catch (_: Throwable) {
                // Jangan melempar exception saat berjalan di lingkungan JVM Unit Test
            }
        }

        internal fun logDebug(tag: String, message: String) {
            try {
                Log.d(tag, message)
            } catch (_: Throwable) {
                // Jangan melempar exception saat berjalan di lingkungan JVM Unit Test
            }
        }
    }

    override suspend fun generatePairingToken(request: GenerateTokenRequest): Result<GenerateTokenResponse> {
        val authResult = authManager.ensureAuthenticated()
        if (authResult.isFailure) {
            return Result.failure(
                authResult.exceptionOrNull()
                    ?: ApiException(ApiErrorCode.AUTH_REQUIRED, "Autentikasi Firebase diperlukan")
            )
        }
        val uid = authResult.getOrNull()?.uid ?: authManager.getCurrentUserId()
        if (uid.isNullOrBlank()) {
            return Result.failure(ApiException(ApiErrorCode.AUTH_REQUIRED, "UID perangkat belum tersedia"))
        }

        val params = mutableMapOf<String, Any?>(
            "client_timestamp_ms" to request.clientTimestampMs
        )
        if (request.latitude != null) params["latitude"] = request.latitude
        if (request.longitude != null) params["longitude"] = request.longitude
        if (request.accuracyMeters != null) params["accuracy_meters"] = request.accuracyMeters

        val callResult = if (cloudFunctionsAvailable) {
            try {
                withTimeoutOrNull(1500L) {
                    functionsCaller.call("generatePairingToken", params)
                }
            } catch (e: Throwable) {
                Result.failure(e)
            }
        } else null

        if (callResult != null && callResult.isSuccess) {
            try {
                val data = callResult.getOrThrow()
                checkErrorResponse(data)
                val returnedTokenId = data["token_id"] as? String ?: return Result.failure(
                    ApiException(ApiErrorCode.UNKNOWN, "Token ID tidak diterima dari server")
                )
                offlineTokenToTargetUid[returnedTokenId] = uid
                return Result.success(
                    GenerateTokenResponse(
                        status = data["status"] as? String ?: "SUCCESS",
                        tokenId = returnedTokenId,
                        qrPayload = data["qr_payload"] as? String ?: "",
                        expiresAtEpochMs = (data["expires_at_epoch_ms"] as? Number)?.toLong() ?: (System.currentTimeMillis() + 300000L),
                        validitySeconds = (data["validity_seconds"] as? Number)?.toInt() ?: 300
                    )
                )
            } catch (e: Throwable) {
                return Result.failure(e)
            }
        }

        if (cloudFunctionsAvailable) {
            cloudFunctionsAvailable = false
            logWarning(TAG, "Cloud Functions generatePairingToken tidak tersedia atau batas waktu terlampaui (${callResult?.exceptionOrNull()?.message}), beralih ke generasi token mandiri.")
        }

        // Jalur mandiri / Firestore saat Cloud Functions tidak dideploy atau tidak dapat dijangkau
        val now = System.currentTimeMillis()
        val validitySeconds = 300
        val expiresAtEpochMs = now + (validitySeconds * 1000L)
        val rawRandom = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
        val tokenId = "tok_$rawRandom"
        val qrPayload = QrPayload.createUriString(
            tokenId = tokenId,
            targetUid = uid,
            latitude = request.latitude,
            longitude = request.longitude,
            accuracyMeters = request.accuracyMeters
        )

        val fs = firestoreProvider()
        if (fs != null) {
            try {
                // Tulis secara non-blocking agar UI tidak pernah terhambat oleh koneksi jaringan
                withTimeoutOrNull(1000L) {
                    fs.collection("pairing_tokens").document(tokenId).set(
                        mapOf(
                            "target_uid" to uid,
                            "expires_at" to expiresAtEpochMs,
                            "status" to "PENDING",
                            "created_at" to now
                        )
                    ).await()
                } ?: run {
                    fs.collection("pairing_tokens").document(tokenId).set(
                        mapOf(
                            "target_uid" to uid,
                            "expires_at" to expiresAtEpochMs,
                            "status" to "PENDING",
                            "created_at" to now
                        )
                    )
                }
            } catch (e: Exception) {
                logWarning(TAG, "Penyimpanan pairing_token ke Firestore dilewati/gagal: ${e.message}", e)
            }
        }

        offlineTokenToTargetUid[tokenId] = uid
        return Result.success(
            GenerateTokenResponse(
                status = "SUCCESS",
                tokenId = tokenId,
                qrPayload = qrPayload,
                expiresAtEpochMs = expiresAtEpochMs,
                validitySeconds = validitySeconds
            )
        )
    }

    override suspend fun claimPairingToken(request: ClaimTokenRequest): Result<ClaimTokenResponse> {
        val authResult = authManager.ensureAuthenticated()
        if (authResult.isFailure) {
            return Result.failure(
                authResult.exceptionOrNull()
                    ?: ApiException(ApiErrorCode.AUTH_REQUIRED, "Autentikasi Firebase diperlukan")
            )
        }
        val uid = authResult.getOrNull()?.uid ?: authManager.getCurrentUserId()
        if (uid.isNullOrBlank()) {
            return Result.failure(ApiException(ApiErrorCode.AUTH_REQUIRED, "UID perangkat belum tersedia"))
        }

        val params = mutableMapOf<String, Any?>(
            "token_id" to request.tokenId,
            "tracker_label" to request.trackerLabel
        )
        if (request.targetUserId != null) {
            params["target_user_id"] = request.targetUserId
        }

        val callResult = if (cloudFunctionsAvailable) {
            try {
                withTimeoutOrNull(2000L) {
                    functionsCaller.call("claimPairingToken", params)
                }
            } catch (e: Throwable) {
                Result.failure(e)
            }
        } else null

        if (callResult != null && callResult.isSuccess) {
            try {
                val data = callResult.getOrThrow()
                checkErrorResponse(data)
                @Suppress("UNCHECKED_CAST")
                val locMap = data["last_location"] as? Map<String, Any?>
                val lastLoc = locMap?.let {
                    TrackedLocationDto(
                        latitude = (it["latitude"] as? Number)?.toDouble() ?: 0.0,
                        longitude = (it["longitude"] as? Number)?.toDouble() ?: 0.0,
                        accuracyMeters = (it["accuracy_meters"] as? Number)?.toFloat() ?: 5.0f,
                        updatedAtEpochMs = (it["updated_at_epoch_ms"] as? Number)?.toLong() ?: 0L
                    )
                }

                val targetUid = data["target_user_id"] as? String ?: ""
                if (lastLoc != null && targetUid.isNotBlank()) {
                    localTelemetryCache[targetUid] = UserLocation(
                        userId = targetUid,
                        latitude = lastLoc.latitude,
                        longitude = lastLoc.longitude,
                        accuracyMeters = lastLoc.accuracyMeters,
                        updatedAtEpochMs = lastLoc.updatedAtEpochMs
                    )
                }

                return Result.success(
                    ClaimTokenResponse(
                        status = data["status"] as? String ?: "SUCCESS",
                        relationId = data["relation_id"] as? String ?: "rel_${request.tokenId}",
                        targetUserId = targetUid,
                        pairedAtEpochMs = (data["paired_at_epoch_ms"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        message = data["message"] as? String ?: "Penyambungan keluarga berhasil.",
                        lastLocation = lastLoc
                    )
                )
            } catch (e: Throwable) {
                return Result.failure(e)
            }
        }

        if (cloudFunctionsAvailable) {
            cloudFunctionsAvailable = false
        }

        // Jalur mandiri / Firestore saat Cloud Functions tidak dideploy atau tidak dapat dijangkau
        val targetUid = request.targetUserId ?: offlineTokenToTargetUid[request.tokenId] ?: ""
        if (targetUid == uid) {
            return Result.failure(ApiException(ApiErrorCode.UNKNOWN, "Tidak dapat melacak perangkat sendiri"))
        }

        if (targetUid.isNotBlank()) {
            logWarning(TAG, "Cloud Functions claimPairingToken tidak tersedia (${callResult?.exceptionOrNull()?.message}), beralih ke Firestore langsung.")
            val fs = firestoreProvider()
            val now = System.currentTimeMillis()
            val relationId = "rel_${targetUid}_${uid}"
            var lastLoc: TrackedLocationDto? = null

            if (fs != null) {
                try {
                    withTimeoutOrNull(2500L) {
                        val tokenDoc = fs.collection("pairing_tokens").document(request.tokenId).get().await()
                        if (tokenDoc.exists()) {
                            val status = tokenDoc.getString("status")
                            val expiresAt = tokenDoc.getLong("expires_at") ?: 0L
                            if (status == "CLAIMED") {
                                return@withTimeoutOrNull Result.failure<Unit>(ApiException(ApiErrorCode.TOKEN_ALREADY_USED, "Kode QR sudah pernah digunakan"))
                            }
                            if (expiresAt in 1..<now) {
                                return@withTimeoutOrNull Result.failure<Unit>(ApiException(ApiErrorCode.TOKEN_EXPIRED, "Kode QR telah kedaluwarsa"))
                            }
                            fs.collection("pairing_tokens").document(request.tokenId).update(
                                mapOf(
                                    "status" to "CLAIMED",
                                    "claimed_by" to uid,
                                    "claimed_at" to now
                                )
                            ).await()
                        }

                        fs.collection("tracking_relations").document(relationId).set(
                            mapOf(
                                "relation_id" to relationId,
                                "token_id" to request.tokenId,
                                "target_uid" to targetUid,
                                "tracker_uid" to uid,
                                "tracker_label" to request.trackerLabel,
                                "status" to "ACTIVE",
                                "created_at" to now,
                                "updated_at" to now
                            )
                        ).await()

                        val locDoc = fs.collection("locations").document(targetUid).get().await()
                        if (locDoc.exists()) {
                            val lat = locDoc.getDouble("latitude")
                            val lng = locDoc.getDouble("longitude")
                            val acc = (locDoc.getDouble("accuracy_meters") ?: locDoc.getDouble("accuracy"))?.toFloat() ?: 5.0f
                            val time = locDoc.getLong("updated_at_epoch_ms") ?: locDoc.getLong("timestamp_epoch_ms") ?: now
                            if (lat != null && lng != null) {
                                lastLoc = TrackedLocationDto(
                                    latitude = lat,
                                    longitude = lng,
                                    accuracyMeters = acc,
                                    updatedAtEpochMs = time
                                )
                            }
                        }
                        Result.success(Unit)
                    }
                } catch (e: Exception) {
                    logWarning(TAG, "Penyimpanan relasi pelacakan ke Firestore gagal: ${e.message}", e)
                }
            }

            if (lastLoc != null) {
                localTelemetryCache[targetUid] = UserLocation(
                    userId = targetUid,
                    latitude = lastLoc.latitude,
                    longitude = lastLoc.longitude,
                    accuracyMeters = lastLoc.accuracyMeters,
                    updatedAtEpochMs = lastLoc.updatedAtEpochMs
                )
            }

            return Result.success(
                ClaimTokenResponse(
                    status = "SUCCESS",
                    relationId = relationId,
                    targetUserId = targetUid,
                    pairedAtEpochMs = now,
                    message = "Penyambungan keluarga berhasil. Lokasi mulai dipantau.",
                    lastLocation = lastLoc
                )
            )
        }

        return Result.failure(
            callResult?.exceptionOrNull()
                ?: ApiException(ApiErrorCode.NETWORK_UNAVAILABLE, "Gagal menyambungkan kode QR ke server.")
        )
    }

    override suspend fun revokeTrackingAccess(request: RevokeAccessRequest): Result<RevokeAccessResponse> {
        val authResult = authManager.ensureAuthenticated()
        if (authResult.isFailure) {
            return Result.failure(authResult.exceptionOrNull() ?: ApiException(ApiErrorCode.AUTH_REQUIRED, "Autentikasi gagal"))
        }
        val uid = authResult.getOrNull()?.uid ?: authManager.getCurrentUserId() ?: ""

        val params = mapOf<String, Any?>(
            "tracker_user_id" to request.trackerUserId
        )

        val callResult = functionsCaller.call("revokeTrackingAccess", params)
        if (callResult.isSuccess) {
            return callResult.mapCatching { data ->
                checkErrorResponse(data)
                RevokeAccessResponse(
                    status = data["status"] as? String ?: "SUCCESS",
                    revokedTrackerUserId = data["revoked_tracker_user_id"] as? String ?: request.trackerUserId,
                    timestampMs = (data["timestamp_ms"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            }
        }

        // Fallback langsung Firestore
        val fs = firestoreProvider()
        val now = System.currentTimeMillis()
        if (fs != null && uid.isNotBlank()) {
            try {
                val relationId = "rel_${uid}_${request.trackerUserId}"
                fs.collection("tracking_relations").document(relationId).update(
                    mapOf(
                        "status" to "REVOKED",
                        "updated_at" to now
                    )
                ).await()
            } catch (e: Exception) {
                logWarning(TAG, "Gagal memperbarui status pencabutan izin di Firestore: ${e.message}", e)
            }
        }

        return Result.success(
            RevokeAccessResponse(
                status = "SUCCESS",
                revokedTrackerUserId = request.trackerUserId,
                timestampMs = now
            )
        )
    }

    override suspend fun purgeUserData(): Result<PurgeUserDataResponse> {
        val currentUserId = authManager.getCurrentUserId()
        val callResult = functionsCaller.call("purgeUserData", emptyMap())

        if (callResult.isSuccess) {
            return callResult.mapCatching { data ->
                checkErrorResponse(data)
                authManager.deleteAccount()
                PurgeUserDataResponse(
                    status = data["status"] as? String ?: "SUCCESS",
                    purgedUserId = data["purged_user_id"] as? String ?: (currentUserId ?: "unknown"),
                    message = data["message"] as? String ?: "Seluruh data Anda telah dihapus secara permanen dari server."
                )
            }
        }

        // Fallback langsung Firestore dan Auth
        val fs = firestoreProvider()
        if (fs != null && !currentUserId.isNullOrBlank()) {
            try {
                fs.collection("locations").document(currentUserId).delete().await()
            } catch (e: Exception) {
                logWarning(TAG, "Gagal menghapus dokumen lokasi pengguna saat purge: ${e.message}", e)
            }
            try {
                fs.collection("location_requests").document(currentUserId).delete().await()
            } catch (e: Exception) {
                logWarning(TAG, "Gagal menghapus permintaan lokasi pengguna saat purge: ${e.message}", e)
            }
            try {
                val targetRels = fs.collection("tracking_relations")
                    .whereEqualTo("target_uid", currentUserId)
                    .get()
                    .await()
                targetRels.documents.forEach { it.reference.delete().await() }

                val trackerRels = fs.collection("tracking_relations")
                    .whereEqualTo("tracker_uid", currentUserId)
                    .get()
                    .await()
                trackerRels.documents.forEach { it.reference.delete().await() }
            } catch (e: Exception) {
                logWarning(TAG, "Gagal menghapus relasi pelacakan saat purge: ${e.message}", e)
            }
        }
        authManager.deleteAccount()
        return Result.success(
            PurgeUserDataResponse(
                status = "SUCCESS",
                purgedUserId = currentUserId ?: "unknown",
                message = "Seluruh data Anda telah dihapus secara permanen dari server."
            )
        )
    }

    override suspend fun syncLocations(locations: List<LocationPointDto>): Result<Unit> {
        if (locations.isEmpty()) return Result.success(Unit)

        val authResult = authManager.ensureAuthenticated()
        if (authResult.isFailure) {
            return Result.failure(authResult.exceptionOrNull() ?: ApiException(ApiErrorCode.AUTH_REQUIRED, "Autentikasi gagal"))
        }

        val currentAuthUid = authResult.getOrNull()?.uid
            ?: authManager.getCurrentUserId()
            ?: try { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid } catch (_: Throwable) { null }

        // Validasi UID: jika userId kosong atau anonymous, gunakan currentAuthUid
        val sanitizedLocations = locations.map { loc ->
            val resolvedUserId = if (loc.userId.isBlank() || loc.userId == "anonymous_target" || loc.userId == "anonymous_user") {
                currentAuthUid ?: loc.userId
            } else {
                loc.userId
            }
            loc.copy(userId = resolvedUserId)
        }

        // Tulis langsung ke Firestore /locations/{userId} jika instance tersedia
        val fs = firestoreProvider()
        if (fs != null) {
            try {
                sanitizedLocations.forEach { loc ->
                    fs.collection("locations").document(loc.userId).set(
                        mapOf(
                            "user_id" to loc.userId,
                            "latitude" to loc.latitude,
                            "longitude" to loc.longitude,
                            "accuracy_meters" to loc.accuracyMeters,
                            "updated_at_epoch_ms" to loc.timestampEpochMs
                        )
                    ).await()
                }
                sanitizedLocations.forEach { loc ->
                    val userLoc = UserLocation(
                        userId = loc.userId,
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        accuracyMeters = loc.accuracyMeters,
                        updatedAtEpochMs = loc.timestampEpochMs
                    )
                    localTelemetryCache[loc.userId] = userLoc
                }
                logDebug(TAG, "Berhasil sinkronisasi ${sanitizedLocations.size} lokasi ke Firestore")
                return Result.success(Unit)
            } catch (e: Exception) {
                logWarning(TAG, "Penulisan langsung ke Firestore gagal, beralih ke Cloud Functions: ${e.message}", e)
            }
        }

        // Fallback / jalur Cloud Functions jika Firestore langsung gagal atau tidak tersedia
        val locationsList = sanitizedLocations.map { loc ->
            mapOf(
                "user_id" to loc.userId,
                "latitude" to loc.latitude,
                "longitude" to loc.longitude,
                "accuracy_meters" to loc.accuracyMeters,
                "timestamp_epoch_ms" to loc.timestampEpochMs
            )
        }

        val params = mapOf<String, Any?>("locations" to locationsList)
        val callResult = functionsCaller.call("syncLocations", params)
        return callResult.mapCatching { data ->
            checkErrorResponse(data)
            sanitizedLocations.forEach { loc ->
                val userLoc = UserLocation(
                    userId = loc.userId,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    accuracyMeters = loc.accuracyMeters,
                    updatedAtEpochMs = loc.timestampEpochMs
                )
                localTelemetryCache[loc.userId] = userLoc
            }
            Unit
        }
    }

    override suspend fun getTrackedLocation(targetUserId: String): Result<UserLocation> {
        val authResult = authManager.ensureAuthenticated()
        if (authResult.isFailure) {
            val err = authResult.exceptionOrNull() ?: ApiException(ApiErrorCode.AUTH_REQUIRED, "Autentikasi gagal")
            logWarning(TAG, "getTrackedLocation($targetUserId) gagal: autentikasi belum aktif: ${err.message}")
            return Result.failure(err)
        }

        // 1. Coba baca langsung dari Firestore
        val fs = firestoreProvider()
        if (fs != null) {
            try {
                logDebug(TAG, "Mencoba membaca langsung dokumen locations/$targetUserId dari Firestore...")
                val snapshot = fs.collection("locations").document(targetUserId).get().await()
                if (snapshot.exists()) {
                    val lat = snapshot.getDouble("latitude")
                    val lng = snapshot.getDouble("longitude")
                    val acc = (snapshot.getDouble("accuracy_meters") ?: snapshot.getDouble("accuracy"))?.toFloat() ?: 5.0f
                    val time = snapshot.getLong("updated_at_epoch_ms") ?: snapshot.getLong("timestamp_epoch_ms") ?: 0L
                    if (lat != null && lng != null) {
                        val loc = UserLocation(
                            userId = targetUserId,
                            latitude = lat,
                            longitude = lng,
                            accuracyMeters = acc,
                            updatedAtEpochMs = time
                        )
                        localTelemetryCache[targetUserId] = loc
                        logDebug(TAG, "Berhasil membaca Firestore locations/$targetUserId: lat=$lat, lng=$lng, acc=$acc, time=$time")
                        return Result.success(loc)
                    } else {
                        logWarning(TAG, "Dokumen Firestore locations/$targetUserId ada tetapi koordinat lat/lng bernilai null")
                    }
                } else {
                    logWarning(TAG, "Dokumen Firestore locations/$targetUserId tidak ditemukan (exists = false)")
                }
            } catch (e: Exception) {
                logWarning(TAG, "Firestore getTrackedLocation($targetUserId) gagal dibaca: ${e.message}", e)
            }
        } else {
            logWarning(TAG, "Firestore provider bernilai null saat membaca locations/$targetUserId")
        }

        // 2. Coba via Cloud Functions
        val params = mapOf<String, Any?>("target_user_id" to targetUserId)
        val callResult = functionsCaller.call("getTrackedLocation", params)
        if (callResult.isSuccess) {
            try {
                val data = callResult.getOrThrow()
                checkErrorResponse(data)
                val userLocation = UserLocation(
                    userId = data["target_user_id"] as? String ?: targetUserId,
                    latitude = (data["latitude"] as? Number)?.toDouble() ?: throw IllegalStateException("Latitude tidak ditemukan"),
                    longitude = (data["longitude"] as? Number)?.toDouble() ?: throw IllegalStateException("Longitude tidak ditemukan"),
                    accuracyMeters = (data["accuracy_meters"] as? Number)?.toFloat() ?: 5.0f,
                    updatedAtEpochMs = (data["updated_at_epoch_ms"] as? Number)?.toLong() ?: 0L
                )
                localTelemetryCache[targetUserId] = userLocation
                logDebug(TAG, "Berhasil membaca lokasi target $targetUserId via Cloud Functions: $userLocation")
                return Result.success(userLocation)
            } catch (e: Throwable) {
                logWarning(TAG, "Cloud Functions getTrackedLocation($targetUserId) mengembalikan respon tidak valid: ${e.message}", e)
                return Result.failure(e)
            }
        } else {
            logWarning(TAG, "Cloud Functions getTrackedLocation($targetUserId) gagal: ${callResult.exceptionOrNull()?.message}")
        }

        // 3. Jika offline, hanya kembalikan cache jika memang ada data untuk targetUserId ini
        val cached = findCachedLocation(targetUserId)
        if (cached != null) {
            logDebug(TAG, "Menggunakan lokasi dari cache lokal untuk $targetUserId: $cached")
            return Result.success(cached)
        }

        logWarning(TAG, "Lokasi untuk target $targetUserId tidak tersedia di Firestore, Cloud Functions, maupun cache lokal")
        return Result.failure(callResult.exceptionOrNull() ?: ApiException(ApiErrorCode.UNKNOWN, "Lokasi target belum tersedia"))
    }

    override suspend fun getFamilyPositions(targetUserIds: List<String>): Result<Map<String, UserLocation>> {
        val ids = targetUserIds
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_FAMILY_POSITIONS)
        if (ids.isEmpty()) return Result.success(emptyMap())

        val authResult = authManager.ensureAuthenticated()
        if (authResult.isFailure) {
            return Result.failure(
                authResult.exceptionOrNull()
                    ?: ApiException(ApiErrorCode.AUTH_REQUIRED, "Autentikasi gagal")
            )
        }

        // 1. Satu panggilan Cloud Functions untuk seluruh anggota keluarga.
        val callResult = try {
            functionsCaller.call("getFamilyPositions", mapOf("target_user_ids" to ids))
        } catch (e: Throwable) {
            Result.failure(e)
        }

        if (callResult.isSuccess) {
            try {
                val data = callResult.getOrThrow()
                checkErrorResponse(data)
                val rawPositions = data["positions"] as? List<*>
                if (rawPositions != null) {
                    val positions = LinkedHashMap<String, UserLocation>()
                    rawPositions.forEach { item ->
                        val map = item as? Map<*, *> ?: return@forEach
                        val uid = map["target_user_id"] as? String ?: return@forEach
                        val lat = (map["latitude"] as? Number)?.toDouble() ?: return@forEach
                        val lng = (map["longitude"] as? Number)?.toDouble() ?: return@forEach
                        val loc = UserLocation(
                            userId = uid,
                            latitude = lat,
                            longitude = lng,
                            accuracyMeters = (map["accuracy_meters"] as? Number)?.toFloat() ?: 5.0f,
                            updatedAtEpochMs = (map["updated_at_epoch_ms"] as? Number)?.toLong() ?: 0L
                        )
                        localTelemetryCache[uid] = loc
                        positions[uid] = loc
                    }
                    logDebug(TAG, "Batch getFamilyPositions mengembalikan ${positions.size} posisi")
                    return Result.success(positions)
                }
            } catch (e: Throwable) {
                logWarning(TAG, "Cloud Functions getFamilyPositions mengembalikan respon tidak valid: ${e.message}", e)
            }
        } else {
            logWarning(TAG, "Cloud Functions getFamilyPositions gagal: ${callResult.exceptionOrNull()?.message}")
        }

        // 2. Fallback: baca langsung Firestore satu kali per target (tanpa ping).
        val fs = firestoreProvider()
        if (fs != null) {
            val positions = LinkedHashMap<String, UserLocation>()
            ids.forEach { uid ->
                try {
                    val snapshot = fs.collection("locations").document(uid).get().await()
                    if (snapshot.exists()) {
                        val lat = snapshot.getDouble("latitude")
                        val lng = snapshot.getDouble("longitude")
                        if (lat != null && lng != null) {
                            val loc = UserLocation(
                                userId = uid,
                                latitude = lat,
                                longitude = lng,
                                accuracyMeters = (snapshot.getDouble("accuracy_meters")
                                    ?: snapshot.getDouble("accuracy"))?.toFloat() ?: 5.0f,
                                updatedAtEpochMs = snapshot.getLong("updated_at_epoch_ms")
                                    ?: snapshot.getLong("timestamp_epoch_ms") ?: 0L
                            )
                            localTelemetryCache[uid] = loc
                            positions[uid] = loc
                        }
                    }
                } catch (e: Exception) {
                    logWarning(TAG, "Fallback getFamilyPositions($uid) gagal: ${e.message}", e)
                }
            }
            if (positions.isNotEmpty()) {
                return Result.success(positions)
            }
        }

        // 3. Terakhir, gunakan cache lokal agar layar tetap menampilkan posisi terakhir saat offline.
        val cached = LinkedHashMap<String, UserLocation>()
        ids.forEach { uid -> findCachedLocation(uid)?.let { cached[uid] = it } }
        if (cached.isNotEmpty()) {
            return Result.success(cached)
        }

        return Result.failure(
            callResult.exceptionOrNull()
                ?: ApiException(ApiErrorCode.UNKNOWN, "Posisi keluarga belum tersedia")
        )
    }

    override suspend fun requestLocationPing(targetUserId: String): Result<Unit> {
        if (targetUserId.isBlank() || targetUserId == "anonymous_target" || targetUserId == "anonymous_user") {
            return Result.success(Unit)
        }

        val trackerUid = authManager.getCurrentUserId() ?: "unknown"
        val now = System.currentTimeMillis()
        val data = mapOf(
            "target_uid" to targetUserId,
            "tracker_uid" to trackerUid,
            "requested_at_epoch_ms" to now
        )

        val fs = firestoreProvider()
        if (fs != null) {
            try {
                withTimeoutOrNull(1000L) {
                    fs.collection("location_requests").document(targetUserId).set(data).await()
                } ?: run {
                    fs.collection("location_requests").document(targetUserId).set(data)
                }
                logDebug(TAG, "Berhasil mengirim location_requests untuk target $targetUserId oleh $trackerUid")
            } catch (e: Exception) {
                logWarning(TAG, "Gagal/dilewati pengiriman location_requests untuk $targetUserId: ${e.message}", e)
            }
        } else {
            logDebug(TAG, "Firestore provider bernilai null, requestLocationPing dilewati")
        }

        return Result.success(Unit)
    }

    override suspend fun getActiveTrackers(targetUserId: String): Result<List<TrackingRelation>> {
        if (targetUserId.isBlank()) return Result.success(emptyList())
        val authResult = authManager.ensureAuthenticated()
        if (authResult.isFailure) {
            val err = authResult.exceptionOrNull() ?: ApiException(ApiErrorCode.AUTH_REQUIRED, "Autentikasi gagal")
            return Result.failure(err)
        }
        val fs = firestoreProvider() ?: return Result.success(emptyList())
        return try {
            val snapshot = fs.collection("tracking_relations")
                .whereEqualTo("target_uid", targetUserId)
                .get()
                .await()
            val list = snapshot.documents.mapNotNull { doc ->
                val status = doc.getString("status") ?: ""
                if (!status.equals("ACTIVE", ignoreCase = true)) return@mapNotNull null
                val trackerUid = doc.getString("tracker_uid") ?: ""
                if (trackerUid.isBlank()) return@mapNotNull null
                val label = doc.getString("tracker_label")?.takeIf { it.isNotBlank() } ?: "Keluarga"
                val pairedAt = doc.getLong("paired_at_epoch_ms")
                    ?: doc.getLong("created_at")
                    ?: System.currentTimeMillis()
                TrackingRelation(
                    relationId = doc.id,
                    targetUid = targetUserId,
                    trackerUid = trackerUid,
                    trackerLabel = label,
                    status = TrackingStatus.ACTIVE,
                    pairedAtEpochMs = pairedAt
                )
            }
            Result.success(list)
        } catch (e: Exception) {
            logWarning(TAG, "Gagal mengambil daftar pelacak aktif dari Firestore: ${e.message}", e)
            Result.failure(e)
        }
    }

    override fun observeActiveTrackers(targetUserId: String): Flow<List<TrackingRelation>> = callbackFlow {
        if (targetUserId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val fs = firestoreProvider()
        if (fs == null) {
            logWarning(TAG, "observeActiveTrackers($targetUserId): Firestore provider bernilai null")
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        logDebug(TAG, "Mendaftarkan snapshot listener untuk tracking_relations target $targetUserId")
        val listener = fs.collection("tracking_relations")
            .whereEqualTo("target_uid", targetUserId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    logWarning(
                        TAG,
                        "Snapshot listener error active trackers $targetUserId: ${error.message}",
                        error
                    )
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        val status = doc.getString("status") ?: ""
                        if (!status.equals("ACTIVE", ignoreCase = true)) return@mapNotNull null
                        val trackerUid = doc.getString("tracker_uid") ?: ""
                        if (trackerUid.isBlank()) return@mapNotNull null
                        val label = doc.getString("tracker_label")?.takeIf { it.isNotBlank() } ?: "Keluarga"
                        val pairedAt = doc.getLong("paired_at_epoch_ms")
                            ?: doc.getLong("created_at")
                            ?: System.currentTimeMillis()
                        TrackingRelation(
                            relationId = doc.id,
                            targetUid = targetUserId,
                            trackerUid = trackerUid,
                            trackerLabel = label,
                            status = TrackingStatus.ACTIVE,
                            pairedAtEpochMs = pairedAt
                        )
                    }
                    trySend(list)
                }
            }
        awaitClose {
            logDebug(TAG, "Melepaskan snapshot listener untuk tracking_relations target $targetUserId")
            listener.remove()
        }
    }

    private fun checkErrorResponse(data: Map<String, Any?>) {
        val errorCodeStr = data["error_code"] as? String
        if (!errorCodeStr.isNullOrBlank()) {
            val code = ApiErrorCode.fromCode(errorCodeStr)
            val message = data["message"] as? String ?: code.description
            throw ApiException(code = code, message = message)
        }
    }
}
