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
    val border = BorderStroke(
        1.5.dp,
        if (glassStyle) Color.White.copy(alpha = 0.72f) else palette.accentOrange.copy(alpha = 0.7f)
    )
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
        focusedContainerColor = Color.White.copy(alpha = 0.06f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
        focusedBorderColor = palette.accentOrange,
        unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
        focusedLabelColor = palette.accentAmber,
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
                withContext(Dispatchers.IO) { exportBackup(app, uri) }
                "Backup exported."
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                "Export failed: ${e.localizedMessage}"
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            message = try {
                withContext(Dispatchers.IO) { importBackup(app, uri) }
                "Backup restored."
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
            modifier = Modifier.fillMaxSize().padding(top = 12.dp),
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(palette.modalGradient, sheetShape)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .imePadding()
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
                        .background(Color.White.copy(alpha = 0.30f))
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
                        Text(bio.trim(), style = MaterialTheme.typography.bodySmall, color = palette.accentAmber)
                    }
                }

                if (editingProfile || name.isBlank()) {
                    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = false, borderBrush = palette.glassSubtleBorder) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Edit profile", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                if (name.isNotBlank()) {
                                    TextButton(onClick = { editingProfile = false }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                        Text("Done", color = palette.accentAmber)
                                    }
                                }
                            }
                            Text("Avatar", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(avatarChoices, key = { it.ifEmpty { "initials" } }) { choice ->
                                    val selected = avatar == choice
                                    Surface(
                                        onClick = { avatar = choice; prefs.edit().putString("avatar", choice).apply() },
                                        shape = CircleShape,
                                        color = if (selected) palette.obsidian else Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.accentRimBorder else palette.glassSubtleBorder),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (choice.isBlank()) {
                                                val init = profileInitials(name)
                                                if (init.isNotEmpty()) Text(init, fontWeight = FontWeight.Bold, color = palette.pureWhite)
                                                else Icon(Icons.Default.Person, "Default icon", tint = palette.pureWhite, modifier = Modifier.size(20.dp))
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
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it; prefs.edit().putString("bio", it).apply() },
                                label = { Text("Identity motto (optional)") },
                                placeholder = { Text("e.g. a mindful reader") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = glassOutlinedFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                SectionLabel("Notifications", color = palette.accentAmber)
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
                SectionLabel("Settings", color = palette.accentAmber)
                LiquidGlassCard(shape = RoundedCornerShape(20.dp), smoked = false, borderBrush = palette.glassSubtleBorder) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Color theme", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            Text(colorTheme.label, style = MaterialTheme.typography.labelMedium, color = palette.accentAmber)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            .background(Brush.linearGradient(listOf(option.swatchStart, option.swatchEnd))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = palette.pureWhite,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(option.label, style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
                                }
                            }
                        }
                    }
                }
                LiquidGlassCard(shape = RoundedCornerShape(20.dp), smoked = false, borderBrush = palette.glassSubtleBorder) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("system" to "System", "dark" to "Dark", "light" to "Light").forEach { (value, label) ->
                                LiquidGlassPill(
                                    selected = mode == value,
                                    onClick = { mode = value; prefs.edit().putString("theme", value).apply() }
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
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
                    SectionLabel("Archived habits", color = palette.accentAmber)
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
                SectionLabel("Data & Backup", color = palette.accentAmber)
                ProfileTile(
                    title = "Export backup",
                    subtitle = "Save local JSON backup of habits and tasks",
                    onClick = { export.launch("pebbleshift-backup.json") },
                    trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary) }
                )
                ProfileTile(
                    title = "Restore backup",
                    subtitle = "Replace current habits, history, and tasks",
                    onClick = { confirm = true },
                    trailing = { Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary) }
                )
                if (message.isNotBlank()) {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = palette.accentAmber)
                }

                Spacer(Modifier.height(4.dp))
                SectionLabel("App Version", color = palette.accentAmber)
                ProfileTile(title = "Version 1.0")
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Restore backup?") },
            text = { Text("This replaces your current habits, history and tasks. Export a backup first if needed.") },
            confirmButton = { TextButton(onClick = { confirm = false; import.launch(arrayOf("application/json", "text/*")) }) { Text("Choose file") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

private const val MIN_BACKUP_EPOCH_DAY = -25567L // 1900-01-01
private const val MAX_BACKUP_EPOCH_DAY = 73050L  // 2170-01-01
private fun nullableLong(o: JSONObject, key: String): Long? = if (o.isNull(key)) null else o.getLong(key)
private fun nullableInt(o: JSONObject, key: String): Int? = if (o.isNull(key)) null else o.getInt(key)

suspend fun exportBackup(app: HabitApp, uri: Uri) {
    val db = app.db
    val root = db.withTransaction {
        val hs = JSONArray(); db.habits().all().forEach { h -> hs.put(JSONObject().put("id", h.id).put("name", h.name).put("emoji", h.emoji).put("note", h.note).put("daysMask", h.daysMask).put("reminderMinutes", h.reminderMinutes ?: JSONObject.NULL).put("createdEpochDay", h.createdEpochDay).put("archived", h.archived).put("cue", h.cue).put("identity", h.identity)) }
        val es = JSONArray(); db.habits().allEntries().forEach { e -> es.put(JSONObject().put("habitId", e.habitId).put("epochDay", e.epochDay).put("status", e.status)) }
        val ts = JSONArray(); db.tasks().all().forEach { t -> ts.put(JSONObject().put("id", t.id).put("title", t.title).put("completed", t.completed).put("dueAt", t.dueAt ?: JSONObject.NULL).put("reminderAt", t.reminderAt ?: JSONObject.NULL)) }
        JSONObject().put("format", 1).put("habits", hs).put("entries", es).put("tasks", ts)
    }
    val output = app.contentResolver.openOutputStream(uri) ?: error("Cannot open file")
    output.bufferedWriter().use { it.write(root.toString(2)) }
}

suspend fun importBackup(app: HabitApp, uri: Uri) {
    val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Cannot open file")
    val root = JSONObject(text); require(root.getInt("format") == 1) { "Unsupported backup format" }
    val hs = root.getJSONArray("habits"); val es = root.getJSONArray("entries"); val ts = root.getJSONArray("tasks")
    val habits = (0 until hs.length()).map { hs.getJSONObject(it).let { o -> Habit(id = o.getLong("id"), name = o.getString("name"), emoji = o.getString("emoji"), note = o.getString("note"), daysMask = o.getInt("daysMask"), reminderMinutes = nullableInt(o, "reminderMinutes"), createdEpochDay = o.getLong("createdEpochDay"), archived = o.getBoolean("archived"), cue = o.optString("cue", ""), identity = o.optString("identity", "")) } }
    val entries = (0 until es.length()).map { es.getJSONObject(it).let { o -> HabitEntry(o.getLong("habitId"), o.getLong("epochDay"), o.getInt("status")) } }
    val tasks = (0 until ts.length()).map { ts.getJSONObject(it).let { o -> Task(o.getLong("id"), o.getString("title"), o.getBoolean("completed"), nullableLong(o, "dueAt"), nullableLong(o, "reminderAt")) } }
    require(habits.all { it.id > 0 && it.name.isNotBlank() && it.daysMask in 1..127 && it.createdEpochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY && (it.reminderMinutes == null || it.reminderMinutes in 0..1439) } && habits.map { it.id }.distinct().size == habits.size) { "Invalid habits" }
    require(entries.all { e -> habits.any { it.id == e.habitId } && e.epochDay in MIN_BACKUP_EPOCH_DAY..MAX_BACKUP_EPOCH_DAY && e.status in 1..2 } && tasks.all { it.id > 0 && it.title.isNotBlank() } && tasks.map { it.id }.distinct().size == tasks.size) { "Invalid entries or tasks" }
    val db = app.db
    val (oldHabits, oldTasks) = db.withTransaction {
        val prevHabits = db.habits().all()
        val prevTasks = db.tasks().all()
        db.habits().clearAll(); db.tasks().clearAll(); habits.forEach { db.habits().save(it) }; entries.forEach { db.habits().setEntry(it) }; tasks.forEach { db.tasks().save(it) }
        prevHabits to prevTasks
    }
    oldHabits.forEach { app.reminders.cancel("habit", it.id) }; oldTasks.forEach { app.reminders.cancel("task", it.id) }; app.reminders.reschedule()
}
