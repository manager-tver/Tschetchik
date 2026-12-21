package com.tohavpn.tschetchik

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Process
import com.tohavpn.tschetchik.reminders.NotificationHelper
import com.tohavpn.tschetchik.ui.CrashActivity
import java.io.File

class TschetschikApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
        // Make sure the reminder channel exists from the very first launch.
        runCatching { NotificationHelper.ensureChannel(this, soundEnabled = true) }
    }

    /**
     * Saves the stack trace of an uncaught crash and restarts into
     * CrashActivity (in a fresh process via AlarmManager), where the user
     * can see/screenshot the error. A simple time-based guard prevents
     * an infinite crash loop if the crash screen itself fails.
     */
    private fun installCrashHandler() {
        val appContext = applicationContext
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            runCatching {
                val now = System.currentTimeMillis()
                val timeFile = File(appContext.filesDir, CrashActivity.CRASH_TIME_FILE_NAME)
                val lastCrashAt = runCatching { timeFile.readText().toLong() }.getOrNull() ?: 0L
                File(appContext.filesDir, CrashActivity.CRASH_FILE_NAME)
                    .writeText(throwable.stackTraceToString())
                timeFile.writeText(now.toString())

                val crashedAgainTooSoon = now - lastCrashAt in 1..30_000
                if (!crashedAgainTooSoon) {
                    val intent = Intent().apply {
                        setClassName(appContext.packageName, "com.tohavpn.tschetchik.ui.CrashActivity")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    val pendingIntent = PendingIntent.getActivity(
                        appContext,
                        CRASH_REQUEST_CODE,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val alarmManager =
                        appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                    alarmManager?.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        now + 300,
                        pendingIntent,
                    )
                }
            }
            Process.killProcess(Process.myPid())
            System.exit(1)
        }
    }

    private companion object {
        const val CRASH_REQUEST_CODE = 7707
    }
}
