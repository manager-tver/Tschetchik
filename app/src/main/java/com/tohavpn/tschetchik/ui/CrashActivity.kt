package com.tohavpn.tschetchik.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tohavpn.tschetchik.MainActivity
import java.io.File

/**
 * Shown after an uncaught crash (see TschetschikApplication crash handler).
 * Displays the saved stack trace so a screenshot can be sent to the developer,
 * and offers a button to open the app again (which clears the crash report).
 */
class CrashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = runCatching {
            File(filesDir, CRASH_FILE_NAME).readText()
        }.getOrDefault("")
        setContent {
            TschetschikTheme {
                CrashScreen(report = report) {
                    runCatching {
                        File(filesDir, CRASH_FILE_NAME).delete()
                        File(filesDir, CRASH_TIME_FILE_NAME).delete()
                    }
                    startActivity(
                        Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        },
                    )
                    finish()
                }
            }
        }
    }

    companion object {
        const val CRASH_FILE_NAME = "last_crash.txt"
        const val CRASH_TIME_FILE_NAME = "last_crash_time.txt"
    }
}

@Composable
private fun CrashScreen(report: String, onOpenApp: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = "Приложение закрылось с ошибкой",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Сделайте скриншот этого экрана и отправьте его тому, кто дал вам приложение, — " +
                "по этому тексту ошибку можно быстро найти и исправить.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(16.dp))
        if (report.isNotBlank()) {
            Text(
                text = report.take(12000),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onOpenApp,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        ) {
            Text("Открыть приложение", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
