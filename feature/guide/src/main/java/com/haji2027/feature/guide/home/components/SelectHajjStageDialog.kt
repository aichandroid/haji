package com.haji2027.feature.guide.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
 * Dialog pemilih tahapan manasik haji lengkap (Mode Simulasi & Penjelajahan 8 Tahap).
 * Memungkinkan jemaah mempelajari seluruh rangkaian ibadah tanpa dibatasi tanggal kalender saat ini.
 */
@Composable
fun SelectHajjStageDialog(
    allDays: List<HajjDay>,
    currentActiveDayId: String?,
    completedStepIds: Set<String> = emptySet(),
    onSelectDay: (dayId: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Seluruh Tahapan Manasik",
                    color = PrimaryDarkNavy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pilih tahapan untuk melihat tata cara, doa, dan checklist langkahnya:",
                    color = MutedTextSlate,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                                onClick = {
                                    onSelectDay(day.dayId)
                                    onDismiss()
                                }
                            ),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isHighlighted) AccentHajjGreen.copy(alpha = 0.08f) else BackgroundSoftSky
                        ),
                        border = BorderStroke(
                            width = if (isHighlighted) 2.dp else 1.dp,
                            color = if (isHighlighted) AccentHajjGreen else BorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Nomor urut bulat
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isHighlighted) AccentHajjGreen else PrimaryTrustBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    color = SurfaceWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = day.title,
                                        color = PrimaryDarkNavy,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 20.sp,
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

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Place,
                                        contentDescription = null,
                                        tint = PrimaryTrustBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = day.location,
                                        color = MutedTextSlate,
                                        fontSize = 12.sp
                                    )
                                    val amalanText = if (completedSteps > 0 || isCompleted) {
                                        "• $completedSteps/$totalSteps amalan selesai"
                                    } else {
                                        "• $totalSteps amalan"
                                    }
                                    Text(
                                        text = amalanText,
                                        color = if (isCompleted) AccentHajjGreen else MutedTextSlate,
                                        fontSize = 12.sp,
                                        fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Buka",
                                tint = PrimaryDarkNavy.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Tutup",
                    fontSize = 14.sp,
                    color = PrimaryDarkNavy,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
        modifier = modifier
    )
}
