package com.circuitlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = AppState.dark
            val cs = if (dark) darkColorScheme(primary = Color(0xFFE6B34A), onPrimary = Color(0xFF1A1200), secondary = Color(0xFF4CE0A0), background = Color(0xFF07120C), surface = Color(0xFF0F2318), surfaceVariant = Color(0xFF1B3526), onBackground = Color(0xFFE8F5EC), onSurface = Color(0xFFE8F5EC))
            else lightColorScheme(primary = Color(0xFF1565C0), secondary = Color(0xFFE65100), background = Color(0xFFEAF3FD), surface = Color.White, surfaceVariant = Color(0xFFD6E6F8), onBackground = Color(0xFF0D2B52), onSurface = Color(0xFF0D2B52))
            MaterialTheme(colorScheme = cs) {
                CompositionLocalProvider(LocalLayoutDirection provides if (AppState.lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) { App() }
            }
        }
    }
}
