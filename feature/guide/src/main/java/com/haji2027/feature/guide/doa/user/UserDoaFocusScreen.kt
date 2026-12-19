package com.haji2027.feature.guide.doa.user

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.feature.guide.doa.TextSizeScale

/**
 * Layar Mode Fokus Baca Doa Wukuf Arafah (Anti-Kantuk & Layar Tetap Menyala).
 * Menampilkan kartu doa satu per satu dengan teks besar dan kontras tinggi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDoaFocusScreen(
    viewModel: UserWukufPrayerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // KeepScreenOn: Mencegah layar mati selama membaca doa wukuf di Arafah
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var currentIndex by rememberSaveable { mutableStateOf(0) }
    var isFinished by rememberSaveable { mutableStateOf(false) }

    val multiplier = uiState.textSizeScale.multiplier

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSoftSky,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mode Fokus Doa Wukuf",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDarkNavy
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Keluar dari Mode Fokus",
                            tint = PrimaryDarkNavy
                        )
                    }
                },
                actions = {
                    // Tombol Pengatur Ukuran Huruf (A- / A+) di TopBar
                    OutlinedButton(
                        onClick = { viewModel.toggleTextSize() },
                        modifier = Modifier.padding(end = 8.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, PrimaryTrustBlue)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatSize,
                                contentDescription = "Ubah Ukuran Teks",
                                tint = PrimaryTrustBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (uiState.textSizeScale == TextSizeScale.NORMAL) "A+" else "A-",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryTrustBlue
                            )
                        }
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
        } else if (uiState.prayers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(HajjDimens.SpaceLarge),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Daftar doa wukuf masih kosong.",
                        fontSize = 16.sp,
                        color = MutedTextSlate
                    )
                    Button(
                        onClick = onNavigateBack,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Kembali ke Daftar Doa")
                    }
                }
            }
        } else if (isFinished) {
            // Layar Putaran Selesai (muncul setelah doa terakhir)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(HajjDimens.SpaceLarge),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.5.dp, AccentHajjGreen),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AccentHajjGreen,
                            modifier = Modifier.size(64.dp)
                        )

                        Text(
                            text = "Alhamdulillah",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryDarkNavy
                        )

                        Text(
                            text = "Satu putaran rangkaian doa wukuf telah selesai Anda baca.",
                            fontSize = 15.sp,
                            color = MutedTextSlate,
                            lineHeight = 22.sp
                        )

                        // Menampilkan teks: 'Sudah diulang X kali' (tepat di atas tombol ulangi)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = PrimaryTrustBlue.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sudah diulang ${uiState.loopCount} kali",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryDarkNavy
                            )
                        }

                        // Tombol 'Ulangi dari Awal' (menaikkan loopCount dan kembali ke kartu pertama)
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.incrementLoopCount()
                                currentIndex = 0
                                isFinished = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                                Text(
                                    text = "Ulangi dari Awal",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Tombol 'Selesai' (keluar dari mode fokus kembali ke daftar doa)
                        OutlinedButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Selesai",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryDarkNavy
                            )
                        }
                    }
                }
            }
        } else {
            val safeIndex = currentIndex.coerceIn(0, uiState.prayers.lastIndex)
            val prayer = uiState.prayers[safeIndex]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = HajjDimens.SpaceMedium, vertical = HajjDimens.SpaceSmall)
            ) {
                // Indikator: 'Doa X dari N'
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Doa ${safeIndex + 1} dari ${uiState.prayers.size}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryTrustBlue
                    )

                    if (uiState.loopCount > 0) {
                        Text(
                            text = "Putaran ke-${uiState.loopCount + 1}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MutedTextSlate
                        )
                    }
                }

                // Kartu Doa Besar Kontras Tinggi & Scrollable Vertikal
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.5.dp, BorderSubtle),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(HajjDimens.SpaceLarge),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (prayer.title.isNotBlank()) {
                            Text(
                                text = prayer.title,
                                fontSize = (20f * multiplier).sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryTrustBlue
                            )
                        }

                        Text(
                            text = prayer.content,
                            fontSize = (22f * multiplier).sp,
                            lineHeight = (36f * multiplier).sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryDarkNavy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tombol Bawah: 'Sebelumnya' dan 'Lanjut ke Doa Berikutnya'
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tombol 'Sebelumnya'
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (safeIndex > 0) {
                                currentIndex = safeIndex - 1
                            }
                        },
                        enabled = safeIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Sebelumnya",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Tombol 'Lanjut ke Doa Berikutnya'
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (safeIndex < uiState.prayers.lastIndex) {
                                currentIndex = safeIndex + 1
                            } else {
                                isFinished = true
                            }
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (safeIndex == uiState.prayers.lastIndex) AccentHajjGreen else PrimaryTrustBlue
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (safeIndex == uiState.prayers.lastIndex) "Selesai Putaran" else "Lanjut ke Doa Berikutnya",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceWhite
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
