package com.haji2027.app.ui.crash

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.haji2027.app.MainActivity

/**
 * Layar darurat laporan crash mandiri (Fail-safe Crash UI).
 * Tidak bergantung pada Compose, Jetpack ViewModel, maupun pustaka pihak ketiga
 * sehingga dijamin dapat tampil andal saat terjadi kegagalan fatal pada inisialisasi aplikasi.
 */
class CrashReportActivity : Activity() {

    companion object {
        const val EXTRA_CRASH_REPORT = "extra_crash_report"
        const val EXTRA_LOG_PATH = "extra_log_path"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val report = intent.getStringExtra(EXTRA_CRASH_REPORT) ?: "Tidak ada detail log kesalahan."
        val logPath = intent.getStringExtra(EXTRA_LOG_PATH) ?: "N/A"

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A")) // Slate 900
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Header
        val headerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0369A1")) // Primary Navy Blue
            setPadding(dpToPx(16), dpToPx(24), dpToPx(16), dpToPx(16))
        }

        val titleText = TextView(this).apply {
            text = "⚠️ Terjadi Gangguan Aplikasi"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(null, Typeface.BOLD)
        }

        val subtitleText = TextView(this).apply {
            text = "Aplikasi Panduan Haji 2027 mengalami kesalahan pada saat inisialisasi. Detail teknis telah disimpan untuk pelaporan perbaikan."
            setTextColor(Color.parseColor("#E0F2FE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dpToPx(4), 0, 0)
        }

        headerLayout.addView(titleText)
        headerLayout.addView(subtitleText)
        rootLayout.addView(headerLayout)

        // Path Berkas Info
        val fileInfoText = TextView(this).apply {
            text = "Lokasi Berkas Log: $logPath"
            setTextColor(Color.parseColor("#94A3B8")) // Slate 400
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dpToPx(16), dpToPx(8), dpToPx(16), dpToPx(8))
        }
        rootLayout.addView(fileInfoText)

        // Kontainer Scroll Teks Log
        val verticalScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1.0f
            )
            setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(8))
        }

        val horizontalScroll = HorizontalScrollView(this)

        val logTextView = TextView(this).apply {
            text = report
            setTextColor(Color.parseColor("#38BDF8")) // Sky Blue 400
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12))
            setBackgroundColor(Color.parseColor("#1E293B")) // Slate 800
        }

        horizontalScroll.addView(logTextView)
        verticalScroll.addView(horizontalScroll)
        rootLayout.addView(verticalScroll)

        // Tombol Aksi Bawah
        val buttonBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(16))
            setBackgroundColor(Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
        }

        val btnCopy = Button(this).apply {
            text = "📋 Salin Seluruh Log"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0284C7")) // Sky 600
            setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                marginEnd = dpToPx(8)
            }
            setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Haji2027 Crash Log", report)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this@CrashReportActivity, "Log berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
            }
        }

        val btnRestart = Button(this).apply {
            text = "🔄 Mulai Ulang"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#334155")) // Slate 700
            setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                val restartIntent = Intent(this@CrashReportActivity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(restartIntent)
                finish()
            }
        }

        buttonBar.addView(btnCopy)
        buttonBar.addView(btnRestart)
        rootLayout.addView(buttonBar)

        setContentView(rootLayout)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
