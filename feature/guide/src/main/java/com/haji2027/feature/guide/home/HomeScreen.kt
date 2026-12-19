package com.haji2027.feature.guide.home

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.StatusRedError
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.feature.guide.home.components.BigActionButton
import com.haji2027.feature.guide.home.components.HomeDateHeader
import com.haji2027.feature.guide.home.components.HomeDaySummaryCard

/**
 * Layar SCR-01: Beranda Utama ("Hari Ini").
 * Menyajikan konteks waktu ibadah instan, progres checklist, dan 3 tombol aksi raksasa ramah lansia.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToGuide: (dayId: String) -> Unit,
    onNavigateToStages: () -> Unit,
    onNavigateToPlaces: () -> Unit,
    onNavigateToTracking: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDoaCatalog: () -> Unit = {},
    onNavigateToEmergency: () -> Unit = {},
    onNavigateToUserDoaList: () -> Unit = {},
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState()
) {
    val uiState by viewModel.uiState.collectAsState()

    HomeScreenContent(
        uiState = uiState,
        onNavigateToGuide = onNavigateToGuide,
        onNavigateToStages = onNavigateToStages,
        onNavigateToPlaces = onNavigateToPlaces,
        onNavigateToTracking = onNavigateToTracking,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToDoaCatalog = onNavigateToDoaCatalog,
        onNavigateToEmergency = onNavigateToEmergency,
        onNavigateToUserDoaList = onNavigateToUserDoaList,
        onExitApp = onExitApp,
        modifier = modifier,
        scrollState = scrollState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    onNavigateToGuide: (dayId: String) -> Unit,
    onNavigateToStages: () -> Unit,
    onNavigateToPlaces: () -> Unit,
    onNavigateToTracking: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDoaCatalog: () -> Unit = {},
    onNavigateToEmergency: () -> Unit = {},
    onNavigateToUserDoaList: () -> Unit = {},
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState()
) {
    var showExitDialog by remember { mutableStateOf(false) }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = {
                Text(
                    text = "Matikan aplikasi?",
                    color = PrimaryDarkNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Jika aplikasi dimatikan, pembaruan posisi dan pelacakan keluarga terhenti seketika. Keluarga Anda tidak dapat memantau lokasi Anda.",
                    color = PrimaryDarkNavy,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitApp()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRedError),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Matikan Aplikasi",
                        color = SurfaceWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showExitDialog = false },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Batal",
                        color = MutedTextSlate
                    )
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSoftSky,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Panduan Haji 2027",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDarkNavy
                    )
                },
                actions = {
                    // Tombol Pengaturan Aksesibel (Target Sentuh >= 56dp)
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Pengaturan Aplikasi",
                            tint = PrimaryDarkNavy
                        )
                    }

                    // Tombol Matikan App di sebelah Tombol Pengaturan
                    IconButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = "Matikan Aplikasi",
                            tint = StatusRedError
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryDarkNavy)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .padding(horizontal = HajjDimens.SpaceMedium, vertical = HajjDimens.SpaceSmall),
                verticalArrangement = Arrangement.spacedBy(HajjDimens.SpaceMedium)
            ) {
                // 1. Header Status Tanggal Tanah Suci
                HomeDateHeader(
                    hijriDateFormatted = uiState.hijriDateFormatted,
                    gregorianDateFormatted = uiState.gregorianDateFormatted,
                    appliedOffsetDays = uiState.appliedOffsetDays
                )

                // 2. Kartu Rangkuman Ibadah Hari Ini
                HomeDaySummaryCard(
                    day = uiState.activeDay,
                    isPeakHajj = uiState.isHajjPeakActive,
                    totalSteps = uiState.totalStepsToday,
                    completedSteps = uiState.completedStepsToday,
                    progressPercentage = uiState.progressPercentage,
                    progressFraction = uiState.progressFraction,
                    onClick = {
                        uiState.activeDay?.let { onNavigateToGuide(it.dayId) }
                    }
                )

                // 3. Tombol Aksi Raksasa Ramah Lansia & Simulasi Manasik
                BigActionButton(
                    icon = Icons.Default.MenuBook,
                    title = "Panduan Hari Ini",
                    subtitle = "Buka rangkaian ibadah & doa hari ini",
                    onClick = {
                        uiState.activeDay?.let { onNavigateToGuide(it.dayId) }
                    }
                )

                BigActionButton(
                    icon = Icons.Default.EditNote,
                    title = "Daftar Doa Saya",
                    subtitle = "Masukkan daftar doa Anda yang mau Anda baca saat wukuf di Arafah.",
                    onClick = onNavigateToUserDoaList
                )

                BigActionButton(
                    icon = Icons.Default.AutoStories,
                    title = "Kumpulan Doa & Zikir",
                    subtitle = "Doa & zikir haji dan umrah",
                    onClick = onNavigateToDoaCatalog
                )

                BigActionButton(
                    icon = Icons.Default.Call,
                    title = "Nomor & Kontak Darurat",
                    subtitle = "Ambulans, Polisi, Hotline PPIH & Petugas Kloter",
                    onClick = onNavigateToEmergency
                )

                BigActionButton(
                    icon = Icons.AutoMirrored.Filled.ViewList,
                    title = "Semua Tahapan (Simulasi)",
                    subtitle = "Pilih & pelajari 10 tahap dari persiapan hingga Tasyrik",
                    onClick = onNavigateToStages
                )

                BigActionButton(
                    icon = Icons.Default.Place,
                    title = "Tempat Saya",
                    subtitle = "Arah kembali ke Hotel, Pintu, & Tenda",
                    onClick = onNavigateToPlaces
                )

                BigActionButton(
                    icon = Icons.Default.People,
                    title = "Lacak Keluarga",
                    subtitle = "Pantau posisi kerabat & bagikan lokasi",
                    onClick = onNavigateToTracking
                )

                // 4. Banner Bantuan Darurat
                EmergencyHelpBanner(onClick = onNavigateToEmergency)
            }
        }
    }
}

@Composable
private fun EmergencyHelpBanner(onClick: () -> Unit = {}) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = HajjDimens.SpaceSmall)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HajjDimens.SpaceMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Bantuan",
                tint = PrimaryDarkNavy,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = "Butuh bantuan darurat? Hubungi Ketua Rombongan atau Petugas Haji Indonesia terdekat.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MutedTextSlate,
                lineHeight = 20.sp
            )
        }
    }
}
