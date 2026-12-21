package com.tohavpn.tschetchik.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tohavpn.tschetchik.BuildConfig
import com.tohavpn.tschetchik.R

@Composable
fun AboutScreen(onBack: () -> Unit) {
    ScreenScaffold(title = "О приложении", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Attached round TohaVpn logo + brand line (also shown on the home screen).
            Image(
                painter = painterResource(id = R.drawable.logo_tohavpn),
                contentDescription = "Логотип TohaVpn",
                modifier = Modifier
                    .size(148.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            Text(
                text = "TohaVpn создаёт сайты и приложения",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "TСчетчик",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Версия ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Тетрадка для коммунальных показаний и оплаты: газ, вода, свет, интернет и телефон.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Для каждой услуги можно настроить свой день записи показаний и период оплаты — например, газ записывать 30-го числа, свет — 20-го, а оплату — с 12 по 15 число.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Все данные хранятся только на этом телефоне. Интернет приложении не нужен: нет аккаунта, сервера и рекламы.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Если напоминания перестали приходить после обновления телефона, откройте настройки приложения и отключите экономию батареи для TСчетчик — там есть короткая инструкция для Xiaomi, Huawei и Samsung.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Text(
                text = "Сделано для родителей: крупные кнопки, крупный шрифт.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
