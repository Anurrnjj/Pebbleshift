package com.example.habitflow.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import com.example.habitflow.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habitflow.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun AppRoot(vm: HabitViewModel) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshDate()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showProfile) { showProfile = false }
    Box(Modifier.fillMaxSize()) {
        Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = { NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            listOf("Habits", "To-Do", "Stats", "Mindset").forEachIndexed { i, label ->
                NavigationBarItem(
                    selected = tab == i,
                    onClick = { tab = i },
                    icon = {
                        Icon(
                            when (i) {
                                0 -> Icons.Default.Favorite
                                1 -> Icons.Default.CheckCircle
                                2 -> Icons.Default.BarChart
                                else -> Icons.Default.AutoAwesome
                            },
                            label
                        )
                    },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        } }) { padding -> Box(Modifier.padding(padding).fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) { when (tab) { 0 -> HabitsScreen(vm, onOpenProfile = { showProfile = true }); 1 -> TasksScreen(vm); 2 -> StatsScreen(vm); else -> MindsetScreen() } } }
        AnimatedVisibility(
            visible = showProfile,
            enter = fadeIn() + slideInVertically { it / 12 },
            exit = fadeOut() + slideOutVertically { it / 12 }
        ) {
            ProfileScreen(vm, onBack = { showProfile = false })
        }
    }
}
@Composable fun HabitsScreen(vm: HabitViewModel, onOpenProfile: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var profileName by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var profileAvatar by remember { mutableStateOf(prefs.getString("avatar", "") ?: "") }
    var hapticsEnabled by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "name" -> profileName = prefs.getString("name", "") ?: ""
                "avatar" -> profileAvatar = prefs.getString("avatar", "") ?: ""
                "haptics" -> hapticsEnabled = prefs.getBoolean("haptics", true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val habits by vm.habits.collectAsStateWithLifecycle(); val entries by vm.entries.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(today) }
    var trackedToday by rememberSaveable { mutableStateOf(today) }
    LaunchedEffect(today) {
        if (selected == trackedToday) selected = today
        trackedToday = today
    }
    var editing by remember { mutableStateOf<Habit?>(null) }; var sheet by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<Habit?>(null) }; var delete by remember { mutableStateOf<Habit?>(null) }
    val visible = remember(habits, selected) { habits.filter { !it.archived && scheduled(it, selected) } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    val overrides = remember { mutableStateMapOf<Pair<Long, Long>, Boolean>() }
    LaunchedEffect(entries, habits) {
        val activeIds = habits.asSequence().filterNot { it.archived }.map { it.id }.toSet()
        overrides.toMap().forEach { (key, value) ->
            if (key.first !in activeIds || (lookup[key] == 1) == value) overrides.remove(key)
        }
    }
    val completed = visible.count { overrides[it.id to selected.toEpochDay()] ?: (lookup[it.id to selected.toEpochDay()] == 1) }
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val best = habits.filterNot { it.archived }.maxOfOrNull { streaks[it.id]?.best ?: 0 } ?: 0
    val haptic = LocalHapticFeedback.current
    val weekStart = selected.minusDays((selected.dayOfWeek.value - 1).toLong())
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), containerColor = MaterialTheme.colorScheme.background, floatingActionButton = { FloatingActionButton(onClick = { editing = null; sheet = true }, shape = RoundedCornerShape(20.dp), containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) { Icon(Icons.Default.Add, "Add habit") } }) { inner ->
      LazyColumn(Modifier.fillMaxSize().padding(inner).statusBarsPadding(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "home-title", contentType = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileAvatar(name = profileName, avatar = profileAvatar, size = 44.dp, onClick = onOpenProfile)
                    Column(Modifier.weight(1f)) {
                        SectionLabel(if (profileName.isNotBlank()) "Hi, ${profileName.trim()}" else "●  PebbleShift")
                        Text("Your habits", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
                    }
                    if (selected != today) TextButton(onClick = { selected = today }) { Text("Today") }
                }
                Text("Small steps, lasting change.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(key = "week-controls", contentType = "week-controls") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selected = selected.minusWeeks(1) }) { Icon(Icons.Default.ChevronLeft, "Previous week") }
                Text(weekStart.format(DateTimeFormatter.ofPattern("MMM d")) + " – " + weekStart.plusDays(6).format(DateTimeFormatter.ofPattern("MMM d, yyyy")), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = { selected = selected.plusWeeks(1) }) { Icon(Icons.Default.ChevronRight, "Next week") }
            }
        }
        item(key = "week-dates", contentType = "week-dates") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items((0..6).map { weekStart.plusDays(it.toLong()) }, key = { it.toEpochDay() }, contentType = { "date" }) { date ->
                val chosen = date == selected
                val dateColor by animateColorAsState(if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, label = "date selection")
                Surface(onClick = { selected = date }, shape = RoundedCornerShape(50), color = dateColor, contentColor = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.widthIn(min = 52.dp)) {
                    Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(date.format(DateTimeFormatter.ofPattern("EEE")), style = MaterialTheme.typography.labelSmall); Spacer(Modifier.height(4.dp)); Text("${date.dayOfMonth}", fontWeight = FontWeight.Bold); Text(if (date == today) "●" else " ", fontSize = 9.sp, color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) }
                }
            } }
        }
        item(key = "progress", contentType = "progress") { ProgressCard(completed, visible.size, best, selected, today) }
        item(key = "heading", contentType = "heading") { Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(selected.format(DateTimeFormatter.ofPattern("EEEE, MMM d")), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)); Text(if (selected.isAfter(today)) "Upcoming" else "$completed / ${visible.size}", color = MaterialTheme.colorScheme.primary) } }
        if (visible.isEmpty()) item(key = "empty", contentType = "empty") { EmptyState("A little room to grow", "No habits scheduled for this day. Tap + to build a new ritual.", "✦") }
        items(visible, key = { "habit-${it.id}" }, contentType = { "habit" }) { h ->
            val key = h.id to selected.toEpochDay(); val done = overrides[key] ?: (lookup[key] == 1)
            HabitCard(h, done, selected.isAfter(today), streaks[h.id]?.current ?: 0, onToggle = {
                if (!selected.isAfter(LocalDate.now())) {
                    overrides[key] = !done
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.setDone(h.id, key.second, !done)
                } else {
                    vm.refreshDate()
                }
            }, onEdit = { editing = h; sheet = true }, onHistory = { history = h }, onArchive = { vm.saveHabit(h.copy(archived = true)) }, onDelete = { delete = h })
        }
      }
    }
    if (sheet) HabitSheet(editing, onDismiss = { sheet = false }, onSave = { vm.saveHabit(it); sheet = false }, onDelete = { sheet = false; delete = it })
    history?.let { h ->
        AlertDialog(
            onDismissRequest = { history = null },
            title = { Text("${h.emoji} ${h.name}") },
            text = {
                Column {
                    if (h.cue.isNotBlank() || h.identity.isNotBlank() || h.note.isNotBlank()) {
                        val statement = buildString {
                            append("I will ")
                            append(h.name)
                            if (h.cue.isNotBlank()) append(", ${h.cue}")
                            if (h.identity.isNotBlank()) append(", so that I can become ${h.identity}")
                            append(".")
                        }
                        Text(statement, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (h.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("2-min rule: ${h.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    Text("Last 30 days", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(12.dp))
                    Heatmap(h, lookup, today)
                }
            },
            confirmButton = { TextButton(onClick = { history = null }) { Text("Done") } }
        )
    }
    delete?.let { h -> AlertDialog(onDismissRequest = { delete = null }, title = { Text("Delete habit?") }, text = { Text("${h.name} and its history will be permanently deleted.") }, confirmButton = { TextButton(onClick = { vm.deleteHabit(h); delete = null }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }) }
}
@Composable fun ProgressCard(completed: Int, total: Int, best: Int, selected: LocalDate, today: LocalDate = LocalDate.now()) {
    val progress = if (total == 0) 0f else completed.toFloat() / total
    val animatedProgress by animateFloatAsState(progress, label = "daily progress")
    AccentPanel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel(if (selected == today) "Today's rhythm" else "Daily rhythm")
                Spacer(Modifier.height(9.dp))
                Text(if (total > 0 && completed == total) "All done for now." else "Keep showing up.", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
                Spacer(Modifier.height(5.dp))
                Text("$completed of $total habits finished", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxSize(), strokeWidth = 7.dp, trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .10f))
                Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = .10f))
        Spacer(Modifier.height(13.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${total - completed} remaining", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("✦  Best streak  $best", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}
@Composable fun HabitCard(h: Habit, done: Boolean, future: Boolean, streak: Int, onToggle: () -> Unit, onEdit: () -> Unit, onHistory: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val color by animateColorAsState(if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, label = "habit capsule")
    PebblePill(color) {
        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 84.dp).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconToggleButton(checked = done, onCheckedChange = { onToggle() }, enabled = !future) {
                Icon(if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    if (done) "Mark ${h.name} incomplete" else "Mark ${h.name} complete",
                    tint = if (future) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .45f) else if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.background.copy(alpha = .72f), CircleShape), contentAlignment = Alignment.Center) { Text(h.emoji, fontSize = 23.sp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = if (done) MaterialTheme.colorScheme.onSurface.copy(alpha = .70f) else MaterialTheme.colorScheme.onSurface, textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None)
                val intention = listOfNotNull(
                    h.cue.takeIf { it.isNotBlank() },
                    h.identity.takeIf { it.isNotBlank() }?.let { "Become $it" }
                ).joinToString(" · ")
                if (intention.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(intention, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(2.dp))
                Text((if (h.daysMask == 127) "Daily" else "Selected days") + " · $streak streak", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (future) "Upcoming" else if (done) "Finished" else "Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Box { IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Options for ${h.name}") }; DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                listOf("Edit habit", "Change icon", "Change frequency", "Set reminder", "View habit history", "Archive habit", "Delete habit").forEachIndexed { i, label -> DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; when (i) { in 0..3 -> onEdit(); 4 -> onHistory(); 5 -> onArchive(); else -> onDelete() } }) }
            } }
        }
    }
}
private data class HabitHint(val emoji: String, val label: String)
private val habitHints = listOf(
    HabitHint("📖", "read 10 pages"),
    HabitHint("💧", "drink a glass of water"),
    HabitHint("🧘", "meditate for 5 minutes"),
    HabitHint("🚶", "walk for 20 minutes"),
    HabitHint("📝", "write 3 sentences"),
    HabitHint("🤸", "stretch for 5 minutes"),
    HabitHint("🎯", "practice a skill for 15 min"),
    HabitHint("💰", "review daily spending")
)
private val cueHints = listOf(
    "at 7:00 AM in the kitchen",
    "after morning coffee at my desk",
    "at 12:30 PM outside",
    "after work in the living room",
    "at 9:30 PM on my bedside table",
    "before sleep in my bedroom",
    "right after brushing my teeth"
)
private val identityHints = listOf(
    "a lifelong reader",
    "a calm and mindful person",
    "an active and healthy person",
    "a consistent writer",
    "a focused learner",
    "financially intentional",
    "someone who keeps promises"
)
val emojiGroups = linkedMapOf("Fitness" to "💪 🏃 🚴 🏊 🏋️ 🧘 ⚽ 🥾 🤸 🎾", "Health" to "💧 🥗 🥦 🍎 💤 🦷 💊 🩺 🥑 ☀️", "Study" to "📚 📖 ✏️ 🧠 🎓 📝 🔬 🗣️ 📐 💡", "Work" to "💻 📅 📧 🎯 📌 📊 🗂️ ⏰ 🤝 🚀", "Mindfulness" to "🧘 🌱 🌿 🕯️ 🌸 🧘‍♀️ ☮️ 🫁 🙏 🌈", "Finance" to "💰 💵 🪙 🏦 💳 📈 🧾 🐖 💎 🛒", "Hobbies" to "🎨 🎸 🎵 📷 🧶 🎮 🍳 🌻 ✈️ 🐕")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun HabitSheet(existing: Habit?, onDismiss: () -> Unit, onSave: (Habit) -> Unit, onDelete: (Habit) -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var cue by remember { mutableStateOf(existing?.cue ?: "") }
    var identity by remember { mutableStateOf(existing?.identity ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var emoji by remember { mutableStateOf(existing?.emoji ?: "🌱") }
    var mask by remember { mutableIntStateOf(existing?.daysMask ?: 127) }
    var minutes by remember { mutableStateOf(existing?.reminderMinutes) }
    var pickEmoji by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hintEmojis = remember { habitHints.map { it.emoji }.toSet() + "🌱" }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionLabel(if (existing == null) "Atomic Habits" else "Refine habit")
                    Text(if (existing == null) "Build a habit" else "Edit habit", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Anchor a small action to a time, place, and who you want to become.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    onClick = { pickEmoji = !pickEmoji },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(emoji.ifBlank { "🌱" }, fontSize = 26.sp)
                        Text(if (pickEmoji) "Close" else "Icon", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (pickEmoji) {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(emoji, { emoji = it }, Modifier.fillMaxWidth(), label = { Text("Or enter any emoji") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                        Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            emojiGroups.forEach { (group, symbols) ->
                                Text(group, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow {
                                    symbols.split(" ").forEach { symbol ->
                                        TextButton(onClick = { emoji = symbol; pickEmoji = false }, contentPadding = PaddingValues(4.dp)) {
                                            Text(symbol, fontSize = 23.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Atomic Habits intention & identity statement preview.
            val primaryColor = MaterialTheme.colorScheme.primary
            val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
            val statement = buildAnnotatedString {
                append("I will ")
                val habitText = name.trim()
                if (habitText.isNotEmpty()) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = primaryColor)) { append(habitText) }
                } else {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = mutedColor)) { append("[habit]") }
                }
                append(", ")
                val cueText = cue.trim()
                if (cueText.isNotEmpty()) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = primaryColor)) { append(cueText) }
                } else {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = mutedColor)) { append("[time / location]") }
                }
                append(", so that I can become ")
                val identityText = identity.trim()
                if (identityText.isNotEmpty()) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = primaryColor)) { append(identityText) }
                } else {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = mutedColor)) { append("[type of person]") }
                }
                append(".")
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel("Your intention")
                    Text(statement, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            // 1. Habit action
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Habit — I will...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. read 10 pages") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        if (name.isNotEmpty()) IconButton(onClick = { name = "" }) { Icon(Icons.Default.Close, "Clear habit") }
                    }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(habitHints, key = { it.label }) { hint ->
                        val selected = name.trim().equals(hint.label, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) {
                                    name = ""
                                } else {
                                    name = hint.label
                                    if (emoji in hintEmojis) emoji = hint.emoji
                                }
                            },
                            label = { Text("${hint.emoji} ${hint.label}") }
                        )
                    }
                }
            }

            // 2. Time & Location cue
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. Time & location — When and where?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = cue,
                    onValueChange = { cue = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. at 7:00 AM in the kitchen") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        if (cue.isNotEmpty()) IconButton(onClick = { cue = "" }) { Icon(Icons.Default.Close, "Clear time or location") }
                    }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cueHints, key = { it }) { option ->
                        val selected = cue.trim().equals(option, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { cue = if (selected) "" else option },
                            label = { Text(option) }
                        )
                    }
                }
            }

            // 3. Identity goal
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3. Identity — So that I can become...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = identity,
                    onValueChange = { identity = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. a lifelong reader") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        if (identity.isNotEmpty()) IconButton(onClick = { identity = "" }) { Icon(Icons.Default.Close, "Clear identity") }
                    }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(identityHints, key = { it }) { option ->
                        val selected = identity.trim().equals(option, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { identity = if (selected) "" else option },
                            label = { Text(option) }
                        )
                    }
                }
            }

            // Optional two-minute starter / note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Two-minute version or note (optional)") },
                placeholder = { Text("e.g. Just read one page to get started") },
                shape = RoundedCornerShape(16.dp)
            )

            // Schedule & Reminder card
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Repeat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { mask = 127 }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("Daily") }
                            TextButton(onClick = { mask = 31 }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("Weekdays") }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, day ->
                            FilterChip(selected = mask and (1 shl i) != 0, onClick = { mask = mask xor (1 shl i) }, label = { Text(day) })
                        }
                    }
                    Text(
                        when (mask) { 0 -> "Select at least one day"; 127 -> "Every day"; 31 -> "Monday – Friday"; else -> "Selected days" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mask == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reminder", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            val m = minutes ?: 540
                            TimePickerDialog(context, { _, hour, min -> minutes = hour * 60 + min }, m / 60, m % 60, true).show()
                        }) {
                            Text(minutes?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "Add time")
                        }
                        if (minutes != null) TextButton(onClick = { minutes = null }) { Text("Clear") }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        (existing ?: Habit(name = "")).copy(
                            name = name.trim(),
                            cue = cue.trim(),
                            identity = identity.trim(),
                            note = note.trim(),
                            emoji = emoji.trim().ifBlank { "🌱" },
                            daysMask = mask,
                            reminderMinutes = minutes
                        )
                    )
                },
                enabled = name.isNotBlank() && mask != 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (existing == null) "Create habit" else "Save changes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            if (existing != null) {
                TextButton(onClick = { onDelete(existing) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Delete habit", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TasksScreen(vm: HabitViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "sound") soundEnabled = prefs.getBoolean("sound", true)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var soundReady by remember { mutableStateOf(false) }
    val soundPool = remember {
        SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build()
    }
    var soundId by remember { mutableIntStateOf(0) }
    DisposableEffect(soundPool) {
        soundPool.setOnLoadCompleteListener { _, _, status -> soundReady = status == 0 }
        soundId = soundPool.load(context, R.raw.task_complete, 1)
        onDispose { soundPool.setOnLoadCompleteListener(null); soundPool.release() }
    }
    var adding by remember { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(true) }
    var scrollToCompletedId by remember { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deleteTask: (Task) -> Unit = { task ->
        vm.deleteTask(task)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar("Task deleted", actionLabel = "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) vm.saveTask(task)
        }
    }
    val active = remember(tasks) { tasks.filterNot { it.completed } }
    val done = remember(tasks) { tasks.filter { it.completed } }
    LaunchedEffect(tasks, scrollToCompletedId, expanded) {
        val id = scrollToCompletedId
        if (id != null && expanded) {
            val index = done.indexOfFirst { it.id == id }
            if (index >= 0) {
                // Page heading, optional empty-state row, active rows, then the completed header.
                val itemIndex = 1 + (if (active.isEmpty()) 1 else 0) + active.size + 1 + index
                listState.animateScrollToItem(itemIndex)
                scrollToCompletedId = null
            } else if (tasks.none { it.id == id }) {
                scrollToCompletedId = null
            }
        }
    }
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "task-heading", contentType = "heading") { Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { ScreenHeading("Make space", "To-do list", "A clear mind starts here.") }; FilledTonalIconButton(onClick = { adding = true }) { Icon(Icons.Default.Add, "Add task") } } }
            if (active.isEmpty()) item(key = "empty", contentType = "heading") { EmptyState(if (done.isEmpty()) "A fresh start" else "All caught up", if (done.isEmpty()) "Add a task and give your ideas a place to land." else "Your finished tasks are just below.", "✓") }
            items(active, key = { "task-${it.id}" }, contentType = { "task" }) { task -> TaskRow(task, onDelete = { deleteTask(task) }) { checked -> if (checked) { expanded = true; scrollToCompletedId = task.id; if (soundReady && soundEnabled) soundPool.play(soundId, 0.65f, 0.65f, 1, 0, 1f) }; vm.saveTask(task.copy(completed = checked)) } }
            item(key = "completed-heading", contentType = "heading") { TextButton(onClick = { expanded = !expanded; scrollToCompletedId = null }) { Text("${if (expanded) "▾" else "▸"} Completed (${done.size})") } }
            if (expanded) items(done, key = { "task-${it.id}" }, contentType = { "task" }) { task -> TaskRow(task, onDelete = { deleteTask(task) }) { checked -> vm.saveTask(task.copy(completed = checked)) } }
        }
    }
    SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp))
    }
    if (adding) TaskSheet(onDismiss = { adding = false }, onSave = { vm.saveTask(it); adding = false })
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TaskRow(task: Task, onDelete: () -> Unit, onCheckedChange: (Boolean) -> Unit) {
    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { it != SwipeToDismissBoxValue.Settled })
    val currentOnDelete by rememberUpdatedState(onDelete)
    LaunchedEffect(task.id, dismiss.currentValue) {
        if (dismiss.currentValue != SwipeToDismissBoxValue.Settled) currentOnDelete()
    }
    val color by animateColorAsState(if (task.completed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, label = "task capsule")
    SwipeToDismissBox(state = dismiss, backgroundContent = {
        Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(50)).padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.onErrorContainer)
            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.onErrorContainer)
        }
    }) {
        PebblePill(color) {
            Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 76.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconToggleButton(checked = task.completed, onCheckedChange = onCheckedChange) {
                    Icon(if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        if (task.completed) "Mark ${task.title} incomplete" else "Mark ${task.title} complete",
                        tint = if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(Modifier.weight(1f).padding(start = 4.dp, end = 8.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None, color = if (task.completed) MaterialTheme.colorScheme.onSurface.copy(alpha = .70f) else MaterialTheme.colorScheme.onSurface)
                    if (task.completed) Text("Completed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    task.dueAt?.let { Text("Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, HH:mm")), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                if (task.reminderAt != null) Icon(Icons.Default.Notifications, "Reminder set", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}
private val taskHints = listOf(
    "Reply to important emails",
    "Review weekly goals",
    "Clean workspace for 10 min",
    "Plan tomorrow's top 3",
    "Pay monthly bills",
    "Pick up groceries"
)
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TaskSheet(onDismiss: () -> Unit, onSave: (Task) -> Unit) {
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf<Long?>(null) }
    var reminder by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(reminder) {
        now = System.currentTimeMillis()
        while (reminder != null && reminder!! > now) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    fun chooseDateTime(initial: Long?, set: (Long) -> Unit) {
        val z = Instant.ofEpochMilli(initial ?: System.currentTimeMillis()).atZone(ZoneId.systemDefault())
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, h, min ->
                set(LocalDateTime.of(y, m + 1, d, h, min).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            }, z.hour, z.minute, true).show()
        }, z.year, z.monthValue - 1, z.dayOfMonth).show()
    }
    fun format(v: Long?) = v?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm")) }
    fun tomorrowAt(hour: Int, minute: Int = 0): Long =
        LocalDate.now().plusDays(1).atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel("Make space")
                Text("New task", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Capture what needs doing, then optionally set a due time or reminder.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Task", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Finish project outline") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        if (title.isNotEmpty()) IconButton(onClick = { title = "" }) { Icon(Icons.Default.Close, "Clear task") }
                    }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(taskHints, key = { it }) { hint ->
                        val selected = title.trim().equals(hint, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { title = if (selected) "" else hint },
                            label = { Text(hint) }
                        )
                    }
                }
            }

            // Due date & time card
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Due date & time", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                format(due) ?: "Optional deadline",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (due != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (due != null) TextButton(onClick = { due = null }) { Text("Clear") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "due-1h") {
                            FilterChip(selected = false, onClick = { due = System.currentTimeMillis() + 3_600_000L }, label = { Text("In 1 hour") })
                        }
                        item(key = "due-3h") {
                            FilterChip(selected = false, onClick = { due = System.currentTimeMillis() + 10_800_000L }, label = { Text("In 3 hours") })
                        }
                        item(key = "due-tmw-am") {
                            FilterChip(selected = false, onClick = { due = tomorrowAt(9) }, label = { Text("Tomorrow 9 AM") })
                        }
                        item(key = "due-tmw-pm") {
                            FilterChip(selected = false, onClick = { due = tomorrowAt(18) }, label = { Text("Tomorrow 6 PM") })
                        }
                        item(key = "due-custom") {
                            FilterChip(selected = due != null, onClick = { chooseDateTime(due) { due = it } }, label = { Text("Custom") })
                        }
                    }
                }
            }

            // Reminder card
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Reminder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                format(reminder) ?: "No reminder set",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (reminder != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (reminder != null) TextButton(onClick = { reminder = null }) { Text("Clear") }
                    }
                    val duePresets = remember(due, now) {
                        if (due == null) emptyList()
                        else listOf(
                            "At due time" to due!!,
                            "15 min before" to (due!! - 900_000L),
                            "1 hour before" to (due!! - 3_600_000L)
                        ).filter { it.second > now }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(duePresets, key = { "rel-${it.first}" }) { (label, target) ->
                            FilterChip(
                                selected = reminder == target,
                                onClick = { reminder = target; now = System.currentTimeMillis() },
                                label = { Text(label) }
                            )
                        }
                        item(key = "rem-30m") {
                            FilterChip(selected = false, onClick = { reminder = System.currentTimeMillis() + 1_800_000L; now = System.currentTimeMillis() }, label = { Text("In 30 min") })
                        }
                        item(key = "rem-2h") {
                            FilterChip(selected = false, onClick = { reminder = System.currentTimeMillis() + 7_200_000L; now = System.currentTimeMillis() }, label = { Text("In 2 hours") })
                        }
                        item(key = "rem-tmw-am") {
                            FilterChip(selected = false, onClick = { reminder = tomorrowAt(9); now = System.currentTimeMillis() }, label = { Text("Tomorrow 9 AM") })
                        }
                        item(key = "rem-custom") {
                            FilterChip(selected = reminder != null && duePresets.none { it.second == reminder }, onClick = { chooseDateTime(reminder) { reminder = it; now = System.currentTimeMillis() } }, label = { Text("Custom") })
                        }
                    }
                    if (reminder != null && reminder!! <= now) {
                        Text("Choose a future reminder time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Button(
                onClick = {
                    val current = System.currentTimeMillis()
                    if (reminder == null || reminder!! > current) {
                        onSave(Task(title = title.trim(), dueAt = due, reminderAt = reminder))
                    } else {
                        now = current
                    }
                },
                enabled = title.isNotBlank() && (reminder == null || reminder!! > now),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Add task", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
@Composable fun StatsScreen(vm: HabitViewModel) {
    val habits by vm.habits.collectAsStateWithLifecycle(); val entries by vm.entries.collectAsStateWithLifecycle(); val stats by vm.stats.collectAsStateWithLifecycle()
    var monthly by rememberSaveable { mutableStateOf(false) }; val today by vm.today.collectAsStateWithLifecycle()
    val active = remember(habits) { habits.filterNot { it.archived } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item(key = "title", contentType = "title") { ScreenHeading("The big picture", "Your progress", "The small things add up.") }
        if (active.isEmpty()) item(key = "empty", contentType = "empty") { EmptyState("Your story starts here", "Add a habit to see completion trends and streaks.", "✦") }
        else {
            item(key = "overview", contentType = "overview") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatCard("Completions", "${stats.completed}", Modifier.weight(1f)); StatCard("Completion rate", "${stats.percent}%", Modifier.weight(1f)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatCard("Current streak", "${stats.current}", Modifier.weight(1f)); StatCard("Best streak", "${stats.best}", Modifier.weight(1f)) }
                Text("Streaks show the highest for any active habit, in scheduled occurrences. Rates include scheduled days through today.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (stats.neverMissTwice) "✦ Never miss twice: on track" else "✦ Two scheduled days missed — a fresh start is one check away", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            } }
            item(key = "chart", contentType = "chart") { Card(shape = RoundedCornerShape(24.dp)) { Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Completion trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !monthly, onClick = { monthly = false }, label = { Text("7 days") })
                    FilterChip(selected = monthly, onClick = { monthly = true }, label = { Text("30 days") })
                }
                Text(if (monthly) "Six consecutive 5-day periods" else "Last 7 days · oldest to newest", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val values = if (monthly) stats.monthly else stats.weekly
                BarChart(values)
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) { values.forEach { value -> Text("${(value * 100).roundToInt()}%", Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, maxLines = 1) } }
                Text("Periods with no scheduled habits are shown as 0%.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } } }
            item(key = "breakdown", contentType = "heading") { Text("By habit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(active, key = { "stat-${it.id}" }, contentType = { "breakdown" }) { h -> val data = stats.perHabit[h.id] ?: (0 to 0); Card(shape = RoundedCornerShape(24.dp)) { Column(Modifier.fillMaxWidth().padding(16.dp)) { Text("${h.emoji}  ${h.name}", style = MaterialTheme.typography.titleMedium); Text("${data.second}% completion · ${data.first} completions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(12.dp)); Text("Last 30 days", style = MaterialTheme.typography.labelMedium); Spacer(Modifier.height(6.dp)); Heatmap(h, lookup, today) } } }
        }
    }
}
@Composable fun StatCard(label: String, value: String, modifier: Modifier = Modifier) { Card(modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) { Column(Modifier.padding(18.dp)) { Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .6.sp); Spacer(Modifier.height(10.dp)); Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) } } }
@Composable fun BarChart(values: List<Float>) { val color = MaterialTheme.colorScheme.primary; val track = MaterialTheme.colorScheme.surfaceVariant; Canvas(Modifier.fillMaxWidth().height(140.dp).padding(top = 12.dp)) { if (values.isNotEmpty()) { val slot = size.width / values.size; val w = slot * .55f; values.forEachIndexed { i, v -> val x = i * slot + (slot-w)/2; drawRoundRect(track, topLeft = androidx.compose.ui.geometry.Offset(x, 0f), size = androidx.compose.ui.geometry.Size(w, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)); val h = size.height * v.coerceIn(0f, 1f); if (h > 0) drawRoundRect(color, topLeft = androidx.compose.ui.geometry.Offset(x, size.height-h), size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)) } } } }
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Heatmap(habit: Habit, lookup: Map<Pair<Long, Long>, Int>, today: LocalDate) { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { (0..4).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { (0..6).forEach { col -> val i = row * 7 + col; if (i < 30) { val day = today.minusDays((29-i).toLong()); val status = lookup[habit.id to day.toEpochDay()] ?: 0; val color = when { status == 1 -> Color(0xff52a86a); status == 2 -> Color(0xffce8585); !scheduled(habit, day) -> MaterialTheme.colorScheme.surface; else -> MaterialTheme.colorScheme.surfaceVariant }; Box(Modifier.size(24.dp).background(color, RoundedCornerShape(4.dp))) } } } }; Text("Green = done  ·  Red = failed  ·  Gray = no entry", style = MaterialTheme.typography.labelSmall) } }
