package com.example.habitflow

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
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
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.example.habitflow.reminders.Reminders
import com.example.habitflow.ui.AppIconManager
import com.example.habitflow.ui.AppRoot
import com.example.habitflow.ui.GlassColorTheme
import com.example.habitflow.ui.PebbleGlassTheme
import com.example.habitflow.ui.PebbleTypography
import com.example.habitflow.ui.pebblePalette
import com.example.habitflow.widget.WidgetNavRequest
import com.example.habitflow.widget.WidgetRoutes

class MainActivity : ComponentActivity() {
    private val pendingWidgetNav = mutableStateOf<WidgetNavRequest?>(null)
    private var widgetNavCounter = 0L

    private fun dispatchWidgetIntent(intent: Intent?) {
        Reminders.consumeNotificationOpenIntent(intent, applicationContext as HabitApp)
        val parsed = WidgetRoutes.parseIntent(intent, ++widgetNavCounter) ?: return
        WidgetRoutes.clearIntentExtras(intent)
        pendingWidgetNav.value = parsed
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { (applicationContext as HabitApp).reminders.rescheduleIfStale() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dispatchWidgetIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) {
                    lifecycleScope.launch { (applicationContext as HabitApp).reminders.reschedule() }
                }
            }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val prefs = remember { getSharedPreferences("settings", Context.MODE_PRIVATE) }
            var mode by remember { mutableStateOf(prefs.getString("theme", "dark") ?: "dark") }
            var colorThemeId by remember { mutableStateOf(prefs.getString("color_theme", GlassColorTheme.VIOLET.id) ?: GlassColorTheme.VIOLET.id) }
            var matchAppIcon by remember { mutableStateOf(prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)) }
            DisposableEffect(prefs) {
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    when (key) {
                        "theme" -> mode = prefs.getString("theme", "dark") ?: "dark"
                        "color_theme" -> colorThemeId = prefs.getString("color_theme", GlassColorTheme.VIOLET.id) ?: GlassColorTheme.VIOLET.id
                        AppIconManager.PREF_MATCH_APP_ICON -> matchAppIcon = prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)
                        null -> {
                            mode = prefs.getString("theme", "dark") ?: "dark"
                            colorThemeId = prefs.getString("color_theme", GlassColorTheme.VIOLET.id) ?: GlassColorTheme.VIOLET.id
                            matchAppIcon = prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)
                        }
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
            val effectiveIconTheme = AppIconManager.resolveTargetTheme(matchAppIcon, colorTheme.id)
            LaunchedEffect(effectiveIconTheme) {
                val headerColor = AppIconManager.accentArgbFor(effectiveIconTheme)
                val taskDesc = if (Build.VERSION.SDK_INT >= 33) {
                    ActivityManager.TaskDescription.Builder()
                        .setLabel("PebbleShift")
                        .setPrimaryColor(headerColor)
                        .build()
                } else {
                    @Suppress("DEPRECATION")
                    ActivityManager.TaskDescription("PebbleShift", null, headerColor)
                }
                setTaskDescription(taskDesc)
            }
            val activePalette = remember(colorTheme, dark) { pebblePalette(colorTheme, dark) }
            val colorScheme = remember(activePalette, dark) {
                if (dark) {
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
                }
            }
            MaterialTheme(
                colorScheme = colorScheme,
                typography = PebbleTypography
            ) {
                PebbleGlassTheme(colorTheme = colorTheme, darkTheme = dark) {
                    AppRoot(
                        vm = viewModel(),
                        widgetNavRequest = pendingWidgetNav.value,
                        onConsumeWidgetNav = { consumedId ->
                            if (pendingWidgetNav.value?.requestId == consumedId) {
                                pendingWidgetNav.value = null
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchWidgetIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            AppIconManager.syncLauncherIcon(applicationContext)
        }
    }
}
