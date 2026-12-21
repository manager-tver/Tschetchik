package com.tohavpn.tschetchik.ui
import com.tohavpn.tschetchik.domain.Month

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tohavpn.tschetchik.data.PaymentEntity
import com.tohavpn.tschetchik.data.ReadingEntity
import com.tohavpn.tschetchik.domain.Formatters

@Composable
fun HomeScreen(
    serviceUis: List<ServiceUi>,
    readings: List<ReadingEntity>,
    payments: List<PaymentEntity>,
    notificationsGranted: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenService: (Long) -> Unit,
    onAddService: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onTogglePaid: (serviceId: Long, paid: Boolean) -> Unit,
) {
    val currentMonth = Month.current()
    val visibleServices = serviceUis.filter { it.service.enabled }

    ScreenScaffold(
        title = "TСчетчик",
        actions = {
            IconButton(onClick = onOpenSettings, modifier = Modifier.padding(end = 4.dp)) {
                Icon(Icons.Filled.Settings, contentDescription = "Настройки приложения", modifier = Modifier.padding(4.dp))
            }
            IconButton(onClick = onOpenAbout) {
                Icon(Icons.Filled.Info, contentDescription = "О приложении")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text(
                    text = "Мои услуги",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${Formatters.monthYearLabel(currentMonth)} · всё хранится на телефоне",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!notificationsGranted) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = "Напоминания выключены",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Без разрешения Android не покажет напоминания записать показания и оплатить услуги.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(Modifier.height(12.dp))
                        BigButton(
                            text = "Разрешить уведомления",
                            onClick = onRequestNotifications,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (visibleServices.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Пока нет ни одной услуги",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Добавьте газ, воду, свет или свою услугу — и приложение будет напоминать, когда записать показания и когда оплатить.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            visibleServices.forEach { serviceUi ->
                ServiceHomeCard(
                    serviceUi = serviceUi,
                    readings = readings,
                    payments = payments,
                    currentMonth = currentMonth,
                    onOpen = { onOpenService(serviceUi.service.id) },
                    onTogglePaid = { paid ->
                        onTogglePaid(serviceUi.service.id, paid)
                    },
                )
            }

            BigOutlinedButton(
                text = "+ Добавить услугу",
                onClick = onAddService,
                modifier = Modifier.fillMaxWidth(),
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSettings() },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Не приходят напоминания?",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Телефон может отменять напоминания ради экономии батареи " +
                            "(Xiaomi, Huawei, Samsung). В настройках есть короткая инструкция, как это отключить.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onOpenSettings) {
                        Text("Показать инструкцию", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            BrandFooter()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ServiceHomeCard(
    serviceUi: ServiceUi,
    readings: List<ReadingEntity>,
    payments: List<PaymentEntity>,
    currentMonth: Month,
    onOpen: () -> Unit,
    onTogglePaid: (Boolean) -> Unit,
) {
    val service = serviceUi.service
    val recorded = serviceUi.isRecorded(currentMonth, readings)
    val paid = serviceUi.isPaid(currentMonth, payments)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() },
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = service.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Открыть услугу",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (service.hasMeter) {
                Spacer(Modifier.height(8.dp))
                serviceUi.meterUis.forEach { meterUi ->
                    val meterName = if (serviceUi.meters.size > 1) {
                        "${meterUi.meter.name}: "
                    } else {
                        ""
                    }
                    val lastText = meterUi.lastPoint?.let {
                        Formatters.formatWithUnit(it.value, service.unit)
                    } ?: "—"
                    Text(
                        text = "$meterName$lastText",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    val consumption = meterUi.lastConsumption
                    val lastMonth = meterUi.lastPoint?.yearMonth
                    if (consumption.current != null && lastMonth != null) {
                        Text(
                            text = "Расход ${Formatters.monthPrepositional(lastMonth)}: " +
                                Formatters.formatWithUnit(consumption.current, service.unit),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        consumption.delta?.let { delta ->
                            Text(
                                text = Formatters.deltaDescription(delta, service.unit),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else if (meterUi.lastPoint != null) {
                        Text(
                            text = "Расход появится после следующего показания",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "Показаний ещё нет — нажмите «Показания»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Только оплата, показания не нужны",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (service.hasMeter) {
                    StatusPill(
                        text = if (recorded) {
                            "Записано за ${Formatters.monthNameGenitive(currentMonth)}"
                        } else {
                            "Показания не записаны"
                        },
                        kind = if (recorded) PillKind.OK else PillKind.WARN,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                StatusPill(
                    text = if (paid) "Оплачено" else "Не оплачено",
                    kind = if (paid) PillKind.OK else PillKind.WARN,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (service.hasMeter) {
                    Button(
                        onClick = onOpen,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                    ) {
                        Text("Показания", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = { onTogglePaid(!paid) },
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (paid) SuccessGreen else MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text(
                        text = if (paid) "Оплачено ✓" else "Отметить оплату",
                        fontSize = if (paid) 19.sp else 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
