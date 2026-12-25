package com.privatechrono.app.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.privatechrono.app.data.LocalSessionStore
import com.privatechrono.app.reminder.NotificationHelper

/**
 * Keeps the active timer visible in the notification shade and raises the process
 * priority while the user is timing in the background.
 *
 * The service deliberately owns no timer state: LocalSessionStore is the source of
 * truth, so a START_STICKY restart (or a fresh app launch) restores exactly the same
 * elapsed time. Stopping the timer clears activeStart and stops this service.
 */
class TimerService : Service() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val active = LocalSessionStore.get(applicationContext).readActiveStart()
        if (active == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = NotificationHelper.buildTimerNotification(
            context = applicationContext,
            startedAt = active.startedAt,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.TIMER_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NotificationHelper.TIMER_NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, TimerService::class.java),
                )
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TimerService::class.java))
        }

        /** Re-posts the notification after notification permission is granted, or stops a stale service. */
        fun refresh(context: Context) {
            if (LocalSessionStore.get(context).readActiveStart() != null) {
                start(context)
            } else {
                stop(context)
            }
        }
    }
}
