package com.tohavpn.tschetchik.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.tohavpn.tschetchik.data.SettingsRepository
import com.tohavpn.tschetchik.domain.ReminderSettings
import kotlinx.coroutines.flow.first
import java.util.Calendar

/**
 * Schedules ONE daily inexact alarm (setAndAllowWhileIdle — no exact-alarm
 * permission needed). On each wake-up the receiver re-evaluates every service
 * with [com.tohavpn.tschetchik.domain.ReminderEngine] and schedules the next day.
 * This also survives reboots via BootReceiver.
 *
 * Uses java.util.Calendar only (no java.time/desugaring) for max compatibility
 * with old Android versions.
 */
object AlarmScheduler {

    /** Next date-time at [hour]:[minute] strictly after [nowMillis]. Pure function (unit-tested). */
    fun nextTriggerMillis(nowMillis: Long, hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = nowMillis
        calendar.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        calendar.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        if (calendar.timeInMillis <= nowMillis) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }

    suspend fun reschedule(context: Context) {
        val settings = runCatching {
            SettingsRepository(context).settingsFlow.first()
        }.getOrDefault(ReminderSettings())
        schedule(context, settings)
    }

    fun schedule(context: Context, settings: ReminderSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = pendingIntent(context)
        if (!settings.notificationsEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }
        ensureChannelBestEffort(context, settings)
        val triggerMillis = nextTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            hour = settings.reminderHour,
            minute = settings.reminderMinute,
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(pendingIntent(context))
    }

    private fun ensureChannelBestEffort(context: Context, settings: ReminderSettings) {
        runCatching { NotificationHelper.ensureChannel(context.applicationContext, settings.soundEnabled) }
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private const val REQUEST_CODE = 7001
}
