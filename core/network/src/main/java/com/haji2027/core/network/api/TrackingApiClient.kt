package com.haji2027.core.network.api

import com.haji2027.core.model.TrackingRelation
import com.haji2027.core.model.UserLocation
import com.haji2027.core.network.dto.ClaimTokenRequest
import com.haji2027.core.network.dto.ClaimTokenResponse
import com.haji2027.core.network.dto.GenerateTokenRequest
import com.haji2027.core.network.dto.GenerateTokenResponse
import com.haji2027.core.network.dto.LocationPointDto
import com.haji2027.core.network.dto.PurgeUserDataResponse
import com.haji2027.core.network.dto.RevokeAccessRequest
import com.haji2027.core.network.dto.RevokeAccessResponse

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Kontrak klien jaringan untuk seluruh operasi pelacakan keluarga dan privasi ke Cloud Functions.
 */
interface TrackingApiClient {
    /**
     * Meminta penerbitan token QR acak bertempo 5 menit bagi jemaah yang bersedia dilacak.
     */
    suspend fun generatePairingToken(request: GenerateTokenRequest = GenerateTokenRequest()): Result<GenerateTokenResponse>

    /**
     * Mengklaim token QR yang dipindai kamera untuk mengaktifkan hubungan pelacakan.
     */
    suspend fun claimPairingToken(request: ClaimTokenRequest): Result<ClaimTokenResponse>

    /**
     * Mencabut hak akses salah satu pelacak secara instan.
     */
    suspend fun revokeTrackingAccess(request: RevokeAccessRequest): Result<RevokeAccessResponse>

    /**
     * Menghapus identitas dan riwayat telemetri di server (Right to be Forgotten).
     */
    suspend fun purgeUserData(): Result<PurgeUserDataResponse>

    /**
     * Mengirimkan sekumpulan data koordinat lokasi yang sempat tersimpan di antrean offline lokal.
     */
    suspend fun syncLocations(locations: List<LocationPointDto>): Result<Unit>

    /**
     * Mengambil koordinat telemetri terkini dari target yang dilacak jika relasi aktif.
     */
    suspend fun getTrackedLocation(targetUserId: String): Result<UserLocation> =
        Result.failure(UnsupportedOperationException("getTrackedLocation belum diimplementasikan"))

    /**
     * Mengambil posisi terkini banyak anggota keluarga sekaligus dalam satu panggilan.
     * Dipakai agar layar keluarga cukup melakukan satu batch read per pembukaan layar,
     * bukan satu snapshot listener per anggota.
     */
    suspend fun getFamilyPositions(targetUserIds: List<String>): Result<Map<String, UserLocation>> =
        Result.success(emptyMap())

    /**
     * Mengirimkan sinyal ping On-Demand ke Firestore agar target memperbarui koordinat GPS terkini seketika.
     */
    suspend fun requestLocationPing(targetUserId: String): Result<Unit> = Result.success(Unit)

    /**
     * Mengambil daftar relasi pelacak aktif yang memantau jemaah ini (targetUserId).
     */
    suspend fun getActiveTrackers(targetUserId: String): Result<List<TrackingRelation>> = Result.success(emptyList())

    /**
     * Memantau perubahan daftar relasi pelacak aktif secara real-time via Firestore snapshot listener.
     */
    fun observeActiveTrackers(targetUserId: String): Flow<List<TrackingRelation>> = emptyFlow()
}
