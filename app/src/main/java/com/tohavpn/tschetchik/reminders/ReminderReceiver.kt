package com.tohavpn.tschetchik.reminders
import com.tohavpn.tschetchik.domain.Day

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tohavpn.tschetchik.data.AppRepository
import com.tohavpn.tschetchik.domain.ReminderEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fired by the daily alarm. Evaluates today's reminders from local data,
 * posts notifications, then schedules the next day's alarm.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = AppRepository(appContext)
                val settings = repository.settingsFlow.first()
                if (settings.notificationsEnabled) {
                    val snapshot = repository.reminderSnapshot()
                    val reminders = ReminderEngine.remindersForDate(
                        date = Day.today(),
                        services = snapshot.schedules,
                        notificationsEnabled = true,
                    ) { serviceId, yearMonth -> snapshot.statusFor(serviceId, yearMonth) }

                    NotificationHelper.ensureChannel(appContext, settings.soundEnabled)
                    ReminderEngine.grouped(reminders).forEach { grouped ->
                        NotificationHelper.showReminder(appContext, grouped, settings.soundEnabled)
                    }
                }
                // Schedule tomorrow (or cancel when reminders are switched off).
                AlarmScheduler.schedule(appContext, settings)
            } catch (_: Exception) {
                // Never leave the chain broken silently in production builds:
                // try to re-arm tomorrow's alarm even after an error.
                runCatching { AlarmScheduler.reschedule(appContext) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
