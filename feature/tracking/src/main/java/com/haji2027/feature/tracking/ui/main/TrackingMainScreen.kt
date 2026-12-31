package com.haji2027.feature.tracking.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.haji2027.feature.tracking.domain.AndroidReverseGeocoder
import com.haji2027.feature.tracking.ui.TrackedPersonItem
import com.haji2027.feature.tracking.ui.TrackingTab
import com.haji2027.feature.tracking.ui.TrackingViewModel
import com.haji2027.feature.tracking.ui.compass.FamilyCompassScreen
import com.haji2027.feature.tracking.ui.consent.ConsentManagerScreen
import com.haji2027.feature.tracking.ui.family.TrackedFamilyScreen
import com.haji2027.feature.tracking.ui.scan.QrScanScreen
import com.haji2027.feature.tracking.ui.share.QrShareScreen

/**
 * Layar pusat fitur pelacakan keluarga (Hub Navigasi Utama, SCR-05, dan SCR-06).
 */
@Composable
fun TrackingMainScreen(
    viewModel: TrackingViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showLocationDisclosure by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        viewModel.setReverseGeocoder(AndroidReverseGeocoder(context))
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if ((hasFine || hasCoarse) && !uiState.isServiceRunning) {
            viewModel.startTrackingService(context)
        }
    }

    BackHandler(enabled = uiState.currentTab != TrackingTab.MAIN) {
        viewModel.navigateBack()
    }

    val locationPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.POST_NOTIFICATIONS
        )
    } else {
        arrayOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms: Map<String, Boolean> ->
        val fineGranted = perms[android.Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = perms[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            viewModel.startTrackingService(context)
        } else {
            viewModel.showFeedbackMessage("Izin akses lokasi diperlukan untuk mengaktifkan pelacakan keluarga.")
        }
    }

    val onStartTrackingWithPermission = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            viewModel.startTrackingService(context)
        } else {
            showLocationDisclosure = true
        }
    }

    LaunchedEffect(uiState.currentTab) {
        if (uiState.currentTab == TrackingTab.SHARE_QR) {
            val hasFine = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (hasFine || hasCoarse) {
                viewModel.startTrackingService(context)
            } else {
                showLocationDisclosure = true
            }
        }
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if ((hasFine || hasCoarse) && !uiState.isServiceRunning) {
            viewModel.startTrackingService(context)
        }
    }

    // Tidak ada polling otomatis: cukup satu batch read (di-cache 5 menit) saat layar dibuka.
    LaunchedEffect(Unit) {
        viewModel.refreshTrackedLocations()
    }

    when (uiState.currentTab) {
        TrackingTab.SHARE_QR -> {
            QrShareScreen(
                shareState = uiState.shareQrState,
                onGenerateNewCode = { viewModel.generateNewQrToken() },
                onClose = { viewModel.navigateBack() },
                isServiceRunning = uiState.isServiceRunning,
                modifier = modifier
            )
        }

        TrackingTab.SCAN_QR -> {
            QrScanScreen(
                claimState = uiState.claimQrState,
                onClaimToken = { qr, label -> viewModel.claimScannedQr(qr, label) },
                onResetClaimState = { viewModel.resetClaimState() },
                onBack = { viewModel.navigateBack() },
                onViewTrackedFamily = { viewModel.navigateTo(TrackingTab.TRACKED_FAMILY) },
                modifier = modifier
            )
        }

        TrackingTab.TRACKED_FAMILY -> {
            TrackedFamilyScreen(
                trackedPersons = uiState.trackedPersons,
                onLoadPositions = { viewModel.refreshTrackedLocations() },
                onRequestAllLocations = { viewModel.pingAllTrackedPersons() },
                onRequestLocation = { id -> viewModel.requestTrackedPersonLocation(id) },
                onNavigateToScan = { viewModel.navigateTo(TrackingTab.SCAN_QR) },
                onBack = { viewModel.navigateBack() },
                onDeletePerson = { id -> viewModel.removeTrackedPerson(id) },
                onNavigateToCompass = { person -> viewModel.openFamilyCompass(person) },
                onClaimQrImage = { qrPayload ->
                    viewModel.claimScannedQr(qrPayload, "Keluarga")
                    viewModel.navigateTo(TrackingTab.SCAN_QR)
                },
                modifier = modifier
            )
        }

        TrackingTab.CONSENT_LIST -> {
            ConsentManagerScreen(
                isServiceRunning = uiState.isServiceRunning,
                activeTrackers = uiState.activeTrackers,
                revokingTrackerId = uiState.revokingTrackerId,
                onRevokeConsent = { id -> viewModel.revokeConsent(id) },
                onStopAllTracking = { viewModel.stopAllTracking(context) },
                onStartTracking = onStartTrackingWithPermission,
                onBack = { viewModel.navigateBack() },
                onRefresh = { viewModel.refreshActiveTrackers() },
                modifier = modifier
            )
        }

        TrackingTab.MAIN -> {
            TrackingHubContent(
                isServiceRunning = uiState.isServiceRunning,
                activeTrackerCount = uiState.activeTrackers.size,
                trackedPersons = uiState.trackedPersons,
                feedbackMessage = uiState.userFeedbackMessage,
                onDismissFeedback = { viewModel.clearFeedbackMessage() },
                onStartTracking = onStartTrackingWithPermission,
                onStopTracking = { viewModel.stopAllTracking(context) },
                onNavigateToShare = { viewModel.navigateTo(TrackingTab.SHARE_QR) },
                onNavigateToScan = { viewModel.navigateTo(TrackingTab.SCAN_QR) },
                onNavigateToConsent = { viewModel.navigateTo(TrackingTab.CONSENT_LIST) },
                onNavigateToTracked = { viewModel.navigateTo(TrackingTab.TRACKED_FAMILY) },
                modifier = modifier
            )
        }

        TrackingTab.FAMILY_COMPASS -> {
            val target = uiState.activeCompassTarget
            if (target != null) {
                FamilyCompassScreen(
                    target = target,
                    currentLocation = uiState.currentLocation,
                    onBackClick = { viewModel.closeFamilyCompass() },
                    modifier = modifier
                )
            } else {
                viewModel.closeFamilyCompass()
            }
        }
    }

    if (showLocationDisclosure) {
        AlertDialog(
            onDismissRequest = { showLocationDisclosure = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = PrimaryTrustBlue,
                    modifier = Modifier.size(HajjDimens.IconLarge)
                )
            },
            title = {
                Text(
                    text = "Pengungkapan Akses Lokasi",
                    style = TypographyElderlyTitle,
                    color = PrimaryDarkNavy
                )
            },
            text = {
                Text(
                    text = "Panduan Haji 2027 mengumpulkan data lokasi GPS, termasuk saat aplikasi ditutup atau layar mati melalui layanan aktif di notifikasi, hanya untuk membagikan posisi Anda kepada anggota keluarga yang terhubung lewat kode QR. Anda dapat menghentikan berbagi lokasi atau mencabut izin keluarga kapan saja, serta menghapus seluruh data di menu Pengaturan.",
                    style = TypographyElderlyBody,
                    color = MutedTextSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLocationDisclosure = false
                        permissionLauncher.launch(locationPermissions)
                    },
                    modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentHajjGreen),
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                ) {
                    Text("Setuju & Lanjutkan", style = TypographyButton, color = SurfaceWhite)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showLocationDisclosure = false },
                    modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                ) {
                    Text("Nanti Saja", style = TypographyButton, color = PrimaryDarkNavy)
                }
            }
        )
    }
}

@Composable
private fun TrackingHubContent(
    isServiceRunning: Boolean,
    activeTrackerCount: Int,
    trackedPersons: List<TrackedPersonItem>,
    feedbackMessage: String?,
    onDismissFeedback: () -> Unit,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
    onNavigateToShare: () -> Unit,
    onNavigateToScan: () -> Unit,
    onNavigateToConsent: () -> Unit,
    onNavigateToTracked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = BackgroundSoftSky
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(HajjDimens.SpaceMedium)
                .verticalScroll(scrollState)
        ) {
            // Header Bar
            Text(
                text = "Pelacakan Keluarga",
                style = TypographyElderlyTitle.copy(fontSize = 24.sp),
                color = PrimaryDarkNavy
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Pantau dan bagikan koordinat lokasi secara aman, privat, dan hemat baterai di Tanah Suci.",
                style = TypographyElderlyBody,
                color = MutedTextSlate
            )

            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

            // Banner Pesan Feedback Pengguna
            if (feedbackMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                        .background(SurfaceWhite)
                        .border(1.dp, PrimaryTrustBlue, RoundedCornerShape(HajjDimens.CardCornerRadius))
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = PrimaryTrustBlue,
                                modifier = Modifier.size(HajjDimens.IconSmall)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = feedbackMessage,
                                style = TypographyElderlyBody.copy(fontSize = 15.sp),
                                color = PrimaryDarkNavy
                            )
                        }

                        IconButton(onClick = onDismissFeedback) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup", tint = MutedTextSlate)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))
            }

            // Kartu Ringkasan Status Layanan Lokasi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                    .background(SurfaceWhite)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius))
                    .padding(HajjDimens.SpaceMedium)
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GpsFixed,
                                contentDescription = null,
                                tint = if (isServiceRunning) AccentHajjGreen else MutedTextSlate,
                                modifier = Modifier.size(HajjDimens.IconMedium)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Layanan Lokasi",
                                style = TypographyElderlyBody.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryDarkNavy
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isServiceRunning) AccentHajjGreen.copy(alpha = 0.15f)
                                    else StatusAmberWarning.copy(alpha = 0.15f)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isServiceRunning) "Aktif" else "Mati",
                                style = TypographyElderlyBody.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isServiceRunning) AccentHajjGreen else StatusAmberWarning
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isServiceRunning) {
                            "Layanan latar belakang aktif memperbarui posisi ke antrean data privasi."
                        } else {
                            "Layanan sedang mati. Aktifkan agar keluarga dapat memantau saat Anda membutuhkan."
                        },
                        style = TypographyElderlyBody.copy(fontSize = 15.sp),
                        color = MutedTextSlate
                    )

                    Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

                    Button(
                        onClick = if (isServiceRunning) onStopTracking else onStartTracking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HajjDimens.MinTouchTargetSize),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isServiceRunning) StatusRedError else AccentHajjGreen
                        ),
                        shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                    ) {
                        Text(
                            text = if (isServiceRunning) "Hentikan Layanan Lokasi" else "Aktifkan Layanan Lokasi",
                            style = TypographyButton
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))

            // Menu Navigasi Fitur Utama
            Text(
                text = "Pilihan Fitur:",
                style = TypographyElderlyBody.copy(fontWeight = FontWeight.Bold),
                color = PrimaryDarkNavy
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(HajjDimens.SpaceMedium)) {
                TrackingHubMenuCard(
                    title = "Keluarga yang Saya Lacak",
                    subtitle = "Pantau lokasi keluarga di Tanah Suci, nama tempat, dan navigasi jalan kaki Google Maps.",
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    badgeText = "${trackedPersons.size} Dipantau",
                    onClick = onNavigateToTracked
                )

                TrackingHubMenuCard(
                    title = "Bagikan Lokasi Saya",
                    subtitle = "Tampilkan kode QR 5 menit untuk dipindai oleh keluarga (SCR-05).",
                    icon = Icons.Default.QrCode,
                    badgeText = "QR 5 Menit",
                    onClick = onNavigateToShare
                )

                TrackingHubMenuCard(
                    title = "Pindai QR Keluarga",
                    subtitle = "Pindai kode QR atau tempel token untuk memantau anggota keluarga.",
                    icon = Icons.Default.QrCodeScanner,
                    badgeText = "Pindai / Input",
                    onClick = onNavigateToScan
                )

                TrackingHubMenuCard(
                    title = "Siapa yang Melacak Saya",
                    subtitle = "Kelola izin dan daftar keluarga yang dapat melihat lokasi Anda (SCR-06).",
                    icon = Icons.Default.Security,
                    badgeText = "$activeTrackerCount Keluarga",
                    onClick = onNavigateToConsent
                )
            }
        }
    }
}

@Composable
private fun TrackingHubMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
            .background(SurfaceWhite)
            .border(1.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius))
            .clickable(onClick = onClick)
            .padding(HajjDimens.SpaceMedium)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimaryTrustBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryTrustBlue,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                        color = PrimaryDarkNavy,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BorderSubtle.copy(alpha = 0.5f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = TypographyElderlyBody.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = PrimaryDarkNavy,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = subtitle,
                    style = TypographyElderlyBody.copy(fontSize = 14.sp),
                    color = MutedTextSlate
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MutedTextSlate,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
