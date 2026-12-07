package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habitflow.R
import com.example.habitflow.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@Composable
fun AppRoot(vm: HabitViewModel) {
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

    val palette = PebbleTheme.palette
    val screenCurveShape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)

    Box(Modifier.fillMaxSize().background(palette.dockBlack)) {
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(screenCurveShape)
                    .background(palette.screenGradient)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(palette.ambientGlow, Color.Transparent),
                                center = Offset(size.width * 0.20f, size.height * 0.06f),
                                radius = size.width * 0.90f
                            )
                        )
                    }
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                val stateHolder = rememberSaveableStateHolder()
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                            initialOffsetX = { width -> if (forward) width / 6 else -width / 6 }
                        ) + fadeIn(animationSpec = tween(220)))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    targetOffsetX = { width -> if (forward) -width / 6 else width / 6 }
                                ) + fadeOut(animationSpec = tween(160))
                            ) using SizeTransform(clip = false)
                    },
                    label = "root tab transition"
                ) { currentTab ->
                    stateHolder.SaveableStateProvider(currentTab) {
                        val openProfileSafe = { if (!showHabitCreator && !showTaskCreator) showProfile = true }
                        when (currentTab) {
                            0 -> HabitsScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe,
                                onOpenHabitCreator = {
                                    if (!showProfile && !showTaskCreator) {
                                        editingHabit = it
                                        habitSessionId++
                                        showHabitCreator = true
                                    }
                                }
                            )
                            1 -> TasksScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe,
                                onOpenTaskCreator = {
                                    if (!showProfile && !showHabitCreator) {
                                        taskSessionId++
                                        showTaskCreator = true
                                    }
                                }
                            )
                            2 -> StatsScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe
                            )
                            else -> MindsetScreen(onOpenProfile = openProfileSafe)
                        }
                    }
                }
            }

            CurvedBlackBottomBar(
                selectedTab = tab,
                onSelectTab = { tab = it }
            )
        }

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

@Composable
private fun CurvedBlackBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val palette = PebbleTheme.palette
    val items = listOf("Habits", "To-Do", "Progress", "Mindset")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.dockBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val tabWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedTab + (tabWidth - 44.dp) / 2,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "nav circle glide"
            )

            // Gliding crisp white indicator circle
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .offset(x = indicatorOffset)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(palette.pureWhite)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, label ->
                    val selected = selectedTab == index
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.06f else 0.96f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "nav icon scale"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) palette.obsidian else palette.pureWhite.copy(alpha = 0.68f),
                        animationSpec = tween(220),
                        label = "nav icon tint"
                    )
                    val icon = when (index) {
                        0 -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                        1 -> if (selected) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle
                        2 -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
                        else -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                    }
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) palette.pureWhite else palette.pureWhite.copy(alpha = 0.50f),
                        animationSpec = tween(220),
                        label = "nav label color"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectTab(index) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HabitsScreen(
    vm: HabitViewModel,
    onOpenProfile: () -> Unit = {},
    onOpenHabitCreator: (Habit?) -> Unit = {}
) {
    val palette = PebbleTheme.palette
    val profile = rememberProfileIdentity()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var hapticsEnabled by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var compactMode by remember { mutableStateOf(prefs.getBoolean("compact_mode", false)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "haptics" -> hapticsEnabled = prefs.getBoolean("haptics", true)
                "compact_mode" -> compactMode = prefs.getBoolean("compact_mode", false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val habits by vm.habits.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(today) }
    var trackedToday by rememberSaveable { mutableStateOf(today) }
    LaunchedEffect(today) {
        if (selected == trackedToday) selected = today
        trackedToday = today
    }
    var history by remember { mutableStateOf<Habit?>(null) }
    var delete by remember { mutableStateOf<Habit?>(null) }
    var pickHomeDate by remember { mutableStateOf(false) }
    var showViewHelp by remember { mutableStateOf(false) }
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

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "home-top-bar", contentType = "top-bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ProfileAvatar(
                        name = profile.name,
                        avatar = profile.avatar,
                        size = 46.dp,
                        glassStyle = true,
                        onClick = onOpenProfile
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = selected != today,
                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
                        ) {
                            LiquidGlassPill(
                                selected = false,
                                onClick = { selected = today }
                            ) {
                                Text(
                                    "Today",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.pureWhite
                                )
                            }
                        }
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Event,
                            contentDescription = "Pick date",
                            onClick = { pickHomeDate = true },
                            badgeDot = selected != today
                        )
                    }
                }
            }

            item(key = "home-greeting", contentType = "title") {
                val greetingName = profile.name.trim().ifEmpty { "Explorer" }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = palette.textSecondary, fontWeight = FontWeight.Normal)) {
                                append("Hey, ")
                            }
                            withStyle(SpanStyle(color = palette.textPrimary, fontWeight = FontWeight.Bold)) {
                                append(greetingName)
                            }
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        letterSpacing = (-0.6).sp
                    )
                    SectionLabel(
                        text = if (selected == today) "Your daily habits" else selected.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                        color = palette.textSecondary
                    )
                }
            }

            item(key = "week-dates", contentType = "week-dates") {
                LazyRow(state = dayListState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(days, key = { it.toEpochDay() }, contentType = { "date" }) { date ->
                        val chosen = date == selected
                        val bgColor by animateColorAsState(
                            targetValue = if (chosen) palette.obsidian else Color.Transparent,
                            animationSpec = tween(220),
                            label = "date pill background"
                        )
                        val pillScale by animateFloatAsState(
                            targetValue = if (chosen) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "date pill scale"
                        )
                        val pillShape = RoundedCornerShape(50)
                        Surface(
                            onClick = { selected = date },
                            shape = pillShape,
                            color = bgColor,
                            contentColor = palette.pureWhite,
                            border = BorderStroke(1.dp, if (chosen) palette.accentRimBorder else palette.glassSubtleBorder),
                            shadowElevation = if (chosen) 3.dp else 0.dp,
                            modifier = Modifier
                                .widthIn(min = 54.dp)
                                .graphicsLayer { scaleX = pillScale; scaleY = pillScale }
                        ) {
                            Column(
                                modifier = Modifier
                                    .then(if (chosen) Modifier else Modifier.background(palette.glassFill, pillShape))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    date.format(DateTimeFormatter.ofPattern("EEE")),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (chosen) palette.pureWhite.copy(alpha = 0.85f) else palette.textSecondary
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "${date.dayOfMonth}",
                                    fontWeight = FontWeight.Bold,
                                    color = palette.pureWhite
                                )
                                Text(
                                    if (date == today) "●" else " ",
                                    fontSize = 8.sp,
                                    color = if (chosen) palette.accentOrange else palette.accentAmber
                                )
                            }
                        }
                    }
                }
            }

            item(key = "progress", contentType = "progress") {
                ProgressCard(completed, visible.size, best, selected, today)
            }

            item(key = "view-toggle", contentType = "toggle") {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiquidGlassIconCircle(
                        icon = Icons.Default.QuestionMark,
                        contentDescription = "How habit cards work",
                        size = 34.dp,
                        iconSize = 16.dp,
                        onClick = { showViewHelp = true }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Compact View",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary
                        )
                        Switch(
                            checked = compactMode,
                            onCheckedChange = {
                                compactMode = it
                                prefs.edit().putBoolean("compact_mode", it).apply()
                            },
                            colors = pebbleSwitchColors()
                        )
                    }
                }
            }

            if (visible.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Box(Modifier.animateItem()) {
                        EmptyState(
                            "A little room to grow",
                            "No habits scheduled for this day. Tap + to build a new ritual.",
                            "✦"
                        )
                    }
                }
            }

            items(visible, key = { "habit-${it.id}" }, contentType = { "habit" }) { h ->
                val key = h.id to selected.toEpochDay()
                val done = overrides[key] ?: (lookup[key] == 1)
                HabitCard(
                    h = h,
                    dayKey = selected.toEpochDay(),
                    done = done,
                    future = selected.isAfter(today),
                    streak = streaks[h.id]?.current ?: 0,
                    compact = compactMode,
                    modifier = Modifier.animateItem(),
                    onToggle = {
                        if (!selected.isAfter(LocalDate.now())) {
                            overrides[key] = !done
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.setDone(h.id, key.second, !done)
                        } else {
                            vm.refreshDate()
                        }
                    },
                    onEdit = { onOpenHabitCreator(h) },
                    onHistory = { history = h },
                    onArchive = { vm.saveHabit(h.copy(archived = true)) },
                    onDelete = { delete = h }
                )
            }
        }

        Surface(
            onClick = { onOpenHabitCreator(null) },
            shape = CircleShape,
            color = palette.obsidian,
            contentColor = palette.pureWhite,
            border = BorderStroke(1.2.dp, palette.accentRimBorder),
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
                .size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, contentDescription = "Add habit", modifier = Modifier.size(26.dp))
            }
        }
    }

    if (pickHomeDate) {
        PebbleDatePickerDialog(
            initialDate = selected,
            onDismiss = { pickHomeDate = false },
            onConfirm = { selected = it; pickHomeDate = false }
        )
    }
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
                    Heatmap(h, lookup, today, onGlass = false)
                }
            },
            confirmButton = { TextButton(onClick = { history = null }) { Text("Done") } }
        )
    }
    delete?.let { h ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete habit?") },
            text = { Text("${h.name} and its history will be permanently deleted.") },
            confirmButton = { TextButton(onClick = { vm.deleteHabit(h); delete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }
        )
    }
    if (showViewHelp) {
        AlertDialog(
            onDismissRequest = { showViewHelp = false },
            title = { Text("Habit cards") },
            text = { Text("Tap anywhere on a habit card to mark it done or undo it. Expanded cards remind you of who you want to become, while Compact View fits more habits on screen.") },
            confirmButton = { TextButton(onClick = { showViewHelp = false }) { Text("Got it") } }
        )
    }
}

@Composable
fun ProgressCard(completed: Int, total: Int, best: Int, selected: LocalDate, today: LocalDate = LocalDate.now()) {
    val palette = PebbleTheme.palette
    val progress = if (total == 0) 0f else completed.toFloat() / total
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "daily progress"
    )
    val animatedCompleted by animateIntAsState(
        targetValue = completed,
        animationSpec = tween(260),
        label = "completed count"
    )
    val animatedBest by animateIntAsState(
        targetValue = best,
        animationSpec = tween(260),
        label = "best streak count"
    )
    StackedGlassDeck {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                SectionLabel(
                    text = if (selected == today) "Today's rhythm" else "Daily rhythm",
                    color = palette.accentAmber
                )
                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = total > 0 && completed == total,
                    transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(150))) },
                    label = "rhythm headline"
                ) { allDone ->
                    Text(
                        if (allDone) "All done for now." else "Keep showing up.",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = palette.textPrimary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "$animatedCompleted of $total habits finished",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 7.dp,
                    strokeCap = StrokeCap.Round,
                    color = palette.accentOrange,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
                Text(
                    "${(animatedProgress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${(total - animatedCompleted).coerceAtLeast(0)} remaining",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.obsidian,
                border = BorderStroke(1.dp, palette.accentRimBorder)
            ) {
                Text(
                    "✦  Best streak  $animatedBest",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.pureWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun HabitCard(
    h: Habit,
    dayKey: Long,
    done: Boolean,
    future: Boolean,
    streak: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PebbleTheme.palette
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
    val doneFraction by animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = tween(260),
        label = "habit done morph"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (done) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "habit check scale"
    )
    val actionBgColor by animateColorAsState(
        targetValue = if (done) palette.pureWhite else palette.obsidian,
        animationSpec = tween(240),
        label = "habit action bg"
    )
    val streakBadgeContentColor by animateColorAsState(
        targetValue = if (done) palette.obsidian else palette.pureWhite,
        animationSpec = tween(240),
        label = "compact streak content"
    )
    val cardAlpha = if (future && !done) 0.84f else 1f
    val identityText = h.identity.ifBlank { h.cue.ifBlank { "A better me" } }

    if (compact) {
        val cardShape = RoundedCornerShape(26.dp)
        Surface(
            onClick = onToggle,
            enabled = !future,
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, if (done) palette.accentRimBorder else palette.glassBorder),
            shadowElevation = if (done) 4.dp else 0.dp,
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value; alpha = cardAlpha }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(palette.glassSmokedFill, cardShape)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f * (1f - doneFraction)), Color.Transparent)), cardShape)
                    .background(palette.obsidian.copy(alpha = doneFraction), cardShape)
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
                            .background(palette.badgeGradient)
                            .background(palette.pureWhite.copy(alpha = doneFraction)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = "Streak",
                                tint = streakBadgeContentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "$streak",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = streakBadgeContentColor
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${h.emoji} ${h.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Become $identityText",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                            .clip(CircleShape)
                            .background(actionBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = done,
                            transitionSpec = {
                                (scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.6f) + fadeIn(tween(180)))
                                    .togetherWith(scaleOut(targetScale = 0.6f) + fadeOut(tween(120)))
                            },
                            label = "compact habit icon"
                        ) { isDone ->
                            Icon(
                                if (isDone) Icons.AutoMirrored.Filled.Undo else if (future) Icons.Default.Schedule else Icons.Default.Add,
                                contentDescription = if (isDone) "Undo ${h.name}" else "Complete ${h.name}",
                                tint = when {
                                    future -> palette.pureWhite.copy(alpha = 0.45f)
                                    isDone -> palette.obsidian
                                    else -> palette.pureWhite
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Box {
                        Surface(
                            onClick = { menu = true },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.glassSubtleBorder),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.MoreVert, "Options for ${h.name}", tint = palette.pureWhite, modifier = Modifier.size(18.dp))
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
        val cardShape = RoundedCornerShape(36.dp)
        Box(
            modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value; alpha = cardAlpha }
        ) {
            Surface(
                onClick = onToggle,
                enabled = !future,
                shape = cardShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, if (done) palette.accentRimBorder else palette.glassBorder),
                shadowElevation = if (done) 5.dp else 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(palette.glassSmokedFill, cardShape)
                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.11f * (1f - doneFraction)), Color.Transparent)), cardShape)
                        .background(palette.obsidian.copy(alpha = doneFraction), cardShape)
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
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.glassSubtleBorder),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.MoreHoriz, "Options for ${h.name}", tint = palette.pureWhite, modifier = Modifier.size(18.dp))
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
                            color = palette.textPrimary,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "I want to become",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                identityText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                color = palette.textPrimary
                            )
                        }

                        if (h.cue.isNotBlank() && h.identity.isNotBlank()) {
                            Text(
                                h.cue,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = palette.textSecondary
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = actionBgColor,
                            border = if (done) null else BorderStroke(1.dp, palette.accentRimBorder),
                            modifier = Modifier
                                .size(40.dp)
                                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = done,
                                    transitionSpec = {
                                        (scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.6f) + fadeIn(tween(180)))
                                            .togetherWith(scaleOut(targetScale = 0.6f) + fadeOut(tween(120)))
                                    },
                                    label = "expanded habit icon"
                                ) { isDone ->
                                    Icon(
                                        if (isDone) Icons.AutoMirrored.Filled.Undo else if (future) Icons.Default.Schedule else Icons.Default.Check,
                                        contentDescription = if (isDone) "Undo ${h.name}" else "Complete ${h.name}",
                                        tint = when {
                                            future -> palette.pureWhite.copy(alpha = 0.45f)
                                            isDone -> palette.obsidian
                                            else -> palette.pureWhite
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = streak > 0 || done,
                enter = scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.7f) + fadeIn(tween(180)),
                exit = scaleOut(targetScale = 0.7f) + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.pureWhite,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = "Streak", tint = palette.obsidian, modifier = Modifier.size(14.dp))
                        Text("$streak", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.obsidian)
                    }
                }
            }
        }
    }
}

val emojiGroups = linkedMapOf(
    "Fitness" to "💪 🏃 🚴 🏊 🏋️ 🧘 ⚽ 🥾 🤸 🎾",
    "Health" to "💧 🥗 🥦 🍎 💤 🦷 💊 🩺 🥑 ☀️",
    "Study" to "📚 📖 ✏️ 🧠 🎓 📝 🔬 🗣️ 📐 💡",
    "Work" to "💻 📅 📧 🎯 📌 📊 🗂️ ⏰ 🤝 🚀",
    "Mindfulness" to "🧘 🌱 🌿 🕯️ 🌸 🧘‍♀️ ☮️ 🫁 🙏 🌈",
    "Finance" to "💰 💵 🪙 🏦 💳 📈 🧾 🐖 💎 🛒",
    "Hobbies" to "🎨 🎸 🎵 📷 🧶 🎮 🍳 🌻 ✈️ 🐕"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    vm: HabitViewModel,
    onOpenProfile: () -> Unit = {},
    onOpenTaskCreator: () -> Unit = {}
) {
    val palette = PebbleTheme.palette
    val profile = rememberProfileIdentity()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var compactMode by remember { mutableStateOf(prefs.getBoolean("compact_mode", false)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "sound" -> soundEnabled = prefs.getBoolean("sound", true)
                "compact_mode" -> compactMode = prefs.getBoolean("compact_mode", false)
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
                val itemIndex = 1 + (if (active.isEmpty()) 1 else 0) + active.size + 1 + index
                listState.animateScrollToItem(itemIndex)
                scrollToCompletedId = null
            } else if (tasks.none { it.id == id }) {
                scrollToCompletedId = null
            }
        }
    }
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "task-heading", contentType = "heading") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            ScreenHeading(
                                "Make space",
                                "To-do list",
                                if (profile.bio.isNotBlank()) "Becoming: ${profile.bio}" else "Every action is a vote for who you become."
                            )
                        }
                        ProfileAvatar(
                            name = profile.name,
                            avatar = profile.avatar,
                            size = 44.dp,
                            glassStyle = true,
                            onClick = onOpenProfile
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Add,
                            contentDescription = "Add task",
                            onClick = onOpenTaskCreator,
                            solidBlack = true,
                            size = 46.dp,
                            iconSize = 22.dp
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LiquidGlassPill(selected = false, onClick = { expanded = !expanded }) {
                            Text(
                                "${active.size} open · ${done.size} done",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.pureWhite
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Compact View", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                            Switch(
                                checked = compactMode,
                                onCheckedChange = { compactMode = it; prefs.edit().putBoolean("compact_mode", it).apply() },
                                colors = pebbleSwitchColors()
                            )
                        }
                    }
                }
            }

            if (active.isEmpty()) {
                item(key = "empty", contentType = "heading") {
                    Box(Modifier.animateItem()) {
                        EmptyState(
                            if (done.isEmpty()) "A fresh start" else "All caught up",
                            if (done.isEmpty()) "Add a task and give your ideas a place to land." else "Your finished tasks are just below.",
                            "✓"
                        )
                    }
                }
            }

            items(active, key = { "task-${it.id}" }, contentType = { "task" }) { task ->
                TaskRow(
                    task = task,
                    compact = compactMode,
                    identityMotto = profile.bio,
                    modifier = Modifier.animateItem(),
                    onDelete = { deleteTask(task) }
                ) { checked ->
                    if (checked) {
                        expanded = true
                        scrollToCompletedId = task.id
                        if (soundReady && soundEnabled) soundPool.play(soundId, 0.65f, 0.65f, 1, 0, 1f)
                    }
                    vm.saveTask(task.copy(completed = checked))
                }
            }

            item(key = "completed-heading", contentType = "heading") {
                val arrowRotation by animateFloatAsState(
                    targetValue = if (expanded) 0f else -90f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "completed arrow rotation"
                )
                LiquidGlassPill(
                    selected = expanded && done.isNotEmpty(),
                    onClick = { expanded = !expanded; scrollToCompletedId = null },
                    modifier = Modifier.animateItem()
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.pureWhite,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = arrowRotation }
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Completed (${done.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.pureWhite
                    )
                }
            }

            if (expanded) {
                items(done, key = { "task-${it.id}" }, contentType = { "task" }) { task ->
                    TaskRow(
                        task = task,
                        compact = compactMode,
                        identityMotto = profile.bio,
                        modifier = Modifier.animateItem(),
                        onDelete = { deleteTask(task) }
                    ) { checked ->
                        vm.saveTask(task.copy(completed = checked))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(50),
                containerColor = palette.obsidian,
                contentColor = palette.pureWhite,
                actionColor = palette.accentOrange
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskRow(
    task: Task,
    compact: Boolean = false,
    identityMotto: String = "",
    modifier: Modifier = Modifier,
    onDelete: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = PebbleTheme.palette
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
    val doneFraction by animateFloatAsState(
        targetValue = if (task.completed) 1f else 0f,
        animationSpec = tween(260),
        label = "task done morph"
    )
    val circleColor by animateColorAsState(
        targetValue = if (task.completed) palette.pureWhite else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(240),
        label = "task circle color"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (task.completed) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "task check scale"
    )
    val cardShape = RoundedCornerShape(if (compact) 24.dp else 30.dp)
    SwipeToDismissBox(
        state = dismiss,
        modifier = modifier,
        backgroundContent = {
            Row(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF6B1016).copy(alpha = 0.88f), cardShape)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Delete, "Delete", tint = palette.pureWhite)
                Icon(Icons.Default.Delete, null, tint = palette.pureWhite)
            }
        }
    ) {
        Surface(
            onClick = { onCheckedChange(!task.completed) },
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, if (task.completed) palette.accentRimBorder else palette.glassBorder),
            shadowElevation = if (task.completed) 4.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(palette.glassSmokedFill, cardShape)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f * (1f - doneFraction)), Color.Transparent)), cardShape)
                    .background(palette.obsidian.copy(alpha = doneFraction), cardShape)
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
                            .background(circleColor),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = task.completed,
                            transitionSpec = {
                                (scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.6f) + fadeIn(tween(180)))
                                    .togetherWith(scaleOut(targetScale = 0.6f) + fadeOut(tween(120)))
                            },
                            label = "task check icon"
                        ) { completed ->
                            Icon(
                                if (completed) Icons.AutoMirrored.Filled.Undo else Icons.Default.Check,
                                contentDescription = if (completed) "Mark ${task.title} incomplete" else "Mark ${task.title} complete",
                                tint = if (completed) palette.obsidian else palette.pureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                            color = palette.textPrimary
                        )
                        if (!compact && identityMotto.isNotBlank()) {
                            Text(
                                "I want to become $identityMotto",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentAmber.copy(alpha = 0.92f)
                            )
                        }
                        task.dueAt?.let {
                            Text(
                                "Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, h:mm a")),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    if (task.reminderAt != null) {
                        Icon(
                            Icons.Default.Notifications,
                            "Reminder set",
                            Modifier.size(18.dp),
                            tint = palette.textSecondary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PebbleDatePickerDialog(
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
@Composable
fun PebbleTimePickerDialog(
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

@Composable
fun StatsScreen(vm: HabitViewModel, onOpenProfile: () -> Unit = {}) {
    val palette = PebbleTheme.palette
    val profile = rememberProfileIdentity()
    val context = LocalContext.current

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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "title", contentType = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileAvatar(name = profile.name, avatar = profile.avatar, size = 46.dp, glassStyle = true, onClick = onOpenProfile)
                Text(
                    "Habit progress",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = palette.textPrimary
                )
                Text(
                    "Great work! Every action you take is a vote for the type of person you wish to become.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        }

        item(key = "segmented-tab", contentType = "tabs") {
            val containerShape = RoundedCornerShape(50)
            Surface(
                shape = containerShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, palette.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .background(palette.glassFill, containerShape)
                        .padding(4.dp)
                ) {
                    val pillWidth = maxWidth / 2
                    val pillOffset by animateDpAsState(
                        targetValue = pillWidth * subTab,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "stats subtab glide"
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .offset(x = pillOffset)
                            .width(pillWidth)
                            .height(46.dp)
                    ) {}
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Progress", "Milestones").forEachIndexed { index, label ->
                            val selected = subTab == index
                            val textColor by animateColorAsState(
                                targetValue = if (selected) palette.pureWhite else palette.textSecondary,
                                animationSpec = tween(200),
                                label = "subtab text"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { subTab = index },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        if (subTab == 1) {
            item(key = "milestones-header", contentType = "heading") {
                Row(
                    Modifier.fillMaxWidth().animateItem(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Your milestones", color = palette.accentAmber)
                        Text("Milestones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.pureWhite
                    ) {
                        Text(
                            "$unlocked / ${milestones.size}",
                            color = palette.obsidian,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            item(key = "milestones-note", contentType = "heading") {
                Text(
                    "Calculated from active habits and retained history. Milestones update as you edit, archive, or build streaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.animateItem()
                )
            }
            items(milestones, key = { "milestone-${it.id}" }, contentType = { "milestone" }) { milestone ->
                MilestoneCard(milestone, modifier = Modifier.animateItem())
            }
        } else if (active.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                Box(Modifier.animateItem()) {
                    EmptyState("Your story starts here", "Add a habit to see your votes, trends, and milestones.", "✦")
                }
            }
        } else {
            item(key = "repetitions-hero", contentType = "hero") {
                val voteWord = if (stats.completed == 1) "vote" else "votes"
                val voteText = "${stats.completed} $voteWord"
                val dotColors = remember { listOf(Color(0xFFFFD166), Color(0xFFFF7A33), Color(0xFFFFA99F), Color(0xFF5AD47A)) }
                Box(Modifier.animateItem()) {
                StackedGlassDeck {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total repetitions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Surface(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, "I've cast $voteText towards becoming a better me on PebbleShift!")
                                try { context.startActivity(Intent.createChooser(shareIntent, "Share progress")) } catch (_: Exception) {}
                            },
                            shape = RoundedCornerShape(50),
                            color = palette.obsidian,
                            border = BorderStroke(1.dp, palette.accentRimBorder)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Share", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.pureWhite)
                                Icon(Icons.Default.Share, contentDescription = "Share progress", tint = palette.pureWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("${stats.completed}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        buildAnnotatedString {
                            append("I've cast ")
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline, color = palette.accentAmber)) {
                                append(voteText)
                            }
                            append(" towards becoming a better me.")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        lineHeight = 26.sp,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(70.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.doneGradient)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.pureWhite,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        ) {
                            Text(
                                "${stats.completed}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.obsidian,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        active.forEachIndexed { idx, h ->
                            val count = stats.perHabit[h.id]?.first ?: 0
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.09f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).background(dotColors[idx % dotColors.size], CircleShape))
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "${h.emoji} ${h.name}",
                                        Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("$count", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
                }
            }

            item(key = "overview", contentType = "overview") {
                Column(Modifier.animateItem(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Completions", "${stats.completed}", Modifier.weight(1f))
                        StatCard("Completion rate", "${stats.percent}%", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Current streak", "${stats.current}", Modifier.weight(1f))
                        StatCard("Best streak", "${stats.best}", Modifier.weight(1f))
                    }
                    Text(
                        "Streaks show the highest for any active habit, in scheduled occurrences. Rates include scheduled days through today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            if (stats.neverMissTwice) "✦ Never miss twice: on track" else "✦ Two scheduled days missed — a fresh start is one check away",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.pureWhite,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            item(key = "chart", contentType = "chart") {
                LiquidGlassCard(modifier = Modifier.animateItem(), shape = RoundedCornerShape(28.dp), smoked = true) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Completion trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPill(selected = !monthly, onClick = { monthly = false }) {
                                Text("7 days", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
                            }
                            LiquidGlassPill(selected = monthly, onClick = { monthly = true }) {
                                Text("30 days", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
                            }
                        }
                        Text(
                            if (monthly) "Six consecutive 5-day periods" else "Last 7 days · oldest to newest",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        val values = if (monthly) stats.monthly else stats.weekly
                        BarChart(values)
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            values.forEach { value ->
                                Text(
                                    "${(value * 100).roundToInt()}%",
                                    Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            "Periods with no scheduled habits are shown as 0%.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            item(key = "breakdown", contentType = "heading") {
                Text("By habit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.animateItem())
            }

            items(active, key = { "stat-${it.id}" }, contentType = { "breakdown" }) { h ->
                val data = stats.perHabit[h.id] ?: (0 to 0)
                LiquidGlassCard(modifier = Modifier.animateItem(), shape = RoundedCornerShape(26.dp), smoked = true) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("${h.emoji}  ${h.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Text("${data.second}% completion · ${data.first} completions", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Spacer(Modifier.height(12.dp))
                        Text("Last 30 days", style = MaterialTheme.typography.labelMedium, color = palette.accentAmber)
                        Spacer(Modifier.height(6.dp))
                        Heatmap(h, lookup, today, onGlass = true)
                    }
                }
            }
        }
    }
}

@Composable
fun MilestoneCard(milestone: Achievement, modifier: Modifier = Modifier) {
    val palette = PebbleTheme.palette
    val progress = milestone.progress.coerceIn(0, milestone.target)
    val animatedRatio by animateFloatAsState(
        targetValue = progress.toFloat() / milestone.target,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "milestone progress"
    )
    val shape = RoundedCornerShape(24.dp)
    if (milestone.unlocked) {
        Surface(
            shape = shape,
            color = palette.obsidian,
            border = BorderStroke(1.dp, palette.accentRimBorder),
            shadowElevation = 4.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("✦", color = palette.accentAmber, fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(milestone.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.pureWhite)
                        Text(milestone.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(50), color = palette.pureWhite) {
                        Text(
                            "Earned",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.obsidian,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedRatio },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = palette.accentOrange,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }
        }
    } else {
        LiquidGlassCard(modifier = modifier, shape = shape, smoked = true) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("○", color = palette.textSecondary, fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(milestone.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(milestone.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("$progress/${milestone.target}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = palette.accentAmber)
                }
                LinearProgressIndicator(
                    progress = { animatedRatio },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = palette.accentOrange,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
                if (milestone.id == "week") {
                    Text("Requires at least 7 days of habit history.", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.padding(18.dp)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                letterSpacing = 0.7.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.pureWhite
            )
        }
    }
}

@Composable
fun BarChart(values: List<Float>) {
    val palette = PebbleTheme.palette
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val animatedValues = List(values.size) { i ->
        key(i) {
            val anim by animateFloatAsState(
                targetValue = if (appeared) values[i].coerceIn(0f, 1f) else 0f,
                animationSpec = tween(durationMillis = 420, delayMillis = i * 35, easing = FastOutSlowInEasing),
                label = "bar-$i"
            )
            anim
        }
    }
    val barBrush = remember(palette) {
        Brush.verticalGradient(listOf(palette.pureWhite, palette.accentOrange))
    }
    val trackColor = Color.White.copy(alpha = 0.12f)
    Canvas(Modifier.fillMaxWidth().height(140.dp).padding(top = 12.dp)) {
        if (animatedValues.isNotEmpty()) {
            val slot = size.width / animatedValues.size
            val w = slot * 0.55f
            animatedValues.forEachIndexed { i, v ->
                val x = i * slot + (slot - w) / 2
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(10f)
                )
                val h = size.height * v.coerceIn(0f, 1f)
                if (h > 0) {
                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, size.height - h),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(10f)
                    )
                }
            }
        }
    }
}

@Composable
fun Heatmap(habit: Habit, lookup: Map<Pair<Long, Long>, Int>, today: LocalDate, onGlass: Boolean = false) {
    val palette = PebbleTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        (0..4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0..6).forEach { col ->
                    val i = row * 7 + col
                    if (i < 30) {
                        val day = today.minusDays((29 - i).toLong())
                        val status = lookup[habit.id to day.toEpochDay()] ?: 0
                        val color = when {
                            status == 1 -> Color(0xFF52D17A)
                            status == 2 -> Color(0xFFE56B6B)
                            !scheduled(habit, day) -> if (onGlass) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
                            else -> if (onGlass) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(Modifier.size(24.dp).background(color, RoundedCornerShape(6.dp)))
                    }
                }
            }
        }
        Text(
            "Green = done  ·  Red = failed  ·  Gray = no entry",
            style = MaterialTheme.typography.labelSmall,
            color = if (onGlass) palette.textSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
