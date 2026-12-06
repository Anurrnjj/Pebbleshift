package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import com.example.habitflow.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import java.time.temporal.ChronoUnit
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
    var showHabitCreator by remember { mutableStateOf(false) }
    var habitSessionId by remember { mutableIntStateOf(0) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showTaskCreator by remember { mutableStateOf(false) }
    var taskSessionId by remember { mutableIntStateOf(0) }
    var deleteHabitFromCreator by remember { mutableStateOf<Habit?>(null) }
    BackHandler(enabled = showProfile) { showProfile = false }
    Box(Modifier.fillMaxSize()) {
        Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = { NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            listOf("Habits", "To-Do", "Progress", "Mindset").forEachIndexed { i, label ->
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
        } }) { padding -> Box(Modifier.padding(padding).fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) { when (tab) { 0 -> HabitsScreen(vm, onOpenProfile = { showProfile = true }, onOpenHabitCreator = { editingHabit = it; habitSessionId++; showHabitCreator = true }); 1 -> TasksScreen(vm, onOpenTaskCreator = { taskSessionId++; showTaskCreator = true }); 2 -> StatsScreen(vm, onOpenProfile = { showProfile = true }); else -> MindsetScreen() } } }
        AnimatedVisibility(
            visible = showProfile,
            enter = fadeIn() + slideInVertically { it / 12 },
            exit = fadeOut() + slideOutVertically { it / 12 }
        ) {
            ProfileScreen(vm, onBack = { showProfile = false })
        }
        AnimatedVisibility(
            visible = showHabitCreator,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 }
        ) {
            key(habitSessionId) {
                HabitCreatorScreen(
                    existing = editingHabit,
                    onDismiss = { showHabitCreator = false },
                    onSave = { vm.saveHabit(it); showHabitCreator = false },
                    onDelete = { showHabitCreator = false; deleteHabitFromCreator = it }
                )
            }
        }
        AnimatedVisibility(
            visible = showTaskCreator,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 }
        ) {
            key(taskSessionId) {
                TaskCreatorScreen(
                    onDismiss = { showTaskCreator = false },
                    onSave = { vm.saveTask(it); showTaskCreator = false }
                )
            }
        }
    }
    deleteHabitFromCreator?.let { h ->
        AlertDialog(
            onDismissRequest = { deleteHabitFromCreator = null },
            title = { Text("Delete habit?") },
            text = { Text("${h.name} and its history will be permanently deleted.") },
            confirmButton = { TextButton(onClick = { vm.deleteHabit(h); deleteHabitFromCreator = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteHabitFromCreator = null }) { Text("Cancel") } }
        )
    }
}
@Composable fun HabitsScreen(vm: HabitViewModel, onOpenProfile: () -> Unit = {}, onOpenHabitCreator: (Habit?) -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var profileName by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var profileAvatar by remember { mutableStateOf(prefs.getString("avatar", "") ?: "") }
    var hapticsEnabled by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var compactMode by remember { mutableStateOf(prefs.getBoolean("compact_mode", false)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "name" -> profileName = prefs.getString("name", "") ?: ""
                "avatar" -> profileAvatar = prefs.getString("avatar", "") ?: ""
                "haptics" -> hapticsEnabled = prefs.getBoolean("haptics", true)
                "compact_mode" -> compactMode = prefs.getBoolean("compact_mode", false)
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
    var history by remember { mutableStateOf<Habit?>(null) }; var delete by remember { mutableStateOf<Habit?>(null) }
    var pickHomeDate by remember { mutableStateOf(false) }; var showViewHelp by remember { mutableStateOf(false) }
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
    val days = remember(today, selected) {
        val start = minOf(today.minusDays(30), selected.minusDays(7))
        val end = maxOf(today.plusDays(14), selected.plusDays(7))
        val count = ChronoUnit.DAYS.between(start, end).toInt()
        (0..count).map { start.plusDays(it.toLong()) }
    }
    val dayListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (days.indexOf(selected) - 2).coerceAtLeast(0)
    )
    LaunchedEffect(selected, days) {
        val idx = days.indexOf(selected)
        if (idx >= 0) dayListState.animateScrollToItem((idx - 2).coerceAtLeast(0))
    }
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), containerColor = MaterialTheme.colorScheme.background, floatingActionButton = { FloatingActionButton(onClick = { onOpenHabitCreator(null) }, shape = RoundedCornerShape(20.dp), containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) { Icon(Icons.Default.Add, "Add habit") } }) { inner ->
      LazyColumn(Modifier.fillMaxSize().padding(inner).statusBarsPadding(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "home-title", contentType = "title") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileAvatar(name = profileName, avatar = profileAvatar, size = 44.dp, onClick = onOpenProfile)
                Column(Modifier.weight(1f)) {
                    SectionLabel(if (profileName.isNotBlank()) "Hi, ${profileName.trim()}" else "●  PebbleShift")
                    Text("Your habits", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
                }
                if (selected != today) TextButton(onClick = { selected = today }) { Text("Today") }
                IconButton(onClick = { pickHomeDate = true }) {
                    Icon(Icons.Default.Event, contentDescription = "Pick date", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item(key = "week-dates", contentType = "week-dates") {
            LazyRow(state = dayListState, horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(days, key = { it.toEpochDay() }, contentType = { "date" }) { date ->
                val chosen = date == selected
                val dateColor by animateColorAsState(if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, label = "date selection")
                Surface(onClick = { selected = date }, shape = RoundedCornerShape(50), color = dateColor, contentColor = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.widthIn(min = 52.dp)) {
                    Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(date.format(DateTimeFormatter.ofPattern("EEE")), style = MaterialTheme.typography.labelSmall); Spacer(Modifier.height(4.dp)); Text("${date.dayOfMonth}", fontWeight = FontWeight.Bold); Text(if (date == today) "●" else " ", fontSize = 9.sp, color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) }
                }
            } }
        }
        item(key = "progress", contentType = "progress") { ProgressCard(completed, visible.size, best, selected, today) }
        item(key = "view-toggle", contentType = "toggle") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Surface(
                    onClick = { showViewHelp = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.QuestionMark, contentDescription = "How habit cards work", modifier = Modifier.size(16.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Compact View", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Switch(
                        checked = compactMode,
                        onCheckedChange = {
                            compactMode = it
                            prefs.edit().putBoolean("compact_mode", it).apply()
                        }
                    )
                }
            }
        }
        if (visible.isEmpty()) item(key = "empty", contentType = "empty") { EmptyState("A little room to grow", "No habits scheduled for this day. Tap + to build a new ritual.", "✦") }
        items(visible, key = { "habit-${it.id}" }, contentType = { "habit" }) { h ->
            val key = h.id to selected.toEpochDay(); val done = overrides[key] ?: (lookup[key] == 1)
            HabitCard(h, selected.toEpochDay(), done, selected.isAfter(today), streaks[h.id]?.current ?: 0, compact = compactMode, onToggle = {
                if (!selected.isAfter(LocalDate.now())) {
                    overrides[key] = !done
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.setDone(h.id, key.second, !done)
                } else {
                    vm.refreshDate()
                }
            }, onEdit = { onOpenHabitCreator(h) }, onHistory = { history = h }, onArchive = { vm.saveHabit(h.copy(archived = true)) }, onDelete = { delete = h })
        }
      }
    }
    if (pickHomeDate) PebbleDatePickerDialog(initialDate = selected, onDismiss = { pickHomeDate = false }, onConfirm = { selected = it; pickHomeDate = false })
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
    if (showViewHelp) {
        AlertDialog(
            onDismissRequest = { showViewHelp = false },
            title = { Text("Habit cards") },
            text = { Text("Tap anywhere on a habit card to mark it done or undo it. Expanded cards remind you of who you want to become, while Compact View fits more habits on screen.") },
            confirmButton = { TextButton(onClick = { showViewHelp = false }) { Text("Got it") } }
        )
    }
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
private val WarmDoneGradient = Brush.linearGradient(listOf(Color(0xFFFF8C3B), Color(0xFFFF4D1A)))
private val WarmPendingBadgeGradient = Brush.linearGradient(listOf(Color(0xFFF6B54C), Color(0xFFEDA031)))

@Composable fun HabitCard(
    h: Habit,
    dayKey: Long,
    done: Boolean,
    future: Boolean,
    streak: Int,
    compact: Boolean = false,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val pulse = remember { Animatable(1f) }
    var wasDone by remember(h.id, dayKey) { mutableStateOf(done) }
    LaunchedEffect(dayKey, done) {
        if (done != wasDone) {
            wasDone = done
            pulse.snapTo(1f)
            pulse.animateTo(0.965f, tween(75))
            pulse.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    val iconScale by animateFloatAsState(
        targetValue = if (done) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "habit check scale"
    )
    val identityText = h.identity.ifBlank { h.cue.ifBlank { "A better me" } }

    if (compact) {
        val cardShape = RoundedCornerShape(26.dp)
        Surface(
            onClick = onToggle,
            enabled = !future,
            shape = cardShape,
            color = Color.Transparent,
            border = if (done) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
            shadowElevation = if (done) 2.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (done) Modifier.background(WarmDoneGradient, cardShape)
                        else Modifier.background(MaterialTheme.colorScheme.surface, cardShape)
                    )
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 76.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                if (done) Modifier.background(Color.White)
                                else Modifier.background(WarmPendingBadgeGradient)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = "Streak",
                                tint = Color(0xFF241B1B),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "$streak",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF241B1B)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${h.emoji} ${h.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (done) Color.White else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Become $identityText",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (done) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                            .clip(CircleShape)
                            .background(if (done) Color.White else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (done) Icons.AutoMirrored.Filled.Undo else Icons.Default.Add,
                            contentDescription = if (done) "Undo ${h.name}" else "Complete ${h.name}",
                            tint = when {
                                future -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                done -> Color(0xFF241B1B)
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box {
                        Surface(
                            onClick = { menu = true },
                            shape = CircleShape,
                            color = if (done) Color.White else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.MoreVert, "Options for ${h.name}", tint = if (done) Color(0xFF241B1B) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            listOf("Edit habit", "View habit history", "Archive habit", "Delete habit").forEachIndexed { i, label ->
                                DropdownMenuItem(text = { Text(label) }, onClick = {
                                    menu = false
                                    when (i) { 0 -> onEdit(); 1 -> onHistory(); 2 -> onArchive(); else -> onDelete() }
                                })
                            }
                        }
                    }
                }
            }
        }
    } else {
        val cardShape = RoundedCornerShape(44.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
        ) {
            Surface(
                onClick = onToggle,
                enabled = !future,
                shape = cardShape,
                color = Color.Transparent,
                border = if (done) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                shadowElevation = if (done) 3.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (done) Modifier.background(WarmDoneGradient, cardShape)
                            else Modifier.background(MaterialTheme.colorScheme.surface, cardShape)
                        )
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 200.dp)
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box {
                            Surface(
                                onClick = { menu = true },
                                shape = RoundedCornerShape(50),
                                color = if (done) Color.White else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.MoreHoriz, "Options for ${h.name}", tint = if (done) Color(0xFF241B1B) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                listOf("Edit habit", "View habit history", "Archive habit", "Delete habit").forEachIndexed { i, label ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        menu = false
                                        when (i) { 0 -> onEdit(); 1 -> onHistory(); 2 -> onArchive(); else -> onDelete() }
                                    })
                                }
                            }
                        }

                        Text(
                            "${h.emoji}  ${h.name}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = if (done) Color.White else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "I want to become",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                identityText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                color = if (done) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (h.cue.isNotBlank() && h.identity.isNotBlank()) {
                            Text(
                                h.cue,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = if (done) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (done) Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (done) Icons.AutoMirrored.Filled.Undo else if (future) Icons.Default.Schedule else Icons.Default.Check,
                                    contentDescription = if (done) "Undo ${h.name}" else "Complete ${h.name}",
                                    tint = if (done) Color(0xFF241B1B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (streak > 0 || done) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 10.dp)
                ) {
                    Column(
                        Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = "Streak", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(14.dp))
                        Text("$streak", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
val emojiGroups = linkedMapOf("Fitness" to "💪 🏃 🚴 🏊 🏋️ 🧘 ⚽ 🥾 🤸 🎾", "Health" to "💧 🥗 🥦 🍎 💤 🦷 💊 🩺 🥑 ☀️", "Study" to "📚 📖 ✏️ 🧠 🎓 📝 🔬 🗣️ 📐 💡", "Work" to "💻 📅 📧 🎯 📌 📊 🗂️ ⏰ 🤝 🚀", "Mindfulness" to "🧘 🌱 🌿 🕯️ 🌸 🧘‍♀️ ☮️ 🫁 🙏 🌈", "Finance" to "💰 💵 🪙 🏦 💳 📈 🧾 🐖 💎 🛒", "Hobbies" to "🎨 🎸 🎵 📷 🧶 🎮 🍳 🌻 ✈️ 🐕")
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TasksScreen(vm: HabitViewModel, onOpenTaskCreator: () -> Unit = {}) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var compactMode by remember { mutableStateOf(prefs.getBoolean("compact_mode", false)) }
    var identityMotto by remember { mutableStateOf(prefs.getString("bio", "") ?: "") }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "sound" -> soundEnabled = prefs.getBoolean("sound", true)
                "compact_mode" -> compactMode = prefs.getBoolean("compact_mode", false)
                "bio" -> identityMotto = prefs.getString("bio", "") ?: ""
            }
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
            item(key = "task-heading", contentType = "heading") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { ScreenHeading("Make space", "To-do list", if (identityMotto.isNotBlank()) "Becoming: $identityMotto" else "Every action is a vote for who you become.") }
                        FilledTonalIconButton(onClick = onOpenTaskCreator) { Icon(Icons.Default.Add, "Add task") }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                        Text("Compact View", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Switch(checked = compactMode, onCheckedChange = { compactMode = it; prefs.edit().putBoolean("compact_mode", it).apply() })
                    }
                }
            }
            if (active.isEmpty()) item(key = "empty", contentType = "heading") { EmptyState(if (done.isEmpty()) "A fresh start" else "All caught up", if (done.isEmpty()) "Add a task and give your ideas a place to land." else "Your finished tasks are just below.", "✓") }
            items(active, key = { "task-${it.id}" }, contentType = { "task" }) { task -> TaskRow(task, compact = compactMode, identityMotto = identityMotto, onDelete = { deleteTask(task) }) { checked -> if (checked) { expanded = true; scrollToCompletedId = task.id; if (soundReady && soundEnabled) soundPool.play(soundId, 0.65f, 0.65f, 1, 0, 1f) }; vm.saveTask(task.copy(completed = checked)) } }
            item(key = "completed-heading", contentType = "heading") { TextButton(onClick = { expanded = !expanded; scrollToCompletedId = null }) { Text("${if (expanded) "▾" else "▸"} Completed (${done.size})") } }
            if (expanded) items(done, key = { "task-${it.id}" }, contentType = { "task" }) { task -> TaskRow(task, compact = compactMode, identityMotto = identityMotto, onDelete = { deleteTask(task) }) { checked -> vm.saveTask(task.copy(completed = checked)) } }
        }
    }
    SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp))
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TaskRow(task: Task, compact: Boolean = false, identityMotto: String = "", onDelete: () -> Unit, onCheckedChange: (Boolean) -> Unit) {
    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { it != SwipeToDismissBoxValue.Settled })
    val currentOnDelete by rememberUpdatedState(onDelete)
    LaunchedEffect(task.id, dismiss.currentValue) {
        if (dismiss.currentValue != SwipeToDismissBoxValue.Settled) currentOnDelete()
    }
    val pulse = remember { Animatable(1f) }
    var wasCompleted by remember(task.id) { mutableStateOf(task.completed) }
    LaunchedEffect(task.completed) {
        if (task.completed != wasCompleted) {
            wasCompleted = task.completed
            pulse.snapTo(1f)
            pulse.animateTo(0.965f, tween(75))
            pulse.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    val iconScale by animateFloatAsState(
        targetValue = if (task.completed) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "task check scale"
    )
    SwipeToDismissBox(state = dismiss, backgroundContent = {
        Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(26.dp)).padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.onErrorContainer)
            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.onErrorContainer)
        }
    }) {
        val cardShape = RoundedCornerShape(if (compact) 24.dp else 32.dp)
        Surface(
            onClick = { onCheckedChange(!task.completed) },
            shape = cardShape,
            color = Color.Transparent,
            border = if (task.completed) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
            shadowElevation = if (task.completed) 2.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (task.completed) Modifier.background(WarmDoneGradient, cardShape)
                        else Modifier.background(MaterialTheme.colorScheme.surface, cardShape)
                    )
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = if (compact) 68.dp else 84.dp)
                        .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                            .clip(CircleShape)
                            .background(if (task.completed) Color.White else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (task.completed) Icons.AutoMirrored.Filled.Undo else Icons.Default.Check,
                            contentDescription = if (task.completed) "Mark ${task.title} incomplete" else "Mark ${task.title} complete",
                            tint = if (task.completed) Color(0xFF241B1B) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (task.completed) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        if (!compact && identityMotto.isNotBlank()) {
                            Text(
                                "I want to become $identityMotto",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (task.completed) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary
                            )
                        }
                        task.dueAt?.let {
                            Text(
                                "Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, h:mm a")),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (task.completed) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (task.reminderAt != null) {
                        Icon(
                            Icons.Default.Notifications,
                            "Reminder set",
                            Modifier.size(18.dp),
                            tint = if (task.completed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PebbleDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val initialMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis ?: initialMillis
                onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
            }) { Text("Select") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = state)
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PebbleTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false
    )
    var useKeyboard by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Select time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { useKeyboard = !useKeyboard }) {
                    Icon(
                        if (useKeyboard) Icons.Default.Schedule else Icons.Default.Keyboard,
                        contentDescription = if (useKeyboard) "Switch to clock dial" else "Switch to keyboard input"
                    )
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                if (useKeyboard) TimeInput(state = state) else TimePicker(state = state)
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("Set time") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
@Composable fun StatsScreen(vm: HabitViewModel, onOpenProfile: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var profileName by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var profileAvatar by remember { mutableStateOf(prefs.getString("avatar", "") ?: "") }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "name" -> profileName = prefs.getString("name", "") ?: ""
                "avatar" -> profileAvatar = prefs.getString("avatar", "") ?: ""
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val habits by vm.habits.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val milestones by vm.achievements.collectAsStateWithLifecycle()
    val unlocked = milestones.count { it.unlocked }
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Progress, 1 = Milestones
    var monthly by rememberSaveable { mutableStateOf(false) }
    val today by vm.today.collectAsStateWithLifecycle()
    val active = remember(habits) { habits.filterNot { it.archived } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "title", contentType = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileAvatar(name = profileName, avatar = profileAvatar, size = 44.dp, onClick = onOpenProfile)
                Text("Habit progress", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
                Text(
                    "Great work! Every action you take is a vote for the type of person you wish to become.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "segmented-tab", contentType = "tabs") {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Progress", "Milestones").forEachIndexed { index, label ->
                        val selected = subTab == index
                        Surface(
                            onClick = { subTab = index },
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (subTab == 1) {
            item(key = "milestones-header", contentType = "heading") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Your milestones")
                        Text("Milestones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("$unlocked / ${milestones.size}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
            item(key = "milestones-note", contentType = "heading") {
                Text(
                    "Calculated from active habits and retained history. Milestones update as you edit, archive, or build streaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(milestones, key = { "milestone-${it.id}" }, contentType = { "milestone" }) { milestone ->
                MilestoneCard(milestone)
            }
        } else if (active.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EmptyState("Your story starts here", "Add a habit to see your votes, trends, and milestones.", "✦")
            }
        } else {
            item(key = "repetitions-hero", contentType = "hero") {
                val voteWord = if (stats.completed == 1) "vote" else "votes"
                val voteText = "${stats.completed} $voteWord"
                val dotColors = remember { listOf(Color(0xFFF6B54C), Color(0xFFFF6B2B), Color(0xFF9B6B9E), Color(0xFF52A86A)) }
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total repetitions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND)
                                        .setType("text/plain")
                                        .putExtra(Intent.EXTRA_TEXT, "I've cast $voteText towards becoming a better me on PebbleShift!")
                                    try { context.startActivity(Intent.createChooser(shareIntent, "Share progress")) } catch (_: Exception) {}
                                },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Share", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Default.Share, contentDescription = "Share progress", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Text("${stats.completed}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text(
                            buildAnnotatedString {
                                append("I've cast ")
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline, color = Color(0xFFE07A5F))) {
                                    append(voteText)
                                }
                                append(" towards becoming a better me.")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            lineHeight = 26.sp
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(WarmDoneGradient)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                "${stats.completed}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            active.forEachIndexed { idx, h ->
                                val count = stats.perHabit[h.id]?.first ?: 0
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(10.dp).background(dotColors[idx % dotColors.size], CircleShape))
                                        Spacer(Modifier.width(12.dp))
                                        Text("${h.emoji} ${h.name}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$count", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
@Composable fun MilestoneCard(milestone: Achievement) {
    val progress = milestone.progress.coerceIn(0, milestone.target)
    val container = if (milestone.unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (milestone.unlocked) "✦" else "○", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(milestone.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold); Text(milestone.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.width(8.dp)); Text(if (milestone.unlocked) "Earned" else "$progress/${milestone.target}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress = { progress.toFloat() / milestone.target }, modifier = Modifier.fillMaxWidth().height(5.dp), trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .12f))
            if (!milestone.unlocked && milestone.id == "week") Text("Requires at least 7 days of habit history.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable fun StatCard(label: String, value: String, modifier: Modifier = Modifier) { Card(modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) { Column(Modifier.padding(18.dp)) { Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .6.sp); Spacer(Modifier.height(10.dp)); Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) } } }
@Composable fun BarChart(values: List<Float>) { val color = MaterialTheme.colorScheme.primary; val track = MaterialTheme.colorScheme.surfaceVariant; Canvas(Modifier.fillMaxWidth().height(140.dp).padding(top = 12.dp)) { if (values.isNotEmpty()) { val slot = size.width / values.size; val w = slot * .55f; values.forEachIndexed { i, v -> val x = i * slot + (slot-w)/2; drawRoundRect(track, topLeft = androidx.compose.ui.geometry.Offset(x, 0f), size = androidx.compose.ui.geometry.Size(w, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)); val h = size.height * v.coerceIn(0f, 1f); if (h > 0) drawRoundRect(color, topLeft = androidx.compose.ui.geometry.Offset(x, size.height-h), size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)) } } } }
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Heatmap(habit: Habit, lookup: Map<Pair<Long, Long>, Int>, today: LocalDate) { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { (0..4).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { (0..6).forEach { col -> val i = row * 7 + col; if (i < 30) { val day = today.minusDays((29-i).toLong()); val status = lookup[habit.id to day.toEpochDay()] ?: 0; val color = when { status == 1 -> Color(0xff52a86a); status == 2 -> Color(0xffce8585); !scheduled(habit, day) -> MaterialTheme.colorScheme.surface; else -> MaterialTheme.colorScheme.surfaceVariant }; Box(Modifier.size(24.dp).background(color, RoundedCornerShape(4.dp))) } } } }; Text("Green = done  ·  Red = failed  ·  Gray = no entry", style = MaterialTheme.typography.labelSmall) } }
