package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import com.example.habitflow.HabitApp
import com.example.habitflow.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val avatarChoices = listOf("", "🌱", "🦊", "🦉", "🐼", "🚀", "🌟", "🎯", "🧘", "🌊", "🔥")

internal fun profileInitials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }

data class ProfileIdentity(
    val name: String,
    val avatar: String,
    val bio: String
)

@Composable
fun rememberProfileIdentity(): ProfileIdentity {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var identity by remember {
        mutableStateOf(
            ProfileIdentity(
                name = prefs.getString("name", "") ?: "",
                avatar = prefs.getString("avatar", "") ?: "",
                bio = prefs.getString("bio", "") ?: ""
            )
        )
    }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "name" || key == "avatar" || key == "bio") {
                identity = ProfileIdentity(
                    name = prefs.getString("name", "") ?: "",
                    avatar = prefs.getString("avatar", "") ?: "",
                    bio = prefs.getString("bio", "") ?: ""
                )
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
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
    val border = when {
        palette.isHover2D && glassStyle -> BorderStroke(1.5.dp, palette.eyebrowColor.copy(alpha = 0.85f))
        palette.isHover2D -> BorderStroke(1.5.dp, palette.accentOrange.copy(alpha = 0.8f))
        glassStyle -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.72f))
        else -> BorderStroke(1.5.dp, palette.accentOrange.copy(alpha = 0.7f))
    }
    Surface(
        modifier = modifier
            .size(size)
            .hoverShadow2D(
                enabled = palette.isHover2D,
                isCircle = true,
                elevation = 5.dp,
                shadowColor = palette.shadowColor
            )
            .clip(CircleShape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = CircleShape,
        color = when {
            palette.isHover2D -> palette.cardSurfaceElevated
            glassStyle -> Color.Transparent
            else -> palette.obsidian
        },
        border = border
    ) {
        Box(
            modifier = if (glassStyle && !palette.isHover2D) {
                Modifier.fillMaxSize().background(palette.glassStrongFill, CircleShape)
            } else {
                Modifier.fillMaxSize()
            },
            contentAlignment = Alignment.Center
        ) {
            when {
                avatar.isNotBlank() -> Text(avatar, fontSize = (size.value * 0.46f).sp)
                initials.isNotEmpty() -> Text(
                    initials,
                    fontSize = (size.value * 0.36f).sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.pureWhite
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
private fun ProfileTile(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        smoked = false,
        borderBrush = palette.glassSubtleBorder,
        onClick = onClick
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            trailing()
        }
    }
}

@Composable
private fun glassOutlinedFieldColors(): TextFieldColors {
    val palette = PebbleTheme.palette
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.pureWhite,
        unfocusedTextColor = palette.pureWhite,
        focusedContainerColor = if (palette.isHover2D) palette.cardSurfaceCalm else Color.White.copy(alpha = 0.06f),
        unfocusedContainerColor = if (palette.isHover2D) palette.cardSurfaceCalm.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.04f),
        focusedBorderColor = palette.accentOrange,
        unfocusedBorderColor = if (palette.isHover2D) palette.cardBorderColor else Color.White.copy(alpha = 0.28f),
        focusedLabelColor = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber,
        unfocusedLabelColor = palette.textSecondary,
        focusedPlaceholderColor = palette.textMuted,
        unfocusedPlaceholderColor = palette.textMuted,
        cursorColor = palette.accentOrange
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(vm: HabitViewModel, onBack: () -> Unit = {}) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val app = context.applicationContext as HabitApp
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var bio by remember { mutableStateOf(prefs.getString("bio", "") ?: "") }
    var avatar by remember { mutableStateOf(prefs.getString("avatar", "") ?: "") }
    var editingProfile by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
    var colorTheme by remember { mutableStateOf(GlassColorTheme.fromId(prefs.getString("color_theme", GlassColorTheme.RED.id))) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var exactAllowed by remember { mutableStateOf(app.reminders.canScheduleExact()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, app) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) exactAllowed = app.reminders.canScheduleExact()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var compactMode by remember { mutableStateOf(prefs.getBoolean("compact_mode", false)) }
    var haptics by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var message by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val activeHabits = remember(habits) { habits.filterNot { it.archived } }
    val archived = remember(habits) { habits.filter { it.archived } }
    val identityCount = remember(activeHabits) {
        activeHabits.mapNotNull { it.identity.trim().takeIf(String::isNotEmpty)?.lowercase() }.distinct().size
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val summary = withContext(Dispatchers.IO) { exportBackup(app, uri) }
                "Backup exported (${summary.first} habits, ${summary.second} tasks)."
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                "Export failed: ${e.localizedMessage}"
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val summary = withContext(Dispatchers.IO) { importBackup(app, uri) }
                name = prefs.getString("name", "") ?: ""
                bio = prefs.getString("bio", "") ?: ""
                avatar = prefs.getString("avatar", "") ?: ""
                mode = prefs.getString("theme", "system") ?: "system"
                colorTheme = GlassColorTheme.fromId(prefs.getString("color_theme", GlassColorTheme.RED.id))
                notifications = prefs.getBoolean("notifications", true)
                compactMode = prefs.getBoolean("compact_mode", false)
                haptics = prefs.getBoolean("haptics", true)
                sound = prefs.getBoolean("sound", true)
                "Backup restored (${summary.first} habits, ${summary.second} tasks)."
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                "Restore failed: ${e.localizedMessage}"
            }
        }
    }
    fun openSettings(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            message = "Couldn't open system settings. Open them from your device settings."
        }
    }

    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .statusBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp),
            shape = sheetShape,
            color = Color.Transparent,
            border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .clip(sheetShape)
                    .background(palette.modalGradient, sheetShape)
                    .then(
                        if (palette.isHover2D) {
                            Modifier.drawBehind {
                                drawMarsGradientOrb(
                                    palette = palette,
                                    center = Offset(size.width * 0.90f, size.height * 0.10f),
                                    radius = size.width * 0.36f,
                                    alpha = 0.22f
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (palette.isHover2D) palette.dividerColor else Color.White.copy(alpha = 0.30f))
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileAvatar(name = name, avatar = avatar, size = 48.dp, onClick = { editingProfile = !editingProfile })
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Edit,
                            contentDescription = "Edit profile",
                            size = 38.dp,
                            iconSize = 18.dp,
                            solidBlack = editingProfile,
                            onClick = { editingProfile = !editingProfile }
                        )
                    }
                    LiquidGlassIconCircle(
                        icon = Icons.Default.Close,
                        contentDescription = "Close profile",
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = onBack
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        name.trim().ifEmpty { "PebbleShift Explorer" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        "${activeHabits.size} active ${if (activeHabits.size == 1) "habit" else "habits"} • $identityCount ${if (identityCount == 1) "identity" else "identities"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    if (bio.isNotBlank()) {
                        Text(bio.trim(), style = MaterialTheme.typography.bodySmall, color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                    }
                }

                if (editingProfile || name.isBlank()) {
                    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = false, borderBrush = palette.glassSubtleBorder) {
                        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Edit profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                if (name.isNotBlank()) {
                                    TextButton(onClick = { editingProfile = false }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                        Text("Done", color = palette.accentAmber)
                                    }
                                }
                            }
                            Text("Avatar", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, modifier = Modifier.padding(horizontal = 16.dp))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(avatarChoices, key = { it.ifEmpty { "initials" } }) { choice ->
                                    val selected = avatar == choice
                                    val choiceBg = when {
                                        palette.isHover2D && selected -> palette.hoverWhiteSurface
                                        palette.isHover2D -> palette.cardSurfaceCalm
                                        selected -> palette.obsidian
                                        else -> Color.White.copy(alpha = 0.12f)
                                    }
                                    val choiceTint = if (palette.isHover2D && selected) palette.hoverWhiteContent else palette.pureWhite
                                    Surface(
                                        onClick = { avatar = choice; prefs.edit().putString("avatar", choice).apply() },
                                        shape = CircleShape,
                                        color = choiceBg,
                                        border = when {
                                            palette.isHover2D && selected -> null
                                            palette.isHover2D -> BorderStroke(1.dp, palette.cardBorderColor)
                                            else -> BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.accentRimBorder else palette.glassSubtleBorder)
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .hoverShadow2D(
                                                enabled = palette.isHover2D,
                                                isCircle = true,
                                                elevation = if (selected) 6.dp else 3.dp,
                                                shadowColor = palette.shadowColor
                                            )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (choice.isBlank()) {
                                                val init = profileInitials(name)
                                                if (init.isNotEmpty()) Text(init, fontWeight = FontWeight.Bold, color = choiceTint)
                                                else Icon(Icons.Default.Person, "Default icon", tint = choiceTint, modifier = Modifier.size(20.dp))
                                            } else {
                                                Text(choice, fontSize = 20.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; prefs.edit().putString("name", it).apply() },
                                label = { Text("Display name") },
                                placeholder = { Text("Your name") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = glassOutlinedFieldColors(),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it; prefs.edit().putString("bio", it).apply() },
                                label = { Text("Identity motto (optional)") },
                                placeholder = { Text("e.g. a mindful reader") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = glassOutlinedFieldColors(),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                SectionLabel("Notifications", color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                ProfileTile(
                    title = "Habit & task reminders",
                    subtitle = "Receive reminders at each item's scheduled time.",
                    trailing = {
                        Switch(
                            checked = notifications,
                            onCheckedChange = {
                                notifications = it
                                prefs.edit().putBoolean("notifications", it).apply()
                                scope.launch { app.reminders.reschedule() }
                            },
                            colors = pebbleSwitchColors()
                        )
                    }
                )
                ProfileTile(
                    title = "Notification settings",
                    onClick = { openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) },
                    trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary) }
                )
                if (Build.VERSION.SDK_INT >= 31) {
                    ProfileTile(
                        title = "Exact alarm access",
                        subtitle = if (exactAllowed) "Allowed — timely reminder delivery" else "Tap to allow exact alarm timing",
                        onClick = { openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))) },
                        trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary) }
                    )
                }

                Spacer(Modifier.height(4.dp))
                SectionLabel("Settings", color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                LiquidGlassCard(shape = RoundedCornerShape(20.dp), smoked = false, borderBrush = palette.glassSubtleBorder) {
                    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Color theme", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                Text(
                                    if (colorTheme.uiStyle == PebbleUiStyle.HOVER_2D) "2D hovering editorial style" else "Liquid glass style",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                            Text(
                                colorTheme.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber
                            )
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(GlassColorTheme.entries, key = { it.id }) { option ->
                                val selected = colorTheme == option
                                LiquidGlassPill(
                                    selected = selected,
                                    onClick = {
                                        colorTheme = option
                                        prefs.edit().putString("color_theme", option.id).apply()
                                    },
                                    contentPadding = PaddingValues(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (option.uiStyle == PebbleUiStyle.HOVER_2D) {
                                                    Modifier
                                                        .background(Color(0xFF281235), CircleShape)
                                                        .drawBehind {
                                                            drawCircle(
                                                                brush = Brush.radialGradient(
                                                                    colorStops = arrayOf(
                                                                        0.0f to Color(0xFFFFB784),
                                                                        0.45f to Color(0xFFF3686E),
                                                                        0.85f to Color(0xFFB92E5E),
                                                                        1.0f to Color(0xFF541B49)
                                                                    ),
                                                                    center = Offset(size.width * 0.42f, size.height * 0.56f),
                                                                    radius = size.width * 0.68f
                                                                ),
                                                                radius = size.width * 0.42f,
                                                                center = Offset(size.width * 0.50f, size.height * 0.66f)
                                                            )
                                                        }
                                                } else {
                                                    Modifier.background(Brush.linearGradient(listOf(option.swatchStart, option.swatchEnd)))
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.24f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = palette.pureWhite,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(option.label, style = MaterialTheme.typography.labelLarge, color = LocalContentColor.current)
                                }
                            }
                        }
                    }
                }
                LiquidGlassCard(shape = RoundedCornerShape(20.dp), smoked = false, borderBrush = palette.glassSubtleBorder) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("system" to "System", "dark" to "Dark", "light" to "Light").forEach { (value, label) ->
                                LiquidGlassPill(
                                    selected = mode == value,
                                    onClick = { mode = value; prefs.edit().putString("theme", value).apply() }
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = LocalContentColor.current)
                                }
                            }
                        }
                    }
                }
                ProfileTile(
                    title = "Compact view",
                    subtitle = "Use compact rows for habits and to-do items",
                    trailing = {
                        Switch(
                            checked = compactMode,
                            onCheckedChange = { compactMode = it; prefs.edit().putBoolean("compact_mode", it).apply() },
                            colors = pebbleSwitchColors()
                        )
                    }
                )
                ProfileTile(
                    title = "Play sounds",
                    subtitle = "Chime when completing to-do items",
                    trailing = {
                        Switch(
                            checked = sound,
                            onCheckedChange = { sound = it; prefs.edit().putBoolean("sound", it).apply() },
                            colors = pebbleSwitchColors()
                        )
                    }
                )
                ProfileTile(
                    title = "Haptic feedback",
                    subtitle = "Subtle vibration when checking off habits",
                    trailing = {
                        Switch(
                            checked = haptics,
                            onCheckedChange = { haptics = it; prefs.edit().putBoolean("haptics", it).apply() },
                            colors = pebbleSwitchColors()
                        )
                    }
                )

                if (archived.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel("Archived habits", color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                    archived.forEach { h ->
                        ProfileTile(
                            title = "${h.emoji} ${h.name}",
                            trailing = {
                                TextButton(onClick = { vm.saveHabit(h.copy(archived = false)) }) {
                                    Text("Restore", color = palette.accentAmber)
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                SectionLabel("Data & Backup", color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                ProfileTile(
                    title = "Export backup",
                    subtitle = "Save habits, history, tasks, and profile settings",
                    onClick = { export.launch("pebbleshift-backup.json") },
                    trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary) }
                )
                ProfileTile(
                    title = "Restore backup",
                    subtitle = "Restore from a JSON backup (supports older & current versions)",
                    onClick = { confirm = true },
                    trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary) }
                )
                if (message.isNotBlank()) {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = palette.accentAmber)
                }

                Spacer(Modifier.height(4.dp))
                SectionLabel("App Version", color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                val appVersionText = remember {
                    try {
                        val info = if (Build.VERSION.SDK_INT >= 33) {
                            context.packageManager.getPackageInfo(
                                context.packageName,
                                android.content.pm.PackageManager.PackageInfoFlags.of(0)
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
                        "Version ${info.versionName ?: "1.0"} (build $code)"
                    } catch (_: Exception) {
                        "Version 1.0"
                    }
                }
                ProfileTile(title = appVersionText)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Restore backup?") },
            text = { Text("This replaces your current habits, history, tasks, and restored settings. Export a backup first if needed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirm = false
                        import.launch(arrayOf("application/json", "text/*", "application/octet-stream", "*/*"))
                    }
                ) { Text("Choose file") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

private fun nullableLong(o: JSONObject, key: String): Long? = if (o.isNull(key)) null else o.getLong(key)
private fun nullableInt(o: JSONObject, key: String): Int? = if (o.isNull(key)) null else o.getInt(key)

private fun readCurrentSettings(app: HabitApp): BackupSettings {
    val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    return BackupSettings(
        name = prefs.getString("name", "") ?: "",
        avatar = prefs.getString("avatar", "") ?: "",
        bio = prefs.getString("bio", "") ?: "",
        themeMode = normalizeThemeMode(prefs.getString("theme", "system")),
        colorThemeId = GlassColorTheme.fromId(prefs.getString("color_theme", GlassColorTheme.RED.id)).id,
        compactMode = prefs.getBoolean("compact_mode", false),
        notifications = prefs.getBoolean("notifications", true),
        sound = prefs.getBoolean("sound", true),
        haptics = prefs.getBoolean("haptics", true)
    )
}

private fun applyRestoredSettings(app: HabitApp, settings: BackupSettings) {
    app.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
        .putString("name", settings.name)
        .putString("avatar", settings.avatar)
        .putString("bio", settings.bio)
        .putString("theme", normalizeThemeMode(settings.themeMode))
        .putString("color_theme", GlassColorTheme.fromId(settings.colorThemeId).id)
        .putBoolean("compact_mode", settings.compactMode)
        .putBoolean("notifications", settings.notifications)
        .putBoolean("sound", settings.sound)
        .putBoolean("haptics", settings.haptics)
        .apply()
}

suspend fun exportBackup(app: HabitApp, uri: Uri): Pair<Int, Int> {
    val db = app.db
    val settings = readCurrentSettings(app)
    val (habitCount, taskCount, root) = db.withTransaction {
        val habitsList = db.habits().all()
        val entriesList = db.habits().allEntries()
        val tasksList = db.tasks().all()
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
                )
            }
        }
        val settingsObj = JSONObject()
            .put("name", settings.name)
            .put("avatar", settings.avatar)
            .put("bio", settings.bio)
            .put("theme", settings.themeMode)
            .put("color_theme", settings.colorThemeId)
            .put("compact_mode", settings.compactMode)
            .put("notifications", settings.notifications)
            .put("sound", settings.sound)
            .put("haptics", settings.haptics)
        val payloadObj = JSONObject()
            .put("format", BACKUP_FORMAT_V2)
            .put("exportedAt", System.currentTimeMillis())
            .put("habits", hs)
            .put("entries", es)
            .put("tasks", ts)
            .put("settings", settingsObj)
        Triple(habitsList.size, tasksList.size, payloadObj)
    }
    val output = app.contentResolver.openOutputStream(uri) ?: error("Cannot open file")
    output.bufferedWriter().use { it.write(root.toString(2)) }
    return habitCount to taskCount
}

suspend fun importBackup(app: HabitApp, uri: Uri): Pair<Int, Int> {
    val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Cannot open file")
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
    val habits = (0 until hs.length()).map {
        val o = hs.getJSONObject(it)
        Habit(
            id = o.getLong("id"),
            name = o.getString("name"),
            emoji = o.optString("emoji", "🌱").ifBlank { "🌱" },
            note = o.optString("note", ""),
            daysMask = o.optInt("daysMask", 127),
            reminderMinutes = nullableInt(o, "reminderMinutes"),
            createdEpochDay = o.getLong("createdEpochDay"),
            archived = o.optBoolean("archived", false),
            cue = o.optString("cue", ""),
            identity = o.optString("identity", "")
        )
    }
    val entries = (0 until es.length()).map {
        val o = es.getJSONObject(it)
        HabitEntry(
            habitId = o.getLong("habitId"),
            epochDay = o.getLong("epochDay"),
            status = o.getInt("status")
        )
    }
    val tasks = (0 until ts.length()).map {
        val o = ts.getJSONObject(it)
        Task(
            id = o.getLong("id"),
            title = o.getString("title"),
            completed = o.optBoolean("completed", false),
            dueAt = nullableLong(o, "dueAt"),
            reminderAt = nullableLong(o, "reminderAt")
        )
    }
    val settings = root.optJSONObject("settings")?.let { s ->
        BackupSettings(
            name = s.optString("name", ""),
            avatar = s.optString("avatar", ""),
            bio = s.optString("bio", ""),
            themeMode = normalizeThemeMode(s.optString("theme", "system")),
            colorThemeId = GlassColorTheme.fromId(s.optString("color_theme", GlassColorTheme.RED.id)).id,
            compactMode = s.optBoolean("compact_mode", false),
            notifications = s.optBoolean("notifications", true),
            sound = s.optBoolean("sound", true),
            haptics = s.optBoolean("haptics", true)
        )
    }
    val payload = BackupPayload(format = format, habits = habits, entries = entries, tasks = tasks, settings = settings)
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
        prevHabits to prevTasks
    }
    if (settings != null) {
        withContext(Dispatchers.Main) {
            applyRestoredSettings(app, settings)
        }
    }
    oldHabits.forEach { app.reminders.cancel("habit", it.id) }
    oldTasks.forEach { app.reminders.cancel("task", it.id) }
    app.reminders.reschedule()
    return habits.size to tasks.size
}
