package com.haji2027.feature.guide.doa

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AmiriQuranFontFamily
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.model.DoaItem

/**
 * Layar Kumpulan Doa dan Dzikir Saat Haji dan Umroh.
 * Memuat doa-doa shahih sesuai sunnah bersumber dari almanhaj.or.id, muslim.or.id, dan rumaysho.com.
 * Didesain ramah lansia dengan target sentuh >= 48dp, pembesar huruf, dan ekspansi instan di tempat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoaCatalogScreen(
    viewModel: DoaCatalogViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val multiplier = uiState.textSizeScale.multiplier
    val context = LocalContext.current
    val audioPlayer = remember { DoaAudioPlayer(context) }
    var playingDoaId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { audioPlayer.stop() } }
    LaunchedEffect(uiState.doaList, uiState.expandedDoaId) {
        val playingId = playingDoaId ?: return@LaunchedEffect
        if (uiState.expandedDoaId != playingId || uiState.doaList.none { it.id == playingId }) {
            audioPlayer.stop()
            playingDoaId = null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSoftSky,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Kumpulan Doa & Zikir",
                        fontSize = (19f * multiplier).sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDarkNavy,
                        maxLines = 1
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
                actions = {
                    // Tombol Toggle Ukuran Huruf (Aksesibilitas Lansia)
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
                                text = uiState.textSizeScale.label,
                                fontSize = 12.sp,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 1. Bilah Pencarian (Search Bar)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .padding(horizontal = HajjDimens.SpaceMedium, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.onSearchQueryChange(it) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryTrustBlue,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        cursorColor = PrimaryTrustBlue
                    ),
                    placeholder = {
                        Text(
                            text = "Cari doa, zikir, atau terjemahan...",
                            color = MutedTextSlate,
                            fontSize = 15.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Ikon Cari",
                            tint = PrimaryDarkNavy
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { viewModel.onSearchQueryChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Hapus Pencarian",
                                    tint = MutedTextSlate
                                )
                            }
                        }
                    },
                    singleLine = true
                )
            }

            // 2. Baris Filter Chips Kategori
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = HajjDimens.SpaceMedium, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.categories.forEach { category ->
                    val isSelected = uiState.selectedCategory.equals(category, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.onCategorySelect(category) },
                        label = {
                            Text(
                                text = category,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryTrustBlue,
                            selectedLabelColor = SurfaceWhite,
                            containerColor = SurfaceWhite,
                            labelColor = PrimaryDarkNavy
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) PrimaryTrustBlue else BorderSubtle
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.height(44.dp)
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

            // 3. Daftar Kartu Doa
            if (uiState.doaList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(HajjDimens.SpaceLarge),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MutedTextSlate,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Doa tidak ditemukan",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryDarkNavy
                        )
                        Text(
                            text = "Coba gunakan kata kunci lain atau pilih kategori 'Semua'.",
                            fontSize = 14.sp,
                            color = MutedTextSlate,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(HajjDimens.SpaceMedium),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.doaList,
                        key = { it.id }
                    ) { doa ->
                        val isExpanded = uiState.expandedDoaId == doa.id
                        DoaCatalogCard(
                            doa = doa,
                            isExpanded = isExpanded,
                            multiplier = multiplier,
                            isPlaying = playingDoaId == doa.id,
                            onToggleExpand = {
                                if (playingDoaId != null) {
                                    audioPlayer.stop()
                                    playingDoaId = null
                                }
                                viewModel.toggleExpandDoa(doa.id)
                            },
                            onPlayToggle = {
                                if (playingDoaId == doa.id) {
                                    audioPlayer.stop()
                                    playingDoaId = null
                                } else {
                                    val started = audioPlayer.play(doa.id) {
                                        if (playingDoaId == doa.id) playingDoaId = null
                                    }
                                    playingDoaId = if (started) doa.id else null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Komponen Kartu Doa Individual yang dapat dilipat dan diperluas.
 */
@Composable
fun DoaCatalogCard(
    doa: DoaItem,
    isExpanded: Boolean,
    multiplier: Float,
    isPlaying: Boolean,
    onToggleExpand: () -> Unit,
    onPlayToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) PrimaryTrustBlue else BorderSubtle
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HajjDimens.SpaceMedium),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Baris Judul & Kategori
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Badge Kategori
                    Box(
                        modifier = Modifier
                            .background(
                                color = PrimaryTrustBlue.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = doa.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTrustBlue
                        )
                    }

                    // Judul Doa
                    Text(
                        text = doa.title,
                        fontSize = (17f * multiplier).sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDarkNavy
                    )
                }

                // Tombol Panah Buka/Tutup
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Tutup bacaan doa" else "Buka bacaan doa lengkap",
                        tint = if (isExpanded) PrimaryTrustBlue else MutedTextSlate
                    )
                }
            }

            // Cuplikan Teks Arab Ringkas jika belum di-expand
            if (!isExpanded) {
                Text(
                    text = doa.arabicText,
                    fontSize = (20f * multiplier).sp,
                    lineHeight = (32f * multiplier).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryDarkNavy,
                    fontFamily = AmiriQuranFontFamily,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(textDirection = TextDirection.Rtl),
                    maxLines = 1
                )

                Text(
                    text = "Ketuk untuk membuka bacaan lengkap & terjemahan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = PrimaryTrustBlue
                )
            }

            // Konten Detail jika di-expand
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

                    // 1. Teks Arab Penuh (Font Amiri Quran)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = BackgroundSoftSky.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(HajjDimens.SpaceMedium),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Teks Arab:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MutedTextSlate
                            )
                            IconButton(
                                onClick = onPlayToggle,
                                modifier = Modifier.size(HajjDimens.MinTouchTargetSize)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Hentikan audio doa" else "Putar audio doa",
                                    tint = PrimaryTrustBlue
                                )
                            }
                        }

                        Text(
                            text = doa.arabicText,
                            fontSize = (26f * multiplier).sp,
                            lineHeight = (44f * multiplier).sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryDarkNavy,
                            fontFamily = AmiriQuranFontFamily,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth(),
                            style = TextStyle(textDirection = TextDirection.Rtl)
                        )
                    }

                    // 2. Transliterasi Latin
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Cara Membaca (Latin):",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTrustBlue
                        )
                        Text(
                            text = doa.latinTransliteration,
                            fontSize = (16f * multiplier).sp,
                            lineHeight = (24f * multiplier).sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryDarkNavy
                        )
                    }

                    // 3. Terjemahan Bahasa Indonesia
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Artinya:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedTextSlate
                        )
                        Text(
                            text = doa.translationId,
                            fontSize = (15f * multiplier).sp,
                            lineHeight = (23f * multiplier).sp,
                            fontWeight = FontWeight.Normal,
                            color = PrimaryDarkNavy
                        )
                    }

                    // 4. Catatan Adab & Waktu Membaca (jika ada)
                    val notes = doa.notes
                    if (!notes.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = BackgroundSoftSky
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = PrimaryTrustBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Adab & Waktu Membaca:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryTrustBlue
                                    )
                                    Text(
                                        text = notes,
                                        fontSize = 13.sp,
                                        color = PrimaryDarkNavy,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }

                    // 5. Rujukan Sumber Shahih (almanhaj.or.id / muslim.or.id / rumaysho.com)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = PrimaryTrustBlue.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, PrimaryTrustBlue.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Rujukan",
                                tint = PrimaryTrustBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Sumber:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryTrustBlue
                                )
                                Text(
                                    text = doa.sourceRef,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PrimaryDarkNavy,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
