package com.tohavpn.tschetchik.ui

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tohavpn.tschetchik.data.MeterEntity
import com.tohavpn.tschetchik.data.ServiceEntity
import com.tohavpn.tschetchik.data.ServiceWithMeters
import com.tohavpn.tschetchik.domain.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceSettingsScreen(
    serviceWithMeters: ServiceWithMeters,
    onBack: () -> Unit,
    onSave: (ServiceEntity, Map<Long, String>) -> Unit,
    onDeleteService: (Long) -> Unit,
    onDeleted: () -> Unit,
    onAddMeter: (serviceId: Long, name: String) -> Unit,
    onDeleteMeter: (MeterEntity) -> Unit,
) {
    val service = serviceWithMeters.service
    var name by remember(service.id) { mutableStateOf(service.name) }
    var unit by remember(service.id) { mutableStateOf(service.unit) }
    var enabled by remember(service.id) { mutableStateOf(service.enabled) }
    var recordReminder by remember(service.id) { mutableStateOf(service.recordReminderEnabled) }
    var recordStart by remember(service.id) { mutableIntStateOf(service.recordStartDay) }
    var recordEnd by remember(service.id) { mutableIntStateOf(service.recordEndDay) }
    var payReminder by remember(service.id) { mutableStateOf(service.payReminderEnabled) }
    var payStart by remember(service.id) { mutableIntStateOf(service.payStartDay) }
    var payEnd by remember(service.id) { mutableIntStateOf(service.payEndDay) }
    var meterNames by remember(service.id) {
        mutableStateOf(serviceWithMeters.meters.associate { it.id to it.name })
    }
    var newMeterName by remember(service.id) { mutableStateOf("") }
    var errorText by remember(service.id) { mutableStateOf<String?>(null) }
    var meterToDelete by remember(service.id) { mutableStateOf<MeterEntity?>(null) }
    var confirmDeleteService by remember(service.id) { mutableStateOf(false) }

    fun save() {
        if (name.isBlank()) {
            errorText = "Введите название услуги."
            return
        }
        val updated = service.copy(
            name = name.trim(),
            unit = if (service.hasMeter) unit else "",
            enabled = enabled,
            recordStartDay = recordStart.coerceIn(1, 31),
            recordEndDay = maxOf(recordEnd, recordStart).coerceIn(1, 31),
            recordReminderEnabled = recordReminder && service.hasMeter,
            payStartDay = payStart.coerceIn(1, 31),
            payEndDay = maxOf(payEnd, payStart).coerceIn(1, 31),
            payReminderEnabled = payReminder,
        )
        val renames = meterNames.filterKeys { meterId ->
            serviceWithMeters.meters.any { it.id == meterId }
        }
        onSave(updated, renames)
        onBack()
    }

    ScreenScaffold(title = "Настройки услуги", onBack = onBack) { padding ->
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
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            errorText = null
                        },
                        label = { Text("Название услуги", fontSize = 18.sp) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    HintText(
                        if (service.hasMeter) {
                            "Тип: со счётчиком — показания записываются вручную."
                        } else {
                            "Тип: только оплата — показания не нужны."
                        },
                    )
                    ToggleRow(
                        title = "Услуга включена",
                        subtitle = "Выключенная услуга не показывается на главном экране и не напоминает о себе. История сохраняется.",
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                    )
                    if (service.hasMeter) {
                        Spacer(Modifier.height(10.dp))
                        Text("Единица измерения", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        val unitOptions = listOf("м³" to "м³", "кВт·ч" to "кВт·ч", "л" to "л", "" to "Без единицы")
                        unitOptions.chunked(2).forEach { rowOptions ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                rowOptions.forEach { (value, label) ->
                                    FilterChip(
                                        selected = unit == value,
                                        onClick = { unit = value },
                                        label = { Text(label, fontSize = 18.sp) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            if (service.hasMeter) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "Напоминание о показаниях",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        ToggleRow(
                            title = "Напоминать записать показания",
                            subtitle = "В первый день — «запишите показания», в последний день периода — повтор, если ещё не записано.",
                            checked = recordReminder,
                            onCheckedChange = { recordReminder = it },
                        )
                        DayStepper(
                            label = "Первый день записи",
                            day = recordStart,
                            onDayChange = { day ->
                                recordStart = day
                                if (recordEnd < day) recordEnd = day
                            },
                        )
                        Spacer(Modifier.height(14.dp))
                        DayStepper(
                            label = "Последний день записи",
                            day = recordEnd,
                            onDayChange = { recordEnd = it },
                            minDay = recordStart,
                        )
                        Spacer(Modifier.height(10.dp))
                        HintText("Период записи: ${Formatters.periodLabel(recordStart, recordEnd)}. Если в месяце нет такого числа (например, 30 февраля), напоминание придёт в последний день месяца.")
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Напоминание об оплате",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    ToggleRow(
                        title = "Напоминать оплатить",
                        subtitle = "В первый день периода — «пора оплатить», в последний день — повтор, если оплата не отмечена.",
                        checked = payReminder,
                        onCheckedChange = { payReminder = it },
                    )
                    DayStepper(
                        label = "Начало периода оплаты",
                        day = payStart,
                        onDayChange = { day ->
                            payStart = day
                            if (payEnd < day) payEnd = day
                        },
                    )
                    Spacer(Modifier.height(14.dp))
                    DayStepper(
                        label = "Конец периода оплаты",
                        day = payEnd,
                        onDayChange = { payEnd = it },
                        minDay = payStart,
                    )
                    Spacer(Modifier.height(10.dp))
                    HintText("Период оплаты: ${Formatters.periodLabel(payStart, payEnd)} каждый месяц.")
                }
            }

            HintText("Пример настройки: газ записывать 30-го числа, свет — 20-го, оплату — с 12 по 15 число.")

            if (service.hasMeter) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "Счётчики услуги",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        HintText("Например, у воды два счётчика: «Холодная» и «Горячая», у света — «День» и «Ночь».")
                        Spacer(Modifier.height(12.dp))
                        serviceWithMeters.meters.forEach { meter ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedTextField(
                                    value = meterNames[meter.id] ?: meter.name,
                                    onValueChange = { text ->
                                        meterNames = meterNames + (meter.id to text)
                                    },
                                    label = { Text("Название счётчика") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { meterToDelete = meter },
                                    modifier = Modifier.padding(start = 6.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Удалить счётчик",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = newMeterName,
                                onValueChange = { newMeterName = it },
                                label = { Text("Новый счётчик") },
                                placeholder = { Text("Например: Ночь") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    if (newMeterName.isNotBlank()) {
                                        onAddMeter(service.id, newMeterName)
                                        newMeterName = ""
                                    }
                                },
                                modifier = Modifier.height(58.dp),
                            ) {
                                Text("Добавить", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        HintText("Счётчики добавляются и удаляются сразу, названия сохраняются кнопкой «Сохранить настройки» ниже.")
                    }
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            BigButton(text = "Сохранить настройки", onClick = ::save, modifier = Modifier.fillMaxWidth())

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Удаление услуги",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Услуга, её показания и отметки об оплате будут удалены безвозвратно.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { confirmDeleteService = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                    ) {
                        Text("Удалить услугу", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    meterToDelete?.let { meter ->
        ConfirmDialog(
            title = "Удалить счётчик?",
            text = "Счётчик «${meter.name}» будет удалён вместе со всеми его показаниями. " +
                "Отметки об оплате услуги останутся.",
            confirmText = "Удалить",
            onConfirm = {
                onDeleteMeter(meter)
                meterToDelete = null
            },
            onDismiss = { meterToDelete = null },
        )
    }

    if (confirmDeleteService) {
        ConfirmDialog(
            title = "Удалить услугу?",
            text = "Услуга «${service.name}», её показания и отметки об оплате будут удалены безвозвратно.",
            confirmText = "Удалить",
            onConfirm = {
                onDeleteService(service.id)
                confirmDeleteService = false
                onDeleted()
            },
            onDismiss = { confirmDeleteService = false },
        )
    }
}
