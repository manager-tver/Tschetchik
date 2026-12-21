package com.tohavpn.tschetchik.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.provider.Settings
import com.tohavpn.tschetchik.R

/**
 * Notification channel creation (Android 8+).
 *
 * This class is loaded only on API 26+ — [NotificationHelper.ensureChannel]
 * checks the SDK version before calling it, so devices on Android 7 and
 * older never resolve the NotificationChannel class at all.
 */
object NotificationChannels {

    fun ensure(context: Context, soundEnabled: Boolean) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val desiredSound: Uri? =
            if (soundEnabled) Settings.System.DEFAULT_NOTIFICATION_URI else null

        val existing = manager.getNotificationChannel(NotificationHelper.CHANNEL_ID)
        if (existing != null && existing.sound != desiredSound) {
            manager.deleteNotificationChannel(NotificationHelper.CHANNEL_ID)
        }
        if (manager.getNotificationChannel(NotificationHelper.CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                NotificationHelper.CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                setSound(desiredSound, null)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 150, 300)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
