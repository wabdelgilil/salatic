package com.salatic.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.salatic.app.data.calculator.PrayerTimeCalculator
import com.salatic.app.data.local.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Lightweight persistent foreground service that keeps Salatic alive in the background
 * with a silent status notification showing the next prayer (or active Iqama).
 * Consumes ~0% CPU and ensures OEM battery killers do not miss Adhan/Iqama alarms.
 */
class PrayerKeepAliveService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        // Start foreground immediately with a quick placeholder, then refresh with live prayer data
        val placeholder = NotificationHelper.buildStatusNotification(
            context = this,
            title = getString(com.salatic.app.R.string.app_name),
            body = getString(com.salatic.app.R.string.keep_alive_running)
        )
        startInForeground(placeholder)

        serviceScope.launch {
            val prefs = SettingsDataStore(applicationContext).getPreferences()
            val zone = ZoneId.systemDefault()
            val todayDate = LocalDate.now(zone)
            val today = PrayerTimeCalculator.calculateDay(todayDate, prefs)
            val tomorrow = PrayerTimeCalculator.calculateDay(todayDate.plusDays(1), prefs)
            val status = PrayerTimeCalculator.getActiveStatus(Instant.now(), today, tomorrow)
            val isArabic = resources.configuration.locales[0].language == "ar"

            val (title, body) = NotificationHelper.formatStatusContent(
                context = applicationContext,
                status = status,
                city = prefs.displayCity(isArabic),
                date = todayDate,
                zone = zone,
                isArabic = isArabic
            )

            val updated = NotificationHelper.buildStatusNotification(
                context = applicationContext,
                title = title,
                body = body
            )
            startInForeground(updated)
        }

        return START_STICKY
    }

    private fun startInForeground(notification: android.app.Notification) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NotificationHelper.STATUS_NOTIFICATION_ID,
            notification,
            fgsType
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_REFRESH = "com.salatic.app.action.KEEP_ALIVE_REFRESH"
        const val ACTION_STOP = "com.salatic.app.action.KEEP_ALIVE_STOP"

        fun startOrRefresh(context: Context) {
            runCatching {
                val intent = Intent(context, PrayerKeepAliveService::class.java).apply {
                    action = ACTION_REFRESH
                }
                context.startForegroundService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, PrayerKeepAliveService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
        }
    }
}
