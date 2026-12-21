package com.tohavpn.tschetchik.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.tohavpn.tschetchik.data.SettingsRepository
import com.tohavpn.tschetchik.domain.ReminderSettings
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Schedules ONE daily inexact alarm (setAndAllowWhileIdle — no exact-alarm
 * permission needed). On each wake-up the receiver re-evaluates every service
 * with [com.tohavpn.tschetchik.domain.ReminderEngine] and schedules the next day.
 * This also survives reboots via BootReceiver.
 */
object AlarmScheduler {

    /** Next date-time at [hour]:[minute] strictly after [now]. Pure function (unit-tested). */
    fun nextTriggerDateTime(now: LocalDateTime, hour: Int, minute: Int): LocalDateTime {
        val todayAt = now.toLocalDate().atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return if (now.isBefore(todayAt)) todayAt else todayAt.plusDays(1)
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
        val trigger = nextTriggerDateTime(
            now = LocalDateTime.now(),
            hour = settings.reminderHour,
            minute = settings.reminderMinute,
        )
        val triggerMillis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
