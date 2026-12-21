package com.tohavpn.tschetchik

import android.app.Application
import com.tohavpn.tschetchik.reminders.NotificationHelper

class TschetschikApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Make sure the reminder channel exists from the very first launch.
        runCatching { NotificationHelper.ensureChannel(this, soundEnabled = true) }
    }
}
