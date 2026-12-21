package com.tohavpn.tschetchik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.tohavpn.tschetchik.ui.TschetschikApp
import com.tohavpn.tschetchik.ui.TschetschikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TschetschikTheme {
                TschetschikApp()
            }
        }
    }
}
