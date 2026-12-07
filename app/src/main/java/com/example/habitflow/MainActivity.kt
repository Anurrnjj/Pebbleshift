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
import com.example.habitflow.ui.GlassColorTheme
import com.example.habitflow.ui.PebbleGlassTheme
import com.example.habitflow.ui.PebbleTypography
import com.example.habitflow.ui.pebblePalette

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
            var colorThemeId by remember { mutableStateOf(prefs.getString("color_theme", GlassColorTheme.RED.id) ?: GlassColorTheme.RED.id) }
            DisposableEffect(prefs) {
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    when (key) {
                        "theme" -> mode = prefs.getString("theme", "system") ?: "system"
                        "color_theme" -> colorThemeId = prefs.getString("color_theme", GlassColorTheme.RED.id) ?: GlassColorTheme.RED.id
                    }
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            val dark = when (mode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            val colorTheme = GlassColorTheme.fromId(colorThemeId)
            val activePalette = pebblePalette(colorTheme, dark)
            MaterialTheme(
                colorScheme = if (activePalette.isHover2D && dark) {
                    darkColorScheme(
                        primary = activePalette.accentOrange,
                        onPrimary = activePalette.hoverWhiteContent,
                        primaryContainer = activePalette.materialContainerDark,
                        onPrimaryContainer = Color(0xFFFFEFF2),
                        secondary = activePalette.accentAmber,
                        onSecondary = activePalette.hoverWhiteContent,
                        background = Color(0xFF170B21),
                        onBackground = Color(0xFFFFFFFF),
                        surface = Color(0xFF231131),
                        onSurface = Color(0xFFFFFFFF),
                        surfaceVariant = Color(0xFF39204C),
                        onSurfaceVariant = Color(0xFFE0D1EB),
                        surfaceContainer = Color(0xFF291538),
                        surfaceContainerHigh = Color(0xFF321B44),
                        surfaceContainerHighest = Color(0xFF3E2353),
                        outline = Color(0xFF7D5D96),
                        error = Color(0xFFFF7A85),
                        errorContainer = Color(0xFF5D192B),
                        onErrorContainer = Color(0xFFFFDCE0)
                    )
                } else if (activePalette.isHover2D) {
                    lightColorScheme(
                        primary = activePalette.materialPrimaryLight,
                        onPrimary = Color.White,
                        primaryContainer = activePalette.materialContainerLight,
                        onPrimaryContainer = Color(0xFF210F2E),
                        secondary = Color(0xFF2A153B),
                        onSecondary = Color.White,
                        background = Color(0xFFFBF9FD),
                        onBackground = Color(0xFF1D0D29),
                        surface = Color(0xFFFBF9FD),
                        onSurface = Color(0xFF1D0D29),
                        surfaceVariant = Color(0xFFEFE9F5),
                        onSurfaceVariant = Color(0xFF5A456B),
                        surfaceContainer = Color(0xFFF6F2FA),
                        surfaceContainerHigh = Color(0xFFEDE7F4),
                        surfaceContainerHighest = Color(0xFFE4DCEE),
                        outline = Color(0xFF9C89AD),
                        error = Color(0xFFC62839),
                        errorContainer = Color(0xFFFFDAD9),
                        onErrorContainer = Color(0xFF5D0C17)
                    )
                } else if (dark) {
                    darkColorScheme(
                        primary = activePalette.accentOrange,
                        onPrimary = Color(0xFF0B0B0E),
                        primaryContainer = activePalette.materialContainerDark,
                        onPrimaryContainer = Color(0xFFF9F6F8),
                        secondary = activePalette.accentAmber,
                        onSecondary = Color(0xFF0B0B0E),
                        background = Color(0xFF0D0D10),
                        onBackground = Color(0xFFF6F6F9),
                        surface = Color(0xFF141418),
                        onSurface = Color(0xFFF6F6F9),
                        surfaceVariant = Color(0xFF222228),
                        onSurfaceVariant = Color(0xFFC9C9D2),
                        surfaceContainer = Color(0xFF16161B),
                        surfaceContainerHigh = Color(0xFF1C1C22),
                        surfaceContainerHighest = Color(0xFF24242B),
                        outline = Color(0xFF727280),
                        error = Color(0xFFFF6E78),
                        errorContainer = Color(0xFF5E1418),
                        onErrorContainer = Color(0xFFFFDAD8)
                    )
                } else {
                    lightColorScheme(
                        primary = activePalette.materialPrimaryLight,
                        onPrimary = Color.White,
                        primaryContainer = activePalette.materialContainerLight,
                        onPrimaryContainer = Color(0xFF16161A),
                        secondary = Color(0xFF141418),
                        onSecondary = Color.White,
                        background = Color(0xFFFAF9FC),
                        onBackground = Color(0xFF16161A),
                        surface = Color(0xFFFAF9FC),
                        onSurface = Color(0xFF16161A),
                        surfaceVariant = Color(0xFFEFEEF3),
                        onSurfaceVariant = Color(0xFF555562),
                        surfaceContainer = Color(0xFFF5F4F8),
                        surfaceContainerHigh = Color(0xFFEFEFF4),
                        surfaceContainerHighest = Color(0xFFE6E6ED),
                        outline = Color(0xFF9C9CA8),
                        error = Color(0xFFC62828),
                        errorContainer = Color(0xFFFFDAD6),
                        onErrorContainer = Color(0xFF5D0C0C)
                    )
                },
                typography = PebbleTypography
            ) {
                PebbleGlassTheme(colorTheme = colorTheme, darkTheme = dark) {
                    AppRoot(viewModel())
                }
            }
        }
    }
}
