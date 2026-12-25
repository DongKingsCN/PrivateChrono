package com.privatechrono.app

import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.privatechrono.app.reminder.NotificationHelper
import com.privatechrono.app.ui.PrivateChronoApp
import com.styropyr0.prismal.PrismalGlass
import com.styropyr0.prismal.PrismalGlassPipeline

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Block screenshots and screen recording for every screen of the app.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
        )

        enableEdgeToEdge()

        // Low-RAM devices stay on the inexpensive frosted tier even when they have
        // AGSL hardware. Everything remains functional; only the optical effects drop.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val activityManager = getSystemService(ActivityManager::class.java)
            PrismalGlass.pipelineOverride = if (activityManager?.isLowRamDevice == true) {
                PrismalGlassPipeline.Legacy
            } else {
                null
            }
        }

        NotificationHelper.ensureChannel(this)

        setContent {
            PrivateChronoApp()
        }
    }
}
