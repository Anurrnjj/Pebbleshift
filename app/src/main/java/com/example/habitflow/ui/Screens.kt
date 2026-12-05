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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextDecoration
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
    Scaffold(bottomBar = { NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        listOf("Habits", "To-Do", "Stats", "Profile").forEachIndexed { i, label ->
            NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(when(i) { 0 -> Icons.Default.Favorite; 1 -> Icons.Default.CheckCircle; 2 -> Icons.Default.BarChart; else -> Icons.Default.Person }, label) }, label = { Text(label) })
        }
    } }) { padding -> Box(Modifier.padding(padding).fillMaxSize()) { when (tab) { 0 -> HabitsScreen(vm); 1 -> TasksScreen(vm); 2 -> StatsScreen(vm); else -> ProfileScreen(vm) } } }
}
@Composable fun HabitsScreen(vm: HabitViewModel) {
    val habits by vm.habits.collectAsStateWithLifecycle(); val entries by vm.entries.collectAsStateWithLifecycle()
    val today = LocalDate.now(); var selected by remember { mutableStateOf(today) }
    var editing by remember { mutableStateOf<Habit?>(null) }; var sheet by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<Habit?>(null) }; var delete by remember { mutableStateOf<Habit?>(null) }
    val visible = remember(habits, selected) { habits.filter { !it.archived && scheduled(it, selected) } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    val overrides = remember { mutableStateMapOf<Pair<Long, Long>, Boolean>() }
    LaunchedEffect(entries) { overrides.toMap().forEach { (key, value) -> if ((lookup[key] == 1) == value) overrides.remove(key) } }
    val completed = visible.count { overrides[it.id to selected.toEpochDay()] ?: (lookup[it.id to selected.toEpochDay()] == 1) }
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val best = streaks.values.maxOfOrNull { it.best } ?: 0
    val haptic = LocalHapticFeedback.current
    val weekStart = selected.minusDays((selected.dayOfWeek.value - 1).toLong())
    Scaffold(containerColor = MaterialTheme.colorScheme.background, floatingActionButton = { FloatingActionButton(onClick = { editing = null; sheet = true }, containerColor = MaterialTheme.colorScheme.primary) { Icon(Icons.Default.Add, "Add habit") } }) { inner ->
      Column(Modifier.fillMaxSize().padding(inner).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("●  PEBBLESHIFT", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.primary); Spacer(Modifier.height(5.dp)); Text("Your habits", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }; if (selected != today) TextButton(onClick = { selected = today }) { Text("Today") } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { selected = selected.minusWeeks(1) }) { Icon(Icons.Default.ChevronLeft, "Previous week") }
            Text(weekStart.format(DateTimeFormatter.ofPattern("MMM d")) + " – " + weekStart.plusDays(6).format(DateTimeFormatter.ofPattern("MMM d, yyyy")), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
            IconButton(onClick = { selected = selected.plusWeeks(1) }) { Icon(Icons.Default.ChevronRight, "Next week") }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items((0..6).map { weekStart.plusDays(it.toLong()) }, key = { it.toEpochDay() }, contentType = { "date" }) { date ->
            val chosen = date == selected
            Surface(onClick = { selected = date }, shape = RoundedCornerShape(18.dp), color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, contentColor = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(48.dp)) {
                Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(date.format(DateTimeFormatter.ofPattern("EEE")), style = MaterialTheme.typography.labelSmall); Spacer(Modifier.height(4.dp)); Text("${date.dayOfMonth}", fontWeight = FontWeight.Bold); Text(if (date == today) "●" else " ", fontSize = 9.sp, color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) }
            }
        } }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item(key = "progress", contentType = "progress") { ProgressCard(completed, visible.size, best, selected) }
          item(key = "heading", contentType = "heading") { Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(selected.format(DateTimeFormatter.ofPattern("EEEE, MMM d")), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text(if (selected.isAfter(today)) "Upcoming" else "$completed / ${visible.size}", color = MaterialTheme.colorScheme.primary) } }
          if (visible.isEmpty()) item(key = "empty", contentType = "empty") { Text("No habits scheduled for this day. Tap + to build a new ritual.", Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
          items(visible, key = { it.id }, contentType = { "habit" }) { h ->
            val key = h.id to selected.toEpochDay(); val done = overrides[key] ?: (lookup[key] == 1)
            HabitCard(h, done, selected.isAfter(today), streaks[h.id]?.current ?: 0, onToggle = { overrides[key] = !done; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.setDone(h.id, key.second, !done) }, onEdit = { editing = h; sheet = true }, onHistory = { history = h }, onArchive = { vm.saveHabit(h.copy(archived = true)) }, onDelete = { delete = h })
          }
        }
      }
    }
    if (sheet) HabitSheet(editing, onDismiss = { sheet = false }, onSave = { vm.saveHabit(it); sheet = false }, onDelete = { sheet = false; delete = it })
    history?.let { h -> AlertDialog(onDismissRequest = { history = null }, title = { Text("${h.emoji} ${h.name}") }, text = { Column { Text("Last 30 days", style = MaterialTheme.typography.titleSmall); Spacer(Modifier.height(12.dp)); Heatmap(h, lookup, today) } }, confirmButton = { TextButton(onClick = { history = null }) { Text("Done") } }) }
    delete?.let { h -> AlertDialog(onDismissRequest = { delete = null }, title = { Text("Delete habit?") }, text = { Text("${h.name} and its history will be permanently deleted.") }, confirmButton = { TextButton(onClick = { vm.deleteHabit(h); delete = null }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }) }
}
@Composable fun ProgressCard(completed: Int, total: Int, best: Int, selected: LocalDate) {
    val progress = if (total == 0) 0f else completed.toFloat() / total
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(24.dp)) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxSize(), strokeWidth = 7.dp, trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .12f)); Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer) }
        Spacer(Modifier.width(18.dp)); Column(Modifier.weight(1f)) { Text(if (selected == LocalDate.now()) "Today's progress" else "Daily progress", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(4.dp)); Text("$completed of $total finished · ${total - completed} remaining", style = MaterialTheme.typography.bodySmall); Text("Best habit streak  $best", style = MaterialTheme.typography.bodySmall) }
    } }
}
@Composable fun HabitCard(h: Habit, done: Boolean, future: Boolean, streak: Int, onToggle: () -> Unit, onEdit: () -> Unit, onHistory: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val color by animateColorAsState(if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, label = "card")
    Card(colors = CardDefaults.cardColors(containerColor = color), shape = RoundedCornerShape(22.dp)) { Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onToggle, enabled = !future) { Icon(if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, if (done) "Mark ${h.name} incomplete" else "Mark ${h.name} complete", tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
        Text(h.emoji, fontSize = 27.sp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(h.name, fontWeight = FontWeight.SemiBold, color = if (done) MaterialTheme.colorScheme.onSurface.copy(alpha = .65f) else MaterialTheme.colorScheme.onSurface); Spacer(Modifier.height(3.dp)); Text((if (h.daysMask == 127) "Daily" else "Selected days") + " · $streak day streak", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(if (future) "Upcoming" else if (done) "Finished" else "Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
        Box { IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Habit options") }; DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            listOf("Edit habit", "Change icon", "Change frequency", "Set reminder", "View habit history", "Archive habit", "Delete habit").forEachIndexed { i, label -> DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; when (i) { in 0..3 -> onEdit(); 4 -> onHistory(); 5 -> onArchive(); else -> onDelete() } }) }
        } }
    } }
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
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(true) }
    var scrollToCompletedId by remember { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    val active = remember(tasks) { tasks.filterNot { it.completed } }
    val done = remember(tasks) { tasks.filter { it.completed } }
    LaunchedEffect(tasks, scrollToCompletedId, expanded) {
        val id = scrollToCompletedId
        if (id != null && expanded) {
            val index = done.indexOfFirst { it.id == id }
            if (index >= 0) {
                // Empty-state row (if present), active rows, then the completed header.
                val itemIndex = (if (active.isEmpty()) 1 else 0) + active.size + 1 + index
                listState.animateScrollToItem(itemIndex)
                scrollToCompletedId = null
            }
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("MAKE SPACE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp); Spacer(Modifier.height(8.dp)); Text("To-do list", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }; IconButton(onClick = { adding = true }) { Icon(Icons.Default.Add, "Add task") } }
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (active.isEmpty()) item(key = "empty", contentType = "heading") { Text(if (done.isEmpty()) "Nothing pending. Add a task to get started." else "All caught up! Your finished tasks are below.", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(active, key = { "task-${it.id}" }, contentType = { "task" }) { task -> TaskRow(task, vm) { checked -> if (checked) { expanded = true; scrollToCompletedId = task.id }; vm.saveTask(task.copy(completed = checked)) } }
            item(key = "completed-heading", contentType = "heading") { TextButton(onClick = { expanded = !expanded; scrollToCompletedId = null }) { Text("${if (expanded) "▾" else "▸"} Completed (${done.size})") } }
            if (expanded) items(done, key = { "task-${it.id}" }, contentType = { "task" }) { task -> TaskRow(task, vm) { checked -> vm.saveTask(task.copy(completed = checked)) } }
        }
    }
    if (adding) TaskSheet(onDismiss = { adding = false }, onSave = { vm.saveTask(it); adding = false })
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TaskRow(task: Task, vm: HabitViewModel, onCheckedChange: (Boolean) -> Unit) {
    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { value -> if (value != SwipeToDismissBoxValue.Settled) { vm.deleteTask(task); true } else false })
    SwipeToDismissBox(state = dismiss, backgroundContent = { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(16.dp), contentAlignment = Alignment.CenterEnd) { Icon(Icons.Default.Delete, "Delete") } }) {
        Card { Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) { Checkbox(task.completed, onCheckedChange = onCheckedChange); Column(Modifier.weight(1f)) { Text(task.title, fontWeight = FontWeight.Medium, textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None, color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface); if (task.completed) Text("Completed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary); task.dueAt?.let { Text("Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, HH:mm")), style = MaterialTheme.typography.bodySmall) } }; if (task.reminderAt != null) Icon(Icons.Default.Notifications, "Reminder set", Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) } }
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
