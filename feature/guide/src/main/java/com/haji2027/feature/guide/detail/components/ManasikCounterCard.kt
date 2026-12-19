package com.haji2027.feature.guide.detail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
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
import com.haji2027.core.designsystem.theme.StatusRedError
import com.haji2027.core.designsystem.theme.SurfaceWhite

/**
 * Jenis ibadah yang dihitung: Tawaf (7 putaran) atau Sa'i (7 lintasan).
 */
enum class CounterType {
    TAWAF,
    SAI
}

/**
 * Data detail rute dan lokasi pemberhentian setiap lintasan Sa'i.
 */
data class SaiLapDetail(
    val lap: Int,
    val fromLocation: String,
    val toLocation: String,
    val locationBadgeText: String,
    val isMarwah: Boolean
)

/**
 * Logika murni penghitungan manasik (Tawaf & Sa'i).
 */
object ManasikCounterLogic {
    const val MAX_COUNT = 7

    const val TAWAF_INITIAL_INFO =
        "Mulai dari garis lurus Hajar Aswad (lampu hijau) dengan Ka'bah di sebelah kiri."
    const val TAWAF_COMPLETION_INFO =
        "Alhamdulillah, 7 putaran Tawaf selesai. Lanjutkan salat sunah di belakang Maqam Ibrahim dan minum air zamzam."

    const val SAI_INITIAL_INFO =
        "Mulai dari Bukit Shafa menghadap Ka'bah, bertakbir dan berdoa."
    const val SAI_COMPLETION_INFO =
        "Alhamdulillah, 7 lintasan Sa'i selesai. Lanjutkan dengan Tahalul (mencukur atau memotong rambut)."

    /**
     * Menghasilkan detail tempat penghitungan untuk setiap lintasan Sa'i (1 s.d. 7):
     * - Lintasan 1: Shafa -> Bukit Marwah (Selesai di Marwah)
     * - Lintasan 2: Marwah -> Bukit Shafa (Selesai di Shafa)
     * - Lintasan 3: Shafa -> Bukit Marwah (Selesai di Marwah)
     * - Lintasan 4: Marwah -> Bukit Shafa (Selesai di Shafa)
     * - Lintasan 5: Shafa -> Bukit Marwah (Selesai di Marwah)
     * - Lintasan 6: Marwah -> Bukit Shafa (Selesai di Shafa)
     * - Lintasan 7: Shafa -> Bukit Marwah (Selesai di Marwah - Selesai Sa'i!)
     */
    fun getSaiLapDetail(lap: Int): SaiLapDetail? {
        if (lap !in 1..MAX_COUNT) return null
        val endsAtMarwah = lap % 2 != 0
        val from = if (endsAtMarwah) "Bukit Shafa" else "Bukit Marwah"
        val to = if (endsAtMarwah) "Bukit Marwah" else "Bukit Shafa"
        val badge = if (lap == MAX_COUNT) {
            "📍 Selesai di Bukit Marwah (Sa'i Selesai!)"
        } else if (endsAtMarwah) {
            "📍 Selesai di Bukit Marwah"
        } else {
            "📍 Selesai di Bukit Shafa"
        }

        return SaiLapDetail(
            lap = lap,
            fromLocation = from,
            toLocation = to,
            locationBadgeText = badge,
            isMarwah = endsAtMarwah
        )
    }

    /**
     * Memeriksa apakah kegiatan merupakan Tawaf.
     */
    fun isTawafActivity(activityId: String, title: String): Boolean {
        if (activityId.contains("salat", ignoreCase = true) || title.contains("salat", ignoreCase = true)) {
            return false
        }
        return activityId == "act_tawaf_umrah" ||
                activityId == "act_tawaf_ifadah_sai" ||
                activityId == "act_penutup_wada_madinah" ||
                title.contains("Tawaf", ignoreCase = true) ||
                title.contains("Thawaf", ignoreCase = true)
    }

    /**
     * Memeriksa apakah kegiatan merupakan Sa'i.
     */
    fun isSaiActivity(activityId: String, title: String, stepsText: String = ""): Boolean {
        if (activityId == "act_sai_umrah" || activityId == "act_tawaf_ifadah_sai") {
            return true
        }
        if (title.contains("Sa'i", ignoreCase = true) || title.contains("Sai", ignoreCase = true)) {
            return true
        }
        if (activityId == "act_penutup_wada_madinah" ||
            (isTawafActivity(activityId, title) && stepsText.contains("Sa'i", ignoreCase = true))
        ) {
            return true
        }
        return false
    }
}

/**
 * Komponen UI Ramah Lansia untuk Penghitung Putaran Tawaf dan Lintasan Sa'i.
 *
 * Standar Aksesibilitas:
 * - Ukuran angka 44sp+ (sangat jelas untuk lansia)
 * - Target sentuh tombol minimal 56dp (HajjDimens.MinTouchTargetSize)
 * - Kontras warna tinggi sesuai palet resmi (WCAG AAA)
 * - Umpan balik haptik ringan saat tombol disentuh
 * - Status tersimpan (rememberSaveable) tahan rotasi layar dan pergantian tab
 */
@Composable
fun ManasikCounterCard(
    type: CounterType,
    activityId: String = "",
    modifier: Modifier = Modifier,
    initialCount: Int = 0,
    onCountChange: (Int) -> Unit = {}
) {
    key(activityId, type) {
        var count by rememberSaveable(key = "manasik_counter_${activityId}_${type.name}") {
            mutableIntStateOf(initialCount)
        }

        ManasikCounterCardContent(
            type = type,
            count = count,
            onIncrement = {
                if (count < ManasikCounterLogic.MAX_COUNT) {
                    count++
                    onCountChange(count)
                }
            },
            onDecrement = {
                if (count > 0) {
                    count--
                    onCountChange(count)
                }
            },
            onReset = {
                count = 0
                onCountChange(0)
            },
            modifier = modifier
        )
    }
}

/**
 * Tampilan konten murni ManasikCounterCard (stateless).
 */
@Composable
fun ManasikCounterCardContent(
    type: CounterType,
    count: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showResetConfirmation by remember { mutableStateOf(false) }

    fun triggerHaptic() {
        try {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Exception) {
            // Abaikan jika perangkat tidak memiliki mesin getar
        }
    }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = {
                Text(
                    text = "Ulangi Hitungan?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryDarkNavy
                )
            },
            text = {
                Text(
                    text = "Apakah Anda ingin mengembalikan hitungan ${if (type == CounterType.TAWAF) "putaran Tawaf" else "lintasan Sa'i"} ke 0?",
                    fontSize = 15.sp,
                    color = MutedTextSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmation = false
                        triggerHaptic()
                        onReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRedError)
                ) {
                    Text("Ya, Reset", fontWeight = FontWeight.Bold, color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) {
                    Text("Batal", color = PrimaryDarkNavy)
                }
            }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HajjDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.5.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HajjDimens.SpaceMedium),
            verticalArrangement = Arrangement.spacedBy(HajjDimens.SpaceMedium)
        ) {
            // 1. Header Kartu Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (type == CounterType.TAWAF) "Penghitung Putaran Tawaf" else "Penghitung Lintasan Sa'i",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDarkNavy
                    )
                    Text(
                        text = if (type == CounterType.TAWAF) "Target: 7 Putaran (Ka'bah)" else "Target: 7 Lintasan (Shafa ➔ Marwah)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MutedTextSlate
                    )
                }

                if (count == ManasikCounterLogic.MAX_COUNT) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = AccentHajjGreen.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SELESAI",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentHajjGreen
                        )
                    }
                }
            }

            // 2. Indikator Visual 7 Putaran / Lintasan (1 sampai 7)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (stepIndex in 1..ManasikCounterLogic.MAX_COUNT) {
                    val isCompleted = stepIndex <= count
                    val isNext = stepIndex == count + 1 && count < ManasikCounterLogic.MAX_COUNT

                    val circleBg = when {
                        isCompleted -> {
                            if (type == CounterType.TAWAF) {
                                AccentHajjGreen
                            } else {
                                if (stepIndex % 2 != 0) AccentHajjGreen else PrimaryTrustBlue
                            }
                        }
                        isNext -> PrimaryTrustBlue.copy(alpha = 0.15f)
                        else -> BackgroundSoftSky
                    }

                    val circleBorder = when {
                        isCompleted -> BorderStroke(1.dp, circleBg)
                        isNext -> BorderStroke(2.dp, PrimaryTrustBlue)
                        else -> BorderStroke(1.dp, BorderSubtle)
                    }

                    val textColor = when {
                        isCompleted -> SurfaceWhite
                        isNext -> PrimaryTrustBlue
                        else -> MutedTextSlate.copy(alpha = 0.5f)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(circleBg)
                                .border(circleBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Langkah $stepIndex selesai",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = "$stepIndex",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            }
                        }

                        // Label ringkas lokasi untuk Sa'i (M = Marwah, S = Shafa)
                        if (type == CounterType.SAI) {
                            val targetLocation = if (stepIndex % 2 != 0) "Marwah" else "Shafa"
                            Text(
                                text = targetLocation,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCompleted || isNext) PrimaryDarkNavy else MutedTextSlate.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // 3. Tampilan Angka Besar (Ramah Lansia 44sp+)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = BackgroundSoftSky,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(BorderStroke(1.dp, BorderSubtle), RoundedCornerShape(14.dp))
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "$count",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (count == ManasikCounterLogic.MAX_COUNT) AccentHajjGreen else PrimaryDarkNavy
                        )
                        Text(
                            text = " / ${ManasikCounterLogic.MAX_COUNT}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedTextSlate,
                            modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                        )
                    }

                    Text(
                        text = if (type == CounterType.TAWAF) "Putaran Selesai" else "Lintasan Selesai",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MutedTextSlate
                    )
                }
            }

            // 4. Keterangan Dinamis & Detil Tempat Penghitungan
            if (type == CounterType.TAWAF) {
                TawafStatusBox(count = count)
            } else {
                SaiStatusBox(count = count)
            }

            // 5. Tombol Aksi Utama: Tambah Putaran / Lintasan (Target Sentuh >= 56dp)
            Button(
                onClick = {
                    triggerHaptic()
                    onIncrement()
                },
                enabled = count < ManasikCounterLogic.MAX_COUNT,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HajjDimens.MinTouchTargetSize),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentHajjGreen,
                    disabledContainerColor = BorderSubtle,
                    contentColor = SurfaceWhite,
                    disabledContentColor = MutedTextSlate.copy(alpha = 0.6f)
                )
            ) {
                Icon(
                    imageVector = if (count == ManasikCounterLogic.MAX_COUNT) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(HajjDimens.IconSmall)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        count == ManasikCounterLogic.MAX_COUNT -> "Tawaf Selesai (7 Putaran)"
                        type == CounterType.TAWAF -> "+ Tambah Putaran"
                        else -> "+ Tambah Lintasan"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // 6. Tombol Aksi Sekunder: Kurangi (-1) dan Reset (Target Sentuh >= 56dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HajjDimens.TouchTargetGap)
            ) {
                // Tombol Kurangi
                OutlinedButton(
                    onClick = {
                        triggerHaptic()
                        onDecrement()
                    },
                    enabled = count > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(HajjDimens.MinTouchTargetSize),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (count > 0) PrimaryDarkNavy else BorderSubtle
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = PrimaryDarkNavy,
                        disabledContentColor = MutedTextSlate.copy(alpha = 0.4f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "- Kurangi",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Tombol Reset
                OutlinedButton(
                    onClick = {
                        triggerHaptic()
                        showResetConfirmation = true
                    },
                    enabled = count > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(HajjDimens.MinTouchTargetSize),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (count > 0) StatusRedError.copy(alpha = 0.8f) else BorderSubtle
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = StatusRedError,
                        disabledContentColor = MutedTextSlate.copy(alpha = 0.4f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Kotak petunjuk dan status dinamis untuk ibadah Tawaf.
 */
@Composable
private fun TawafStatusBox(count: Int) {
    val boxBg = when (count) {
        0 -> PrimaryTrustBlue.copy(alpha = 0.08f)
        ManasikCounterLogic.MAX_COUNT -> AccentHajjGreen.copy(alpha = 0.12f)
        else -> BackgroundSoftSky
    }
    val boxBorder = when (count) {
        0 -> BorderStroke(1.dp, PrimaryTrustBlue.copy(alpha = 0.3f))
        ManasikCounterLogic.MAX_COUNT -> BorderStroke(1.5.dp, AccentHajjGreen)
        else -> BorderStroke(1.dp, BorderSubtle)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(boxBg, RoundedCornerShape(10.dp))
            .border(boxBorder, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        when (count) {
            0 -> {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PrimaryTrustBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = ManasikCounterLogic.TAWAF_INITIAL_INFO,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryDarkNavy,
                        lineHeight = 20.sp
                    )
                }
            }
            ManasikCounterLogic.MAX_COUNT -> {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = AccentHajjGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = ManasikCounterLogic.TAWAF_COMPLETION_INFO,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentHajjGreen,
                        lineHeight = 20.sp
                    )
                }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Putaran ke-$count selesai di garis Hajar Aswad.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDarkNavy
                    )
                    Text(
                        text = "Bersiap melanjutkan putaran ke-${count + 1}. Setiap putaran bertambah saat kembali ke garis lurus Hajar Aswad.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = MutedTextSlate,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

/**
 * Kotak petunjuk dan status dinamis untuk ibadah Sa'i dengan detil tempat penghitungan.
 */
@Composable
private fun SaiStatusBox(count: Int) {
    val lapDetail = ManasikCounterLogic.getSaiLapDetail(count)

    val boxBg = when {
        count == 0 -> PrimaryTrustBlue.copy(alpha = 0.08f)
        count == ManasikCounterLogic.MAX_COUNT -> AccentHajjGreen.copy(alpha = 0.12f)
        lapDetail?.isMarwah == true -> AccentHajjGreen.copy(alpha = 0.08f)
        else -> PrimaryTrustBlue.copy(alpha = 0.08f)
    }

    val boxBorder = when {
        count == 0 -> BorderStroke(1.dp, PrimaryTrustBlue.copy(alpha = 0.3f))
        count == ManasikCounterLogic.MAX_COUNT -> BorderStroke(1.5.dp, AccentHajjGreen)
        lapDetail?.isMarwah == true -> BorderStroke(1.5.dp, AccentHajjGreen.copy(alpha = 0.6f))
        else -> BorderStroke(1.5.dp, PrimaryTrustBlue.copy(alpha = 0.6f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(boxBg, RoundedCornerShape(10.dp))
            .border(boxBorder, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        when (count) {
            0 -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = PrimaryTrustBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = ManasikCounterLogic.SAI_INITIAL_INFO,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryDarkNavy,
                            lineHeight = 20.sp
                        )
                    }
                    Text(
                        text = "Rute Awal: Bukit Shafa ➔ Bukit Marwah (Lintasan 1)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryTrustBlue,
                        modifier = Modifier.padding(start = 28.dp)
                    )
                }
            }
            ManasikCounterLogic.MAX_COUNT -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Indikator Hijau Kontras Selesai di Bukit Marwah
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "📍 Selesai di Bukit Marwah (Sa'i Selesai!)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AccentHajjGreen
                        )
                    }

                    Text(
                        text = ManasikCounterLogic.SAI_COMPLETION_INFO,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentHajjGreen,
                        lineHeight = 20.sp
                    )
                }
            }
            else -> {
                if (lapDetail != null) {
                    val nextLap = count + 1
                    val nextDetail = ManasikCounterLogic.getSaiLapDetail(nextLap)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Label Dinamis Berdasarkan Tempat Selesai (Hijau untuk Marwah, Biru untuk Shafa)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lapDetail.locationBadgeText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lapDetail.isMarwah) AccentHajjGreen else PrimaryTrustBlue
                            )
                            Text(
                                text = "Lintasan $count/7",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MutedTextSlate
                            )
                        }

                        Text(
                            text = "Perjalanan selesai: ${lapDetail.fromLocation} ➔ ${lapDetail.toLocation}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryDarkNavy
                        )

                        if (nextDetail != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Berikutnya: Lintasan $nextLap (${nextDetail.fromLocation} ➔ ${nextDetail.toLocation})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MutedTextSlate
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Komponen pembungkus untuk kegiatan manasik yang mencakup Tawaf sekaligus Sa'i (misalnya Tawaf Ifadah & Sa'i).
 * Menyediakan pemilih tab agar jemaah dapat menghitung Tawaf terlebih dahulu lalu beralih ke Sa'i.
 */
@Composable
fun DualManasikCounter(
    activityId: String,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable(key = "counter_tab_$activityId") {
        mutableStateOf(CounterType.TAWAF)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HajjDimens.SpaceSmall)
    ) {
        // Tab Pemilih: Putaran Tawaf vs Lintasan Sa'i
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = BackgroundSoftSky,
                    shape = RoundedCornerShape(12.dp)
                )
                .border(BorderStroke(1.dp, BorderSubtle), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isTawafSelected = selectedTab == CounterType.TAWAF
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isTawafSelected) PrimaryDarkNavy else Color.Transparent)
                    .clickable(role = Role.Tab) { selectedTab = CounterType.TAWAF },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "1. Putaran Tawaf",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isTawafSelected) SurfaceWhite else MutedTextSlate
                )
            }

            val isSaiSelected = selectedTab == CounterType.SAI
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSaiSelected) PrimaryDarkNavy else Color.Transparent)
                    .clickable(role = Role.Tab) { selectedTab = CounterType.SAI },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "2. Lintasan Sa'i",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSaiSelected) SurfaceWhite else MutedTextSlate
                )
            }
        }

        // Tampilkan Counter Sesuai Tab Terpilih
        ManasikCounterCard(
            type = selectedTab,
            activityId = activityId,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
