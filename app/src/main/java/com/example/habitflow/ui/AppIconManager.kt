package com.example.habitflow.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.habitflow.R

/**
 * Keeps the home-screen launcher icon alias, Recent Apps header, and notification accent color
 * aligned with the user's selected [GlassColorTheme].
 */
object AppIconManager {
    private const val MANIFEST_PACKAGE = "com.example.habitflow"
    const val PREF_MATCH_APP_ICON = "match_app_icon"
    private const val DEFAULT_ALIAS = "$MANIFEST_PACKAGE.LauncherViolet"

    fun resolveTargetTheme(matchAppIcon: Boolean, colorThemeId: String?): GlassColorTheme =
        if (matchAppIcon) GlassColorTheme.fromId(colorThemeId) else GlassColorTheme.VIOLET

    fun aliasClassFor(theme: GlassColorTheme): String = when (theme) {
        GlassColorTheme.RED -> "$MANIFEST_PACKAGE.LauncherRed"
        GlassColorTheme.ORANGE -> "$MANIFEST_PACKAGE.LauncherOrange"
        GlassColorTheme.BLUE -> "$MANIFEST_PACKAGE.LauncherBlue"
        GlassColorTheme.EMERALD -> "$MANIFEST_PACKAGE.LauncherEmerald"
        GlassColorTheme.VIOLET -> "$MANIFEST_PACKAGE.LauncherViolet"
        GlassColorTheme.MONO -> "$MANIFEST_PACKAGE.LauncherMono"
    }

    fun iconResFor(theme: GlassColorTheme): Int = when (theme) {
        GlassColorTheme.RED -> R.mipmap.ic_pebble_red
        GlassColorTheme.ORANGE -> R.mipmap.ic_pebble_orange
        GlassColorTheme.BLUE -> R.mipmap.ic_pebble_blue
        GlassColorTheme.EMERALD -> R.mipmap.ic_pebble_emerald
        GlassColorTheme.VIOLET -> R.mipmap.ic_pebble_violet
        GlassColorTheme.MONO -> R.mipmap.ic_pebble_mono
    }

    fun accentArgbFor(theme: GlassColorTheme): Int = when (theme) {
        GlassColorTheme.RED -> 0xFFB4232C.toInt()
        GlassColorTheme.ORANGE -> 0xFFD65117.toInt()
        GlassColorTheme.BLUE -> 0xFF1F6FEB.toInt()
        GlassColorTheme.EMERALD -> 0xFF139164.toInt()
        GlassColorTheme.VIOLET -> 0xFF7C3AED.toInt()
        GlassColorTheme.MONO -> 0xFF3A3F4B.toInt()
    }

    /**
     * Switches the active launcher `<activity-alias>` when needed.
     * Enables the new alias before disabling old ones so the launcher never sees zero icons.
     */
    fun syncLauncherIcon(context: Context) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val matchIcon = prefs.getBoolean(PREF_MATCH_APP_ICON, true)
        val targetTheme = resolveTargetTheme(
            matchAppIcon = matchIcon,
            colorThemeId = prefs.getString("color_theme", GlassColorTheme.VIOLET.id)
        )
        val targetClass = aliasClassFor(targetTheme)
        val pm = context.packageManager
        val pkg = context.packageName
        val targetComponent = ComponentName(pkg, targetClass)

        val currentState = try {
            pm.getComponentEnabledSetting(targetComponent)
        } catch (_: Exception) {
            return
        }
        val alreadyTargetEnabled = if (targetClass == DEFAULT_ALIAS) {
            currentState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                currentState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        } else {
            currentState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }

        val othersToDisable = GlassColorTheme.entries
            .map { ComponentName(pkg, aliasClassFor(it)) }
            .filter { component ->
                if (component == targetComponent) return@filter false
                val st = try {
                    pm.getComponentEnabledSetting(component)
                } catch (_: Exception) {
                    return@filter false
                }
                if (component.className == DEFAULT_ALIAS) {
                    st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                        st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                } else {
                    st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                }
            }

        if (alreadyTargetEnabled && othersToDisable.isEmpty()) return

        if (!alreadyTargetEnabled) {
            try {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
                return
            }
        }
        othersToDisable.forEach { component ->
            try {
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
            }
        }
    }
}
