package com.haji2027.app

import android.app.Application
import android.os.Build
import com.google.firebase.FirebaseApp
import com.haji2027.app.di.AppContainer
import com.haji2027.app.di.DefaultAppContainer
import com.haji2027.app.logging.AppLogger
import com.haji2027.app.logging.CrashHandler

class HajjApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        // 1. Inisialisasi Pencatatan Log Mandiri & Penangkap Kesalahan Fatal
        AppLogger.init(this)
        CrashHandler.install(this)

        AppLogger.i("HajjApplication", "Memulai inisialisasi aplikasi HajjApplication")
        AppLogger.i("HajjApplication", "Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}, OS: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")

        // 2. Inisialisasi Firebase dari konfigurasi google-services.json
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val app = FirebaseApp.initializeApp(this)
                if (app != null) {
                    AppLogger.i("HajjApplication", "FirebaseApp berhasil diinisialisasi dari konfigurasi proyek")
                } else {
                    AppLogger.w("HajjApplication", "FirebaseApp belum aktif karena konfigurasi google-services.json tidak ditemukan")
                }
            } else {
                AppLogger.i("HajjApplication", "FirebaseApp telah aktif dari konfigurasi sistem (google-services.json)")
            }
        } catch (t: Throwable) {
            AppLogger.w("HajjApplication", "Gagal inisialisasi FirebaseApp: ${t.message}", t)
        }

        // 3. Inisialisasi AppContainer (Dependency Injection)
        try {
            container = DefaultAppContainer(this)
            com.haji2027.feature.tracking.service.LocationTrackingService.syncManagerProvider = {
                container.syncManager
            }
            AppLogger.i("HajjApplication", "AppContainer berhasil dibuat")
        } catch (t: Throwable) {
            AppLogger.e("HajjApplication", "FATAL: Gagal membuat AppContainer", t)
            throw t
        }
    }
}
