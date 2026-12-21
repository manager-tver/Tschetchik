package com.tohavpn.tschetchik.ui

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.tohavpn.tschetchik.MainActivity
import java.io.File

/**
 * Shown after an uncaught crash (see TschetschikApplication crash handler).
 * Displays the saved stack trace so a screenshot can be sent to the developer,
 * and offers a button to open the app again (which clears the crash report).
 *
 * Deliberately built with plain framework views (no Compose) so the crash
 * screen itself cannot crash for Compose-related reasons.
 */
class CrashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = runCatching {
            File(filesDir, CRASH_FILE_NAME).readText()
        }.getOrDefault("")

        val padding = (24 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }

        val title = TextView(this).apply {
            text = "Приложение закрылось с ошибкой"
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
        }
        val hint = TextView(this).apply {
            text = "Сделайте скриншот этого экрана и отправьте его тому, кто дал вам приложение, — " +
                "по этому тексту ошибку можно быстро найти и исправить."
            textSize = 16f
        }
        val body = TextView(this).apply {
            text = report.take(12000)
            textSize = 12f
            typeface = Typeface.MONOSPACE
        }
        val button = Button(this).apply {
            text = "Открыть приложение"
            textSize = 18f
            gravity = Gravity.CENTER
            setOnClickListener {
                runCatching {
                    File(filesDir, CRASH_FILE_NAME).delete()
                    File(filesDir, CRASH_TIME_FILE_NAME).delete()
                }
                startActivity(
                    Intent(this@CrashActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    },
                )
                finish()
            }
        }

        listOf(title, hint, body, button).forEach { view ->
            layout.addView(view)
            val params = view.layoutParams as? LinearLayout.LayoutParams
                ?: LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
            params.topMargin = padding / 2
            view.layoutParams = params
        }

        setContentView(ScrollView(this).apply { addView(layout) })
    }

    companion object {
        const val CRASH_FILE_NAME = "last_crash.txt"
        const val CRASH_TIME_FILE_NAME = "last_crash_time.txt"
    }
}
