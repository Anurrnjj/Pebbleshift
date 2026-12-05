package com.example.habitflow.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habitflow.data.*
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun AppRoot(vm: HabitViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(bottomBar = { NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) { listOf("Habits", "To-Do", "Stats").forEachIndexed { i, label -> NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(when(i) { 0 -> Icons.Default.Favorite; 1 -> Icons.Default.CheckCircle; else -> Icons.Default.BarChart }, label) }, label = { Text(label) }) } } }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) { when (tab) { 0 -> HabitsScreen(vm); 1 -> TasksScreen(vm); else -> StatsScreen(vm) } }
    }
}
@Composable fun HabitsScreen(vm: HabitViewModel) {
    val habits by vm.habits.collectAsStateWithLifecycle(); val entries by vm.entries.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf(LocalDate.now()) }; val today = remember { LocalDate.now() }
    val dates = remember(today) { (-365..365).map { today.plusDays(it.toLong()) } }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 363); val scope = rememberCoroutineScope()
    val showToday by remember { derivedStateOf { selected != today || listState.firstVisibleItemIndex !in 360..365 } }
    var editing by remember { mutableStateOf<Habit?>(null) }; var sheet by remember { mutableStateOf(false) }
    val statuses = remember(entries, selected) { entries.filter { it.epochDay == selected.toEpochDay() }.associate { it.habitId to it.status } }
    val visible = remember(habits, selected) { habits.filter { scheduled(it, selected) } }
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("●  PEBBLESHIFT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp); Spacer(Modifier.height(8.dp)); Text("Small steps,", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text("lasting change.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }; if (showToday) TextButton(onClick = { selected = today; scope.launch { listState.animateScrollToItem(363) } }) { Text("Today") }; FilledIconButton(onClick = { editing = null; sheet = true }) { Icon(Icons.Default.Add, "Add habit") } }
        LazyRow(state = listState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(dates, key = { it.toEpochDay() }, contentType = { "date" }) { date ->
            val chosen = date == selected
            Surface(onClick = { selected = date }, shape = RoundedCornerShape(18.dp), color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, contentColor = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(58.dp)) { Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(date.format(DateTimeFormatter.ofPattern("EEE")), style = MaterialTheme.typography.labelSmall); Text("${date.dayOfMonth}", style = MaterialTheme.typography.titleMedium) } }
        } }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(selected.format(DateTimeFormatter.ofPattern("EEEE, MMM d")), style = MaterialTheme.typography.titleMedium); Text("${visible.count { statuses[it.id] == 1 }}/${visible.size} done", color = MaterialTheme.colorScheme.primary) }
        if (visible.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) { Text("✦", fontSize = 36.sp, color = MaterialTheme.colorScheme.primary); Spacer(Modifier.height(12.dp)); Text("Make room for a new ritual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center); Spacer(Modifier.height(8.dp)); Text("Start small. Add a habit and show up for it one day at a time.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) } }
        else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(visible, key = { it.id }, contentType = { "habit" }) { h ->
            val status = statuses[h.id] ?: 0
            val color by animateColorAsState(when(status) { 1 -> Color(0xffccebd6); 2 -> Color(0xffffd8d6); else -> MaterialTheme.colorScheme.surfaceVariant }, label = "habit color")
            Card(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.cycle(h.id, selected.toEpochDay()) }, colors = CardDefaults.cardColors(containerColor = color)) { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Text(h.emoji, fontSize = 30.sp); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(h.name, color = if (status == 0) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xff263c32), fontWeight = FontWeight.SemiBold); if (h.note.isNotBlank()) Text(h.note, color = if (status == 0) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xff465a50), style = MaterialTheme.typography.bodySmall) }; Text(when(status) { 1 -> "✓"; 2 -> "✕"; else -> "○" }, fontSize = 24.sp, color = if (status == 1) Color(0xff18783b) else if (status == 2) Color(0xffa33d3d) else MaterialTheme.colorScheme.onSurfaceVariant); IconButton(onClick = { editing = h; sheet = true }) { Icon(Icons.Default.Edit, "Edit ${h.name}", tint = if (status == 0) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xff465a50)) } } }
        } }
    }
    if (sheet) HabitSheet(editing, onDismiss = { sheet = false }, onSave = { vm.saveHabit(it); sheet = false }, onDelete = { vm.deleteHabit(it); sheet = false })
}
val emojiGroups = linkedMapOf("Fitness" to "💪 🏃 🚴 🏊 🏋️ 🧘 ⚽ 🥾 🤸 🎾", "Health" to "💧 🥗 🥦 🍎 💤 🦷 💊 🩺 🥑 ☀️", "Study" to "📚 📖 ✏️ 🧠 🎓 📝 🔬 🗣️ 📐 💡", "Work" to "💻 📅 📧 🎯 📌 📊 🗂️ ⏰ 🤝 🚀", "Mindfulness" to "🧘 🌱 🌿 🕯️ 🌸 🧘‍♀️ ☮️ 🫁 🙏 🌈", "Finance" to "💰 💵 🪙 🏦 💳 📈 🧾 🐖 💎 🛒", "Hobbies" to "🎨 🎸 🎵 📷 🧶 🎮 🍳 🌻 ✈️ 🐕")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun HabitSheet(existing: Habit?, onDismiss: () -> Unit, onSave: (Habit) -> Unit, onDelete: (Habit) -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }; var note by remember { mutableStateOf(existing?.note ?: "") }; var emoji by remember { mutableStateOf(existing?.emoji ?: "🌱") }; var mask by remember { mutableIntStateOf(existing?.daysMask ?: 127) }; var minutes by remember { mutableStateOf(existing?.reminderMinutes) }; var pickEmoji by remember { mutableStateOf(false) }; val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (existing == null) "Build a habit" else "Edit habit", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) { FilledTonalButton(onClick = { pickEmoji = !pickEmoji }) { Text(emoji, fontSize = 24.sp) }; Spacer(Modifier.width(8.dp)); OutlinedTextField(name, { name = it }, Modifier.weight(1f), label = { Text("Habit name") }, singleLine = true) }
        if (pickEmoji) { OutlinedTextField(emoji, { emoji = it }, label = { Text("Or enter any emoji") }, singleLine = true); Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) { emojiGroups.forEach { (group, symbols) -> Text(group, style = MaterialTheme.typography.labelLarge); FlowRow { symbols.split(" ").forEach { symbol -> TextButton(onClick = { emoji = symbol; pickEmoji = false }, contentPadding = PaddingValues(4.dp)) { Text(symbol, fontSize = 23.sp) } } } } } }
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Cue or two-minute version (optional)") })
        Text("Repeat", style = MaterialTheme.typography.titleSmall); FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, day -> FilterChip(selected = mask and (1 shl i) != 0, onClick = { mask = mask xor (1 shl i) }, label = { Text(day) }) } }; Text(if (mask == 127) "Daily" else "Selected days", style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = { val m = minutes ?: 540; TimePickerDialog(context, { _, hour, min -> minutes = hour * 60 + min }, m / 60, m % 60, true).show() }) { Text(minutes?.let { "Reminder %02d:%02d".format(it / 60, it % 60) } ?: "Set reminder") }; if (minutes != null) TextButton(onClick = { minutes = null }) { Text("Clear") } }
        Button(onClick = { onSave((existing ?: Habit(name = "")).copy(name = name.trim(), note = note.trim(), emoji = emoji.ifBlank { "🌱" }, daysMask = mask, reminderMinutes = minutes)) }, enabled = name.isNotBlank() && mask != 0, modifier = Modifier.fillMaxWidth()) { Text("Save habit") }
        if (existing != null) TextButton(onClick = { onDelete(existing) }) { Text("Delete habit", color = MaterialTheme.colorScheme.error) }
    } }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TasksScreen(vm: HabitViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle(); var adding by remember { mutableStateOf(false) }; var expanded by remember { mutableStateOf(false) }
    val active = remember(tasks) { tasks.filterNot { it.completed } }; val done = remember(tasks) { tasks.filter { it.completed } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("MAKE SPACE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp); Spacer(Modifier.height(8.dp)); Text("To-do list", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }; IconButton(onClick = { adding = true }) { Icon(Icons.Default.Add, "Add task") } }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (active.isEmpty()) item(key = "empty", contentType = "heading") { Text("Nothing pending. Add a task to get started.", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(active, key = { "task-${it.id}" }, contentType = { "task" }) { TaskRow(it, vm) }
            item(key = "completed-heading", contentType = "heading") { TextButton(onClick = { expanded = !expanded }) { Text("${if (expanded) "▾" else "▸"} Completed (${done.size})") } }
            if (expanded) items(done, key = { "task-${it.id}" }, contentType = { "task" }) { TaskRow(it, vm) }
        }
    }
    if (adding) TaskSheet(onDismiss = { adding = false }, onSave = { vm.saveTask(it); adding = false })
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TaskRow(task: Task, vm: HabitViewModel) {
    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { value -> if (value != SwipeToDismissBoxValue.Settled) { vm.deleteTask(task); true } else false })
    SwipeToDismissBox(state = dismiss, backgroundContent = { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(16.dp), contentAlignment = Alignment.CenterEnd) { Icon(Icons.Default.Delete, "Delete") } }) {
        Card { Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) { Checkbox(task.completed, onCheckedChange = { vm.saveTask(task.copy(completed = it)) }); Column(Modifier.weight(1f)) { Text(task.title, fontWeight = FontWeight.Medium); task.dueAt?.let { Text("Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, HH:mm")), style = MaterialTheme.typography.bodySmall) } }; if (task.reminderAt != null) Icon(Icons.Default.Notifications, "Reminder set", Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) } }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TaskSheet(onDismiss: () -> Unit, onSave: (Task) -> Unit) {
    var title by remember { mutableStateOf("") }; var due by remember { mutableStateOf<Long?>(null) }; var reminder by remember { mutableStateOf<Long?>(null) }; val context = LocalContext.current
    fun chooseDateTime(initial: Long?, set: (Long) -> Unit) { val z = Instant.ofEpochMilli(initial ?: System.currentTimeMillis()).atZone(ZoneId.systemDefault()); DatePickerDialog(context, { _, y, m, d -> TimePickerDialog(context, { _, h, min -> set(LocalDateTime.of(y, m + 1, d, h, min).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()) }, z.hour, z.minute, true).show() }, z.year, z.monthValue - 1, z.dayOfMonth).show() }
    fun format(v: Long?) = v?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm")) }
    ModalBottomSheet(onDismissRequest = onDismiss) { Column(Modifier.fillMaxWidth().imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Text("New task", style = MaterialTheme.typography.headlineSmall); OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("What needs doing?") }, singleLine = true)
        Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = { chooseDateTime(due) { due = it } }) { Text(format(due)?.let { "Due: $it" } ?: "Set due date & time") }; if (due != null) TextButton(onClick = { due = null }) { Text("Clear") } }
        Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = { chooseDateTime(reminder) { reminder = it } }) { Text(format(reminder)?.let { "Remind: $it" } ?: "Set reminder") }; if (reminder != null) TextButton(onClick = { reminder = null }) { Text("Clear") } }
        if (reminder != null && reminder!! <= System.currentTimeMillis()) Text("Choose a future reminder time.", color = MaterialTheme.colorScheme.error)
        Button(onClick = { onSave(Task(title = title.trim(), dueAt = due, reminderAt = reminder)) }, enabled = title.isNotBlank() && (reminder == null || reminder!! > System.currentTimeMillis()), modifier = Modifier.fillMaxWidth()) { Text("Add task") }
    } }
}
@Composable fun StatsScreen(vm: HabitViewModel) {
    val habits by vm.habits.collectAsStateWithLifecycle(); val entries by vm.entries.collectAsStateWithLifecycle(); val stats by vm.stats.collectAsStateWithLifecycle(); var monthly by remember { mutableStateOf(false) }; val today = remember { LocalDate.now() }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item(key = "title", contentType = "title") { Column { Text("THE BIG PICTURE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp); Spacer(Modifier.height(8.dp)); Text("Your progress", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) } }
        item(key = "overview", contentType = "overview") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatCard("Completions", "${stats.completed}", Modifier.weight(1f)); StatCard("Completion rate", "${stats.percent}%", Modifier.weight(1f)) }; Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatCard("Current streak", "${stats.current} days", Modifier.weight(1f)); StatCard("Best streak", "${stats.best} days", Modifier.weight(1f)) }; Text(if (stats.neverMissTwice) "✦ Never miss twice: on track" else "✦ Never miss twice: a chance to reset", style = MaterialTheme.typography.bodySmall) } }
        item(key = "chart", contentType = "chart") { Card { Column(Modifier.fillMaxWidth().padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text("Completion", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); TextButton(onClick = { monthly = !monthly }) { Text(if (monthly) "30 days" else "7 days") } }; Text(if (monthly) "Six 5-day periods" else "Daily · last 7 days", style = MaterialTheme.typography.bodySmall); BarChart(if (monthly) stats.monthly else stats.weekly) } } }
        item(key = "breakdown", contentType = "heading") { Text("By habit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (habits.isEmpty()) item(key = "none", contentType = "heading") { Text("Add a habit to see your progress.") }
        items(habits, key = { it.id }, contentType = { "breakdown" }) { h -> val data = stats.perHabit[h.id] ?: (0 to 0); Card { Column(Modifier.fillMaxWidth().padding(16.dp)) { Text("${h.emoji}  ${h.name}", style = MaterialTheme.typography.titleMedium); Text("${data.second}% completion · ${data.first} completions", style = MaterialTheme.typography.bodySmall); Spacer(Modifier.height(12.dp)); Text("Last 30 days", style = MaterialTheme.typography.labelMedium); Spacer(Modifier.height(6.dp)); Heatmap(h, lookup, today) } } }
    }
}
@Composable fun StatCard(label: String, value: String, modifier: Modifier = Modifier) { Card(modifier) { Column(Modifier.padding(16.dp)) { Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(label, style = MaterialTheme.typography.bodySmall) } } }
@Composable fun BarChart(values: List<Float>) { val color = MaterialTheme.colorScheme.primary; val track = MaterialTheme.colorScheme.surfaceVariant; Canvas(Modifier.fillMaxWidth().height(140.dp).padding(top = 12.dp)) { if (values.isNotEmpty()) { val slot = size.width / values.size; val w = slot * .55f; values.forEachIndexed { i, v -> val x = i * slot + (slot-w)/2; drawRoundRect(track, topLeft = androidx.compose.ui.geometry.Offset(x, 0f), size = androidx.compose.ui.geometry.Size(w, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)); val h = size.height * v.coerceIn(0f, 1f); if (h > 0) drawRoundRect(color, topLeft = androidx.compose.ui.geometry.Offset(x, size.height-h), size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)) } } } }
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Heatmap(habit: Habit, lookup: Map<Pair<Long, Long>, Int>, today: LocalDate) { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { (0..4).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { (0..6).forEach { col -> val i = row * 7 + col; if (i < 30) { val day = today.minusDays((29-i).toLong()); val status = lookup[habit.id to day.toEpochDay()] ?: 0; val color = when { status == 1 -> Color(0xff52a86a); status == 2 -> Color(0xffce8585); !scheduled(habit, day) -> MaterialTheme.colorScheme.surface; else -> MaterialTheme.colorScheme.surfaceVariant }; Box(Modifier.size(24.dp).background(color, RoundedCornerShape(4.dp))) } } } }; Text("Green = done  ·  Red = failed  ·  Gray = no entry", style = MaterialTheme.typography.labelSmall) } }
