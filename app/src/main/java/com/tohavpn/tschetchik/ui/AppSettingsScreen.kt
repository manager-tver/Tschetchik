package com.tohavpn.tschetchik.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tohavpn.tschetchik.domain.Formatters
import com.tohavpn.tschetchik.domain.ReminderSettings

/** Opens battery-optimization settings for this app (Xiaomi/Huawei/Samsung killers). */
private fun openBatterySettings(context: Context) {
    val packageUri = Uri.parse("package:${context.packageName}")
    val attempts = listOf(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).setData(packageUri),
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(packageUri),
    )
    for (intent in attempts) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: ActivityNotFoundException) {
            // try the next, more generic screen
        } catch (_: SecurityException) {
            // try the next screen
        }
    }
}

private fun openAppDetails(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData(Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsScreen(
    settings: ReminderSettings,
    notificationsGranted: Boolean,
    onSettingsChanged: (ReminderSettings) -> Unit,
    onRequestNotifications: () -> Unit,
    onTestNotification: (onResult: (Boolean) -> Unit) -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var testResult by remember { mutableStateOf<String?>(null) }

    ScreenScaffold(title = "Настройки приложения", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Напоминания",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    ToggleRow(
                        title = "Напоминания включены",
                        subtitle = if (notificationsGranted) {
                            "Разрешение на уведомления есть. Напоминания придут в выбранное время."
                        } else {
                            "Нужно разрешение Android на уведомления, иначе напоминания не покажутся."
                        },
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onSettingsChanged(settings.copy(notificationsEnabled = enabled))
                            if (enabled && !notificationsGranted) onRequestNotifications()
                        },
                    )
                    if (!notificationsGranted) {
                        Spacer(Modifier.height(8.dp))
                        BigButton(
                            text = "Разрешить уведомления",
                            onClick = onRequestNotifications,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Время напоминания", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    HintText("Каждый день в это время приложение проверяет, что пора записать или оплатить.")
                    Spacer(Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StepperRow(
                            label = "Час",
                            valueText = "%02d".format(settings.reminderHour),
                            onMinus = {
                                val hour = (settings.reminderHour + 23) % 24
                                onSettingsChanged(settings.copy(reminderHour = hour))
                            },
                            onPlus = {
                                val hour = (settings.reminderHour + 1) % 24
                                onSettingsChanged(settings.copy(reminderHour = hour))
                            },
                            modifier = Modifier.weight(1f),
                        )
                        StepperRow(
                            label = "Минуты",
                            valueText = "%02d".format(settings.reminderMinute),
                            onMinus = {
                                val minute = (settings.reminderMinute + 55) % 60
                                onSettingsChanged(settings.copy(reminderMinute = minute))
                            },
                            onPlus = {
                                val minute = (settings.reminderMinute + 5) % 60
                                onSettingsChanged(settings.copy(reminderMinute = minute))
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    val presets = listOf(8 to 0, 9 to 0, 12 to 0, 18 to 0, 20 to 0)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { (hour, minute) ->
                            val selected =
                                settings.reminderHour == hour && settings.reminderMinute == minute
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onSettingsChanged(
                                        settings.copy(reminderHour = hour, reminderMinute = minute),
                                    )
                                },
                                label = { Text(Formatters.timeLabel(hour, minute), fontSize = 17.sp) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Сейчас выбрано: ${Formatters.timeLabel(settings.reminderHour, settings.reminderMinute)}",
                        style = MaterialTheme.typography.titleMedium,
                    )

                    Spacer(Modifier.height(14.dp))
                    ToggleRow(
                        title = "Звук уведомлений",
                        subtitle = "Если звук выключен, напоминания придут беззвучно (вибрация останется).",
                        checked = settings.soundEnabled,
                        onCheckedChange = { sound ->
                            onSettingsChanged(settings.copy(soundEnabled = sound))
                        },
                    )

                    Spacer(Modifier.height(10.dp))
                    BigOutlinedButton(
                        text = "Проверить напоминание сейчас",
                        onClick = {
                            onTestNotification { ok ->
                                testResult = if (ok) {
                                    "Готово — проверьте верх экрана телефона, там должно быть тестовое уведомление."
                                } else {
                                    "Не получилось: нет разрешения на уведомления. Нажмите «Разрешить уведомления» выше."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (testResult != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = testResult!!,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Если напоминания не приходят",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Некоторые телефоны экономят батарею и сами отменяют напоминания. " +
                            "Отключите эту экономию для TСчетчик:",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "• Xiaomi (MIUI): Настройки → Батарея → TСчетчик → «Без ограничений». " +
                            "Ещё включите автозапуск приложения.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "• Huawei и Honor: Настройки → Батарея → TСчетчик → отключите оптимизацию " +
                            "батареи, выберите запуск вручную и включите все переключатели.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "• Samsung: Настройки → Батарея → Фоновое использование → «Без ограничений» " +
                            "для TСчетчик. Уберите приложение из списка «Спящие приложения».",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(16.dp))
                    BigButton(
                        text = "Открыть настройки батареи",
                        onClick = { openBatterySettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    BigOutlinedButton(
                        text = "Настройки приложения",
                        onClick = { openAppDetails(context) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "О приложении",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "TСчетчик — тетрадка для показаний счётчиков и оплаты коммуналки и связи. " +
                            "Все данные хранятся только на этом телефоне: интернет, аккаунт и сервер не нужны.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    BigOutlinedButton(
                        text = "Открыть «О приложении»",
                        onClick = onOpenAbout,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            BrandFooter()
            Spacer(Modifier.height(24.dp))
        }
    }
}
