package com.tohavpn.tschetchik.ui

import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddServiceScreen(
    onBack: () -> Unit,
    onCreate: suspend (name: String, unit: String, hasMeter: Boolean, meterName: String) -> Long,
    onCreated: (serviceId: Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var hasMeter by remember { mutableStateOf(true) }
    var unit by remember { mutableStateOf("м³") }
    var meterName by remember { mutableStateOf("Счётчик") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun create() {
        if (name.isBlank()) {
            errorText = "Введите название услуги, например «Интернет» или «Гараж»."
            return
        }
        scope.launch {
            val id = onCreate(
                name.trim(),
                if (hasMeter) unit else "",
                hasMeter,
                meterName.trim().ifBlank { "Счётчик" },
            )
            onCreated(id)
        }
    }

    ScreenScaffold(title = "Новая услуга", onBack = onBack) { padding ->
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
                        placeholder = { Text("Например: Интернет у родителей") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text("Тип услуги", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    TypeChoiceRow(
                        selected = hasMeter,
                        title = "Со счётчиком",
                        subtitle = "Газ, вода, свет — будут показания и расход",
                        onClick = { hasMeter = true },
                    )
                    Spacer(Modifier.height(10.dp))
                    TypeChoiceRow(
                        selected = !hasMeter,
                        title = "Только оплата",
                        subtitle = "Интернет, телефон — без показаний",
                        onClick = { hasMeter = false },
                    )

                    if (hasMeter) {
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = meterName,
                            onValueChange = { meterName = it },
                            label = { Text("Название счётчика", fontSize = 18.sp) },
                            supportingText = {
                                Text(
                                    "Второй счётчик добавите позже в настройках услуги.",
                                    fontSize = 16.sp,
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("Единица измерения", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        val unitOptions = listOf("м³", "кВт·ч", "л", "")
                        val unitLabels = mapOf("" to "Без единицы")
                        unitOptions.chunked(2).forEach { rowOptions ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                rowOptions.forEach { option ->
                                    FilterChip(
                                        selected = unit == option,
                                        onClick = { unit = option },
                                        label = {
                                            Text(unitLabels[option] ?: option, fontSize = 18.sp)
                                        },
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

            HintText("После создания откроются настройки услуги — там задаются дни записи показаний и период оплаты.")

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            BigButton(text = "Создать услугу", onClick = ::create, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TypeChoiceRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
