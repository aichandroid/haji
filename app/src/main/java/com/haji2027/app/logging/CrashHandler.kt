package com.haji2027.app.logging

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import com.haji2027.app.ui.crash.CrashReportActivity
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Penangkap global pengecualian tak terduga (Uncaught Exception Handler).
 * Mengamankan log kesalahan ke berkas fisik dan menampilkan layar CrashReportActivity
 * agar pengguna dapat menyalin laporan kesalahan.
 */
class CrashHandler private constructor(
    private val context: Context,
    private val defaultHandler: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            val report = buildCrashReport(thread, throwable)
            AppLogger.e("CrashHandler", "FATAL CRASH TERDETEKSI: ${throwable.localizedMessage}", throwable)

            val logPath = saveCrashToFile(report)

            // Luncurkan CrashReportActivity dalam proses bersih
            val intent = Intent(context, CrashReportActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(CrashReportActivity.EXTRA_CRASH_REPORT, report)
                putExtra(CrashReportActivity.EXTRA_LOG_PATH, logPath)
            }
            context.startActivity(intent)
        } catch (e: Throwable) {
            defaultHandler?.uncaughtException(thread, throwable)
        } finally {
            Process.killProcess(Process.myPid())
            exitProcess(10)
        }
    }

    private fun buildCrashReport(thread: Thread, throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stackTrace = sw.toString()

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val sb = StringBuilder()

        sb.append("====================================================\n")
        sb.append("   PANDUAN HAJI 2027 — LAPORAN KESALAHAN SISTEM\n")
        sb.append("====================================================\n")
        sb.append("Waktu Kejadian  : $timestamp\n")
        sb.append("Perangkat       : ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})\n")
        sb.append("Produk & Board  : ${Build.PRODUCT} / ${Build.BOARD}\n")
        sb.append("Versi Android   : Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
        sb.append("Fingerprint OS  : ${Build.FINGERPRINT}\n")
        sb.append("Thread          : ${thread.name} (id: ${thread.id})\n")
        sb.append("Exception Tipe  : ${throwable.javaClass.name}\n")
        sb.append("Pesan Kesalahan : ${throwable.message ?: "Tidak ada pesan"}\n")
        sb.append("----------------------------------------------------\n")
        sb.append("STACK TRACE:\n")
        sb.append(stackTrace)
        sb.append("----------------------------------------------------\n")
        sb.append("LOG RUNTIME TERAKHIR SEBELUM CRASH:\n")
        val recentLogs = AppLogger.getRecentLogs()
        if (recentLogs.isEmpty()) {
            sb.append("(Tidak ada riwayat log sebelum crash)\n")
        } else {
            recentLogs.takeLast(50).forEach { line ->
                sb.append(line).append("\n")
            }
        }
        sb.append("====================================================\n")

        return sb.toString()
    }

    private fun saveCrashToFile(report: String): String {
        var savedPath = "N/A"
        try {
            val extDir = context.getExternalFilesDir(null)
            if (extDir != null) {
                if (!extDir.exists()) extDir.mkdirs()
                val crashFile = File(extDir, "crash_log.txt")
                FileWriter(crashFile, false).use { it.write(report) }
                savedPath = crashFile.absolutePath
            }
        } catch (_: Throwable) {}

        try {
            val intDir = File(context.filesDir, "logs")
            if (!intDir.exists()) intDir.mkdirs()
            val crashFile = File(intDir, "crash_log.txt")
            FileWriter(crashFile, false).use { it.write(report) }
            if (savedPath == "N/A") savedPath = crashFile.absolutePath
        } catch (_: Throwable) {}

        return savedPath
    }

    companion object {
        fun install(context: Context) {
            val currentHandler = Thread.getDefaultUncaughtExceptionHandler()
            if (currentHandler !is CrashHandler) {
                Thread.setDefaultUncaughtExceptionHandler(
                    CrashHandler(context.applicationContext ?: context, currentHandler)
                )
            }
        }
    }
}
