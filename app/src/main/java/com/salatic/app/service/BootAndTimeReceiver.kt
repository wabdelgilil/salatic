package com.salatic.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.salatic.app.data.local.SettingsDataStore
import com.salatic.app.widget.PrayerWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndTimeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = SettingsDataStore(context.applicationContext).getPreferences()
                PrayerAlarmScheduler.scheduleAll(context.applicationContext, prefs)
                PrayerKeepAliveService.startOrRefresh(context.applicationContext)
                PrayerWidgetUpdater.updateAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
