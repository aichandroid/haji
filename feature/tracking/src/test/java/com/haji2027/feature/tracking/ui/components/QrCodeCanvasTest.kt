package com.haji2027.feature.tracking.ui.components

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeCanvasTest {

    @Test
    fun generateQrMatrix_withBlankPayload_returnsNull() {
        assertNull(generateQrMatrix(""))
        assertNull(generateQrMatrix("   "))
    }

    @Test
    fun generateQrMatrix_withValidPayload_producesDecodableIsoStandardQrCode() {
        val payload = "HAJJ-TRACK:FAMILY:482910-AHMAD"
        val matrix = generateQrMatrix(payload)

        assertNotNull(matrix)
        val bitMatrix = matrix!!
        assertTrue(bitMatrix.width >= 21)
        assertTrue(bitMatrix.height >= 21)
        assertEquals(bitMatrix.width, bitMatrix.height)

        val decodedFromImage = decodeBitMatrixAsImage(bitMatrix)
        assertEquals(payload, decodedFromImage)
    }

    @Test
    fun generateQrMatrix_withLongHajjPayload_producesValidSquareMatrix() {
        val longPayload = "https://haji2027.kemenag.go.id/track?pairingCode=ABCXYZ123456&role=WIFE&validUntil=1762839200"
        val matrix = generateQrMatrix(longPayload)

        assertNotNull(matrix)
        val bitMatrix = matrix!!
        assertTrue(bitMatrix.width > 25)
        assertEquals(bitMatrix.width, bitMatrix.height)

        val decodedFromImage = decodeBitMatrixAsImage(bitMatrix)
        assertEquals(longPayload, decodedFromImage)
    }

    private fun decodeBitMatrixAsImage(bitMatrix: com.google.zxing.common.BitMatrix): String {
        val scale = 8
        val quietZone = 4
        val imgWidth = (bitMatrix.width + quietZone * 2) * scale
        val imgHeight = (bitMatrix.height + quietZone * 2) * scale
        val pixels = IntArray(imgWidth * imgHeight) { 0xFFFFFFFF.toInt() }

        for (y in 0 until bitMatrix.height) {
            for (x in 0 until bitMatrix.width) {
                if (bitMatrix.get(x, y)) {
                    val startX = (x + quietZone) * scale
                    val startY = (y + quietZone) * scale
                    for (dy in 0 until scale) {
                        for (dx in 0 until scale) {
                            pixels[(startY + dy) * imgWidth + (startX + dx)] = 0xFF000000.toInt()
                        }
                    }
                }
            }
        }

        val source = RGBLuminanceSource(imgWidth, imgHeight, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val readerResult = QRCodeReader().decode(binaryBitmap)
        return readerResult.text
    }
}
