package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import com.example.habitflow.HabitApp
import com.example.habitflow.R
import com.example.habitflow.data.*
import com.example.habitflow.reminders.CHANNEL_HABITS
import com.example.habitflow.reminders.CHANNEL_TASKS
import com.example.habitflow.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Locale

private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024 // 10 MB
private val profileSheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
private val themeModeOptions = listOf("system" to "System", "dark" to "Dark", "light" to "Light")
private val avatarChoices = listOf("", "🌱", "🦊", "🦉", "🐼", "🚀", "🌟", "🎯", "🧘", "🌊", "🔥", "⚡")
private val profileMottoSuggestions = listOf(
    "1% better every day",
    "Never miss twice",
    "Small votes, big change",
    "Show up, even for 2 mins"
)

internal fun profileInitials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { word ->
            val cp = word.codePointAt(0)
            String(Character.toChars(cp)).uppercase(Locale.getDefault())
        }

data class ProfileIdentity(
    val name: String,
    val avatar: String,
    val bio: String
)

@Composable
fun rememberProfileIdentity(): ProfileIdentity {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var identity by remember(prefs) {
        mutableStateOf(
            ProfileIdentity(
                name = prefs.getString("name", "") ?: "",
                avatar = prefs.getString("avatar", "") ?: "",
                bio = prefs.getString("bio", "") ?: ""
            )
        )
    }
    DisposableEffect(prefs) {
        fun refresh() {
            identity = ProfileIdentity(
                name = prefs.getString("name", "") ?: "",
                avatar = prefs.getString("avatar", "") ?: "",
                bio = prefs.getString("bio", "") ?: ""
            )
        }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == "name" || key == "avatar" || key == "bio") {
                refresh()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        refresh()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return identity
}

@Composable
fun ProfileAvatar(
    name: String,
    avatar: String,
    size: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    glassStyle: Boolean = false
) {
    val palette = PebbleTheme.palette
    val initials = remember(name) { profileInitials(name) }
    val border = remember(glassStyle, palette) {
        BorderStroke(
            1.5.dp,
            if (glassStyle) Color.White.copy(alpha = 0.72f) else palette.accentOrange.copy(alpha = 0.7f)
        )
    }
    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = CircleShape,
        color = if (glassStyle) Color.Transparent else palette.obsidian,
        border = border
    ) {
        Box(
            modifier = if (glassStyle) Modifier.fillMaxSize().background(palette.glassStrongFill, CircleShape) else Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when {
                avatar.isNotBlank() -> Text(avatar, fontSize = (size.value * 0.46f).sp)
                initials.isNotEmpty() -> Text(
                    initials,
                    fontSize = (size.value * 0.36f).sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.pureWhite,
                    maxLines = 1
                )
                else -> Icon(
                    Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = palette.pureWhite,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        smoked = false,
        borderBrush = palette.glassSubtleBorder
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    subtitleColor: Color? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    val palette = PebbleTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(enabled = enabled, onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leading != null) leading()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) palette.textPrimary else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor ?: palette.textSecondary
                )
            }
        }
        trailing()
    }
}

@Composable
private fun ProfileGlassInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    maxLength: Int
) {
    val palette = PebbleTheme.palette
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (focused) palette.accentAmber else palette.textMuted
            )
            if (focused || value.length >= maxLength - 10) {
                Text(
                    text = "${value.length}/$maxLength",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = palette.textMuted
                )
            }
        }
        Surface(
            onClick = { runCatching { focusRequester.requestFocus() } },
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = if (focused) 0.11f else 0.06f),
            border = BorderStroke(
                width = if (focused) 1.2.dp else 1.dp,
                brush = if (focused) palette.accentRimBorder else palette.glassSubtleBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (focused) palette.accentAmber else palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { onValueChange(it.take(maxLength)) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            color = palette.pureWhite
                        ),
                        cursorBrush = SolidColor(palette.accentOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }
                    )
                }
                if (value.isNotEmpty()) {
                    Surface(
                        onClick = { onValueChange("") },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear $label",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(vm: HabitViewModel, onBack: () -> Unit = {}) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val app = context.applicationContext as HabitApp
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var bio by remember { mutableStateOf(prefs.getString("bio", "") ?: "") }
    var avatar by remember { mutableStateOf(prefs.getString("avatar", "") ?: "") }
    var editingProfile by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(normalizeThemeMode(prefs.getString("theme", "dark"))) }
    var colorTheme by remember { mutableStateOf(GlassColorTheme.fromId(prefs.getString("color_theme", GlassColorTheme.VIOLET.id))) }
    var matchAppIcon by remember { mutableStateOf(prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var autoFollowup by remember { mutableStateOf(prefs.getBoolean(PREF_AUTO_FOLLOWUP, true)) }
    var compactHabits by remember { mutableStateOf(prefs.isHabitsCompact()) }
    var compactTasks by remember { mutableStateOf(prefs.isTasksCompact()) }
    var haptics by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", true)) }

    // Keep state synced if changed externally (e.g. compact toggles on Habits/To-Do, motto from Mindset, backup restore).
    DisposableEffect(prefs) {
        fun syncAll() {
            name = prefs.getString("name", "") ?: ""
            bio = prefs.getString("bio", "") ?: ""
            avatar = prefs.getString("avatar", "") ?: ""
            mode = normalizeThemeMode(prefs.getString("theme", "dark"))
            colorTheme = GlassColorTheme.fromId(prefs.getString("color_theme", GlassColorTheme.VIOLET.id))
            matchAppIcon = prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)
            notifications = prefs.getBoolean("notifications", true)
            autoFollowup = prefs.getBoolean(PREF_AUTO_FOLLOWUP, true)
            compactHabits = prefs.isHabitsCompact()
            compactTasks = prefs.isTasksCompact()
            haptics = prefs.getBoolean("haptics", true)
            sound = prefs.getBoolean("sound", true)
        }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                null -> syncAll()
                "name" -> name = prefs.getString("name", "") ?: ""
                "bio" -> bio = prefs.getString("bio", "") ?: ""
                "avatar" -> avatar = prefs.getString("avatar", "") ?: ""
                "theme" -> mode = normalizeThemeMode(prefs.getString("theme", "dark"))
                "color_theme" -> colorTheme = GlassColorTheme.fromId(prefs.getString("color_theme", GlassColorTheme.VIOLET.id))
                AppIconManager.PREF_MATCH_APP_ICON -> matchAppIcon = prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)
                "notifications" -> notifications = prefs.getBoolean("notifications", true)
                PREF_AUTO_FOLLOWUP -> autoFollowup = prefs.getBoolean(PREF_AUTO_FOLLOWUP, true)
                PREF_COMPACT_HABITS -> compactHabits = prefs.isHabitsCompact()
                PREF_COMPACT_TASKS -> compactTasks = prefs.isTasksCompact()
                PREF_COMPACT_MODE_LEGACY -> {
                    compactHabits = prefs.isHabitsCompact()
                    compactTasks = prefs.isTasksCompact()
                }
                "haptics" -> haptics = prefs.getBoolean("haptics", true)
                "sound" -> sound = prefs.getBoolean("sound", true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        syncAll()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var exactAllowed by remember { mutableStateOf(app.reminders.canScheduleExact()) }
    var notifPermissionGranted by remember { mutableStateOf(app.reminders.areSystemNotificationsEnabled()) }
    var habitChannelEnabled by remember { mutableStateOf(app.reminders.isChannelEnabled(CHANNEL_HABITS)) }
    var taskChannelEnabled by remember { mutableStateOf(app.reminders.isChannelEnabled(CHANNEL_TASKS)) }
    var batteryUnrestricted by remember { mutableStateOf(app.reminders.isIgnoringBatteryOptimizations()) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, app, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val prevExact = exactAllowed
                val prevReady = notifPermissionGranted && habitChannelEnabled && taskChannelEnabled
                val prevBattery = batteryUnrestricted
                val nextExact = app.reminders.canScheduleExact()
                val nextPerm = app.reminders.areSystemNotificationsEnabled()
                val nextHabitCh = app.reminders.isChannelEnabled(CHANNEL_HABITS)
                val nextTaskCh = app.reminders.isChannelEnabled(CHANNEL_TASKS)
                val nextBattery = app.reminders.isIgnoringBatteryOptimizations()
                exactAllowed = nextExact
                notifPermissionGranted = nextPerm
                habitChannelEnabled = nextHabitCh
                taskChannelEnabled = nextTaskCh
                batteryUnrestricted = nextBattery
                if ((!prevExact && nextExact) ||
                    (!prevReady && nextPerm && nextHabitCh && nextTaskCh) ||
                    (!prevBattery && nextBattery)
                ) {
                    scope.launch { app.reminders.reschedule() }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var backupBusy by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var deleteArchivedTarget by remember { mutableStateOf<Habit?>(null) }

    val appVersionText = remember(context) {
        try {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= 28) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            "PebbleShift · v${info.versionName ?: "1.0"} (build $code)"
        } catch (_: Exception) {
            "PebbleShift · v1.0"
        }
    }

    fun showNotice(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val habits by vm.habits.collectAsStateWithLifecycle()
    val activeHabits = remember(habits) { habits.filterNot { it.archived } }
    val archived = remember(habits) { habits.filter { it.archived } }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && !backupBusy) {
            scope.launch {
                backupBusy = true
                try {
                    val summary = withContext(Dispatchers.IO + NonCancellable) { exportBackup(app, uri) }
                    showNotice("Exported ${summary.first} habits, ${summary.second} tasks.")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    val reason = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unexpected error."
                    showNotice("Export failed: $reason")
                } finally {
                    backupBusy = false
                }
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !backupBusy) {
            scope.launch {
                backupBusy = true
                try {
                    val summary = withContext(Dispatchers.IO + NonCancellable) { importBackup(app, uri) }
                    showNotice("Restored ${summary.first} habits, ${summary.second} tasks.")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    val reason = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unexpected error."
                    showNotice("Restore failed: $reason")
                } finally {
                    backupBusy = false
                }
            }
        }
    }

    fun openSettings(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            showNotice("Couldn't open system settings.")
        }
    }

    fun openExternalUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            showNotice("Couldn't open browser.")
        }
    }

    val sheetShape = profileSheetShape

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBack
            )
            .statusBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(palette.modalGradient, sheetShape)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.28f))
                    )

                    // Header row: avatar + identity + edit + close
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileAvatar(
                            name = name,
                            avatar = avatar,
                            size = 52.dp,
                            onClick = { editingProfile = !editingProfile }
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { editingProfile = !editingProfile }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = name.trim().ifEmpty { "Add your name" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (name.isBlank()) palette.textSecondary else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val countSummary = remember(activeHabits.size, archived.size) {
                                buildList {
                                    add("${activeHabits.size} active ${if (activeHabits.size == 1) "habit" else "habits"}")
                                    if (archived.isNotEmpty()) add("${archived.size} archived")
                                }.joinToString(" · ")
                            }
                            Text(
                                text = countSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (bio.isNotBlank()) {
                                Text(
                                    text = bio.trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.accentAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        LiquidGlassIconCircle(
                            icon = if (editingProfile) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = if (editingProfile) "Done editing" else "Edit profile",
                            size = 36.dp,
                            iconSize = 17.dp,
                            solidBlack = editingProfile,
                            onClick = { editingProfile = !editingProfile }
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Close,
                            contentDescription = "Close profile",
                            size = 36.dp,
                            iconSize = 17.dp,
                            onClick = onBack
                        )
                    }

                    AnimatedVisibility(
                        visible = editingProfile,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(24.dp),
                            smoked = true,
                            borderBrush = palette.accentRimBorder
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Header with live avatar preview & Done pill
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ProfileAvatar(
                                        name = name,
                                        avatar = avatar,
                                        size = 48.dp,
                                        glassStyle = false
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Edit profile",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Saved automatically",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                    }
                                    Surface(
                                        onClick = { editingProfile = false },
                                        shape = RoundedCornerShape(50),
                                        color = palette.obsidian,
                                        border = BorderStroke(1.dp, palette.accentRimBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = palette.accentAmber,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Done",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.pureWhite
                                            )
                                        }
                                    }
                                }

                                // 2-row balanced 6x2 avatar grid (zero horizontal scrolling)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "AVATAR",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = palette.textMuted
                                        )
                                        Text(
                                            text = if (avatar.isBlank()) "Initials" else "Custom badge",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = palette.accentAmber
                                        )
                                    }
                                    val avatarRows = remember { avatarChoices.chunked(6) }
                                    val initials = remember(name) { profileInitials(name) }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        avatarRows.forEach { rowChoices ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                rowChoices.forEach { choice ->
                                                    val selected = avatar == choice
                                                    val tileBg by animateColorAsState(
                                                        targetValue = if (selected) palette.obsidian else Color.White.copy(alpha = 0.08f),
                                                        animationSpec = tween(160),
                                                        label = "avatar choice bg"
                                                    )
                                                    Surface(
                                                        onClick = {
                                                            avatar = choice
                                                            prefs.edit().putString("avatar", choice).apply()
                                                        },
                                                        shape = CircleShape,
                                                        color = tileBg,
                                                        border = BorderStroke(
                                                            width = if (selected) 1.8.dp else 1.dp,
                                                            brush = if (selected) palette.accentRimBorder else palette.glassSubtleBorder
                                                        ),
                                                        modifier = Modifier.size(44.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            if (choice.isBlank()) {
                                                                if (initials.isNotEmpty()) {
                                                                    Text(
                                                                        text = initials,
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = if (selected) palette.accentAmber else palette.pureWhite,
                                                                        maxLines = 1
                                                                    )
                                                                } else {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Person,
                                                                        contentDescription = "Initials avatar",
                                                                        tint = if (selected) palette.accentAmber else palette.pureWhite,
                                                                        modifier = Modifier.size(19.dp)
                                                                    )
                                                                }
                                                            } else {
                                                                Text(choice, fontSize = 20.sp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsDivider()

                                // Frosted glass inline fields
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    ProfileGlassInputField(
                                        label = "Display name",
                                        value = name,
                                        onValueChange = {
                                            name = it
                                            prefs.edit().putString("name", it).apply()
                                        },
                                        placeholder = "Your name",
                                        icon = Icons.Default.Person,
                                        maxLength = 50
                                    )
                                    ProfileGlassInputField(
                                        label = "Identity motto",
                                        value = bio,
                                        onValueChange = {
                                            bio = it
                                            prefs.edit().putString("bio", it).apply()
                                        },
                                        placeholder = "e.g. 1% better every day",
                                        icon = Icons.Default.AutoAwesome,
                                        maxLength = 100
                                    )
                                }

                                // Quick motto inspiration chips
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(profileMottoSuggestions, key = { it }) { suggestion ->
                                        val active = bio.trim().equals(suggestion, ignoreCase = true)
                                        Surface(
                                            onClick = {
                                                val next = if (active) "" else suggestion
                                                bio = next
                                                prefs.edit().putString("bio", next).apply()
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = if (active) palette.obsidian else Color.White.copy(alpha = 0.08f),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                brush = if (active) palette.accentRimBorder else palette.glassSubtleBorder
                                            )
                                        ) {
                                            Text(
                                                text = suggestion,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (active) palette.accentAmber else palette.textSecondary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Appearance group
                    Spacer(Modifier.height(2.dp))
                    SectionLabel("Appearance", color = palette.textSecondary)
                    SettingsGroupCard {
                        // Mode segmented selector (System / Dark / Light)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            themeModeOptions.forEach { (value, label) ->
                                val isSelected = mode == value
                                val bg by animateColorAsState(
                                    targetValue = if (isSelected) palette.obsidian else Color.Transparent,
                                    animationSpec = tween(160),
                                    label = "theme mode pill"
                                )
                                val contentColor by animateColorAsState(
                                    targetValue = if (isSelected) palette.pureWhite else palette.textSecondary,
                                    animationSpec = tween(160),
                                    label = "theme mode content"
                                )
                                val modeIcon = when (value) {
                                    "dark" -> Icons.Default.DarkMode
                                    "light" -> Icons.Default.LightMode
                                    else -> Icons.Default.BrightnessAuto
                                }
                                Surface(
                                    onClick = {
                                        mode = value
                                        prefs.edit().putString("theme", value).apply()
                                        WidgetUpdater.refreshAll(app)
                                    },
                                    shape = RoundedCornerShape(13.dp),
                                    color = bg,
                                    border = if (isSelected) BorderStroke(1.dp, palette.accentRimBorder) else null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = modeIcon,
                                                contentDescription = null,
                                                tint = contentColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = contentColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        // Color swatches — all 6 visible at once without scrolling
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Color",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = colorTheme.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accentAmber
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassColorTheme.entries.forEach { option ->
                                    val isSelected = colorTheme == option
                                    val swatchBrush = remember(option) {
                                        Brush.linearGradient(listOf(option.swatchStart, option.swatchEnd))
                                    }
                                    val ringColor by animateColorAsState(
                                        targetValue = if (isSelected) palette.pureWhite else Color.Transparent,
                                        animationSpec = tween(160),
                                        label = "color swatch ring"
                                    )
                                    Surface(
                                        onClick = {
                                            colorTheme = option
                                            prefs.edit().putString("color_theme", option.id).apply()
                                            WidgetUpdater.refreshAll(app)
                                        },
                                        shape = CircleShape,
                                        color = Color.Transparent,
                                        border = BorderStroke(1.5.dp, ringColor),
                                        modifier = Modifier
                                            .size(40.dp)
                                            .semantics {
                                                contentDescription = option.label
                                                selected = isSelected
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp)
                                                .clip(CircleShape)
                                                .background(swatchBrush)
                                                .border(
                                                    width = 1.dp,
                                                    color = Color.White.copy(alpha = if (isSelected) 0.25f else 0.16f),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = palette.pureWhite,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        val previewTheme = AppIconManager.resolveTargetTheme(matchAppIcon, colorTheme.id)
                        val previewBrush = remember(previewTheme) {
                            Brush.linearGradient(listOf(previewTheme.swatchStart, previewTheme.swatchEnd))
                        }
                        val toggleMatchIcon = {
                            val next = !matchAppIcon
                            matchAppIcon = next
                            prefs.edit().putBoolean(AppIconManager.PREF_MATCH_APP_ICON, next).apply()
                        }
                        SettingsRow(
                            title = "Themed app icon",
                            subtitle = "Updates when you leave the app",
                            onClick = toggleMatchIcon,
                            leading = {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(previewBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_pebble_notif),
                                        contentDescription = "App icon preview",
                                        tint = palette.pureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            trailing = {
                                Switch(
                                    checked = matchAppIcon,
                                    onCheckedChange = {
                                        matchAppIcon = it
                                        prefs.edit().putBoolean(AppIconManager.PREF_MATCH_APP_ICON, it).apply()
                                    },
                                    colors = pebbleSwitchColors()
                                )
                            }
                        )
                    }

                    // Notifications group
                    Spacer(Modifier.height(2.dp))
                    SectionLabel("Notifications", color = palette.textSecondary)
                    SettingsGroupCard {
                        val setNotifications: (Boolean) -> Unit = { enabled ->
                            notifications = enabled
                            prefs.edit().putBoolean("notifications", enabled).apply()
                            scope.launch { app.reminders.reschedule() }
                        }
                        val setAutoFollowup: (Boolean) -> Unit = { enabled ->
                            autoFollowup = enabled
                            prefs.edit().putBoolean(PREF_AUTO_FOLLOWUP, enabled).apply()
                            scope.launch { app.reminders.reschedule() }
                        }
                        SettingsRow(
                            title = "Reminders",
                            subtitle = "Notify at scheduled habit & task times",
                            onClick = { setNotifications(!notifications) },
                            trailing = {
                                Switch(
                                    checked = notifications,
                                    onCheckedChange = setNotifications,
                                    colors = pebbleSwitchColors()
                                )
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Auto-remind if missed",
                            subtitle = "Remind again every 10 min (up to 3×) if missed",
                            enabled = notifications,
                            onClick = { setAutoFollowup(!autoFollowup) },
                            trailing = {
                                Switch(
                                    checked = autoFollowup,
                                    enabled = notifications,
                                    onCheckedChange = setAutoFollowup,
                                    colors = pebbleSwitchColors()
                                )
                            }
                        )
                        SettingsDivider()
                        val channelsEnabled = habitChannelEnabled && taskChannelEnabled
                        val singleMutedChannelId = when {
                            !notifPermissionGranted -> null
                            !habitChannelEnabled && taskChannelEnabled -> CHANNEL_HABITS
                            habitChannelEnabled && !taskChannelEnabled -> CHANNEL_TASKS
                            else -> null
                        }
                        SettingsRow(
                            title = "Notification settings",
                            subtitle = when {
                                !notifPermissionGranted -> "Permission off — tap to allow"
                                !habitChannelEnabled && !taskChannelEnabled -> "Reminder channels muted — tap to enable"
                                !habitChannelEnabled -> "Habit reminders muted — tap to enable"
                                !taskChannelEnabled -> "To-do reminders muted — tap to enable"
                                else -> "Allowed"
                            },
                            subtitleColor = when {
                                !notifPermissionGranted -> Color(0xFFFFB2B8)
                                !channelsEnabled -> palette.accentAmber
                                else -> palette.textMuted
                            },
                            onClick = {
                                val intent = if (singleMutedChannelId != null) {
                                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        .putExtra(Settings.EXTRA_CHANNEL_ID, singleMutedChannelId)
                                } else {
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    openSettings(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    )
                                }
                            },
                            trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted) }
                        )
                        if (Build.VERSION.SDK_INT >= 31) {
                            SettingsDivider()
                            SettingsRow(
                                title = "Exact alarms",
                                subtitle = if (exactAllowed) "Allowed" else "Off — reminders may be delayed",
                                subtitleColor = if (exactAllowed) palette.textMuted else palette.accentAmber,
                                onClick = {
                                    openSettings(
                                        Intent(
                                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                },
                                trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted) }
                            )
                        }
                        SettingsDivider()
                        SettingsRow(
                            title = "Battery optimization",
                            subtitle = if (batteryUnrestricted) "Unrestricted" else "Optimized — may delay or drop reminders",
                            subtitleColor = if (batteryUnrestricted) palette.textMuted else palette.accentAmber,
                            onClick = {
                                val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                try {
                                    context.startActivity(batteryIntent)
                                } catch (_: Exception) {
                                    openSettings(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                }
                            },
                            trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted) }
                        )
                    }

                    // Preferences group
                    Spacer(Modifier.height(2.dp))
                    SectionLabel("Preferences", color = palette.textSecondary)
                    SettingsGroupCard {
                        SettingsRow(
                            title = "Compact habits",
                            subtitle = "Denser rows on the Habits page",
                            onClick = {
                                val next = !compactHabits
                                compactHabits = next
                                prefs.edit().putBoolean(PREF_COMPACT_HABITS, next).apply()
                            },
                            trailing = {
                                Switch(
                                    checked = compactHabits,
                                    onCheckedChange = {
                                        compactHabits = it
                                        prefs.edit().putBoolean(PREF_COMPACT_HABITS, it).apply()
                                    },
                                    colors = pebbleSwitchColors()
                                )
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Compact to-do",
                            subtitle = "Denser rows on the To-Do page",
                            onClick = {
                                val next = !compactTasks
                                compactTasks = next
                                prefs.edit().putBoolean(PREF_COMPACT_TASKS, next).apply()
                            },
                            trailing = {
                                Switch(
                                    checked = compactTasks,
                                    onCheckedChange = {
                                        compactTasks = it
                                        prefs.edit().putBoolean(PREF_COMPACT_TASKS, it).apply()
                                    },
                                    colors = pebbleSwitchColors()
                                )
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Completion sounds",
                            subtitle = "Chime when completing habits and to-do items",
                            onClick = {
                                val next = !sound
                                sound = next
                                prefs.edit().putBoolean("sound", next).apply()
                            },
                            trailing = {
                                Switch(
                                    checked = sound,
                                    onCheckedChange = {
                                        sound = it
                                        prefs.edit().putBoolean("sound", it).apply()
                                    },
                                    colors = pebbleSwitchColors()
                                )
                            }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Haptic feedback",
                            subtitle = "Subtle vibration on completions and actions",
                            onClick = {
                                val next = !haptics
                                haptics = next
                                prefs.edit().putBoolean("haptics", next).apply()
                            },
                            trailing = {
                                Switch(
                                    checked = haptics,
                                    onCheckedChange = {
                                        haptics = it
                                        prefs.edit().putBoolean("haptics", it).apply()
                                    },
                                    colors = pebbleSwitchColors()
                                )
                            }
                        )
                    }

                    // Archived habits (only shown when non-empty)
                    if (archived.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        SectionLabel("Archived habits · ${archived.size}", color = palette.textSecondary)
                        SettingsGroupCard {
                            archived.forEachIndexed { idx, h ->
                                SettingsRow(
                                    title = h.name.capitalizeFirst(),
                                    leading = {
                                        GlassHabitIconCircle(
                                            iconValue = h.emoji,
                                            size = 32.dp,
                                            iconSize = 15.dp
                                        )
                                    },
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = {
                                                    vm.saveHabit(h.copy(archived = false))
                                                    showNotice("Restored ${h.name.capitalizeFirst()}")
                                                }
                                            ) {
                                                Text("Restore", color = palette.accentAmber)
                                            }
                                            IconButton(
                                                onClick = { deleteArchivedTarget = h },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete ${h.name}",
                                                    tint = palette.textMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                )
                                if (idx < archived.lastIndex) SettingsDivider()
                            }
                        }
                    }

                    // Data & Backup group
                    Spacer(Modifier.height(2.dp))
                    SectionLabel("Data & Backup", color = palette.textSecondary)
                    SettingsGroupCard {
                        SettingsRow(
                            title = "Export backup",
                            subtitle = if (backupBusy) "Working..." else "Save habits, history, tasks, and settings",
                            enabled = !backupBusy,
                            onClick = {
                                try {
                                    export.launch("pebbleshift-backup.json")
                                } catch (_: Exception) {
                                    showNotice("Couldn't open file picker.")
                                }
                            },
                            trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted) }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Restore backup",
                            subtitle = "Import from a JSON backup file",
                            enabled = !backupBusy,
                            onClick = { confirmRestore = true },
                            trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted) }
                        )
                    }

                    // About & Open Source group
                    Spacer(Modifier.height(2.dp))
                    SectionLabel("About", color = palette.textSecondary)
                    SettingsGroupCard {
                        SettingsRow(
                            title = "About PebbleShift",
                            subtitle = "The story behind the app · Built by Anuranj",
                            onClick = { showAboutSheet = true },
                            trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted) }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Open source on GitHub",
                            subtitle = "GNU GPLv3 · Anurrnjj/Pebbleshift",
                            onClick = { openExternalUrl(PEBBLE_GITHUB_URL) },
                            trailing = { Icon(Icons.Default.OpenInNew, null, tint = palette.textMuted, modifier = Modifier.size(18.dp)) }
                        )
                        SettingsDivider()
                        SettingsRow(
                            title = "Report a bug or suggest a feature",
                            subtitle = "Open an issue on GitHub",
                            onClick = { openExternalUrl(PEBBLE_GITHUB_ISSUES_URL) },
                            trailing = { Icon(Icons.Default.OpenInNew, null, tint = palette.textMuted, modifier = Modifier.size(18.dp)) }
                        )
                    }

                    Text(
                        text = appVersionText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 18.dp)
                    )
                }

                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(50),
                        containerColor = palette.obsidian,
                        contentColor = palette.pureWhite,
                        actionColor = palette.accentOrange
                    )
                }

                AnimatedVisibility(
                    visible = showAboutSheet,
                    enter = fadeIn(tween(200)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 8 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 8 }
                ) {
                    AboutPebbleShiftSheet(
                        versionText = appVersionText,
                        onOpenGitHub = { openExternalUrl(PEBBLE_GITHUB_URL) },
                        onShare = {
                            shareAchievementText(
                                context,
                                "Check out PebbleShift — a free, 100% offline, open-source Android habit & task tracker inspired by Atomic Habits: $PEBBLE_GITHUB_URL"
                            )
                        },
                        onDismiss = { showAboutSheet = false }
                    )
                }
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("Restore backup?") },
            text = { Text("This replaces your current habits, history, tasks, and restored settings. Export a backup first if needed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRestore = false
                        try {
                            import.launch(arrayOf("application/json", "text/*", "application/octet-stream", "*/*"))
                        } catch (_: Exception) {
                            showNotice("Couldn't open file picker.")
                        }
                    }
                ) { Text("Choose file") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } }
        )
    }

    deleteArchivedTarget?.let { h ->
        AlertDialog(
            onDismissRequest = { deleteArchivedTarget = null },
            title = { Text("Delete archived habit?") },
            text = { Text("${h.name.capitalizeFirst()} and its history will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteHabit(h)
                        deleteArchivedTarget = null
                        showNotice("Deleted ${h.name.capitalizeFirst()}")
                    }
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteArchivedTarget = null }) { Text("Cancel") } }
        )
    }
}

private const val PEBBLE_GITHUB_URL = "https://github.com/Anurrnjj/Pebbleshift"
private const val PEBBLE_GITHUB_ISSUES_URL = "https://github.com/Anurrnjj/Pebbleshift/issues"
private val aboutSheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

@Composable
private fun AboutPebbleShiftSheet(
    versionText: String,
    onOpenGitHub: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    BackHandler(enabled = true, onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = aboutSheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.modalGradient, aboutSheetShape)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.28f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SectionLabel("About", color = palette.accentAmber)
                        Text(
                            text = "PebbleShift",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                    LiquidGlassIconCircle(
                        icon = Icons.Default.Close,
                        contentDescription = "Close about",
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = onDismiss
                    )
                }

                // Creator & Origin Story card
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true, borderBrush = palette.accentRimBorder) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.obsidian,
                                border = BorderStroke(1.dp, palette.accentRimBorder),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("A", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "Built by Anuranj",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "DevOps Engineer · Indie Builder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentAmber
                                )
                            }
                        }
                        Text(
                            text = "I built PebbleShift after reading Atomic Habits. Every habit tracker I tried either hid basic features behind a paywall, punished one missed day by wiping everything to zero, or lacked real-world essentials like multi-dose daily schedules.",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 20.sp,
                            color = palette.textSecondary
                        )
                        Text(
                            text = "So I built the tracker I actually wanted to use every day — and open-sourced the entire app under GNU GPLv3 so it stays free, private, and transparent for everyone.",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 20.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                // Core principles card
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AboutPrincipleRow(
                            icon = Icons.Default.Lock,
                            title = "100% Offline & Private",
                            description = "Zero internet permission, zero accounts, zero ads. Everything stays on your phone."
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        AboutPrincipleRow(
                            icon = Icons.Default.AutoAwesome,
                            title = "Atomic Habits First",
                            description = "Identity votes, Never Miss Twice comebacks, and compounding EMA strength instead of streak guilt."
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        AboutPrincipleRow(
                            icon = Icons.Default.Code,
                            title = "Free & Open Source (GPLv3)",
                            description = "Inspect the code, report issues, or contribute improvements directly on GitHub."
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenGitHub,
                        shape = RoundedCornerShape(50),
                        color = palette.pureWhite,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                tint = palette.obsidian,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "GitHub",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.obsidian
                            )
                        }
                    }
                    Surface(
                        onClick = onShare,
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = palette.accentAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Share app",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.pureWhite
                            )
                        }
                    }
                }

                Text(
                    text = "$versionText · GNU GPLv3\nFont: Plus Jakarta Sans (SIL OFL) · Independent project inspired by Atomic Habits",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AboutPrincipleRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    val palette = PebbleTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accentAmber,
            modifier = Modifier.padding(top = 2.dp).size(18.dp)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = palette.textSecondary
            )
        }
    }
}

private fun nullableLong(o: JSONObject, key: String): Long? = if (o.isNull(key)) null else o.getLong(key)
private fun nullableInt(o: JSONObject, key: String): Int? = if (o.isNull(key)) null else o.getInt(key)
private fun optSafeString(o: JSONObject, key: String, fallback: String = ""): String =
    if (o.isNull(key)) fallback else o.optString(key, fallback)
private fun requireNonNullString(o: JSONObject, key: String): String {
    if (o.isNull(key)) throw JSONException("Null value for $key")
    return o.getString(key)
}

private fun readBoundedUtf8Text(app: HabitApp, uri: Uri): String {
    val stream = app.contentResolver.openInputStream(uri) ?: error("Cannot open file")
    return stream.use { input ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            if (total > MAX_BACKUP_BYTES) {
                error("Selected file is too large to be a PebbleShift backup.")
            }
            out.write(buf, 0, read)
        }
        String(out.toByteArray(), Charsets.UTF_8)
    }
}

internal fun SharedPreferences.isHabitsCompact(): Boolean = resolveCompactMode(
    explicitValue = if (contains(PREF_COMPACT_HABITS)) getBoolean(PREF_COMPACT_HABITS, false) else null,
    legacyValue = getBoolean(PREF_COMPACT_MODE_LEGACY, false)
)

internal fun SharedPreferences.isTasksCompact(): Boolean = resolveCompactMode(
    explicitValue = if (contains(PREF_COMPACT_TASKS)) getBoolean(PREF_COMPACT_TASKS, false) else null,
    legacyValue = getBoolean(PREF_COMPACT_MODE_LEGACY, false)
)

private fun readCurrentSettings(app: HabitApp): BackupSettings {
    val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    return BackupSettings(
        name = prefs.getString("name", "") ?: "",
        avatar = prefs.getString("avatar", "") ?: "",
        bio = prefs.getString("bio", "") ?: "",
        themeMode = normalizeThemeMode(prefs.getString("theme", "dark")),
        colorThemeId = GlassColorTheme.fromId(prefs.getString("color_theme", GlassColorTheme.VIOLET.id)).id,
        compactHabits = prefs.isHabitsCompact(),
        compactTasks = prefs.isTasksCompact(),
        notifications = prefs.getBoolean("notifications", true),
        autoFollowup = prefs.getBoolean(PREF_AUTO_FOLLOWUP, true),
        sound = prefs.getBoolean("sound", true),
        haptics = prefs.getBoolean("haptics", true),
        matchAppIcon = prefs.getBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)
    )
}

private fun applyRestoredSettings(app: HabitApp, settings: BackupSettings) {
    app.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
        .putString("name", settings.name)
        .putString("avatar", settings.avatar)
        .putString("bio", settings.bio)
        .putString("theme", normalizeThemeMode(settings.themeMode))
        .putString("color_theme", GlassColorTheme.fromId(settings.colorThemeId).id)
        .putBoolean(PREF_COMPACT_HABITS, settings.compactHabits)
        .putBoolean(PREF_COMPACT_TASKS, settings.compactTasks)
        .remove(PREF_COMPACT_MODE_LEGACY)
        .putBoolean("notifications", settings.notifications)
        .putBoolean(PREF_AUTO_FOLLOWUP, settings.autoFollowup)
        .putBoolean("sound", settings.sound)
        .putBoolean("haptics", settings.haptics)
        .putBoolean(AppIconManager.PREF_MATCH_APP_ICON, settings.matchAppIcon)
        .apply()
}

private data class BackupParsedData(
    val habits: List<Habit>,
    val entries: List<HabitEntry>,
    val tasks: List<Task>,
    val taskLogs: List<TaskOccurrenceLog>
)

suspend fun exportBackup(app: HabitApp, uri: Uri): Pair<Int, Int> {
    val db = app.db
    val settings = readCurrentSettings(app)
    val (habitCount, taskCount, root) = db.withTransaction {
        val habitsList = db.habits().all()
        val entriesList = db.habits().allEntries()
        val tasksList = db.tasks().all()
        val taskLogsList = db.tasks().allLogs()
        val hs = JSONArray().apply {
            habitsList.forEach { h ->
                put(
                    JSONObject()
                        .put("id", h.id)
                        .put("name", h.name)
                        .put("emoji", h.emoji)
                        .put("note", h.note)
                        .put("daysMask", h.daysMask)
                        .put("reminderMinutes", h.reminderMinutes ?: JSONObject.NULL)
                        .put("createdEpochDay", h.createdEpochDay)
                        .put("archived", h.archived)
                        .put("cue", h.cue)
                        .put("identity", h.identity)
                )
            }
        }
        val es = JSONArray().apply {
            entriesList.forEach { e ->
                put(
                    JSONObject()
                        .put("habitId", e.habitId)
                        .put("epochDay", e.epochDay)
                        .put("status", e.status)
                        .put("completedAt", e.completedAt ?: JSONObject.NULL)
                )
            }
        }
        val ts = JSONArray().apply {
            tasksList.forEach { t ->
                put(
                    JSONObject()
                        .put("id", t.id)
                        .put("title", t.title)
                        .put("completed", t.completed)
                        .put("dueAt", t.dueAt ?: JSONObject.NULL)
                        .put("reminderAt", t.reminderAt ?: JSONObject.NULL)
                        .put("createdEpochDay", t.createdEpochDay)
                        .put("completedAt", t.completedAt ?: JSONObject.NULL)
                        .put("repeatStartEpochDay", t.repeatStartEpochDay ?: JSONObject.NULL)
                        .put("repeatEndEpochDay", t.repeatEndEpochDay ?: JSONObject.NULL)
                        .put("repeatDaysMask", t.repeatDaysMask)
                        .put("dailyTarget", t.dailyTarget)
                        .put("dailyTimesMinutes", t.dailyTimesMinutes)
                        .put("repeatRemindOffsetMinutes", t.repeatRemindOffsetMinutes ?: JSONObject.NULL)
                )
            }
        }
        val tls = JSONArray().apply {
            taskLogsList.forEach { l ->
                put(
                    JSONObject()
                        .put("taskId", l.taskId)
                        .put("epochDay", l.epochDay)
                        .put("slotIndex", l.slotIndex)
                        .put("status", l.status)
                        .put("completedAt", l.completedAt ?: JSONObject.NULL)
                )
            }
        }
        val settingsObj = JSONObject()
            .put("name", settings.name)
            .put("avatar", settings.avatar)
            .put("bio", settings.bio)
            .put("theme", settings.themeMode)
            .put("color_theme", settings.colorThemeId)
            .put(PREF_COMPACT_HABITS, settings.compactHabits)
            .put(PREF_COMPACT_TASKS, settings.compactTasks)
            .put(PREF_COMPACT_MODE_LEGACY, settings.compactHabits && settings.compactTasks)
            .put("notifications", settings.notifications)
            .put(PREF_AUTO_FOLLOWUP, settings.autoFollowup)
            .put("sound", settings.sound)
            .put("haptics", settings.haptics)
            .put(AppIconManager.PREF_MATCH_APP_ICON, settings.matchAppIcon)
        val payloadObj = JSONObject()
            .put("format", BACKUP_FORMAT_V2)
            .put("exportedAt", System.currentTimeMillis())
            .put("habits", hs)
            .put("entries", es)
            .put("tasks", ts)
            .put("taskLogs", tls)
            .put("settings", settingsObj)
        Triple(habitsList.size, tasksList.size, payloadObj)
    }
    val output = try {
        app.contentResolver.openOutputStream(uri, "wt")
    } catch (_: IllegalArgumentException) {
        app.contentResolver.openOutputStream(uri)
    } ?: error("Cannot open file")
    output.bufferedWriter(Charsets.UTF_8).use { it.write(root.toString(2)) }
    return habitCount to taskCount
}

suspend fun importBackup(app: HabitApp, uri: Uri): Pair<Int, Int> {
    val text = readBoundedUtf8Text(app, uri)
    val root = try {
        JSONObject(text)
    } catch (_: JSONException) {
        error("Selected file is not a valid PebbleShift backup JSON.")
    }
    val format = root.optInt("format", -1)
    require(format in BACKUP_FORMAT_V1..BACKUP_FORMAT_V2) {
        "Unsupported backup format ($format). Please update PebbleShift."
    }
    val hs = root.optJSONArray("habits") ?: error("Backup missing habits list.")
    val es = root.optJSONArray("entries") ?: JSONArray()
    val ts = root.optJSONArray("tasks") ?: JSONArray()
    val tls = root.optJSONArray("taskLogs") ?: JSONArray()
    val (habits, entries, tasks, taskLogs) = try {
        val parsedHabits = (0 until hs.length()).map {
            val o = hs.getJSONObject(it)
            Habit(
                id = o.getLong("id"),
                name = requireNonNullString(o, "name"),
                emoji = optSafeString(o, "emoji", "🌱").ifBlank { "🌱" },
                note = optSafeString(o, "note", ""),
                daysMask = o.optInt("daysMask", 127),
                reminderMinutes = nullableInt(o, "reminderMinutes"),
                createdEpochDay = o.getLong("createdEpochDay"),
                archived = o.optBoolean("archived", false),
                cue = optSafeString(o, "cue", ""),
                identity = optSafeString(o, "identity", "")
            )
        }
        val parsedEntries = (0 until es.length()).map {
            val o = es.getJSONObject(it)
            HabitEntry(
                habitId = o.getLong("habitId"),
                epochDay = o.getLong("epochDay"),
                status = o.getInt("status"),
                completedAt = nullableLong(o, "completedAt")
            )
        }
        val parsedTasks = (0 until ts.length()).map {
            val o = ts.getJSONObject(it)
            val createdDay = if (o.isNull("createdEpochDay")) 0L else o.getLong("createdEpochDay")
            require(createdDay == 0L || createdDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY) {
                "Backup contains invalid task date."
            }
            Task(
                id = o.getLong("id"),
                title = requireNonNullString(o, "title"),
                completed = o.optBoolean("completed", false),
                dueAt = nullableLong(o, "dueAt"),
                reminderAt = nullableLong(o, "reminderAt"),
                createdEpochDay = createdDay,
                completedAt = nullableLong(o, "completedAt"),
                repeatStartEpochDay = nullableLong(o, "repeatStartEpochDay"),
                repeatEndEpochDay = nullableLong(o, "repeatEndEpochDay"),
                repeatDaysMask = o.optInt("repeatDaysMask", 127),
                dailyTarget = o.optInt("dailyTarget", 1),
                dailyTimesMinutes = optSafeString(o, "dailyTimesMinutes", ""),
                repeatRemindOffsetMinutes = nullableInt(o, "repeatRemindOffsetMinutes")
            )
        }
        val parsedTaskLogs = (0 until tls.length()).map {
            val o = tls.getJSONObject(it)
            TaskOccurrenceLog(
                taskId = o.getLong("taskId"),
                epochDay = o.getLong("epochDay"),
                slotIndex = o.getInt("slotIndex"),
                status = o.getInt("status"),
                completedAt = nullableLong(o, "completedAt")
            )
        }
        BackupParsedData(parsedHabits, parsedEntries, parsedTasks, parsedTaskLogs)
    } catch (_: JSONException) {
        error("Backup file is corrupted or missing required fields.")
    }
    val settings = root.optJSONObject("settings")?.let { s ->
        val legacyCompact = s.optBoolean(PREF_COMPACT_MODE_LEGACY, false)
        BackupSettings(
            name = optSafeString(s, "name", "").take(50),
            avatar = optSafeString(s, "avatar", ""),
            bio = optSafeString(s, "bio", "").take(100),
            themeMode = normalizeThemeMode(optSafeString(s, "theme", "dark")),
            colorThemeId = GlassColorTheme.fromId(optSafeString(s, "color_theme", GlassColorTheme.VIOLET.id)).id,
            compactHabits = resolveCompactMode(
                explicitValue = if (s.has(PREF_COMPACT_HABITS) && !s.isNull(PREF_COMPACT_HABITS)) s.optBoolean(PREF_COMPACT_HABITS, legacyCompact) else null,
                legacyValue = legacyCompact
            ),
            compactTasks = resolveCompactMode(
                explicitValue = if (s.has(PREF_COMPACT_TASKS) && !s.isNull(PREF_COMPACT_TASKS)) s.optBoolean(PREF_COMPACT_TASKS, legacyCompact) else null,
                legacyValue = legacyCompact
            ),
            notifications = s.optBoolean("notifications", true),
            autoFollowup = s.optBoolean(PREF_AUTO_FOLLOWUP, true),
            sound = s.optBoolean("sound", true),
            haptics = s.optBoolean("haptics", true),
            matchAppIcon = s.optBoolean(AppIconManager.PREF_MATCH_APP_ICON, true)
        )
    }
    val payload = BackupPayload(
        format = format,
        habits = habits,
        entries = entries,
        tasks = tasks,
        settings = settings,
        taskLogs = taskLogs
    )
    validateBackupPayload(payload)

    val db = app.db
    val (oldHabits, oldTasks) = db.withTransaction {
        val prevHabits = db.habits().all()
        val prevTasks = db.tasks().all()
        db.habits().clearAll()
        db.tasks().clearAll()
        habits.forEach { db.habits().save(it) }
        entries.forEach { db.habits().setEntry(it) }
        tasks.forEach { db.tasks().save(it) }
        taskLogs.forEach { db.tasks().setLog(it) }
        app.getSharedPreferences("achievements_seen", Context.MODE_PRIVATE).edit().clear().apply()
        prevHabits to prevTasks
    }
    if (settings != null) {
        withContext(Dispatchers.Main) {
            applyRestoredSettings(app, settings)
        }
    }
    oldHabits.forEach { app.reminders.cancel("habit", it.id) }
    oldTasks.forEach { app.reminders.cancel("task", it.id) }
    app.reminders.clearAllState()
    app.reminders.reschedule()
    WidgetUpdater.refreshAllNow(app)
    return habits.size to tasks.size
}
