package com.tohavpn.tschetchik.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tohavpn.tschetchik.data.PaymentEntity
import com.tohavpn.tschetchik.data.ReadingEntity
import com.tohavpn.tschetchik.domain.Consumption
import com.tohavpn.tschetchik.domain.Formatters
import com.tohavpn.tschetchik.domain.ReadingValidation
import com.tohavpn.tschetchik.domain.ReadingValidator
import kotlinx.coroutines.launch
import java.time.YearMonth

private fun initialTexts(
    serviceUi: ServiceUi,
    readings: List<ReadingEntity>,
    month: YearMonth,
): Map<Long, String> =
    serviceUi.meters.associate { meter ->
        meter.id to (
            serviceUi.readingFor(meter.id, month, readings)?.let {
                Formatters.formatInput(it.value)
            } ?: ""
            )
    }

private fun existingPhotoPath(
    serviceUi: ServiceUi,
    readings: List<ReadingEntity>,
    month: YearMonth,
): String? = serviceUi.meters.firstNotNullOfOrNull { meter ->
    serviceUi.readingFor(meter.id, month, readings)?.photoPath
}

/** Keeps only digits and one decimal separator while typing. */
private fun filterReadingInput(input: String): String {
    val result = StringBuilder()
    var separatorSeen = false
    for (ch in input) {
        when {
            ch.isDigit() -> result.append(ch)
            (ch == ',' || ch == '.') && !separatorSeen -> {
                result.append(',')
                separatorSeen = true
            }
        }
        if (result.length >= 14) break
    }
    return result.toString()
}

@Composable
fun ServiceDetailScreen(
    serviceUi: ServiceUi,
    readings: List<ReadingEntity>,
    payments: List<PaymentEntity>,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveReadings: (YearMonth, Map<Long, Double>, String?) -> Unit,
    onDeleteReadings: (List<Long>, YearMonth) -> Unit,
    onTogglePaid: (YearMonth, Boolean) -> Unit,
    onNewCameraPhoto: () -> Pair<Uri, String>,
    onCopyImage: suspend (Uri) -> String?,
) {
    val service = serviceUi.service
    val currentMonth = YearMonth.now()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var editingMonth by remember(service.id) { mutableStateOf(currentMonth) }
    var texts by remember(service.id, editingMonth) {
        mutableStateOf(initialTexts(serviceUi, readings, editingMonth))
    }
    var pendingPhoto by remember(service.id, editingMonth) { mutableStateOf<String?>(null) }
    var cameraFilePath by remember { mutableStateOf<String?>(null) }
    var errorText by remember(service.id) { mutableStateOf<String?>(null) }
    var savedText by remember(service.id) { mutableStateOf<String?>(null) }
    var warningMessages by remember(service.id) { mutableStateOf<List<String>?>(null) }
    var pendingValues by remember(service.id) { mutableStateOf<Map<Long, Double>?>(null) }
    var deleteMonthTarget by remember(service.id) { mutableStateOf<YearMonth?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success) {
            pendingPhoto = cameraFilePath
            savedText = null
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onCopyImage(uri)?.let {
                    pendingPhoto = it
                    savedText = null
                }
            }
        }
    }

    fun doSave(values: Map<Long, Double>) {
        onSaveReadings(editingMonth, values, pendingPhoto)
        pendingPhoto = null
        savedText = "Показания за ${Formatters.monthYearLabel(editingMonth)} сохранены."
        errorText = null
    }

    fun trySave() {
        val values = mutableMapOf<Long, Double>()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        for (meterUi in serviceUi.meterUis) {
            val meter = meterUi.meter
            val prefix = if (serviceUi.meters.size > 1) "${meter.name}: " else ""
            val previous = Consumption.previousPoint(meterUi.points, editingMonth)?.value
            val next = Consumption.nextPoint(meterUi.points, editingMonth)?.value
            when (val validation = ReadingValidator.validate(texts[meter.id] ?: "", previous, next)) {
                is ReadingValidation.Ok -> values[meter.id] = validation.value
                is ReadingValidation.Warning -> {
                    values[meter.id] = validation.value
                    warnings += prefix + validation.message
                }
                is ReadingValidation.Error -> errors += prefix + validation.message
            }
        }
        when {
            errors.isNotEmpty() -> {
                errorText = errors.joinToString("\n")
                savedText = null
            }
            warnings.isNotEmpty() -> {
                pendingValues = values
                warningMessages = warnings
            }
            else -> doSave(values)
        }
    }

    val recordedCurrent = serviceUi.isRecorded(currentMonth, readings)
    val paidCurrent = serviceUi.isPaid(currentMonth, payments)
    val history = buildHistory(serviceUi, readings, payments)
    val photoToShow = pendingPhoto ?: existingPhotoPath(serviceUi, readings, editingMonth)

    ScreenScaffold(
        title = service.name,
        onBack = onBack,
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Настройки услуги")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ----- Current month status -----
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Текущий месяц: ${Formatters.monthYearLabel(currentMonth)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (service.hasMeter) {
                            StatusPill(
                                text = if (recordedCurrent) "Показания записаны" else "Показания не записаны",
                                kind = if (recordedCurrent) PillKind.OK else PillKind.WARN,
                            )
                        }
                        StatusPill(
                            text = if (paidCurrent) "Оплачено" else "Не оплачено",
                            kind = if (paidCurrent) PillKind.OK else PillKind.WARN,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (service.hasMeter && service.recordReminderEnabled) {
                        HintText(
                            "Напоминание о показаниях: ${Formatters.periodLabel(service.recordStartDay, service.recordEndDay)}",
                        )
                    }
                    if (service.payReminderEnabled) {
                        HintText(
                            "Оплата: ${Formatters.periodLabel(service.payStartDay, service.payEndDay)}",
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    BigButton(
                        text = if (paidCurrent) "Оплачено ✓ — отменить" else "Отметить: оплачено",
                        onClick = { onTogglePaid(currentMonth, !paidCurrent) },
                        containerColor = if (paidCurrent) {
                            SuccessGreen
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // ----- Reading input -----
            if (service.hasMeter) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Показания за ${Formatters.monthYearLabel(editingMonth)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (editingMonth != currentMonth) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Вы исправляете показания за прошлый месяц.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = {
                                    editingMonth = currentMonth
                                    savedText = null
                                    errorText = null
                                },
                            ) {
                                Text("Вернуться к текущему месяцу", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        serviceUi.meterUis.forEach { meterUi ->
                            val meter = meterUi.meter
                            val label = if (serviceUi.meters.size > 1) meter.name else service.name
                            val previous = Consumption.previousPoint(meterUi.points, editingMonth)
                            val previousText = previous?.let {
                                "Прошлое показание: ${Formatters.formatWithUnit(it.value, service.unit)} " +
                                    "(${Formatters.monthYearLabel(it.yearMonth)})"
                            } ?: "Предыдущих показаний пока нет"
                            OutlinedTextField(
                                value = texts[meter.id] ?: "",
                                onValueChange = { input ->
                                    texts = texts + (meter.id to filterReadingInput(input))
                                    savedText = null
                                },
                                label = {
                                    Text(
                                        text = if (service.unit.isBlank()) label else "$label, ${service.unit}",
                                        fontSize = 18.sp,
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = previous?.let { Formatters.formatValue(it.value) } ?: "Например: 1234",
                                        fontSize = 20.sp,
                                    )
                                },
                                supportingText = { Text(previousText, fontSize = 16.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        Text(
                            text = "Фото счётчика (по желанию)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    val (uri, path) = onNewCameraPhoto()
                                    cameraFilePath = path
                                    cameraLauncher.launch(uri)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp),
                            ) {
                                Text("Сделать фото", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp),
                            ) {
                                Text("Из галереи", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (photoToShow != null) {
                            Spacer(Modifier.height(12.dp))
                            PhotoThumbnail(path = photoToShow, sizeDp = 132)
                            Spacer(Modifier.height(6.dp))
                            HintText(
                                if (pendingPhoto != null) {
                                    "Новое фото будет сохранено вместе с показаниями."
                                } else {
                                    "Фото за этот месяц уже сохранено на телефоне."
                                },
                            )
                        }

                        if (errorText != null) {
                            Spacer(Modifier.height(14.dp))
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = errorText!!,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                        if (savedText != null) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = savedText!!,
                                style = MaterialTheme.typography.titleMedium,
                                color = SuccessGreen,
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                        BigButton(
                            text = "Сохранить показания",
                            onClick = ::trySave,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        HintText("Если цифра меньше предыдущей, приложение предупредит — спокойно проверьте счётчик ещё раз.")
                    }
                }
            }

            // ----- History -----
            SectionTitle("История по месяцам")
            if (history.isEmpty()) {
                HintText("Здесь появятся месяцы с показаниями и оплатой.")
            }
            history.forEach { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = Formatters.monthYearLabel(item.yearMonth),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            StatusPill(
                                text = if (item.paid) "Оплачено" else "Не оплачено",
                                kind = if (item.paid) PillKind.OK else PillKind.WARN,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        serviceUi.meters.forEach { meter ->
                            val reading = item.valuesByMeter[meter.id]
                            val consumption = item.consumptionByMeter[meter.id]
                            val meterLabel = if (serviceUi.meters.size > 1) "${meter.name}: " else ""
                            if (reading != null) {
                                Text(
                                    text = "$meterLabel${Formatters.formatWithUnit(reading.value, service.unit)}",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (consumption != null) {
                                    Text(
                                        text = "Расход: ${Formatters.formatWithUnit(consumption, service.unit)}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (item.valuesByMeter.isEmpty()) {
                            HintText("Показаний за этот месяц нет, отмечена только оплата.")
                        }
                        if (item.photoPath != null) {
                            Spacer(Modifier.height(10.dp))
                            PhotoThumbnail(path = item.photoPath, sizeDp = 96)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (service.hasMeter) {
                                OutlinedButton(
                                    onClick = {
                                        editingMonth = item.yearMonth
                                        errorText = null
                                        savedText = null
                                        scope.launch { scrollState.animateScrollTo(0) }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp),
                                ) {
                                    Text("Изменить", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Button(
                                onClick = { onTogglePaid(item.yearMonth, !item.paid) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (item.paid) {
                                        SuccessGreen
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                ),
                            ) {
                                Text(
                                    text = if (item.paid) "Оплачено ✓" else "Отметить оплату",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (service.hasMeter && item.valuesByMeter.isNotEmpty()) {
                            TextButton(onClick = { deleteMonthTarget = item.yearMonth }) {
                                Text(
                                    text = "Удалить показания этого месяца",
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            BigOutlinedButton(
                text = "Настройки услуги",
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (warningMessages != null) {
        ConfirmDialog(
            title = "Проверьте показание",
            text = warningMessages!!.joinToString("\n\n"),
            confirmText = "Всё равно сохранить",
            onConfirm = {
                pendingValues?.let(::doSave)
                warningMessages = null
                pendingValues = null
            },
            onDismiss = {
                warningMessages = null
                pendingValues = null
            },
        )
    }

    deleteMonthTarget?.let { target ->
        ConfirmDialog(
            title = "Удалить показания?",
            text = "Показания за ${Formatters.monthYearLabel(target)} будут удалены. " +
                "Отметка об оплате этого месяца сохранится.",
            confirmText = "Удалить",
            onConfirm = {
                onDeleteReadings(serviceUi.meters.map { it.id }, target)
                if (editingMonth == target) {
                    texts = serviceUi.meters.associate { it.id to "" }
                    pendingPhoto = null
                }
                deleteMonthTarget = null
                savedText = null
            },
            onDismiss = { deleteMonthTarget = null },
        )
    }
}
