package com.asisqr.ucv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.asisqr.ucv.ui.navigation.NavGraph
import com.asisqr.ucv.ui.theme.AsisQRUCVTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AsisQRUCVTheme {
                NavGraph()
            }
        }
    }
}
