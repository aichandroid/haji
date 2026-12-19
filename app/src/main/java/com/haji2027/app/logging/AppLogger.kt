package com.haji2027.app.logging

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Utilitas pencatatan log runtime mandiri untuk mendiagnosis crash dan status aplikasi.
 * Menulis ke Logcat, memori sirkular, dan berkas persisten di penyimpanan perangkat.
 */
object AppLogger {

    private const val TAG_PREFIX = "Haji2027"
    private const val MAX_MEMORY_LOGS = 250
    private val memoryLogs = ConcurrentLinkedQueue<String>()

    private var appContext: Context? = null
    private var externalLogFile: File? = null
    private var internalLogFile: File? = null

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    @Synchronized
    fun init(context: Context) {
        val appCtx = context.applicationContext ?: context
        appContext = appCtx

        try {
            val extDir = appCtx.getExternalFilesDir(null)
            if (extDir != null) {
                if (!extDir.exists()) extDir.mkdirs()
                externalLogFile = File(extDir, "app_runtime.log")
            }
        } catch (_: Throwable) {}

        try {
            val intDir = File(appCtx.filesDir, "logs")
            if (!intDir.exists()) intDir.mkdirs()
            internalLogFile = File(intDir, "app_runtime.log")
        } catch (_: Throwable) {}

        i("AppLogger", "=== Sesi Baru Aplikasi Dimulai ===")
        i("AppLogger", "Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.PRODUCT})")
        i("AppLogger", "Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        i("AppLogger", "Log file: ${externalLogFile?.absolutePath ?: internalLogFile?.absolutePath ?: "N/A"}")
    }

    fun d(tag: String, message: String) {
        log("DEBUG", tag, message, null)
    }

    fun i(tag: String, message: String) {
        log("INFO", tag, message, null)
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        log("WARN", tag, message, throwable)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        log("ERROR", tag, message, throwable)
    }

    private fun log(level: String, tag: String, message: String, throwable: Throwable?) {
        val timestamp = synchronized(dateFormat) { dateFormat.format(Date()) }
        val fullTag = "$TAG_PREFIX:$tag"

        val stackTrace = throwable?.let {
            val sw = StringWriter()
            it.printStackTrace(PrintWriter(sw))
            "\n" + sw.toString()
        } ?: ""

        val line = "[$timestamp] [$level] [$fullTag] $message$stackTrace"

        // Cetak ke Logcat (Log.e tidak dipangkas Proguard)
        if (level == "ERROR" || level == "WARN") {
            Log.e(fullTag, message, throwable)
        } else {
            Log.i(fullTag, message)
        }

        // Simpan di memori sirkular
        memoryLogs.add(line)
        while (memoryLogs.size > MAX_MEMORY_LOGS) {
            memoryLogs.poll()
        }

        // Tulis ke berkas
        writeToFile(line)
    }

    private fun writeToFile(line: String) {
        val files = listOfNotNull(externalLogFile, internalLogFile)
        for (file in files) {
            try {
                FileWriter(file, true).use { writer ->
                    writer.append(line).append("\n")
                }
            } catch (_: Throwable) {}
        }
    }

    fun getRecentLogs(): List<String> {
        return memoryLogs.toList()
    }

    fun getLogFilePath(): String {
        return externalLogFile?.absolutePath
            ?: internalLogFile?.absolutePath
            ?: "Tidak ada berkas log"
    }
}
