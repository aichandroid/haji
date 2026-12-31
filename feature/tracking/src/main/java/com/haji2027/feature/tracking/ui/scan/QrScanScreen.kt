package com.haji2027.feature.tracking.ui.scan

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.StatusRedError
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.designsystem.theme.TypographyButton
import com.haji2027.core.designsystem.theme.TypographyElderlyBody
import com.haji2027.core.designsystem.theme.TypographyElderlyTitle
import com.haji2027.feature.tracking.ui.ClaimQrState
import com.haji2027.feature.tracking.ui.components.decodeQrFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Mode input pemindaian QR token pasangan.
 */
enum class ScanMode {
    CAMERA,
    MANUAL
}

/**
 * Layar pemindaian atau input teks QR token pasangan pelacakan keluarga.
 * Mendukung pemindaian langsung via CameraX & ML Kit serta opsi input manual.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrScanScreen(
    claimState: ClaimQrState,
    onClaimToken: (qrInput: String, label: String) -> Unit,
    onResetClaimState: () -> Unit,
    onBack: () -> Unit,
    onViewTrackedFamily: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var scanMode by remember { mutableStateOf(ScanMode.CAMERA) }
    var qrInput by remember { mutableStateOf("") }
    var trackerLabel by remember { mutableStateOf("") }
    var isCameraScannedSuccess by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val quickLabels = listOf("Anak", "Istri", "Suami", "Adik/Kakak", "Menantu", "Keluarga")
    val qrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeQrFromUri(context, uri) }
                if (decoded != null) {
                    qrInput = decoded
                    scanMode = ScanMode.MANUAL
                    isCameraScannedSuccess = false
                    Toast.makeText(
                        context,
                        "Kode QR berhasil dibaca dari gambar.",
                        Toast.LENGTH_SHORT
                    ).show()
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

    Surface(
        modifier = modifier.fillMaxSize(),
        color = BackgroundSoftSky
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(HajjDimens.SpaceMedium)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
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

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Pindai QR Lokasi",
                    style = TypographyElderlyTitle,
                    color = PrimaryDarkNavy
                )
            }

            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

            if (claimState is ClaimQrState.Success) {
                // Tampilan Sukses Pairing
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                        .background(SurfaceWhite)
                        .border(2.dp, AccentHajjGreen, RoundedCornerShape(HajjDimens.CardCornerRadius))
                        .padding(HajjDimens.SpaceLarge),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Sukses",
                            tint = AccentHajjGreen,
                            modifier = Modifier.size(HajjDimens.IconHero)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Pelacakan Terhubung",
                            style = TypographyElderlyTitle,
                            color = AccentHajjGreen
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = claimState.message,
                            style = TypographyElderlyBody,
                            color = MutedTextSlate
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ID Target: ${claimState.targetUserId}",
                            style = TypographyElderlyBody.copy(fontSize = 14.sp),
                            color = MutedTextSlate
                        )

                        Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))

                        Button(
                            onClick = {
                                onResetClaimState()
                                onViewTrackedFamily()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HajjDimens.MinTouchTargetSize),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentHajjGreen),
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                        ) {
                            Text(
                                text = "Lihat Lokasi & Navigasi",
                                style = TypographyButton
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                onResetClaimState()
                                onBack()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                        ) {
                            Text(
                                text = "Kembali ke Menu Utama",
                                style = TypographyElderlyBody.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryDarkNavy
                                )
                            )
                        }
                    }
                }
            } else {
                // Tab Mode Selector (Kamera vs Input Manual)
                TabRow(
                    selectedTabIndex = if (scanMode == ScanMode.CAMERA) 0 else 1,
                    containerColor = SurfaceWhite,
                    contentColor = PrimaryDarkNavy,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(
                                tabPositions[if (scanMode == ScanMode.CAMERA) 0 else 1]
                            ),
                            color = PrimaryTrustBlue,
                            height = 3.dp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                        .border(1.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius))
                ) {
                    Tab(
                        selected = scanMode == ScanMode.CAMERA,
                        onClick = { scanMode = ScanMode.CAMERA },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (scanMode == ScanMode.CAMERA) PrimaryTrustBlue else MutedTextSlate
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Pindai Kamera",
                                    style = TypographyElderlyBody.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (scanMode == ScanMode.CAMERA) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (scanMode == ScanMode.CAMERA) PrimaryDarkNavy else MutedTextSlate
                                )
                            }
                        },
                        modifier = Modifier.height(HajjDimens.MinTouchTargetSize)
                    )

                    Tab(
                        selected = scanMode == ScanMode.MANUAL,
                        onClick = { scanMode = ScanMode.MANUAL },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (scanMode == ScanMode.MANUAL) PrimaryTrustBlue else MutedTextSlate
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Input Manual",
                                    style = TypographyElderlyBody.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (scanMode == ScanMode.MANUAL) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (scanMode == ScanMode.MANUAL) PrimaryDarkNavy else MutedTextSlate
                                )
                            }
                        },
                        modifier = Modifier.height(HajjDimens.MinTouchTargetSize)
                    )
                }

                Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

                // Bagian Pilihan Kamera atau Manual
                when (scanMode) {
                    ScanMode.CAMERA -> {
                        CameraQrScannerView(
                            onQrDetected = { qrString ->
                                qrInput = qrString
                                isCameraScannedSuccess = true
                            },
                            isPaused = isCameraScannedSuccess,
                            onRescanRequested = {
                                isCameraScannedSuccess = false
                                qrInput = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                        )

                        if (isCameraScannedSuccess && qrInput.isNotBlank()) {
                            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

                            // Kartu Indikator Hijau Sukses Pemindaian
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                                    .background(SurfaceWhite)
                                    .border(2.dp, AccentHajjGreen, RoundedCornerShape(HajjDimens.CardCornerRadius))
                                    .padding(HajjDimens.SpaceMedium)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Berhasil",
                                        tint = AccentHajjGreen,
                                        modifier = Modifier.size(HajjDimens.IconMedium)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kode QR Berhasil Dipindai",
                                            style = TypographyElderlyBody.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            ),
                                            color = AccentHajjGreen
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = qrInput,
                                            style = TypographyElderlyBody.copy(fontSize = 13.sp),
                                            color = MutedTextSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ScanMode.MANUAL -> {
                        Text(
                            text = "Tempelkan kode QR jemaah (skema hajj2027://pair?...) dan tentukan hubungan keluarga untuk mulai memantau lokasi:",
                            style = TypographyElderlyBody,
                            color = MutedTextSlate,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

                        OutlinedTextField(
                            value = qrInput,
                            onValueChange = { qrInput = it },
                            label = {
                                Text(
                                    text = "Teks Kode Pasangan / QR",
                                    style = TextStyle(color = PrimaryDarkNavy, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "hajj2027://pair?t=...&u=...",
                                    style = TextStyle(color = MutedTextSlate.copy(alpha = 0.7f), fontSize = 15.sp)
                                )
                            },
                            textStyle = TextStyle(
                                color = PrimaryDarkNavy,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = PrimaryDarkNavy,
                                unfocusedTextColor = PrimaryDarkNavy,
                                focusedContainerColor = SurfaceWhite,
                                unfocusedContainerColor = SurfaceWhite,
                                cursorColor = PrimaryTrustBlue,
                                selectionColors = TextSelectionColors(
                                    handleColor = PrimaryTrustBlue,
                                    backgroundColor = PrimaryTrustBlue.copy(alpha = 0.3f)
                                ),
                                focusedBorderColor = PrimaryTrustBlue,
                                unfocusedBorderColor = BorderSubtle,
                                focusedLabelColor = PrimaryTrustBlue,
                                unfocusedLabelColor = MutedTextSlate,
                                focusedPlaceholderColor = MutedTextSlate.copy(alpha = 0.7f),
                                unfocusedPlaceholderColor = MutedTextSlate.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceWhite, RoundedCornerShape(HajjDimens.CardCornerRadius)),
                            minLines = 2,
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

                OutlinedButton(
                    onClick = { qrImagePicker.launch("image/*") },
                    enabled = claimState !is ClaimQrState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HajjDimens.MinTouchTargetSize),
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(HajjDimens.IconSmall),
                        tint = PrimaryTrustBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ambil Gambar QR dari Penyimpanan",
                        style = TypographyButton.copy(color = PrimaryTrustBlue)
                    )
                }

                Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

                // Bagian Identitas Pemindai (Ditampilkan pada kedua mode)
                Text(
                    text = "Identitas Anda sebagai Pemantau:",
                    style = TypographyElderlyBody.copy(fontWeight = FontWeight.Bold),
                    color = PrimaryDarkNavy,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Tulis nama atau panggilan Anda (contoh: Budi (Anak) atau Siti (Istri)) agar jemaah yang Anda pantau tahu siapa yang melacaknya.",
                    style = TypographyElderlyBody.copy(fontSize = 14.sp),
                    color = MutedTextSlate,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = trackerLabel,
                    onValueChange = { trackerLabel = it },
                    label = {
                        Text(
                            text = "Nama / Identitas Anda",
                            style = TextStyle(color = PrimaryDarkNavy, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        )
                    },
                    placeholder = {
                        Text(
                            text = "Contoh: Budi (Anak), Siti (Istri)",
                            style = TextStyle(color = MutedTextSlate.copy(alpha = 0.7f), fontSize = 16.sp)
                        )
                    },
                    textStyle = TextStyle(
                        color = PrimaryDarkNavy,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PrimaryDarkNavy,
                        unfocusedTextColor = PrimaryDarkNavy,
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        cursorColor = PrimaryTrustBlue,
                        selectionColors = TextSelectionColors(
                            handleColor = PrimaryTrustBlue,
                            backgroundColor = PrimaryTrustBlue.copy(alpha = 0.3f)
                        ),
                        focusedBorderColor = PrimaryTrustBlue,
                        unfocusedBorderColor = BorderSubtle,
                        focusedLabelColor = PrimaryTrustBlue,
                        unfocusedLabelColor = MutedTextSlate,
                        focusedPlaceholderColor = MutedTextSlate.copy(alpha = 0.7f),
                        unfocusedPlaceholderColor = MutedTextSlate.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite, RoundedCornerShape(HajjDimens.CardCornerRadius)),
                    singleLine = true,
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Tombol Cepat Pilihan Label (Memudahkan Pengguna)
                Text(
                    text = "Pilihan cepat hubungan:",
                    style = TypographyElderlyBody.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = MutedTextSlate,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickLabels.forEach { label ->
                        val isSelected = trackerLabel == label || trackerLabel.endsWith("($label)")
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                trackerLabel = if (trackerLabel.isBlank()) {
                                    label
                                } else if (trackerLabel.endsWith("($label)")) {
                                    trackerLabel
                                } else if (trackerLabel.contains("(") && trackerLabel.endsWith(")")) {
                                    trackerLabel.substringBefore("(").trim() + " ($label)"
                                } else {
                                    "${trackerLabel.trim()} ($label)"
                                }
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = TypographyElderlyBody.copy(
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceWhite,
                                labelColor = PrimaryDarkNavy,
                                selectedContainerColor = PrimaryTrustBlue,
                                selectedLabelColor = SurfaceWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = BorderSubtle,
                                selectedBorderColor = PrimaryTrustBlue
                            )
                        )
                    }
                }

                // Tampilan Pesan Error Klaim
                if (claimState is ClaimQrState.Error) {
                    Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .background(SurfaceWhite)
                            .border(1.dp, StatusRedError, RoundedCornerShape(HajjDimens.CardCornerRadius))
                            .padding(HajjDimens.SpaceMedium)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = StatusRedError,
                                modifier = Modifier.size(HajjDimens.IconSmall)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = claimState.message,
                                style = TypographyElderlyBody.copy(fontSize = 16.sp),
                                color = StatusRedError
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))

                // Tombol Hubungkan Pelacakan
                Button(
                    onClick = { onClaimToken(qrInput, trackerLabel) },
                    enabled = claimState !is ClaimQrState.Loading && qrInput.isNotBlank() && trackerLabel.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HajjDimens.MinTouchTargetSize),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue),
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
                ) {
                    if (claimState is ClaimQrState.Loading) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Memproses…", style = TypographyButton)
                    } else {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(HajjDimens.IconSmall)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Hubungkan Pelacakan",
                            style = TypographyButton
                        )
                    }
                }
            }
        }
    }
}
