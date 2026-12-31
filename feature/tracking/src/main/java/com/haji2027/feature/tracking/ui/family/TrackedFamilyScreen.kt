package com.haji2027.feature.tracking.ui.family

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.SecondarySky
import com.haji2027.core.designsystem.theme.StatusAmberWarning
import com.haji2027.core.designsystem.theme.StatusRedError
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.designsystem.theme.TypographyButton
import com.haji2027.core.designsystem.theme.TypographyElderlyBody
import com.haji2027.core.designsystem.theme.TypographyElderlyTitle
import com.haji2027.feature.tracking.ui.TrackedPersonItem
import com.haji2027.feature.tracking.ui.components.decodeQrFromUri
import com.haji2027.feature.tracking.ui.util.GoogleMapsNavigationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Layar Daftar Anggota Keluarga yang Sedang Dilacak.
 * Menampilkan nama lokasi orang yang dilacak (hasil Reverse Geocoding di dalam aplikasi)
 * dan menyediakan opsi integrasi Google Maps (Opsi A: Navigasi jalan kaki & Pin nama orang).
 */
@Composable
fun TrackedFamilyScreen(
    trackedPersons: List<TrackedPersonItem>,
    onLoadPositions: () -> Unit,
    onRequestAllLocations: () -> Unit,
    onRequestLocation: (targetUserId: String) -> Unit,
    onNavigateToScan: () -> Unit,
    onBack: () -> Unit,
    onDeletePerson: (targetUserId: String) -> Unit = {},
    onNavigateToCompass: (TrackedPersonItem) -> Unit = {},
    onClaimQrImage: (qrPayload: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val qrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeQrFromUri(context, uri) }
                if (decoded != null) {
                    onClaimQrImage(decoded)
                } else {
                    Toast.makeText(
                        context,
                        "Kode QR tidak ditemukan di gambar. Pastikan gambar kode QR terlihat jelas.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Muat posisi saat layar dibuka (batch read, di-cache 5 menit). Tidak ada polling otomatis.
    LaunchedEffect(trackedPersons.isNotEmpty()) {
        if (trackedPersons.isNotEmpty()) {
            onLoadPositions()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = BackgroundSoftSky
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = HajjDimens.SpaceMedium, vertical = 12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HajjDimens.MinTouchTargetSize),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = PrimaryDarkNavy
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Keluarga yang Saya Lacak",
                        style = TypographyElderlyTitle.copy(fontSize = 20.sp),
                        color = PrimaryDarkNavy
                    )
                }

                IconButton(
                    onClick = onRequestAllLocations,
                    modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                ) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = "Minta Lokasi Semua Anggota",
                        tint = PrimaryTrustBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Pantau lokasi jemaah keluarga Anda di Tanah Suci. Nama tempat terbaca langsung di dalam aplikasi dan siap dipandu jalan kaki via Google Maps.",
                style = TypographyElderlyBody.copy(fontSize = 14.sp),
                color = MutedTextSlate
            )

            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

            if (trackedPersons.isEmpty()) {
                // Tampilan Kosong
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                        .background(SurfaceWhite)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius))
                        .padding(HajjDimens.SpaceLarge),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MutedTextSlate,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Belum Ada Keluarga yang Dilacak",
                            style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                            color = PrimaryDarkNavy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pindai kode QR dari HP anggota keluarga Anda untuk mulai memantau lokasinya secara aman.",
                            style = TypographyElderlyBody.copy(fontSize = 14.sp),
                            color = MutedTextSlate,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onNavigateToScan,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue),
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                            modifier = Modifier.height(HajjDimens.MinTouchTargetSize)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pindai QR Keluarga", style = TypographyButton)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { qrImagePicker.launch("image/*") },
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                            modifier = Modifier.height(HajjDimens.MinTouchTargetSize)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = PrimaryTrustBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ambil Gambar QR dari Penyimpanan",
                                style = TypographyButton.copy(color = PrimaryTrustBlue)
                            )
                        }
                    }
                }
            } else {
                val latestUpdateEpochMs = trackedPersons.maxOfOrNull { it.lastUpdatedEpochMs } ?: 0L
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentHajjGreen.copy(alpha = 0.10f))
                        .border(1.dp, AccentHajjGreen.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = AccentHajjGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tekan ikon lokasi untuk minta pembaruan",
                            style = TypographyElderlyBody.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = AccentHajjGreen
                        )
                    }

                    if (latestUpdateEpochMs > 0L) {
                        Text(
                            text = "Terakhir: ${formatLastUpdatedTime(latestUpdateEpochMs)}",
                            style = TypographyElderlyBody.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = PrimaryDarkNavy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(trackedPersons, key = { it.targetUserId }) { person ->
                        TrackedPersonCard(
                            person = person,
                            onNavigateToCompass = onNavigateToCompass,
                            onWalkingNavigation = {
                                GoogleMapsNavigationHelper.openWalkingNavigation(
                                    context = context,
                                    latitude = person.latitude,
                                    longitude = person.longitude,
                                    personName = "${person.relationship} - ${person.name}"
                                )
                            },
                            onPinLocation = {
                                GoogleMapsNavigationHelper.openPinWithPersonName(
                                    context = context,
                                    latitude = person.latitude,
                                    longitude = person.longitude,
                                    personName = "${person.name} (${person.relationship})"
                                )
                            },
                            onRequestLocation = { onRequestLocation(person.targetUserId) },
                            onDelete = { onDeletePerson(person.targetUserId) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = { qrImagePicker.launch("image/*") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HajjDimens.MinTouchTargetSize),
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AccentHajjGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ambil Gambar QR dari Penyimpanan",
                                style = TypographyButton.copy(color = AccentHajjGreen)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onNavigateToScan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HajjDimens.MinTouchTargetSize),
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = PrimaryTrustBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tambah Anggota Keluarga Lain",
                                style = TypographyButton.copy(color = PrimaryTrustBlue)
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

/**
 * Kartu status individual orang yang dilacak.
 */
@Composable
private fun TrackedPersonCard(
    person: TrackedPersonItem,
    onNavigateToCompass: (TrackedPersonItem) -> Unit = {},
    onWalkingNavigation: () -> Unit,
    onPinLocation: () -> Unit,
    onRequestLocation: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "Hapus dari Pelacakan?",
                    style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                    color = PrimaryDarkNavy
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin menghapus ${person.name} (${person.relationship}) dari daftar keluarga yang dilacak?",
                    style = TypographyElderlyBody,
                    color = MutedTextSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRedError),
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                ) {
                    Text("Hapus", style = TypographyButton)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = false },
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                ) {
                    Text("Batal", style = TypographyElderlyBody.copy(color = PrimaryDarkNavy, fontWeight = FontWeight.Bold))
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius)),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
    ) {
        Column(modifier = Modifier.padding(HajjDimens.SpaceMedium)) {
            // Profil Atas: Avatar, Nama, Hubungan
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(SecondarySky.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = PrimaryTrustBlue,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person.name,
                        style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                        color = PrimaryDarkNavy
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentHajjGreen.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = person.relationship,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentHajjGreen
                        )
                    }
                }

                // Tombol Minta Lokasi Terbaru (satu-satunya jalur ping on-demand)
                IconButton(
                    onClick = onRequestLocation,
                    enabled = !person.isGeocoding
                ) {
                    if (person.isGeocoding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = PrimaryTrustBlue
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = "Minta Lokasi Terbaru",
                            tint = MutedTextSlate
                        )
                    }
                }

                // Tombol Hapus Orang yang Dilacak
                IconButton(
                    onClick = { showDeleteConfirmDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Hapus Anggota Keluarga",
                        tint = StatusRedError
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // FITUR REVERSE GEOCODING AKTIF DI DALAM APP: Kotak Nama Lokasi / Tempat
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BackgroundSoftSky)
                    .border(1.dp, PrimaryTrustBlue.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = PrimaryTrustBlue,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lokasi Terkini di Aplikasi:",
                            fontSize = 12.sp,
                            color = MutedTextSlate,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = person.locationName
                                ?: "Koordinat: ${String.format(Locale.US, "%.5f, %.5f", person.latitude, person.longitude)}",
                            style = TypographyElderlyBody.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PrimaryDarkNavy
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Metadata Koordinat & Jarak
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = null,
                        tint = AccentHajjGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${String.format(Locale.US, "%.5f, %.5f", person.latitude, person.longitude)} (±${person.accuracyMeters.toInt()}m)",
                        fontSize = 12.sp,
                        color = MutedTextSlate
                    )
                }

                if (person.distanceMeters != null) {
                    val distText = if (person.distanceMeters >= 1000f) {
                        String.format(Locale.US, "%.1f km", person.distanceMeters / 1000f)
                    } else {
                        "${person.distanceMeters.toInt()} m"
                    }
                    Text(
                        text = "Jarak: ~$distText",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDarkNavy
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Baris Info Waktu Update Data Lokasi Terakhir & Indikator Sinyal Offline
            val isDataStale = isLocationDataStale(person.lastUpdatedEpochMs)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (isDataStale) StatusAmberWarning else MutedTextSlate,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Update: ${formatLastUpdatedTime(person.lastUpdatedEpochMs)}",
                        fontSize = 12.sp,
                        color = if (isDataStale) StatusAmberWarning else PrimaryDarkNavy.copy(alpha = 0.85f),
                        fontWeight = if (isDataStale) FontWeight.SemiBold else FontWeight.Medium
                    )
                }

                if (isDataStale) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StatusAmberWarning.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Sinyal Terputus / Belum Update",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmberWarning
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val isNear = isCompassNavigationAvailable(person.distanceMeters)

            // Tombol Navigasi Panah Spasial Jarak Dekat (< 500 m)
            Button(
                onClick = { onNavigateToCompass(person) },
                enabled = isNear,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryTrustBlue,
                    contentColor = SurfaceWhite,
                    disabledContainerColor = PrimaryTrustBlue.copy(alpha = 0.25f),
                    disabledContentColor = MutedTextSlate
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
            ) {
                Icon(
                    imageVector = Icons.Default.NearMe,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Navigasi Panah Spasial",
                    style = TypographyButton
                )
            }

            if (!isNear) {
                Spacer(modifier = Modifier.height(4.dp))
                val helperText = getCompassNavigationHelperText(person.distanceMeters)
                if (helperText != null) {
                    Text(
                        text = helperText,
                        fontSize = 11.sp,
                        color = if (person.distanceMeters == null) MutedTextSlate else StatusAmberWarning,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // OPSI A: Integrasi Google Maps
            // Tombol 1: Hidupkan Navigasi Jalan Kaki (Walking Navigation)
            Button(
                onClick = onWalkingNavigation,
                colors = ButtonDefaults.buttonColors(containerColor = AccentHajjGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Navigasi Jalan Kaki (Google Maps)",
                    style = TypographyButton
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tombol 2: Pin Nama Orang di Google Maps
            OutlinedButton(
                onClick = onPinLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimaryTrustBlue)
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = PrimaryTrustBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pin ${person.name} di Google Maps",
                    style = TypographyElderlyBody.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryTrustBlue
                    )
                )
            }
        }
    }
}

/**
 * Memformat waktu pembaruan lokasi terakhir ramah lansia:
 * - < 1 menit: "Baru saja (HH:mm)"
 * - < 60 menit: "X mnt lalu (HH:mm)"
 * - < 24 jam: "X jam lalu (HH:mm)"
 * - selebihnya: "dd MMM, HH:mm"
 */
internal fun formatLastUpdatedTime(
    lastUpdatedEpochMs: Long,
    currentEpochMs: Long = System.currentTimeMillis()
): String {
    if (lastUpdatedEpochMs <= 0L) return "-"
    val diffMs = currentEpochMs - lastUpdatedEpochMs
    val timeFormatter = SimpleDateFormat("HH:mm", Locale("id", "ID"))
    val timeStr = timeFormatter.format(Date(lastUpdatedEpochMs))
    return when {
        diffMs < 60_000L -> "Baru saja ($timeStr)"
        diffMs < 3600_000L -> "${diffMs / 60_000L} mnt lalu ($timeStr)"
        diffMs < 86400_000L -> "${diffMs / 3600_000L} jam lalu ($timeStr)"
        else -> {
            val dateTimeFormatter = SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID"))
            dateTimeFormatter.format(Date(lastUpdatedEpochMs))
        }
    }
}

/**
 * Memeriksa apakah data lokasi telah usang / sinyal terputus (> 5 menit tidak ada pembaruan).
 */
internal fun isLocationDataStale(
    lastUpdatedEpochMs: Long,
    currentEpochMs: Long = System.currentTimeMillis(),
    staleThresholdMs: Long = 5 * 60_000L
): Boolean {
    if (lastUpdatedEpochMs <= 0L) return false
    return (currentEpochMs - lastUpdatedEpochMs) > staleThresholdMs
}

/**
 * Logika ketersediaan navigasi panah kompas:
 * Hanya aktif jika jarak target telah terdeteksi dan berada di bawah atau sama dengan 500 meter.
 */
internal fun isCompassNavigationAvailable(distanceMeters: Float?): Boolean {
    return distanceMeters != null && distanceMeters <= 500f
}

/**
 * Teks keterangan pembantu ketika navigasi panah belum aktif:
 * - null: "Menunggu deteksi lokasi dan jarak..."
 * - > 500m: "Navigasi panah aktif jika jarak berada di bawah 500 m"
 * - <= 500m: null (tidak memerlukan teks keterangan)
 */
internal fun getCompassNavigationHelperText(distanceMeters: Float?): String? {
    return when {
        distanceMeters == null -> "Menunggu deteksi lokasi dan jarak..."
        distanceMeters > 500f -> "Navigasi panah aktif jika jarak berada di bawah 500 m"
        else -> null
    }
}
