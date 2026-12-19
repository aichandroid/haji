package com.haji2027.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.haji2027.app.logging.AppLogger
import com.haji2027.app.ui.RootScreen
import com.haji2027.core.designsystem.theme.HajjTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLogger.i("MainActivity", "MainActivity.onCreate dipanggil")
        try {
            val container = (application as HajjApplication).container
            AppLogger.i("MainActivity", "Memulai Compose setContent dengan HajjTheme dan RootScreen")
            setContent {
                HajjTheme {
                    RootScreen(container = container)
                }
            }
            AppLogger.i("MainActivity", "Compose setContent berhasil dipasang")
        } catch (t: Throwable) {
            AppLogger.e("MainActivity", "Kesalahan saat inisialisasi MainActivity: ${t.message}", t)
            throw t
        }
    }
}
