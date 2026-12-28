package com.mywidgets.app.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.presentation.state.refreshAllWidgets
import com.mywidgets.app.widgets.AsciiShapeWidgetProvider
import com.mywidgets.app.widgets.BreatheWidgetProvider
import com.mywidgets.app.widgets.ClockWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.CustomScriptWidgetProvider
import com.mywidgets.app.widgets.DailyScheduleWidgetProvider
import com.mywidgets.app.widgets.DayProgressWidgetProvider
import com.mywidgets.app.widgets.DeviceStatsWidgetProvider
import com.mywidgets.app.widgets.FocusTimerWidgetProvider
import com.mywidgets.app.widgets.HabitTrackerWidgetProvider
import com.mywidgets.app.widgets.MonthDotMatrixWidgetProvider
import com.mywidgets.app.widgets.MoodCheckInWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import com.mywidgets.app.widgets.SmartBriefWidgetProvider
import com.mywidgets.app.widgets.WaterTrackerWidgetProvider
import com.mywidgets.app.widgets.WeatherWidgetProvider
import com.mywidgets.app.widgets.WeekStripWidgetProvider
import com.mywidgets.app.widgets.WorldClockWidgetProvider
import com.mywidgets.app.widgets.YearProgressWidgetProvider
import java.time.LocalDate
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
    private var receiverRegistered = false
    @Volatile
    private var lastBatteryRefreshAt = 0L

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            when (action) {
                Intent.ACTION_CONFIGURATION_CHANGED -> {
                    scope.launch { runCatching { refreshAllWidgets(applicationContext) } }
                }
                Intent.ACTION_TIME_TICK -> {
                    scope.launch {
                        runCatching {
                            FocusTimerWidgetProvider.completeIfExpired(applicationContext)
                            refreshTimeSensitiveWidgets()
                        }
                    }
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val now = System.currentTimeMillis()
                    if (now - lastBatteryRefreshAt >= 15_000L) {
                        lastBatteryRefreshAt = now
                        scope.launch {
                            runCatching {
                                DayProgressWidgetProvider.updateAll(applicationContext)
                                DeviceStatsWidgetProvider.updateAll(applicationContext)
                                SmartBriefWidgetProvider.updateAll(applicationContext)
                                CustomScriptWidgetProvider.updateAll(applicationContext)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val startedOk = runCatching {
            val notification = createSilentNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.getOrDefault(false)

        if (!startedOk) {
            stopSelf()
            return
        }

        registerSystemEvents()
        startEngineLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!WidgetStore(applicationContext).isBackgroundEngineEnabled()) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onTimeout(startId: Int) {
        stopSelf(startId)
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf(startId)
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(systemEventReceiver) }
            receiverRegistered = false
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun registerSystemEvents() {
        runCatching {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_CONFIGURATION_CHANGED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(systemEventReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(systemEventReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    private fun refreshTimeSensitiveWidgets() {
        SmartBriefWidgetProvider.updateAll(applicationContext)
        NextLessonWidgetProvider.updateAll(applicationContext)
        DailyScheduleWidgetProvider.updateAll(applicationContext)
        DayProgressWidgetProvider.updateAll(applicationContext)
        ClockWidgetProvider.updateAll(applicationContext)
        CustomScriptWidgetProvider.updateAll(applicationContext)
        WeekStripWidgetProvider.updateAll(applicationContext)
        YearProgressWidgetProvider.updateAll(applicationContext)
        MonthDotMatrixWidgetProvider.updateAll(applicationContext)
        CountdownWidgetProvider.updateAll(applicationContext)
        WorldClockWidgetProvider.updateAll(applicationContext)
    }

    private fun startEngineLoop() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        scope.launch {
            var lastPeriodicRefreshAt = 0L
            var lastWeatherRefreshAt = 0L
            var lastBreatheTickAt = 0L
            var lastDate = LocalDate.now()

            while (isActive) {
                val store = WidgetStore(applicationContext)
                if (!store.isBackgroundEngineEnabled()) {
                    stopSelf()
                    break
                }

                val now = System.currentTimeMillis()
                val today = LocalDate.now()
                if (today != lastDate) {
                    lastDate = today
                    runCatching {
                        WaterTrackerWidgetProvider.updateAll(applicationContext)
                        MoodCheckInWidgetProvider.updateAll(applicationContext)
                        BreatheWidgetProvider.updateAll(applicationContext)
                        HabitTrackerWidgetProvider.updateAll(applicationContext)
                        CountdownWidgetProvider.updateAll(applicationContext)
                        DayProgressWidgetProvider.updateAll(applicationContext)
                        YearProgressWidgetProvider.updateAll(applicationContext)
                        MonthDotMatrixWidgetProvider.updateAll(applicationContext)
                        WeekStripWidgetProvider.updateAll(applicationContext)
                        SmartBriefWidgetProvider.updateAll(applicationContext)
                    }
                }
                val screenOn = powerManager.isInteractive
                val inApp = AppVisibility.isForeground.get()
                val refreshIntervalMs = store.getEngineRefreshMode().intervalMs

                runCatching { FocusTimerWidgetProvider.completeIfExpired(applicationContext) }

                val hasAscii = runCatching { AsciiShapeWidgetProvider.hasActiveWidgets(applicationContext) }
                    .getOrDefault(false)
                val breatheActive = screenOn && runCatching {
                    store.getBreatheState().active && BreatheWidgetProvider.hasActiveWidgets(applicationContext)
                }.getOrDefault(false)

                if (screenOn && !inApp && hasAscii) {
                    runCatching { AsciiShapeWidgetProvider.tickFrame(applicationContext) }
                }

                if (breatheActive && now - lastBreatheTickAt >= 4_000L) {
                    lastBreatheTickAt = now
                    runCatching {
                        store.advanceBreathePhase()
                        BreatheWidgetProvider.updateAll(applicationContext)
                    }
                }

                if (screenOn && now - lastPeriodicRefreshAt >= refreshIntervalMs) {
                    lastPeriodicRefreshAt = now
                    runCatching { refreshTimeSensitiveWidgets() }
                }

                if (screenOn && now - lastWeatherRefreshAt >= 30 * 60_000L) {
                    val needsWeather = runCatching {
                        WeatherWidgetProvider.hasActiveWidgets(applicationContext) ||
                            SmartBriefWidgetProvider.hasActiveWidgets(applicationContext)
                    }.getOrDefault(false)
                    if (needsWeather) {
                        lastWeatherRefreshAt = now
                        scope.launch(Dispatchers.IO) {
                            runCatching { WeatherWidgetProvider.fetchAndRefresh(applicationContext) }
                        }
                    }
                }

                val frameDelay = when {
                    screenOn && !inApp && hasAscii -> {
                        if (AsciiShapeWidgetProvider.isDiceRolling(applicationContext)) 80L else 115L
                    }
                    breatheActive -> 1_000L
                    screenOn -> (refreshIntervalMs / 2).coerceIn(10_000L, 30_000L)
                    else -> 60_000L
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
            .setContentText("Живое обновление виджетов, уроков и 3D-фигур")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "mywidgets_engine_channel"
        private const val NOTIFICATION_ID = 77

        fun start(context: Context) {
            runCatching {
                val appCtx = context.applicationContext
                if (!WidgetStore(appCtx).isBackgroundEngineEnabled()) return
                val intent = Intent(appCtx, WidgetEngineService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, WidgetEngineService::class.java))
            }
        }
    }
}
