package com.haji2027.feature.settings.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.StatusAmberWarning
import com.haji2027.core.designsystem.theme.StatusRedError
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.designsystem.theme.TypographyButton
import com.haji2027.core.designsystem.theme.TypographyElderlyBody
import com.haji2027.core.designsystem.theme.TypographyElderlyTitle
import com.haji2027.feature.settings.battery.BatteryWhitelistCard
import com.haji2027.feature.settings.ota.ContentSource

// URL HTTPS publik resmi Kebijakan Privasi aplikasi
const val PRIVACY_POLICY_URL = "https://hadis.aismu.my.id/privacy-policy"

/**
 * Layar Pengaturan & Pembaruan Materi Manasik Over-The-Air (OTA) dengan verifikasi hash SHA-256.
 */
@Composable
fun SettingsScreen(
    viewModel: OtaViewModel,
    purgeViewModel: com.haji2027.feature.settings.purge.PurgeViewModel? = null,
    onNavigateToEmergency: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    var showPrivacyFallbackDialog by remember { mutableStateOf(false) }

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
                text = "Pengaturan & Pembaruan",
                style = TypographyElderlyTitle.copy(fontSize = 24.sp),
                color = PrimaryDarkNavy
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Kelola pembaruan materi manasik dan verifikasi keabsahan data tanpa instal ulang aplikasi.",
                style = TypographyElderlyBody,
                color = MutedTextSlate
            )

            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

            // Banner Notifikasi Pengguna
            if (uiState.userNotification != null) {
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
                                text = uiState.userNotification ?: "",
                                style = TypographyElderlyBody.copy(fontSize = 15.sp),
                                color = PrimaryDarkNavy
                            )
                        }

                        IconButton(onClick = { viewModel.dismissNotification() }) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup", tint = MutedTextSlate)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))
            }

            // Status & Hasil Pengecekan OTA
            when (val status = uiState.status) {
                is OtaStatus.Checking -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .background(SurfaceWhite)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .padding(HajjDimens.SpaceLarge),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = PrimaryTrustBlue,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Memeriksa pembaruan di server resmi...",
                                style = TypographyElderlyBody,
                                color = MutedTextSlate
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))
                }

                is OtaStatus.DownloadingAndVerifying -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .background(SurfaceWhite)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .padding(HajjDimens.SpaceLarge),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = AccentHajjGreen,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Mengunduh materi dan memverifikasi integritas hash SHA-256...",
                                style = TypographyElderlyBody,
                                color = MutedTextSlate,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))
                }

                is OtaStatus.UpdateAvailable -> {
                    val manifest = status.manifest
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .background(SurfaceWhite)
                            .border(2.dp, AccentHajjGreen, RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .padding(HajjDimens.SpaceMedium)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = AccentHajjGreen,
                                    modifier = Modifier.size(HajjDimens.IconMedium)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Pembaruan Materi Tersedia!",
                                    style = TypographyElderlyTitle.copy(fontSize = 20.sp),
                                    color = AccentHajjGreen
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Versi Baru: ${manifest.version} (Rilis: ${manifest.publishedDate})",
                                style = TypographyElderlyBody.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryDarkNavy
                            )

                            if (manifest.releaseNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Catatan: ${manifest.releaseNotes}",
                                    style = TypographyElderlyBody.copy(fontSize = 15.sp),
                                    color = MutedTextSlate
                                )
                            }

                            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

                            Button(
                                onClick = { viewModel.applyUpdate(manifest) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(HajjDimens.MinTouchTargetSize),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentHajjGreen),
                                shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Unduh & Terapkan Pembaruan",
                                    style = TypographyButton
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))
                }

                is OtaStatus.AlreadyUpToDate -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .background(SurfaceWhite)
                            .border(1.dp, AccentHajjGreen, RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .padding(HajjDimens.SpaceMedium)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AccentHajjGreen,
                                modifier = Modifier.size(HajjDimens.IconMedium)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Materi manasik Anda sudah paling mutakhir (Versi ${uiState.currentVersion}).",
                                style = TypographyElderlyBody,
                                color = PrimaryDarkNavy
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))
                }

                is OtaStatus.UpdateSuccess -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .background(SurfaceWhite)
                            .border(2.dp, AccentHajjGreen, RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .padding(HajjDimens.SpaceMedium)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AccentHajjGreen,
                                modifier = Modifier.size(HajjDimens.IconMedium)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Materi manasik berhasil diperbarui ke Versi ${status.version}!",
                                style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                                color = AccentHajjGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))
                }

                is OtaStatus.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .background(SurfaceWhite)
                            .border(2.dp, StatusRedError, RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .padding(HajjDimens.SpaceMedium)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = StatusRedError,
                                    modifier = Modifier.size(HajjDimens.IconMedium)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (status.isIntegrityError) "Pembaruan Ditolak!" else "Gagal Memeriksa",
                                    style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                                    color = StatusRedError
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = status.message,
                                style = TypographyElderlyBody.copy(fontSize = 15.sp),
                                color = MutedTextSlate
                            )

                            if (status.isIntegrityError) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Aplikasi tetap aman menggunakan materi bawaan (Layer 1) demi keabsahan manasik Anda.",
                                    style = TypographyElderlyBody.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    color = PrimaryDarkNavy
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))
                }

                OtaStatus.Idle -> {
                    // Idle state
                }
            }

            // Bagian Nomor Kontak Darurat Kloter & Maktab
            Spacer(modifier = Modifier.height(HajjDimens.SpaceExtraLarge))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                color = SurfaceWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(HajjDimens.SpaceMedium),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BackgroundSoftSky,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = null,
                                    tint = AccentHajjGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nomor Kontak Darurat Kloter",
                                style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                                color = PrimaryDarkNavy
                            )
                            Text(
                                text = "Daftar nomor darurat Saudi, PPIH, dan kontak rombongan",
                                style = TypographyElderlyBody.copy(fontSize = 14.sp),
                                color = MutedTextSlate
                            )
                        }
                    }

                    Button(
                        onClick = onNavigateToEmergency,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HajjDimens.MinTouchTargetSize),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentHajjGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Buka Kontak Darurat",
                            style = TypographyButton.copy(fontSize = 16.sp),
                            color = SurfaceWhite
                        )
                    }
                }
            }

            // Bagian Optimasi Baterai & Ketahanan Pelacakan OEM (FR-ONB-004 & TC-BAT-01)
            Spacer(modifier = Modifier.height(HajjDimens.SpaceExtraLarge))
            BatteryWhitelistCard()

            // Bagian Kebijakan Privasi & Transparansi Data
            Spacer(modifier = Modifier.height(HajjDimens.SpaceExtraLarge))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                color = SurfaceWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(HajjDimens.SpaceMedium),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BackgroundSoftSky,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = PrimaryTrustBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kebijakan Privasi",
                                style = TypographyElderlyTitle.copy(fontSize = 18.sp),
                                color = PrimaryDarkNavy
                            )
                            Text(
                                text = "Penjelasan penggunaan data lokasi GPS, kamera QR, dan penyimpanan lokal",
                                style = TypographyElderlyBody.copy(fontSize = 14.sp),
                                color = MutedTextSlate
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
                                context.startActivity(intent)
                            } catch (_: Throwable) {
                                showPrivacyFallbackDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HajjDimens.MinTouchTargetSize),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = PrimaryTrustBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Buka Kebijakan Privasi",
                            style = TypographyButton.copy(fontSize = 16.sp),
                            color = PrimaryDarkNavy
                        )
                    }
                }
            }

            // Bagian Hak Subjek Data: Pembersihan Total (Right to be Forgotten - TASK-18)
            if (purgeViewModel != null) {
                Spacer(modifier = Modifier.height(HajjDimens.SpaceExtraLarge))
                PurgeDataSection(viewModel = purgeViewModel)
            }
        }
    }

    if (showPrivacyFallbackDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyFallbackDialog = false },
            title = {
                Text(
                    text = "Kebijakan Privasi",
                    style = TypographyElderlyTitle,
                    color = PrimaryDarkNavy
                )
            },
            text = {
                Text(
                    text = "Panduan Haji 2027 menyimpan doa, tempat tersimpan, dan ceklis ibadah secara lokal di perangkat Anda. Lokasi GPS hanya dikirim ke server Firebase ketika Anda mengaktifkan pelacakan keluarga lewat kode QR, dan kamera hanya memindai QR secara lokal. Baca selengkapnya di $PRIVACY_POLICY_URL.",
                    style = TypographyElderlyBody,
                    color = MutedTextSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyFallbackDialog = false },
                    modifier = Modifier.height(HajjDimens.MinTouchTargetSize),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Tutup", style = TypographyButton, color = SurfaceWhite)
                }
            }
        )
    }
}
