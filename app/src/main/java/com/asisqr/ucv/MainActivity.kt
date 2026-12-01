package com.asisqr.ucv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.asisqr.ucv.ui.navigation.NavGraph
import com.asisqr.ucv.ui.theme.AsisQRUCVTheme

class MainActivity : ComponentActivity() {
    private val openQrState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            AsisQRUCVTheme {
                NavGraph(openQrFromNotification = openQrState.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent != null) {
            setIntent(intent)
            handleIntent(intent)
        }
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("open_qr", false) == true || intent?.getStringExtra("type") == "attendance_open") {
            openQrState.value = true
        }
    }
}
