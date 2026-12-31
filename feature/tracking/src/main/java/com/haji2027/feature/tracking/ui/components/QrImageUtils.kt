package com.haji2027.feature.tracking.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.io.File
import java.io.FileOutputStream

private const val QR_DARK_COLOR = 0xFF0C4A6E.toInt()
private const val QR_QUIET_ZONE_MODULES = 4

/**
 * Merender payload QR menjadi Bitmap PNG kotak putih dengan quiet zone 4 modul
 * agar mudah dipindai dari gambar yang dikirim lewat WhatsApp.
 */
internal fun generateQrBitmap(payload: String, sizePx: Int = 720): Bitmap? {
    val matrix = generateQrMatrix(payload) ?: return null
    val totalModules = matrix.width + QR_QUIET_ZONE_MODULES * 2
    if (totalModules <= 0) return null

    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(sizePx * sizePx) { AndroidColor.WHITE }
    val scale = sizePx.toFloat() / totalModules
    val offset = QR_QUIET_ZONE_MODULES

    for (row in 0 until matrix.height) {
        val top = ((row + offset) * scale).toInt().coerceIn(0, sizePx - 1)
        val bottom = ((row + offset + 1) * scale).toInt().coerceIn(top + 1, sizePx)
        for (col in 0 until matrix.width) {
            if (!matrix.get(col, row)) continue
            val left = ((col + offset) * scale).toInt().coerceIn(0, sizePx - 1)
            val right = ((col + offset + 1) * scale).toInt().coerceIn(left + 1, sizePx)
            for (y in top until bottom) {
                val rowStart = y * sizePx
                for (x in left until right) {
                    pixels[rowStart + x] = QR_DARK_COLOR
                }
            }
        }
    }
    bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    return bitmap
}

/**
 * Mendekode isi QR Code dari Bitmap gambar (mis. tangkapan layar / foto kiriman WhatsApp).
 */
internal fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    val scaled = if (maxOf(bitmap.width, bitmap.height) > 1600) {
        val ratio = 1600f / maxOf(bitmap.width, bitmap.height)
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    } else {
        bitmap
    }

    val width = scaled.width
    val height = scaled.height
    val pixels = IntArray(width * height)
    scaled.getPixels(pixels, 0, width, 0, 0, width, height)
    if (scaled !== bitmap) scaled.recycle()

    val source = RGBLuminanceSource(width, height, pixels)
    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
    val hints = mapOf(DecodeHintType.TRY_HARDER to true)
    return try {
        MultiFormatReader().decode(binaryBitmap, hints).text
    } catch (_: Exception) {
        null
    }
}

/**
 * Membaca gambar dari Uri (galeri / penyimpanan internal) lalu mendekode QR Code-nya.
 */
internal fun decodeQrFromUri(context: Context, uri: Uri): String? {
    val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream)
    } ?: return null
    return try {
        decodeQrFromBitmap(bitmap)
    } finally {
        bitmap.recycle()
    }
}

/**
 * Menyimpan gambar QR ke cache lalu membuka WhatsApp untuk mengirimkannya.
 * Mengembalikan false bila gambar gagal dibuat atau tidak ada aplikasi pengirim.
 */
internal fun shareQrToWhatsApp(context: Context, payload: String): Boolean {
    val bitmap = generateQrBitmap(payload) ?: return false
    val dir = File(context.cacheDir, "qr_share").apply { mkdirs() }
    val file = File(dir, "kode_qr_lokasi.png")
    try {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    } catch (_: Exception) {
        return false
    } finally {
        bitmap.recycle()
    }

    val uri = try {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        return false
    }

    val message = "Assalamu'alaikum, ini kode QR lokasi saya di Panduan Haji 2027. " +
        "Silakan buka menu \"Pindai QR Lokasi\" lalu pilih \"Ambil Gambar QR dari Penyimpanan\" " +
        "untuk memindai gambar ini. Kode berlaku 5 menit."

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, message)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in whatsappPackages) {
        try {
            startActivity(context, Intent(shareIntent).setPackage(pkg))
            return true
        } catch (_: Exception) {
            // Coba varian WhatsApp berikutnya.
        }
    }
    return try {
        startActivity(context, Intent.createChooser(shareIntent, "Kirim kode QR via WhatsApp"))
        true
    } catch (_: Exception) {
        false
    }
}

private fun startActivity(context: Context, intent: Intent) {
    if (context !is android.app.Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
