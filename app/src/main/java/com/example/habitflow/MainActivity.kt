package com.example.habitflow

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habitflow.ui.AppRoot
import com.example.habitflow.ui.PebbleGlassTheme
import com.example.habitflow.ui.PebbleTypography

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                (applicationContext as HabitApp).reminders.reschedule()
            }
            val prefs = remember { getSharedPreferences("settings", Context.MODE_PRIVATE) }
            var mode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
            DisposableEffect(prefs) {
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == "theme") mode = prefs.getString("theme", "system") ?: "system"
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            val dark = when (mode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            MaterialTheme(
                colorScheme = if (dark) {
                    darkColorScheme(
                        primary = Color(0xFFFF7D2E),
                        onPrimary = Color(0xFF1A0704),
                        primaryContainer = Color(0xFF47180E),
                        onPrimaryContainer = Color(0xFFFFDFCE),
                        secondary = Color(0xFFFFB25C),
                        onSecondary = Color(0xFF1B0E04),
                        background = Color(0xFF0E0809),
                        onBackground = Color(0xFFFAF3F0),
                        surface = Color(0xFF140D0D),
                        onSurface = Color(0xFFFAF3F0),
                        surfaceVariant = Color(0xFF281816),
                        onSurfaceVariant = Color(0xFFDCC7C2),
                        surfaceContainer = Color(0xFF170F0F),
                        surfaceContainerHigh = Color(0xFF1D1312),
                        surfaceContainerHighest = Color(0xFF261816),
                        outline = Color(0xFF8C6E69),
                        error = Color(0xFFFF6E6E),
                        errorContainer = Color(0xFF5E1418),
                        onErrorContainer = Color(0xFFFFDAD8)
                    )
                } else {
                    lightColorScheme(
                        primary = Color(0xFFD64B18),
                        onPrimary = Color.White,
                        primaryContainer = Color(0xFFFFE5D6),
                        onPrimaryContainer = Color(0xFF4B1505),
                        secondary = Color(0xFF141112),
                        onSecondary = Color.White,
                        background = Color(0xFFFFF8F4),
                        onBackground = Color(0xFF1C1311),
                        surface = Color(0xFFFFF8F4),
                        onSurface = Color(0xFF1C1311),
                        surfaceVariant = Color(0xFFF5E6DF),
                        onSurfaceVariant = Color(0xFF64504B),
                        surfaceContainer = Color(0xFFFAF0EB),
                        surfaceContainerHigh = Color(0xFFF6E8E2),
                        surfaceContainerHighest = Color(0xFFF0DDD5),
                        outline = Color(0xFFB3958C),
                        error = Color(0xFFC62828),
                        errorContainer = Color(0xFFFFDAD6),
                        onErrorContainer = Color(0xFF5D0C0C)
                    )
                },
                typography = PebbleTypography
            ) {
                PebbleGlassTheme(darkTheme = dark) {
                    AppRoot(viewModel())
                }
            }
        }
    }
}
