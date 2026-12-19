package com.haji2027.feature.guide.doa.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import com.haji2027.core.model.UserWukufPrayer

/**
 * Layar Daftar Doa Pribadi Wukuf Arafah.
 * Menyediakan pengurutan, penambahan, pengubahan, penghapusan doa, serta titik masuk Mode Fokus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDoaListScreen(
    viewModel: UserWukufPrayerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPrayer by remember { mutableStateOf<UserWukufPrayer?>(null) }
    var prayerToDelete by remember { mutableStateOf<UserWukufPrayer?>(null) }

    if (showAddDialog) {
        UserDoaFormDialog(
            initialPrayer = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, content ->
                viewModel.addPrayer(title, content)
                showAddDialog = false
            }
        )
    }

    if (editingPrayer != null) {
        UserDoaFormDialog(
            initialPrayer = editingPrayer,
            onDismiss = { editingPrayer = null },
            onConfirm = { title, content ->
                editingPrayer?.let {
                    viewModel.updatePrayer(it.copy(title = title, content = content))
                }
                editingPrayer = null
            }
        )
    }

    if (prayerToDelete != null) {
        AlertDialog(
            onDismissRequest = { prayerToDelete = null },
            title = {
                Text(
                    text = "Hapus Doa?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryDarkNavy
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin menghapus doa '${prayerToDelete?.title?.ifBlank { "ini" }}' dari daftar wukuf?",
                    fontSize = 14.sp,
                    color = PrimaryDarkNavy,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        prayerToDelete?.let { viewModel.deletePrayer(it.id) }
                        prayerToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRedError),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Hapus", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { prayerToDelete = null },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Batal", color = MutedTextSlate)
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
                        text = "Daftar Doa Saya",
                        fontSize = 20.sp,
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
                            contentDescription = "Kembali ke Beranda",
                            tint = PrimaryDarkNavy
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = PrimaryTrustBlue,
                contentColor = SurfaceWhite,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Text(text = "Tambah Doa", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceWhite,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HajjDimens.SpaceMedium, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onNavigateToFocus,
                        enabled = uiState.prayers.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentHajjGreen,
                            disabledContainerColor = BorderSubtle
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Mulai Baca Doa Wukuf (Mode Fokus)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.prayers.isNotEmpty()) SurfaceWhite else MutedTextSlate
                            )
                        }
                    }
                }
            }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(
                    start = HajjDimens.SpaceMedium,
                    end = HajjDimens.SpaceMedium,
                    top = HajjDimens.SpaceSmall,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Keterangan / Subjudul
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderSubtle)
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
                                contentDescription = null,
                                tint = PrimaryTrustBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Masukkan daftar doa Anda yang mau Anda baca saat wukuf di Arafah.",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = PrimaryDarkNavy,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }

                // Kondisi Kosong (Empty State)
                if (uiState.prayers.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoStories,
                                    contentDescription = null,
                                    tint = PrimaryTrustBlue,
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = "Belum Ada Doa Wukuf",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryDarkNavy
                                )
                                Text(
                                    text = "Daftar doa masih kosong. Anda dapat menyusun doa pribadi atau memuat doa sunnah dari Nabi Muhammad shallallahu 'alaihi wa sallam.",
                                    fontSize = 14.sp,
                                    color = MutedTextSlate,
                                    lineHeight = 20.sp
                                )
                                Button(
                                    onClick = { viewModel.loadSunnahRecommendations() },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Muat Rekomendasi Doa Arafah",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showAddDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "+ Tambah Doa",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = PrimaryDarkNavy
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Daftar Kartu Doa
                    itemsIndexed(
                        items = uiState.prayers,
                        key = { _, item -> item.id }
                    ) { index, prayer ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, BorderSubtle),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(HajjDimens.SpaceMedium),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Nomor Indeks Rapi 1 sampai N
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(
                                                color = PrimaryTrustBlue.copy(alpha = 0.12f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryTrustBlue
                                        )
                                    }

                                    Text(
                                        text = prayer.title.ifBlank { "Doa #${index + 1}" },
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryDarkNavy,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = prayer.content,
                                    fontSize = 14.sp,
                                    color = PrimaryDarkNavy,
                                    lineHeight = 20.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    thickness = 0.5.dp,
                                    color = BorderSubtle
                                )

                                // Aksi langsung ramah lansia (target sentuh >= 48dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.moveUp(prayer.id) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Pindah ke Atas",
                                            tint = if (index > 0) PrimaryDarkNavy else BorderSubtle
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.moveDown(prayer.id) },
                                        enabled = index < uiState.prayers.lastIndex,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = "Pindah ke Bawah",
                                            tint = if (index < uiState.prayers.lastIndex) PrimaryDarkNavy else BorderSubtle
                                        )
                                    }

                                    IconButton(
                                        onClick = { editingPrayer = prayer },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Doa",
                                            tint = PrimaryTrustBlue
                                        )
                                    }

                                    IconButton(
                                        onClick = { prayerToDelete = prayer },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Hapus Doa",
                                            tint = StatusRedError
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tombol Muat Rekomendasi Tambahan di bawah daftar
                    item {
                        OutlinedButton(
                            onClick = { viewModel.loadSunnahRecommendations() },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "+ Muat Rekomendasi Doa Arafah",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryTrustBlue
                            )
                        }
                    }
                }
            }
        }
    }
}
