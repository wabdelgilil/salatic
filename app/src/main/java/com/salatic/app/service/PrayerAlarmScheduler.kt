package com.salatic.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.salatic.app.MainActivity
import com.salatic.app.data.calculator.PrayerTimeCalculator
import com.salatic.app.data.model.AlertMode
import com.salatic.app.data.model.PrayerType
import com.salatic.app.data.model.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object PrayerAlarmScheduler {

    private const val ADHAN_REQ_BASE = 1000
    private const val IQAMA_REQ_BASE = 2000

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAll(context: Context, prefs: UserPreferences) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val todayDate = LocalDate.now(zone)

        val today = PrayerTimeCalculator.calculateDay(todayDate, prefs)
        val tomorrow = PrayerTimeCalculator.calculateDay(todayDate.plusDays(1), prefs)

        // Cancel existing alarms first
        cancelAll(context)

        // Schedule each prayer's next upcoming Adhan (today if future, else tomorrow)
        for (prayer in PrayerType.entries) {
            val todayItem = today.items.first { it.type == prayer }
            val tomorrowItem = tomorrow.items.first { it.type == prayer }

            if (todayItem.alertMode != AlertMode.OFF) {
                val targetAdhan = if (todayItem.adhanTime.isAfter(now)) {
                    todayItem.adhanTime
                } else {
                    tomorrowItem.adhanTime
                }
                scheduleTrigger(
                    context = context,
                    am = am,
                    requestCode = ADHAN_REQ_BASE + prayer.ordinal,
                    triggerAtMillis = targetAdhan.toEpochMilli(),
                    prayer = prayer,
                    isIqama = false
                )
            }

            if (prefs.iqamaEnabled && prayer.isObligatory && todayItem.iqamaMinutes > 0) {
                val targetIqama = when {
                    todayItem.iqamaTime != null && todayItem.iqamaTime.isAfter(now) -> todayItem.iqamaTime
                    tomorrowItem.iqamaTime != null -> tomorrowItem.iqamaTime
                    else -> null
                }
                if (targetIqama != null) {
                    scheduleTrigger(
                        context = context,
                        am = am,
                        requestCode = IQAMA_REQ_BASE + prayer.ordinal,
                        triggerAtMillis = targetIqama.toEpochMilli(),
                        prayer = prayer,
                        isIqama = true
                    )
                }
            }
        }
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (prayer in PrayerType.entries) {
            am.cancel(buildAlarmPendingIntent(context, ADHAN_REQ_BASE + prayer.ordinal, prayer, false))
            am.cancel(buildAlarmPendingIntent(context, IQAMA_REQ_BASE + prayer.ordinal, prayer, true))
        }
    }

    private fun scheduleTrigger(
        context: Context,
        am: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        prayer: PrayerType,
        isIqama: Boolean
    ) {
        val pendingIntent = buildAlarmPendingIntent(context, requestCode, prayer, isIqama)
        val showIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms(context)) {
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            am.setAlarmClock(alarmClockInfo, pendingIntent)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        requestCode: Int,
        prayer: PrayerType,
        isIqama: Boolean
    ): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER, prayer.key)
            putExtra(PrayerAlarmReceiver.EXTRA_IS_IQAMA, isIqama)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
