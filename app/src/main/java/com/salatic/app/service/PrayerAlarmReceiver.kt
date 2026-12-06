package com.salatic.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.salatic.app.data.local.SettingsDataStore
import com.salatic.app.data.model.AlertMode
import com.salatic.app.data.model.PrayerType
import com.salatic.app.widget.PrayerWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayer = PrayerType.fromKey(intent.getStringExtra(EXTRA_PRAYER)) ?: return
        val isIqama = intent.getBooleanExtra(EXTRA_IS_IQAMA, false)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = SettingsDataStore(context.applicationContext).getPreferences()
                if (isIqama) {
                    if (prefs.iqamaEnabled && prefs.iqamaMinutesFor(prayer) > 0) {
                        AdhanPlaybackService.startAudio(
                            context = context.applicationContext,
                            prayer = prayer,
                            isIqama = true
                        )
                    }
                } else {
                    when (prefs.alertModeFor(prayer)) {
                        AlertMode.ADHAN -> AdhanPlaybackService.startAudio(
                            context = context.applicationContext,
                            prayer = prayer,
                            isIqama = false,
                            isTakbir = false
                        )
                        AlertMode.TAKBIR -> AdhanPlaybackService.startAudio(
                            context = context.applicationContext,
                            prayer = prayer,
                            isIqama = false,
                            isTakbir = true
                        )
                        AlertMode.SILENT -> NotificationHelper.postSilentNotification(
                            context = context.applicationContext,
                            prayer = prayer,
                            isIqama = false
                        )
                        AlertMode.OFF -> Unit
                    }
                }

                // Reschedule upcoming prayers, keep-alive status notification, and refresh widget
                PrayerAlarmScheduler.scheduleAll(context.applicationContext, prefs)
                PrayerKeepAliveService.startOrRefresh(context.applicationContext)
                PrayerWidgetUpdater.updateAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_PRAYER = "extra_prayer"
        const val EXTRA_IS_IQAMA = "extra_is_iqama"
    }
}
