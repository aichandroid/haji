package com.haji2027.feature.tracking.ui.compass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.SurfaceWhite

/**
 * Jarum panah kompas navigasi keluarga ramah lansia.
 * Berotasi halus mengarah ke target anggota keluarga dengan interpolasi sudut sirkular
 * terpendek guna mencegah lompatan visual di perbatasan 360°.
 */
@Composable
fun RotatingFamilyCompassArrow(
    targetRelativeAngle: Float,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp
) {
    var accumulatedAngle by remember { mutableFloatStateOf(targetRelativeAngle) }
    var previousTargetAngle by remember { mutableFloatStateOf(targetRelativeAngle) }

    if (targetRelativeAngle != previousTargetAngle) {
        val diff = SpatialMath.shortestAngleDiff(previousTargetAngle, targetRelativeAngle)
        accumulatedAngle += diff
        previousTargetAngle = targetRelativeAngle
    }

    val animatedRotation by animateFloatAsState(
        targetValue = accumulatedAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "FamilyCompassRotation"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(SurfaceWhite)
            .border(3.dp, BorderSubtle, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // Dial lingkaran kompas dengan bezel penanda arah 8 mata angin
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)
            val radius = (size.toPx() / 2f) - 12.dp.toPx()
            val tickRadius = radius + 6.dp.toPx()

            for (angle in 0 until 360 step 45) {
                val rad = Math.toRadians(angle.toDouble())
                val startX = (center.x + (radius * kotlin.math.sin(rad))).toFloat()
                val startY = (center.y - (radius * kotlin.math.cos(rad))).toFloat()
                val endX = (center.x + (tickRadius * kotlin.math.sin(rad))).toFloat()
                val endY = (center.y - (tickRadius * kotlin.math.cos(rad))).toFloat()

                drawLine(
                    color = if (angle % 90 == 0) PrimaryDarkNavy else BorderSubtle,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = if (angle % 90 == 0) 3.dp.toPx() else 1.5.dp.toPx()
                )
            }
        }

        // Jarum panah yang berotasi dinamis
        Canvas(
            modifier = Modifier
                .size(size)
                .rotate(animatedRotation)
        ) {
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)
            val arrowLength = (size.toPx() / 2f) - 20.dp.toPx()
            val arrowHalfWidth = 20.dp.toPx()
            val tailLength = arrowLength * 0.45f

            // 1. Ujung panah depan (Hijau zamrud AccentHajjGreen)
            val frontPath = Path().apply {
                moveTo(center.x, center.y - arrowLength)
                lineTo(center.x + arrowHalfWidth, center.y)
                lineTo(center.x, center.y - 10.dp.toPx())
                lineTo(center.x - arrowHalfWidth, center.y)
                close()
            }
            drawPath(frontPath, color = AccentHajjGreen)

            // Bayangan sisi kanan jarum panah untuk kedalaman visual
            val frontRightPath = Path().apply {
                moveTo(center.x, center.y - arrowLength)
                lineTo(center.x + arrowHalfWidth, center.y)
                lineTo(center.x, center.y - 10.dp.toPx())
                close()
            }
            drawPath(frontRightPath, color = AccentHajjGreen.copy(alpha = 0.8f))

            // 2. Ekor panah belakang (Abu-abu netral)
            val tailPath = Path().apply {
                moveTo(center.x, center.y - 10.dp.toPx())
                lineTo(center.x + (arrowHalfWidth * 0.65f), center.y)
                lineTo(center.x, center.y + tailLength)
                lineTo(center.x - (arrowHalfWidth * 0.65f), center.y)
                close()
            }
            drawPath(tailPath, color = BorderSubtle)

            // 3. Poros tengah panah
            drawCircle(
                color = PrimaryDarkNavy,
                radius = 8.dp.toPx(),
                center = center
            )
            drawCircle(
                color = SurfaceWhite,
                radius = 3.dp.toPx(),
                center = center
            )
        }
    }
}
