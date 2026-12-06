package com.salatic.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.salatic.app.MainActivity
import com.salatic.app.R
import com.salatic.app.data.model.PrayerType

object NotificationHelper {

    const val CHANNEL_ADHAN = "salatic_adhan_channel"
    const val CHANNEL_IQAMA = "salatic_iqama_channel"
    const val CHANNEL_STATUS = "salatic_status_channel"
    const val PLAYBACK_NOTIFICATION_ID = 4001
    const val STATUS_NOTIFICATION_ID = 4002
    const val SILENT_NOTIFICATION_BASE_ID = 4100

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val adhanChannel = NotificationChannel(
            CHANNEL_ADHAN,
            context.getString(R.string.channel_adhan_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_adhan_desc)
            setSound(null, null) // Audio is played by AdhanPlaybackService so Flip-to-Silence stops it immediately
            enableVibration(false)
        }

        val iqamaChannel = NotificationChannel(
            CHANNEL_IQAMA,
            context.getString(R.string.channel_iqama_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_iqama_desc)
            setSound(null, null)
            enableVibration(false)
        }

        val statusChannel = NotificationChannel(
            CHANNEL_STATUS,
            context.getString(R.string.channel_status_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_status_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        manager.createNotificationChannel(adhanChannel)
        manager.createNotificationChannel(iqamaChannel)
        manager.createNotificationChannel(statusChannel)
    }

    fun buildStatusNotification(
        context: Context,
        title: String,
        body: String
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .build()
    }

    fun formatStatusContent(
        context: Context,
        status: com.salatic.app.data.model.ActivePrayerStatus,
        city: String,
        date: java.time.LocalDate,
        zone: java.time.ZoneId,
        isArabic: Boolean
    ): Pair<String, String> {
        val hijri = com.salatic.app.data.calculator.PrayerTimeCalculator.formatHijriDate(date, isArabic)
        val body = "$city • $hijri"
        val title = when (status) {
            is com.salatic.app.data.model.ActivePrayerStatus.IqamaCountdown -> {
                val pName = prayerLabel(context, status.prayer)
                val time = com.salatic.app.data.calculator.PrayerTimeCalculator.formatTime(status.iqamaTime, zone, isArabic)
                context.getString(R.string.status_iqama_title, pName, time)
            }
            is com.salatic.app.data.model.ActivePrayerStatus.NextAdhan -> {
                val pName = prayerLabel(context, status.prayer)
                val time = com.salatic.app.data.calculator.PrayerTimeCalculator.formatTime(status.targetTime, zone, isArabic)
                context.getString(R.string.status_next_prayer_title, pName, time)
            }
        }
        return title to body
    }

    fun buildPlaybackNotification(
        context: Context,
        prayer: PrayerType,
        isIqama: Boolean,
        isTest: Boolean
    ): Notification {
        val prayerName = prayerLabel(context, prayer)
        val title = when {
            isTest -> context.getString(R.string.test_flip_button)
            isIqama -> context.getString(R.string.notif_iqama_title, prayerName)
            else -> context.getString(R.string.notif_adhan_title, prayerName)
        }
        val body = when {
            isTest -> context.getString(R.string.test_flip_active)
            isIqama -> context.getString(R.string.notif_iqama_body)
            else -> context.getString(R.string.notif_adhan_body)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, AdhanPlaybackService::class.java).apply {
                action = AdhanPlaybackService.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isIqama) CHANNEL_IQAMA else CHANNEL_ADHAN

        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, context.getString(R.string.action_stop), stopIntent)
            .build()
    }

    fun postSilentNotification(context: Context, prayer: PrayerType, isIqama: Boolean) {
        val prayerName = prayerLabel(context, prayer)
        val title = if (isIqama) {
            context.getString(R.string.notif_iqama_title, prayerName)
        } else {
            context.getString(R.string.notif_adhan_title, prayerName)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            10 + prayer.ordinal,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, if (isIqama) CHANNEL_IQAMA else CHANNEL_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_mosque)
            .setContentTitle(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(SILENT_NOTIFICATION_BASE_ID + prayer.ordinal + if (isIqama) 20 else 0, notif)
    }

    fun prayerLabel(context: Context, prayer: PrayerType): String = when (prayer) {
        PrayerType.FAJR -> context.getString(R.string.prayer_fajr)
        PrayerType.SUNRISE -> context.getString(R.string.prayer_sunrise)
        PrayerType.DHUHR -> context.getString(R.string.prayer_dhuhr)
        PrayerType.ASR -> context.getString(R.string.prayer_asr)
        PrayerType.MAGHRIB -> context.getString(R.string.prayer_maghrib)
        PrayerType.ISHA -> context.getString(R.string.prayer_isha)
    }
}
