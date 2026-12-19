package com.haji2027.feature.tracking.ui.compass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.SurfaceWhite

/**
 * Kanvas radar spasial 2D berlingkaran konsentris (100m, 250m, 500m).
 * Menampilkan posisi relatif target anggota keluarga terhadap pelacak ("Saya").
 */
@Composable
fun SpatialRadarCanvas(
    relativeAngle: Float,
    distanceMeters: Float,
    targetName: String,
    modifier: Modifier = Modifier,
    size: Dp = 230.dp,
    maxDistanceMeters: Float = 500f
) {
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(SurfaceWhite)
            .border(2.dp, BorderSubtle, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val padding = 24.dp.toPx()
            val maxRadiusPx = (this.size.minDimension / 2f) - padding

            // 1. Sumbu silang (Crosshairs) radar
            val crosshairColor = BorderSubtle.copy(alpha = 0.7f)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

            drawLine(
                color = crosshairColor,
                start = Offset(center.x, center.y - maxRadiusPx),
                end = Offset(center.x, center.y + maxRadiusPx),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
            drawLine(
                color = crosshairColor,
                start = Offset(center.x - maxRadiusPx, center.y),
                end = Offset(center.x + maxRadiusPx, center.y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )

            // 2. Lingkaran konsentris: 100m, 250m, 500m
            val ringDistances = listOf(100f, 250f, 500f)
            val labelStyle = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MutedTextSlate
            )

            for (ringDist in ringDistances) {
                val ringRatio = ringDist / maxDistanceMeters
                val ringRadius = maxRadiusPx * ringRatio

                drawCircle(
                    color = BorderSubtle.copy(alpha = 0.85f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(
                        width = if (ringDist == 500f) 2.dp.toPx() else 1.dp.toPx()
                    )
                )

                // Label jarak lingkaran pada sisi kanan
                val labelText = "${ringDist.toInt()}m"
                val textLayout = textMeasurer.measure(labelText, labelStyle)
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(
                        x = center.x + ringRadius - (textLayout.size.width / 2f),
                        y = center.y - textLayout.size.height - 2.dp.toPx()
                    )
                )
            }

            // 3. Penanda mata angin Utara (U) di bezel atas
            val northStyle = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryDarkNavy
            )
            val northLayout = textMeasurer.measure("U", northStyle)
            drawText(
                textLayoutResult = northLayout,
                topLeft = Offset(center.x - (northLayout.size.width / 2f), 4.dp.toPx())
            )

            // 4. Titik pusat (Pelacak / "Saya", PrimaryTrustBlue)
            drawCircle(
                color = PrimaryTrustBlue.copy(alpha = 0.2f),
                radius = 12.dp.toPx(),
                center = center
            )
            drawCircle(
                color = PrimaryTrustBlue,
                radius = 6.dp.toPx(),
                center = center
            )
            drawCircle(
                color = SurfaceWhite,
                radius = 2.dp.toPx(),
                center = center
            )

            val sayaStyle = TextStyle(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryTrustBlue
            )
            val sayaLayout = textMeasurer.measure("Saya", sayaStyle)
            drawText(
                textLayoutResult = sayaLayout,
                topLeft = Offset(center.x - (sayaLayout.size.width / 2f), center.y + 8.dp.toPx())
            )

            // 5. Titik posisi relatif target (AccentHajjGreen)
            val targetOffset = SpatialMath.calculateRadarOffset(
                relativeAngle = relativeAngle,
                distanceMeters = distanceMeters,
                maxDistanceMeters = maxDistanceMeters,
                maxRadiusPx = maxRadiusPx
            )
            val targetPos = center + targetOffset

            // Halo luar titik target
            drawCircle(
                color = AccentHajjGreen.copy(alpha = 0.25f),
                radius = 13.dp.toPx(),
                center = targetPos
            )
            // Titik inti target
            drawCircle(
                color = AccentHajjGreen,
                radius = 7.dp.toPx(),
                center = targetPos
            )
            drawCircle(
                color = SurfaceWhite,
                radius = 2.5.dp.toPx(),
                center = targetPos
            )

            // Inisial atau label nama target di atas titik target
            val initial = if (targetName.isNotBlank()) targetName.take(1).uppercase() else "T"
            val targetLabelStyle = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = AccentHajjGreen
            )
            val targetLayout = textMeasurer.measure(initial, targetLabelStyle)
            drawText(
                textLayoutResult = targetLayout,
                topLeft = Offset(
                    targetPos.x - (targetLayout.size.width / 2f),
                    targetPos.y - targetLayout.size.height - 3.dp.toPx()
                )
            )
        }
    }
}
