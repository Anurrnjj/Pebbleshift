package com.example.habitflow

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habitflow.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); enableEdgeToEdge(); setContent {
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            (applicationContext as HabitApp).reminders.reschedule()
        }
        val prefs = remember { getSharedPreferences("settings", Context.MODE_PRIVATE) }
        var mode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
        DisposableEffect(prefs) { val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == "theme") mode = prefs.getString("theme", "system") ?: "system" }; prefs.registerOnSharedPreferenceChangeListener(listener); onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) } }
        val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
        MaterialTheme(colorScheme = if (dark) darkColorScheme(
            primary = Color(0xFFFF8C83), onPrimary = Color(0xFF4C080B),
            primaryContainer = Color(0xFF632025), onPrimaryContainer = Color(0xFFFFDAD6),
            background = Color(0xFF171313), onBackground = Color(0xFFF4EBE9),
            surface = Color(0xFF171313), onSurface = Color(0xFFF4EBE9),
            surfaceVariant = Color(0xFF302726), onSurfaceVariant = Color(0xFFD8C5C1),
            outline = Color(0xFF8D7875)
        ) else lightColorScheme(
            primary = Color(0xFFB4232C), onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE4E1), onPrimaryContainer = Color(0xFF681019),
            background = Color(0xFFFCFAF8), onBackground = Color(0xFF241B1B),
            surface = Color(0xFFFCFAF8), onSurface = Color(0xFF241B1B),
            surfaceVariant = Color(0xFFF3EEEB), onSurfaceVariant = Color(0xFF675956),
            outline = Color(0xFFAD9B96)
        ), typography = PebbleTypography) { AppRoot(viewModel()) }
    } }
}
