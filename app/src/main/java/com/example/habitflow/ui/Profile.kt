package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.time.LocalDate

private val avatarChoices = listOf("", "🌱", "🦊", "🦉", "🐼", "🚀", "🌟", "🎯", "🧘", "🌊", "🔥")

internal fun profileInitials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }

@Composable fun ProfileAvatar(
    name: String,
    avatar: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val initials = remember(name) { profileInitials(name) }
    Surface(
        modifier = modifier.size(size).clip(CircleShape).let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                avatar.isNotBlank() -> Text(avatar, fontSize = (size.value * 0.46f).sp)
                initials.isNotEmpty() -> Text(
                    initials,
                    fontSize = (size.value * 0.36f).sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                else -> Icon(
                    Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun ProfileScreen(vm: HabitViewModel, onBack: () -> Unit = {}) {
    val context = LocalContext.current; val app = context.applicationContext as HabitApp
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var bio by remember { mutableStateOf(prefs.getString("bio", "") ?: "") }
    var avatar by remember { mutableStateOf(prefs.getString("avatar", "") ?: "") }
    var editingProfile by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var haptics by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var message by remember { mutableStateOf("") }; var confirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope(); val habits by vm.habits.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val unlocked = achievements.count { it.unlocked }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) scope.launch { message = try { withContext(Dispatchers.IO) { exportBackup(app, uri) }; "Backup exported." } catch (e: Exception) { if (e is CancellationException) throw e; "Export failed: ${e.localizedMessage}" } } }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) scope.launch { message = try { withContext(Dispatchers.IO) { importBackup(app, uri) }; "Backup restored." } catch (e: Exception) { if (e is CancellationException) throw e; "Restore failed: ${e.localizedMessage}" } } }
    fun openSettings(intent: Intent) { try { context.startActivity(intent) } catch (_: Exception) { message = "Couldn't open system settings. Open them from your device settings." } }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(Modifier.weight(1f)) {
                    SectionLabel("Your space")
                    Text("Profile & settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { editingProfile = !editingProfile }) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (editingProfile) "Done" else "Edit")
                }
            }

            AccentPanel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ProfileAvatar(name = name, avatar = avatar, size = 68.dp, onClick = { editingProfile = !editingProfile })
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            name.trim().ifEmpty { "PebbleShift Explorer" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            bio.trim().ifEmpty { "Tap Edit to personalize your name, avatar, and motto." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (editingProfile || name.isBlank()) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Edit profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Avatar icon", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(avatarChoices, key = { it.ifEmpty { "initials" } }) { choice ->
                                val selected = avatar == choice
                                Surface(
                                    onClick = { avatar = choice; prefs.edit().putString("avatar", choice).apply() },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (choice.isBlank()) {
                                            val init = profileInitials(name)
                                            if (init.isNotEmpty()) Text(init, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            else Icon(Icons.Default.Person, "Default icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text(choice, fontSize = 21.sp)
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            name,
                            { name = it; prefs.edit().putString("name", it).apply() },
                            label = { Text("Display name") },
                            placeholder = { Text("Your name") },
                            supportingText = { Text("Stored only on this device") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            bio,
                            { bio = it; prefs.edit().putString("bio", it).apply() },
                            label = { Text("Identity motto (optional)") },
                            placeholder = { Text("e.g. 1% better every day") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Appearance & preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("system" to "System", "dark" to "Dark", "light" to "Light").forEach { (value, label) -> FilterChip(selected = mode == value, onClick = { mode = value; prefs.edit().putString("theme", value).apply() }, label = { Text(label) }) } }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("Haptic feedback"); Text("Subtle vibration when checking off habits.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Switch(checked = haptics, onCheckedChange = { haptics = it; prefs.edit().putBoolean("haptics", it).apply() })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("Completion sound"); Text("Chime when marking a to-do task complete.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Switch(checked = sound, onCheckedChange = { sound = it; prefs.edit().putBoolean("sound", it).apply() })
                }
            } }
        Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Notifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Habit and task reminders"); Text("Individual reminder times are set on each item.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Switch(checked = notifications, onCheckedChange = { notifications = it; prefs.edit().putBoolean("notifications", it).apply(); scope.launch { app.reminders.reschedule() } }) }
            Text("Android permission and battery restrictions also affect delivery.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) }) { Text("Notification settings") }
            if (Build.VERSION.SDK_INT >= 31) TextButton(onClick = { openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))) }) { Text("Exact alarm access") }
        } }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { SectionLabel("Your milestones"); Text("Achievements", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            Text("$unlocked / ${achievements.size}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Text("Calculated from active habits and retained history. Badges can change if you edit, archive or delete habits.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        achievements.forEach { achievement -> AchievementCard(achievement) }
        Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Archived habits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            val archived = habits.filter { it.archived }; if (archived.isEmpty()) Text("No archived habits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            archived.forEach { h -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text("${h.emoji} ${h.name}", Modifier.weight(1f)); TextButton(onClick = { vm.saveHabit(h.copy(archived = false)) }) { Text("Restore") } } }
        } }
        Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Save a local JSON backup or restore one. Restoring replaces current habits, history and tasks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { export.launch("pebbleshift-backup.json") }, modifier = Modifier.fillMaxWidth()) { Text("Export backup") }
            OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Restore backup") }
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        } }
        Text("No account is required. Profile and preferences stay on this device and aren't included in the backup.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Restore backup?") }, text = { Text("This replaces your current habits, history and tasks. Export a backup first if needed.") }, confirmButton = { TextButton(onClick = { confirm = false; import.launch(arrayOf("application/json", "text/*")) }) { Text("Choose file") } }, dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}
@Composable fun AchievementCard(achievement: Achievement) {
    val progress = achievement.progress.coerceIn(0, achievement.target)
    val container = if (achievement.unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (achievement.unlocked) "✦" else "○", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(achievement.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold); Text(achievement.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.width(8.dp)); Text(if (achievement.unlocked) "Earned" else "$progress/${achievement.target}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress = { progress.toFloat() / achievement.target }, modifier = Modifier.fillMaxWidth().height(5.dp), trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .12f))
            if (!achievement.unlocked && achievement.id == "week") Text("Requires at least 7 days of habit history.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
