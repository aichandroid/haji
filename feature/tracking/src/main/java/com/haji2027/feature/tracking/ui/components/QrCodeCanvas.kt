package com.haji2027.feature.tracking.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy

/**
 * Komponen Compose Canvas untuk merender QR Code standar ISO/IEC 18004
 * kontras tinggi (Dark Navy `#0C4A6E` di atas latar putih) menggunakan ZXing QRCodeWriter.
 */
@Composable
fun QrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    matrixDim: Int = 0
) {
    val matrix = remember(payload) {
        generateQrMatrix(payload)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
            .background(Color.White)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (matrix != null) {
            Canvas(modifier = Modifier.size(size - 24.dp)) {
                val matrixWidth = matrix.width
                val matrixHeight = matrix.height
                if (matrixWidth <= 0 || matrixHeight <= 0) return@Canvas

                val cellWidth = this.size.width / matrixWidth
                val cellHeight = this.size.height / matrixHeight

                for (row in 0 until matrixHeight) {
                    for (col in 0 until matrixWidth) {
                        if (matrix.get(col, row)) {
                            drawRect(
                                color = PrimaryDarkNavy,
                                topLeft = Offset(col * cellWidth, row * cellHeight),
                                size = Size(cellWidth + 0.5f, cellHeight + 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Menghasilkan BitMatrix QR Code resmi standar ISO/IEC 18004 menggunakan ZXing QRCodeWriter.
 * Menggunakan ErrorCorrectionLevel.M, UTF-8, dan margin minimal 1.
 */
internal fun generateQrMatrix(
    payload: String,
    width: Int = 0,
    height: Int = 0
): BitMatrix? {
    if (payload.isBlank()) return null
    return try {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, width, height, hints)
    } catch (_: Exception) {
        null
    }
}
