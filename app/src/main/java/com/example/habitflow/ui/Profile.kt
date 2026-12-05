package com.example.habitflow.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import com.example.habitflow.HabitApp
import com.example.habitflow.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

@Composable fun ProfileScreen(vm: HabitViewModel) {
    val context = LocalContext.current; val app = context.applicationContext as HabitApp
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var mode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var message by remember { mutableStateOf("") }; var confirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope(); val habits by vm.habits.collectAsStateWithLifecycle(); val entries by vm.entries.collectAsStateWithLifecycle()
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val best = streaks.values.maxOfOrNull { it.best } ?: 0
    val completions = entries.count { it.status == 1 }
    val lastWeek = (0..6).map { LocalDate.now().minusDays(it.toLong()) }
    val weeklyScheduled = lastWeek.sumOf { day -> habits.count { !it.archived && scheduled(it, day) } }
    val weeklyDone = lastWeek.sumOf { day -> habits.count { !it.archived && scheduled(it, day) && lookup[it.id to day.toEpochDay()] == 1 } }
    val perfectWeek = weeklyScheduled > 0 && weeklyDone == weeklyScheduled
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) scope.launch { message = try { withContext(Dispatchers.IO) { exportBackup(app, uri) }; "Backup exported." } catch (e: Exception) { "Export failed: ${e.localizedMessage}" } } }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) scope.launch { message = try { withContext(Dispatchers.IO) { importBackup(app, uri) }; "Backup restored." } catch (e: Exception) { "Restore failed: ${e.localizedMessage}" } } }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("YOUR SPACE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp)
        Text("Profile & settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(name, { name = it; prefs.edit().putString("name", it).apply() }, label = { Text("Display name (stored on this device)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("system" to "System", "dark" to "Dark", "light" to "Light").forEach { (value, label) -> FilterChip(selected = mode == value, onClick = { mode = value; prefs.edit().putString("theme", value).apply() }, label = { Text(label) }) } }
        Text("Notifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Column(Modifier.weight(1f)) { Text("Habit and task reminders"); Text("Individual habit times are set in Edit habit.", style = MaterialTheme.typography.bodySmall) }; Switch(checked = notifications, onCheckedChange = { notifications = it; prefs.edit().putBoolean("notifications", it).apply(); scope.launch { app.reminders.reschedule() } }) }
        Text("Android notification permission and exact-alarm access are controlled in system settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(); Text("Achievements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        listOf("First completion" to (completions >= 1), "7-day streak" to (best >= 7), "30-day streak" to (best >= 30), "100 completions" to (completions >= 100), "Perfect last 7 days" to perfectWeek, "10 completions" to (completions >= 10)).forEach { (label, achieved) -> Text("${if (achieved) "✦" else "○"}  $label", color = if (achieved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
        HorizontalDivider(); Text("Archived habits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        val archived = habits.filter { it.archived }; if (archived.isEmpty()) Text("No archived habits", style = MaterialTheme.typography.bodySmall)
        archived.forEach { h -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("${h.emoji} ${h.name}"); TextButton(onClick = { vm.saveHabit(h.copy(archived = false)) }) { Text("Restore") } } }
        HorizontalDivider(); Text("Your data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Save a local JSON backup or restore one. Restoring replaces current habits and tasks.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onClick = { export.launch("pebbleshift-backup.json") }) { Text("Export backup") }; OutlinedButton(onClick = { confirm = true }) { Text("Restore") } }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Text("No account is required. Your profile and data stay on this device unless you export them.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(20.dp))
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Restore backup?") }, text = { Text("This replaces your current habits, history and tasks. Export a backup first if needed.") }, confirmButton = { TextButton(onClick = { confirm = false; import.launch(arrayOf("application/json", "text/*")) }) { Text("Choose file") } }, dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}
private fun nullableLong(o: JSONObject, key: String): Long? = if (o.isNull(key)) null else o.getLong(key)
private fun nullableInt(o: JSONObject, key: String): Int? = if (o.isNull(key)) null else o.getInt(key)
suspend fun exportBackup(app: HabitApp, uri: Uri) {
    val db = app.db
    val root = db.withTransaction {
        val hs = JSONArray(); db.habits().all().forEach { h -> hs.put(JSONObject().put("id", h.id).put("name", h.name).put("emoji", h.emoji).put("note", h.note).put("daysMask", h.daysMask).put("reminderMinutes", h.reminderMinutes ?: JSONObject.NULL).put("createdEpochDay", h.createdEpochDay).put("archived", h.archived)) }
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
    val habits = (0 until hs.length()).map { hs.getJSONObject(it).let { o -> Habit(o.getLong("id"), o.getString("name"), o.getString("emoji"), o.getString("note"), o.getInt("daysMask"), nullableInt(o, "reminderMinutes"), o.getLong("createdEpochDay"), o.getBoolean("archived")) } }
    val entries = (0 until es.length()).map { es.getJSONObject(it).let { o -> HabitEntry(o.getLong("habitId"), o.getLong("epochDay"), o.getInt("status")) } }
    val tasks = (0 until ts.length()).map { ts.getJSONObject(it).let { o -> Task(o.getLong("id"), o.getString("title"), o.getBoolean("completed"), nullableLong(o, "dueAt"), nullableLong(o, "reminderAt")) } }
    require(habits.all { it.id > 0 && it.name.isNotBlank() && it.daysMask in 1..127 && (it.reminderMinutes == null || it.reminderMinutes in 0..1439) } && habits.map { it.id }.distinct().size == habits.size) { "Invalid habits" }
    require(entries.all { e -> habits.any { it.id == e.habitId } && e.status in 1..2 } && tasks.all { it.id > 0 && it.title.isNotBlank() } && tasks.map { it.id }.distinct().size == tasks.size) { "Invalid entries or tasks" }
    val db = app.db; val oldHabits = db.habits().all(); val oldTasks = db.tasks().all()
    db.withTransaction { db.habits().clearAll(); db.tasks().clearAll(); habits.forEach { db.habits().save(it) }; entries.forEach { db.habits().setEntry(it) }; tasks.forEach { db.tasks().save(it) } }
    oldHabits.forEach { app.reminders.cancel("habit", it.id) }; oldTasks.forEach { app.reminders.cancel("task", it.id) }; app.reminders.reschedule()
}
