package com.mywidgets.app.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.widgets.AsciiShapeWidgetProvider
import com.mywidgets.app.widgets.ClockWidgetProvider
import com.mywidgets.app.widgets.DayProgressWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AppVisibility {
    val isForeground = AtomicBoolean(false)
}

class WidgetEngineService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, createSilentNotification())
        startEngineLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!WidgetStore(applicationContext).isBackgroundEngineEnabled()) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun startEngineLoop() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        scope.launch {
            var lastLessonRefreshAt = 0L
            while (isActive) {
                if (!WidgetStore(applicationContext).isBackgroundEngineEnabled()) {
                    stopSelf()
                    break
                }

                val now = System.currentTimeMillis()
                val screenOn = powerManager.isInteractive
                val inApp = AppVisibility.isForeground.get()

                // Pause heavy 110ms RemoteViews ticks while user is scrolling inside MainActivity
                if (screenOn && !inApp && AsciiShapeWidgetProvider.hasActiveWidgets(applicationContext)) {
                    AsciiShapeWidgetProvider.tickFrame(applicationContext)
                }

                if (now - lastLessonRefreshAt >= 30_000L) {
                    lastLessonRefreshAt = now
                    NextLessonWidgetProvider.updateAll(applicationContext)
                    DayProgressWidgetProvider.updateAll(applicationContext)
                    ClockWidgetProvider.updateAll(applicationContext)
                }

                val frameDelay = if (screenOn && !inApp && AsciiShapeWidgetProvider.hasActiveWidgets(applicationContext)) {
                    if (AsciiShapeWidgetProvider.isDiceRolling(applicationContext)) 80L else 110L
                } else {
                    1500L
                }
                delay(frameDelay)
            }
        }
    }

    private fun createSilentNotification(): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Фоновый движок виджетов",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
            }
            nm.createNotificationChannel(ch)
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("MyWidgets")
            .setContentText("Живое обновление виджетов и уроков")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "mywidgets_engine_channel"
        private const val NOTIFICATION_ID = 77

        fun start(context: Context) {
            if (!WidgetStore(context).isBackgroundEngineEnabled()) return
            val intent = Intent(context, WidgetEngineService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WidgetEngineService::class.java))
        }
    }
}
