package com.salatic.app

import android.app.Application
import com.salatic.app.service.NotificationHelper

class SalaticApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
