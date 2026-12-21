package com.tohavpn.tschetchik.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tohavpn.tschetchik.MainActivity
import com.tohavpn.tschetchik.R
import com.tohavpn.tschetchik.domain.GroupedReminder
import com.tohavpn.tschetchik.domain.ReminderKind

object NotificationHelper {

    const val CHANNEL_ID = "tschetchik_reminders"

    /** True when notifications may actually be shown (master switch + Android 13 permission). */
    fun areNotificationsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Creates the Android 8+ notification channel. The channel sound cannot be
     * changed after creation, so on a sound toggle the channel is recreated.
     */
    fun ensureChannel(context: Context, soundEnabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val desiredSound: Uri? =
            if (soundEnabled) Settings.System.DEFAULT_NOTIFICATION_URI else null

        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null && existing.sound != desiredSound) {
            manager.deleteNotificationChannel(CHANNEL_ID)
        }
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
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

    fun showReminder(context: Context, grouped: GroupedReminder, soundEnabled: Boolean) {
        if (!areNotificationsAllowed(context)) return
        ensureChannel(context, soundEnabled)
        val notification = build(context, grouped.title, grouped.text, soundEnabled)
        val id = 1000 + grouped.kind.ordinal
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify; nothing to do.
        }
    }

    /** Sends "Напоминание работает" so users can verify notifications from settings. */
    fun showTest(context: Context, soundEnabled: Boolean): Boolean {
        if (!areNotificationsAllowed(context)) return false
        ensureChannel(context, soundEnabled)
        val notification = build(
            context,
            title = "Напоминания работают",
            text = "TСчетчик будет напоминать в выбранное время записывать показания и оплачивать услуги.",
            soundEnabled = soundEnabled,
        )
        return try {
            NotificationManagerCompat.from(context).notify(2000, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun build(
        context: Context,
        title: String,
        text: String,
        soundEnabled: Boolean,
    ): android.app.Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            42,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tschetchik)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setSilent(!soundEnabled)
            .build()
    }
}
