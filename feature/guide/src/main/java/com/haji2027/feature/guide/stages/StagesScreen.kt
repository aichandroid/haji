package com.haji2027.feature.guide.stages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
import com.haji2027.core.designsystem.theme.StatusAmberWarning
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.model.HajjDay

/**
 * Layar Daftar Lengkap Seluruh Tahapan Manasik Haji (Mode Penjelajahan & Simulasi).
 * Memberikan kebebasan navigasi mundur/maju tanpa mereset rute ke Menu Utama.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StagesScreen(
    allDays: List<HajjDay>,
    currentActiveDayId: String?,
    completedStepIds: Set<String> = emptySet(),
    onSelectDay: (dayId: String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState()
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundSoftSky,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Semua Tahapan Manasik",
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
                            contentDescription = "Kembali ke Menu Utama",
                            tint = PrimaryDarkNavy
                        )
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
                .verticalScroll(scrollState)
                .padding(horizontal = HajjDimens.SpaceMedium, vertical = HajjDimens.SpaceSmall),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Panduan Singkat
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PrimaryTrustBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Pilih tahapan manasik haji untuk mempelajari tata cara, bacaan doa, dan checklist amalan dari awal sampai selesai.",
                        fontSize = 14.sp,
                        color = PrimaryDarkNavy,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Daftar 10 Tahapan Haji
            allDays.forEachIndexed { index, day ->
                val isToday = day.dayId == currentActiveDayId
                val isPeak = day.hijriDay == 9 && day.hijriMonth == 12
                val totalSteps = day.activities.sumOf { it.steps.size }
                val completedSteps = day.activities.sumOf { act -> act.steps.count { completedStepIds.contains(it.stepId) } }
                val isCompleted = totalSteps > 0 && completedSteps == totalSteps
                val isHighlighted = isToday || isCompleted

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClick = { onSelectDay(day.dayId) }
                        ),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isHighlighted) AccentHajjGreen.copy(alpha = 0.08f) else SurfaceWhite
                    ),
                    border = BorderStroke(
                        width = if (isHighlighted) 2.dp else 1.5.dp,
                        color = if (isHighlighted) AccentHajjGreen else BorderSubtle
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Badge Nomor Bulat
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isHighlighted) AccentHajjGreen else PrimaryTrustBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = SurfaceWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = day.title,
                                    color = PrimaryDarkNavy,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 22.sp,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                if (isToday) {
                                    Text(
                                        text = "Hari Ini",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentHajjGreen,
                                        modifier = Modifier
                                            .background(
                                                color = AccentHajjGreen.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                if (isCompleted) {
                                    Text(
                                        text = "Selesai",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentHajjGreen,
                                        modifier = Modifier
                                            .background(
                                                color = AccentHajjGreen.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                } else if (isPeak && !isToday) {
                                    Text(
                                        text = "PUNCAK",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusAmberWarning,
                                        modifier = Modifier
                                            .background(
                                                color = StatusAmberWarning.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = PrimaryTrustBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = day.location,
                                    color = MutedTextSlate,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val amalanText = if (completedSteps > 0 || isCompleted) {
                                    "• $completedSteps/$totalSteps amalan selesai"
                                } else {
                                    "• $totalSteps amalan"
                                }
                                Text(
                                    text = amalanText,
                                    color = if (isCompleted) AccentHajjGreen else MutedTextSlate,
                                    fontSize = 13.sp,
                                    fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Buka ${day.title}",
                            tint = PrimaryDarkNavy.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
