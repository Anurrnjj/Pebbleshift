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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.TransformOrigin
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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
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

/** Absorbs taps/scrolls behind an overlay modal (including during slide-out transitions). */
@Composable
private fun OverlayTouchBarrier() {
    Box(
        Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    )
}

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
    var prefillHabit by remember { mutableStateOf<Habit?>(null) }
    var showTaskCreator by remember { mutableStateOf(false) }
    var taskSessionId by remember { mutableIntStateOf(0) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var taskInitialDate by remember { mutableStateOf<LocalDate?>(null) }
    var prefillTaskTitle by remember { mutableStateOf<String?>(null) }
    var deleteHabitFromCreator by remember { mutableStateOf<Habit?>(null) }
    val profileTransition = remember { MutableTransitionState(false) }.apply { targetState = showProfile }
    val habitTransition = remember { MutableTransitionState(false) }.apply { targetState = showHabitCreator }
    val taskTransition = remember { MutableTransitionState(false) }.apply { targetState = showTaskCreator }
    val overlayBusy =
        profileTransition.currentState || profileTransition.targetState || !profileTransition.isIdle ||
        habitTransition.currentState || habitTransition.targetState || !habitTransition.isIdle ||
        taskTransition.currentState || taskTransition.targetState || !taskTransition.isIdle
    BackHandler(enabled = showProfile) { showProfile = false }

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val settingsPrefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val appDataLoaded by vm.dataLoaded.collectAsStateWithLifecycle()
    val trackedHabits by vm.habits.collectAsStateWithLifecycle()
    val habitAchievements by vm.habitAchievements.collectAsStateWithLifecycle()
    val globalMilestones by vm.achievements.collectAsStateWithLifecycle()
    val seenStore = remember(context) { SeenAchievementsStore(context) }
    var celebrationQueue by remember { mutableStateOf<List<AchievementCelebration>>(emptyList()) }

    LaunchedEffect(appDataLoaded, trackedHabits, habitAchievements, globalMilestones) {
        if (!appDataLoaded || globalMilestones.isEmpty()) return@LaunchedEffect
        if (trackedHabits.any { !it.archived } && habitAchievements.isEmpty()) return@LaunchedEffect
        val allUnlockedKeys = buildSet {
            habitAchievements.forEach { g ->
                g.badges.filter { it.unlocked }.forEach { add(it.id) }
            }
            globalMilestones.filter { it.unlocked }.forEach { add("milestone_${it.id}") }
        }
        if (!seenStore.isSeeded()) {
            seenStore.markSeen(allUnlockedKeys, markSeeded = true)
            return@LaunchedEffect
        }
        val newlyUnlocked = collectNewlyUnlockedCelebrations(
            groups = habitAchievements,
            milestones = globalMilestones,
            seenKeys = seenStore.getSeenKeys()
        )
        if (newlyUnlocked.isNotEmpty()) {
            seenStore.markSeen(newlyUnlocked.map { it.key }.toSet())
            val queuedKeys = celebrationQueue.mapTo(mutableSetOf()) { it.key }
            val fresh = newlyUnlocked.filter { it.key !in queuedKeys }
            if (fresh.isNotEmpty()) {
                if (settingsPrefs.getBoolean("haptics", true)) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                celebrationQueue = celebrationQueue + fresh
            }
        }
    }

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
                                        prefillHabit = null
                                        habitSessionId++
                                        showHabitCreator = true
                                    }
                                }
                            )
                            1 -> TasksScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe,
                                onOpenTaskCreator = { taskToEdit, initialDate ->
                                    if (!showProfile && !showHabitCreator) {
                                        editingTask = taskToEdit
                                        taskInitialDate = initialDate
                                        prefillTaskTitle = null
                                        taskSessionId++
                                        showTaskCreator = true
                                    }
                                }
                            )
                            2 -> StatsScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe
                            )
                            else -> MindsetScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe,
                                onCreateHabit = { draft ->
                                    if (!showProfile && !showTaskCreator) {
                                        editingHabit = null
                                        prefillHabit = draft
                                        habitSessionId++
                                        showHabitCreator = true
                                    }
                                },
                                onCreateTask = { title ->
                                    if (!showProfile && !showHabitCreator) {
                                        editingTask = null
                                        taskInitialDate = vm.today.value
                                        prefillTaskTitle = title
                                        taskSessionId++
                                        showTaskCreator = true
                                    }
                                }
                            )
                        }
                    }
                }
            }

            CurvedBlackBottomBar(
                selectedTab = tab,
                onSelectTab = { if (!overlayBusy) tab = it }
            )
        }

        AnimatedVisibility(
            visibleState = profileTransition,
            enter = fadeIn() + slideInVertically { it / 12 },
            exit = fadeOut() + slideOutVertically { it / 12 }
        ) {
            Box(Modifier.fillMaxSize()) {
                OverlayTouchBarrier()
                ProfileScreen(vm, onBack = { showProfile = false })
            }
        }
        AnimatedVisibility(
            visibleState = habitTransition,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 }
        ) {
            Box(Modifier.fillMaxSize()) {
                OverlayTouchBarrier()
                key(habitSessionId) {
                    HabitCreatorScreen(
                        existing = editingHabit,
                        prefill = prefillHabit,
                        onDismiss = { showHabitCreator = false },
                        onSave = { vm.saveHabit(it); showHabitCreator = false },
                        onDelete = { showHabitCreator = false; deleteHabitFromCreator = it }
                    )
                }
            }
        }
        AnimatedVisibility(
            visibleState = taskTransition,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 }
        ) {
            Box(Modifier.fillMaxSize()) {
                OverlayTouchBarrier()
                key(taskSessionId) {
                    TaskCreatorScreen(
                        existing = editingTask,
                        initialDate = taskInitialDate,
                        prefillTitle = prefillTaskTitle,
                        onDismiss = { showTaskCreator = false },
                        onSave = { vm.saveTask(it); showTaskCreator = false }
                    )
                }
            }
        }

        AchievementUnlockPopupOverlay(
            celebration = celebrationQueue.firstOrNull(),
            onShare = { item -> shareAchievementText(context, item.shareText) },
            onDismiss = {
                if (celebrationQueue.isNotEmpty()) {
                    celebrationQueue = celebrationQueue.drop(1)
                }
            }
        )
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

internal fun collectNewlyUnlockedCelebrations(
    groups: List<HabitAchievementGroup>,
    milestones: List<Achievement>,
    seenKeys: Set<String>
): List<AchievementCelebration> {
    val result = mutableListOf<AchievementCelebration>()
    groups.forEach { group ->
        val subtitle = group.habit.identity.trim().ifEmpty { "Consistency builds your identity" }
        group.badges.forEach { badge ->
            if (badge.unlocked && badge.id !in seenKeys) {
                result += AchievementCelebration(
                    key = badge.id,
                    title = "${badge.habitName.capitalizeFirst()}: ${badge.label}",
                    subtitle = subtitle,
                    badgeNumber = badge.badgeNumber,
                    shape = badge.shape,
                    isStreak = badge.isStreak,
                    shareText = "I unlocked ${badge.label} for ${badge.habitName} on Pebbleshift!"
                )
            }
        }
    }
    milestones.forEach { milestone ->
        val key = "milestone_${milestone.id}"
        if (milestone.unlocked && key !in seenKeys) {
            result += AchievementCelebration(
                key = key,
                title = milestone.title,
                subtitle = milestone.description,
                badgeNumber = "★",
                shape = BadgeShape.HEXAGON,
                isStreak = milestone.id in setOf("seven", "thirty", "week"),
                shareText = "I unlocked '${milestone.title}' on Pebbleshift! ${milestone.description}"
            )
        }
    }
    return result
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
    val tasks by vm.tasks.collectAsStateWithLifecycle()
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
    var showProgressPopup by remember { mutableStateOf(false) }
    val zone = remember { ZoneId.systemDefault() }
    val visible = remember(habits, selected) { habits.filter { !it.archived && scheduled(it, selected) } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    val overrides = remember { mutableStateMapOf<Pair<Long, Long>, Boolean>() }
    LaunchedEffect(entries, habits) {
        val activeIds = habits.asSequence().filterNot { it.archived }.map { it.id }.toSet()
        overrides.toMap().forEach { (key, value) ->
            if (key.first !in activeIds || (lookup[key] == 1) == value) overrides.remove(key)
        }
    }
    val completedHabits = visible.filter { overrides[it.id to selected.toEpochDay()] ?: (lookup[it.id to selected.toEpochDay()] == 1) }
    val remainingHabits = visible.filterNot { overrides[it.id to selected.toEpochDay()] ?: (lookup[it.id to selected.toEpochDay()] == 1) }
    val completed = completedHabits.size
    val completedTasksForDay = remember(tasks, selected, zone) {
        tasks.filter { it.completed && taskEffectiveDate(it, zone) == selected }
    }
    val streaks by vm.streaks.collectAsStateWithLifecycle()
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
                TabTopBar(profile = profile, onOpenProfile = onOpenProfile) {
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

            item(key = "home-greeting", contentType = "title") {
                val greetingName = profile.name.trim().ifEmpty { "Explorer" }
                val progress = if (visible.isEmpty()) 0f else completed.toFloat() / visible.size
                val animatedProgress by animateFloatAsState(
                    targetValue = progress,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                    label = "daily progress"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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
                            letterSpacing = (-0.6).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        SectionLabel(
                            text = if (selected == today) {
                                "Your daily habits · $completed/${visible.size}"
                            } else {
                                "${selected.format(DateTimeFormatter.ofPattern("EEE, MMM d"))} · $completed/${visible.size}"
                            },
                            color = palette.textSecondary
                        )
                    }
                    Box {
                        Surface(
                            onClick = { showProgressPopup = !showProgressPopup },
                            shape = CircleShape,
                            color = palette.obsidian,
                            border = BorderStroke(1.2.dp, if (showProgressPopup) palette.accentRimBorder else palette.glassBorder),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier.fillMaxSize(),
                                    strokeWidth = 4.5.dp,
                                    strokeCap = StrokeCap.Round,
                                    color = palette.accentOrange,
                                    trackColor = Color.White.copy(alpha = 0.16f)
                                )
                                Text(
                                    text = "${(animatedProgress * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.pureWhite,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        if (showProgressPopup) {
                            val popupOffsetY = with(LocalDensity.current) { 68.dp.roundToPx() }
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, popupOffsetY),
                                onDismissRequest = { showProgressPopup = false },
                                properties = PopupProperties(focusable = true)
                            ) {
                                HabitProgressPopupCard(
                                    dayLabel = if (selected == today) "Today's" else selected.format(DateTimeFormatter.ofPattern("MMM d")),
                                    percent = (progress * 100).roundToInt(),
                                    completedHabits = completedHabits,
                                    remainingHabits = remainingHabits,
                                    completedTasks = completedTasksForDay,
                                    onDismiss = { showProgressPopup = false }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "week-dates", contentType = "week-dates") {
                ScrollableDateStrip(
                    days = days,
                    selected = selected,
                    today = today,
                    dayListState = dayListState,
                    onSelectDate = { selected = it }
                )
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
                            "Compact view",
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

        FloatingAddFab(
            contentDescription = "Add habit",
            onClick = { onOpenHabitCreator(null) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
        )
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
            title = { Text("${h.emoji} ${h.name.capitalizeFirst()}") },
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
            text = { Text("${h.name.capitalizeFirst()} and its history will be permanently deleted.") },
            confirmButton = { TextButton(onClick = { vm.deleteHabit(h); delete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }
        )
    }
    if (showViewHelp) {
        AlertDialog(
            onDismissRequest = { showViewHelp = false },
            title = { Text("Habit cards") },
            text = { Text("Tap anywhere on a habit card to mark it done or undo it. Expanded cards highlight who you want to become and your cue, while Compact view fits more habits on screen.") },
            confirmButton = { TextButton(onClick = { showViewHelp = false }) { Text("Got it") } }
        )
    }
}

private val habitTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")

@Composable
private fun HabitEmojiTile(
    emoji: String,
    done: Boolean,
    compact: Boolean
) {
    val palette = PebbleTheme.palette
    val tileSize = if (compact) 38.dp else 46.dp
    val tileShape = if (compact) CircleShape else RoundedCornerShape(16.dp)
    Surface(
        shape = tileShape,
        color = palette.obsidian.copy(alpha = if (done) 0.94f else 0.56f),
        border = BorderStroke(1.dp, if (done) palette.accentRimBorder else palette.glassSubtleBorder),
        modifier = Modifier.size(tileSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = emoji.ifBlank { "🌱" },
                fontSize = if (compact) 20.sp else 22.sp
            )
        }
    }
}

@Composable
private fun HabitStreakBadge(
    streak: Int,
    done: Boolean
) {
    val palette = PebbleTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (done) palette.pureWhite else palette.obsidian.copy(alpha = 0.78f),
        animationSpec = tween(220),
        label = "streak badge bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (done) palette.obsidian else palette.pureWhite,
        animationSpec = tween(220),
        label = "streak badge text"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (done) null else BorderStroke(1.dp, palette.accentRimBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = "Streak",
                tint = if (done) palette.obsidian else palette.accentAmber,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "$streak",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun HabitCompletionOrb(
    done: Boolean,
    future: Boolean,
    scale: Float,
    habitName: String,
    size: Dp
) {
    val palette = PebbleTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (done) palette.pureWhite else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(240),
        label = "habit orb bg"
    )
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = if (done) null else BorderStroke(1.5.dp, palette.accentRimBorder),
        shadowElevation = if (done) 4.dp else 0.dp,
        modifier = Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = done,
                transitionSpec = {
                    (scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.6f) + fadeIn(tween(180)))
                        .togetherWith(scaleOut(targetScale = 0.6f) + fadeOut(tween(120)))
                },
                label = "habit orb icon"
            ) { isDone ->
                Icon(
                    imageVector = when {
                        isDone -> Icons.Default.Check
                        future -> Icons.Default.Schedule
                        else -> Icons.Default.Add
                    },
                    contentDescription = if (isDone) "Undo $habitName" else "Complete $habitName",
                    tint = when {
                        future -> palette.pureWhite.copy(alpha = 0.45f)
                        isDone -> palette.obsidian
                        else -> palette.pureWhite
                    },
                    modifier = Modifier.size(if (size >= 40.dp) 20.dp else 18.dp)
                )
            }
        }
    }
}

@Composable
private fun HabitMenuButton(
    habitName: String,
    compact: Boolean,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PebbleTheme.palette
    var menu by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { menu = true },
            shape = CircleShape,
            color = if (compact) Color.Transparent else Color.White.copy(alpha = 0.13f),
            border = if (compact) null else BorderStroke(1.dp, palette.glassSubtleBorder),
            modifier = Modifier.size(if (compact) 30.dp else 34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (compact) Icons.Default.MoreVert else Icons.Default.MoreHoriz,
                    contentDescription = "Options for $habitName",
                    tint = if (compact) palette.textSecondary else palette.pureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            listOf("Edit habit", "View habit history", "Archive habit", "Delete habit").forEachIndexed { i, label ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        menu = false
                        when (i) { 0 -> onEdit(); 1 -> onHistory(); 2 -> onArchive(); else -> onDelete() }
                    }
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
    val cornerRadius by animateDpAsState(
        targetValue = if (compact) 30.dp else 32.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "habit card corner"
    )
    val cardShape = RoundedCornerShape(cornerRadius)
    val cardAlpha = if (future && !done) 0.84f else 1f
    val displayName = h.name.capitalizeFirst()
    val identityText = h.identity.ifBlank { h.cue.ifBlank { "A better me" } }
    val reminderLabel = remember(h.reminderMinutes) {
        h.reminderMinutes?.let { LocalTime.of(it / 60, it % 60).format(habitTimeFormatter) }
    }

    Surface(
        onClick = onToggle,
        enabled = !future,
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(if (done) 1.2.dp else 1.dp, if (done) palette.accentRimBorder else palette.glassBorder),
        shadowElevation = if (done) 5.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value; alpha = cardAlpha }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                .background(palette.glassSmokedFill, cardShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accentOrange.copy(alpha = if (done) 0.14f else 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(72f, 64f),
                        radius = if (compact) 260f else 440f
                    )
                )
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.11f * (1f - doneFraction)), Color.Transparent)
                    ),
                    cardShape
                )
                .background(palette.obsidian.copy(alpha = doneFraction * 0.92f), cardShape)
        ) {
            if (compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 60.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HabitEmojiTile(emoji = h.emoji, done = done, compact = true)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = displayName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (done) palette.pureWhite.copy(alpha = 0.72f) else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HabitCompletionOrb(done = done, future = future, scale = iconScale, habitName = displayName, size = 36.dp)
                        HabitMenuButton(
                            habitName = displayName,
                            compact = true,
                            onEdit = onEdit,
                            onHistory = onHistory,
                            onArchive = onArchive,
                            onDelete = onDelete
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HabitEmojiTile(emoji = h.emoji, done = done, compact = false)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (done) palette.pureWhite.copy(alpha = 0.76f) else palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (done) {
                                Text(
                                    text = "Completed today · tap to undo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentAmber.copy(alpha = 0.92f)
                                )
                            } else if (future) {
                                Text(
                                    text = "Scheduled ahead",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HabitMenuButton(
                                habitName = displayName,
                                compact = false,
                                onEdit = onEdit,
                                onHistory = onHistory,
                                onArchive = onArchive,
                                onDelete = onDelete
                            )
                            HabitCompletionOrb(done = done, future = future, scale = iconScale, habitName = displayName, size = 40.dp)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White.copy(alpha = if (done) 0.055f else 0.085f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = if (done) 0.10f else 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (done) palette.doneGradient
                                        else Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
                                    )
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "I WANT TO BECOME",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    color = palette.accentAmber.copy(alpha = 0.90f)
                                )
                                Text(
                                    text = identityText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val hasCue = h.cue.isNotBlank() && h.identity.isNotBlank()
                    if (hasCue || reminderLabel != null || streak > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (hasCue) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = palette.accentAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = h.cue,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (reminderLabel != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Notifications,
                                            contentDescription = null,
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = reminderLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (streak > 0) {
                                Spacer(Modifier.width(8.dp))
                                HabitStreakBadge(streak = streak, done = done)
                            }
                        }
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

private val taskDueFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a")
private val headerDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
private val stripWeekdayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE")

@Composable
private fun ScrollableDateStrip(
    days: List<LocalDate>,
    selected: LocalDate,
    today: LocalDate,
    dayListState: LazyListState,
    activeSelection: Boolean = true,
    markedDates: Set<LocalDate> = emptySet(),
    onSelectDate: (LocalDate) -> Unit
) {
    val palette = PebbleTheme.palette
    LazyRow(
        state = dayListState,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(days, key = { it.toEpochDay() }, contentType = { "date" }) { date ->
            val chosen = activeSelection && date == selected
            val hasMarker = date in markedDates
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
                onClick = { onSelectDate(date) },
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
                        date.format(stripWeekdayFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (chosen) palette.pureWhite.copy(alpha = 0.85f) else palette.textSecondary
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "${date.dayOfMonth}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.pureWhite
                    )
                    Text(
                        when {
                            date == today -> "●"
                            hasMarker -> "•"
                            else -> " "
                        },
                        fontSize = 8.sp,
                        color = if (chosen) palette.accentOrange else palette.accentAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingAddFab(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.obsidian,
        contentColor = palette.pureWhite,
        border = BorderStroke(1.2.dp, palette.accentRimBorder),
        shadowElevation = 8.dp,
        modifier = modifier.size(58.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Add, contentDescription = contentDescription, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun TaskMenuButton(
    taskTitle: String,
    compact: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PebbleTheme.palette
    var menu by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { menu = true },
            shape = CircleShape,
            color = if (compact) Color.Transparent else Color.White.copy(alpha = 0.13f),
            border = if (compact) null else BorderStroke(1.dp, palette.glassSubtleBorder),
            modifier = Modifier.size(if (compact) 30.dp else 34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (compact) Icons.Default.MoreVert else Icons.Default.MoreHoriz,
                    contentDescription = "Options for $taskTitle",
                    tint = if (compact) palette.textSecondary else palette.pureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("Edit task") },
                onClick = { menu = false; onEdit() }
            )
            DropdownMenuItem(
                text = { Text("Delete task") },
                onClick = { menu = false; onDelete() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    vm: HabitViewModel,
    onOpenProfile: () -> Unit = {},
    onOpenTaskCreator: (Task?, LocalDate?) -> Unit = { _, _ -> }
) {
    val palette = PebbleTheme.palette
    val profile = rememberProfileIdentity()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(today) }
    var trackedToday by rememberSaveable { mutableStateOf(today) }
    LaunchedEffect(today) {
        if (selected == trackedToday) selected = today
        trackedToday = today
    }
    var showAllTasks by rememberSaveable { mutableStateOf(false) }
    var pickTaskDate by remember { mutableStateOf(false) }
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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deleteTask: (Task) -> Unit = { task ->
        vm.deleteTask(task)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar("Task deleted", actionLabel = "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) vm.saveTask(task)
        }
    }
    val zone = remember { ZoneId.systemDefault() }
    val dueDateByTaskId = remember(tasks, zone) {
        tasks.mapNotNull { t -> t.dueAt?.let { t.id to Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } }.toMap()
    }
    val markedDates = remember(tasks, zone) {
        tasks.asSequence().filter { !it.completed }.mapNotNull { taskEffectiveDate(it, zone) }.toSet()
    }
    val days = remember(today, selected) {
        val start = minOf(today.minusDays(7), selected.minusDays(7))
        val end = maxOf(today.plusDays(60), selected.plusDays(14))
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
    val allCurrentAndUpcomingCount = remember(tasks, today, zone) {
        tasks.count { task ->
            val effective = taskEffectiveDate(task, zone)
            effective != null && !effective.isBefore(today)
        }
    }
    val visibleTasks = remember(tasks, selected, today, showAllTasks, zone) {
        filterVisibleTasks(
            tasks = tasks,
            selected = selected,
            today = today,
            showAllTasks = showAllTasks,
            zone = zone
        )
    }
    val activeCount = remember(visibleTasks) { visibleTasks.count { !it.completed } }
    val doneCount = visibleTasks.size - activeCount
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "task-heading", contentType = "heading") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TabTopBar(profile = profile, onOpenProfile = onOpenProfile) {
                        AnimatedVisibility(
                            visible = selected != today || showAllTasks,
                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
                        ) {
                            LiquidGlassPill(
                                selected = false,
                                onClick = {
                                    selected = today
                                    showAllTasks = false
                                }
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
                            onClick = { pickTaskDate = true },
                            badgeDot = selected != today && !showAllTasks
                        )
                    }
                    ScreenHeading(
                        eyebrow = when {
                            showAllTasks -> "Today & upcoming · $activeCount open · $doneCount done"
                            selected == today -> "Today · $activeCount open · $doneCount done"
                            else -> "${selected.format(headerDateFormatter)} · $activeCount open · $doneCount done"
                        },
                        title = "To-do list",
                        subtitle = if (profile.bio.isNotBlank()) "Becoming: ${profile.bio}" else "Every action is a vote for who you become."
                    )
                }
            }

            item(key = "task-dates", contentType = "week-dates") {
                ScrollableDateStrip(
                    days = days,
                    selected = selected,
                    today = today,
                    dayListState = dayListState,
                    activeSelection = !showAllTasks,
                    markedDates = markedDates,
                    onSelectDate = {
                        selected = it
                        showAllTasks = false
                    }
                )
            }

            item(key = "task-controls", contentType = "toggle") {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiquidGlassPill(
                        selected = showAllTasks,
                        onClick = { showAllTasks = !showAllTasks },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (showAllTasks) "All tasks ($allCurrentAndUpcomingCount)" else "All ($allCurrentAndUpcomingCount)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.pureWhite
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Compact view", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                        Switch(
                            checked = compactMode,
                            onCheckedChange = { compactMode = it; prefs.edit().putBoolean("compact_mode", it).apply() },
                            colors = pebbleSwitchColors()
                        )
                    }
                }
            }

            if (visibleTasks.isEmpty()) {
                item(key = "empty", contentType = "heading") {
                    Box(Modifier.animateItem()) {
                        EmptyState(
                            title = if (showAllTasks || selected == today) "A fresh start" else "Clear for ${selected.format(headerDateFormatter)}",
                            description = if (showAllTasks || selected == today) {
                                "Add a task and give your ideas a place to land."
                            } else {
                                "No tasks scheduled for this date. Tap + to plan ahead."
                            },
                            symbol = "✓"
                        )
                    }
                }
            }

            items(visibleTasks, key = { "task-${it.id}" }, contentType = { "task" }) { task ->
                val dueDate = dueDateByTaskId[task.id]
                val overdue = !task.completed && dueDate != null && dueDate.isBefore(today)
                TaskRow(
                    task = task,
                    compact = compactMode,
                    overdue = overdue,
                    identityMotto = profile.bio,
                    modifier = Modifier.animateItem(),
                    onEdit = { onOpenTaskCreator(task, dueDate ?: selected) },
                    onDelete = { deleteTask(task) }
                ) { checked ->
                    if (checked && soundReady && soundEnabled) {
                        soundPool.play(soundId, 0.65f, 0.65f, 1, 0, 1f)
                    }
                    vm.saveTask(task.copy(completed = checked))
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 18.dp, end = 88.dp, bottom = 24.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(50),
                containerColor = palette.obsidian,
                contentColor = palette.pureWhite,
                actionColor = palette.accentOrange
            )
        }

        FloatingAddFab(
            contentDescription = "Add task",
            onClick = { onOpenTaskCreator(null, if (showAllTasks) null else selected) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
        )
    }

    if (pickTaskDate) {
        PebbleDatePickerDialog(
            initialDate = selected,
            onDismiss = { pickTaskDate = false },
            onConfirm = {
                selected = it
                showAllTasks = false
                pickTaskDate = false
            }
        )
    }
}

@Composable
private fun TaskCheckOrb(
    completed: Boolean,
    scale: Float,
    taskTitle: String,
    size: Dp
) {
    val palette = PebbleTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (completed) palette.pureWhite else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(240),
        label = "task circle color"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (completed) Modifier
                else Modifier.border(1.5.dp, palette.accentRimBorder, CircleShape)
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = completed,
            enter = scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.55f) + fadeIn(tween(180)),
            exit = scaleOut(targetScale = 0.55f) + fadeOut(tween(120))
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Mark $taskTitle incomplete",
                tint = palette.obsidian,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskRow(
    task: Task,
    compact: Boolean = false,
    overdue: Boolean = false,
    identityMotto: String = "",
    modifier: Modifier = Modifier,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = PebbleTheme.palette
    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { it != SwipeToDismissBoxValue.Settled })
    val currentOnDelete by rememberUpdatedState(onDelete)
    var deleteDispatched by remember(task.id) { mutableStateOf(false) }
    LaunchedEffect(task.id, dismiss.currentValue) {
        if (!deleteDispatched && dismiss.currentValue != SwipeToDismissBoxValue.Settled) {
            deleteDispatched = true
            currentOnDelete()
        }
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
    val iconScale by animateFloatAsState(
        targetValue = if (task.completed) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "task check scale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (compact) 30.dp else 32.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "task card corner"
    )
    val cardShape = RoundedCornerShape(cornerRadius)
    val displayTitle = task.title.capitalizeFirst()
    SwipeToDismissBox(
        state = dismiss,
        modifier = modifier,
        backgroundContent = {
            if (dismiss.dismissDirection != SwipeToDismissBoxValue.Settled) {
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
            } else {
                Box(Modifier.fillMaxSize())
            }
        }
    ) {
        Surface(
            onClick = { onCheckedChange(!task.completed) },
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(if (task.completed) 1.2.dp else 1.dp, if (task.completed) palette.accentRimBorder else palette.glassBorder),
            shadowElevation = if (task.completed) 5.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                    .background(palette.glassSmokedFill, cardShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.accentOrange.copy(alpha = if (task.completed) 0.14f else 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(72f, 64f),
                            radius = if (compact) 260f else 440f
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.11f * (1f - doneFraction)), Color.Transparent)
                        ),
                        cardShape
                    )
                    .background(palette.obsidian.copy(alpha = doneFraction * 0.92f), cardShape)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = if (compact) 60.dp else 84.dp)
                        .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 10.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskCheckOrb(
                        completed = task.completed,
                        scale = iconScale,
                        taskTitle = displayTitle,
                        size = if (compact) 38.dp else 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayTitle,
                            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = if (compact) FontWeight.SemiBold else FontWeight.Bold,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (task.completed) palette.pureWhite.copy(alpha = if (compact) 0.72f else 0.76f) else palette.textPrimary,
                            maxLines = if (compact) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compact && identityMotto.isNotBlank()) {
                            Text(
                                "I want to become $identityMotto",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentAmber.copy(alpha = 0.92f)
                            )
                        }
                        if (!compact) {
                            task.dueAt?.let {
                                val formattedDue = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(taskDueFormatter)
                                Text(
                                    if (overdue) "Overdue · $formattedDue" else "Due $formattedDue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (overdue) Color(0xFFFFA6AE) else palette.textSecondary
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!compact && task.reminderAt != null) {
                            Icon(
                                Icons.Default.Notifications,
                                "Reminder set",
                                Modifier.size(18.dp),
                                tint = palette.textSecondary
                            )
                        }
                        TaskMenuButton(
                            taskTitle = displayTitle,
                            compact = compact,
                            onEdit = onEdit,
                            onDelete = onDelete
                        )
                    }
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
    val taskStats by vm.taskStats.collectAsStateWithLifecycle()
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val milestones by vm.achievements.collectAsStateWithLifecycle()
    val habitAchievements by vm.habitAchievements.collectAsStateWithLifecycle()
    val unlockedHabitBadges = remember(habitAchievements) {
        habitAchievements.sumOf { g -> g.badges.count { it.unlocked } }
    }
    val totalHabitBadges = remember(habitAchievements) {
        habitAchievements.sumOf { it.badges.size }
    }
    val unlocked = unlockedHabitBadges + milestones.count { it.unlocked }
    val totalAchievements = totalHabitBadges + milestones.size
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Progress, 1 = Achievements
    var selectedAchievementGroupId by remember { mutableStateOf<Long?>(null) }
    val selectedAchievementGroup = remember(selectedAchievementGroupId, habitAchievements) {
        habitAchievements.firstOrNull { it.habit.id == selectedAchievementGroupId }
    }
    BackHandler(enabled = selectedAchievementGroup != null) { selectedAchievementGroupId = null }
    var monthly by rememberSaveable { mutableStateOf(false) }
    val today by vm.today.collectAsStateWithLifecycle()
    val active = remember(habits) { habits.filterNot { it.archived } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    val shortDayFormatter = remember { DateTimeFormatter.ofPattern("E") }
    val blockDateFormatter = remember { DateTimeFormatter.ofPattern("M/d") }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "title", contentType = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabTopBar(profile = profile, onOpenProfile = onOpenProfile)
                ScreenHeading(
                    eyebrow = "Your analytics",
                    title = "Progress",
                    subtitle = "Habits lead your identity. Track your consistency first, plus daily to-do follow-through."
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
                        listOf("Progress", "Achievements").forEachIndexed { index, label ->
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
            item(key = "achievements-header", contentType = "heading") {
                Row(
                    Modifier.fillMaxWidth().animateItem(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Habit badges", color = palette.accentAmber)
                        Text("Achievements", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.pureWhite
                    ) {
                        Text(
                            "$unlocked / $totalAchievements",
                            color = palette.obsidian,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            if (habitAchievements.isEmpty()) {
                item(key = "habit-achievements-empty", contentType = "empty") {
                    Box(Modifier.animateItem()) {
                        EmptyState(
                            "No habit badges yet",
                            "Add an active habit to start collecting repetition hexagons and streak flame badges.",
                            "✦"
                        )
                    }
                }
            } else {
                items(habitAchievements, key = { "habit-ach-${it.habit.id}" }, contentType = { "habit-achievement" }) { group ->
                    HabitAchievementShowcaseCard(
                        group = group,
                        modifier = Modifier.animateItem(),
                        onShare = {
                            val unlockedBadges = group.badges.count { it.unlocked }
                            shareAchievementText(
                                context,
                                "${group.habit.name}: ${group.totalRepetitions} repetitions & $unlockedBadges badges unlocked on Pebbleshift!"
                            )
                        },
                        onViewAll = { selectedAchievementGroupId = group.habit.id }
                    )
                }
            }
            item(key = "milestones-header", contentType = "heading") {
                Column(
                    Modifier.padding(top = 6.dp).animateItem(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SectionLabel("Overall milestones", color = palette.accentAmber)
                    Text("Journey Milestones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
            item(key = "milestones-note", contentType = "heading") {
                Text(
                    "Calculated from active habits and retained history. Badges unlock as you build repetitions and streaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.animateItem()
                )
            }
            items(milestones, key = { "milestone-${it.id}" }, contentType = { "milestone" }) { milestone ->
                MilestoneCard(milestone, modifier = Modifier.animateItem())
            }
        } else if (active.isEmpty() && taskStats.totalTasks == 0) {
            item(key = "empty", contentType = "empty") {
                Box(Modifier.animateItem()) {
                    EmptyState("Your story starts here", "Add a habit or to-do task to see your votes, trends, and milestones.", "✦")
                }
            }
        } else {
            item(key = "habits-section-header", contentType = "heading") {
                Row(
                    Modifier.fillMaxWidth().animateItem(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SectionLabel("Primary focus", color = palette.accentAmber)
                        Text("Habits", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            if (active.isEmpty()) "0 active" else "${stats.todayCompleted}/${stats.todayTotal} today",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (active.isEmpty()) {
                item(key = "habits-empty", contentType = "empty") {
                    Box(Modifier.animateItem()) {
                        EmptyState(
                            "Build your first habit",
                            "Habits are your primary progress engine. Add one on the Habits tab to track streaks and heatmaps.",
                            "✦"
                        )
                    }
                }
            } else {
                item(key = "repetitions-hero", contentType = "hero") {
                    val voteWord = if (stats.completed == 1) "vote" else "votes"
                    val voteText = "${stats.completed} $voteWord"
                    val dotColors = remember(palette) {
                        listOf(palette.accentOrange, palette.accentAmber, Color(0xFF5AD47A), Color(0xFF60A5FA))
                    }
                    val todayRatio = if (stats.todayTotal == 0) 0f else stats.todayCompleted.toFloat() / stats.todayTotal
                    val animatedTodayRatio by animateFloatAsState(
                        targetValue = todayRatio.coerceIn(0f, 1f),
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                        label = "progress hero today ring"
                    )
                    val overallRatio by animateFloatAsState(
                        targetValue = (stats.percent / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(420, easing = FastOutSlowInEasing),
                        label = "progress hero overall bar"
                    )
                    Box(Modifier.animateItem()) {
                        StackedGlassDeck {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Habit identity votes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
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
                            Spacer(Modifier.height(12.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${stats.completed}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text(
                                        buildAnnotatedString {
                                            append("Cast ")
                                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline, color = palette.accentAmber)) {
                                                append(voteText)
                                            }
                                            append(" for who you are becoming.")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 22.sp,
                                        color = palette.textSecondary
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = palette.obsidian,
                                    border = BorderStroke(1.dp, palette.accentRimBorder),
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { animatedTodayRatio },
                                            modifier = Modifier.fillMaxSize(),
                                            strokeWidth = 5.dp,
                                            strokeCap = StrokeCap.Round,
                                            color = palette.accentOrange,
                                            trackColor = Color.White.copy(alpha = 0.14f)
                                        )
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                "${(animatedTodayRatio * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.pureWhite
                                            )
                                            Text(
                                                "today",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Overall habit rate", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                    Text("${stats.percent}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                                }
                                LinearProgressIndicator(
                                    progress = { overallRatio },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                                    color = palette.accentOrange,
                                    trackColor = Color.White.copy(alpha = 0.14f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                active.forEachIndexed { idx, h ->
                                    val (count, pct) = stats.perHabit[h.id] ?: (0 to 0)
                                    val streakVal = streaks[h.id]?.current ?: 0
                                    val dotColor = dotColors[idx % dotColors.size]
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(Modifier.size(9.dp).background(dotColor, CircleShape))
                                                Text(
                                                    "${h.emoji} ${h.name.capitalizeFirst()}",
                                                    Modifier.weight(1f),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (streakVal > 0) {
                                                    Text("⚡${streakVal}d", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                                                }
                                                Text("$pct%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.pureWhite)
                                                Text("($count)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                            }
                                            LinearProgressIndicator(
                                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                                                color = dotColor,
                                                trackColor = Color.White.copy(alpha = 0.10f),
                                                strokeCap = StrokeCap.Round
                                            )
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
                            StatCard(
                                label = "Habit rate",
                                value = "${stats.percent}%",
                                subtitle = "${stats.completed} total votes",
                                progress = stats.percent / 100f,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = "Today's habits",
                                value = "${stats.todayCompleted}/${stats.todayTotal}",
                                subtitle = if (stats.todayTotal == 0) "Rest day" else "${stats.todayCompleted * 100 / stats.todayTotal}% done",
                                progress = if (stats.todayTotal == 0) 0f else stats.todayCompleted.toFloat() / stats.todayTotal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard(
                                label = "Current streak",
                                value = "${stats.current}d",
                                subtitle = "Best active run",
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = "Best streak",
                                value = "${stats.best}d",
                                subtitle = "All-time peak",
                                modifier = Modifier.weight(1f)
                            )
                        }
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
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Habit completion trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LiquidGlassPill(selected = !monthly, onClick = { monthly = false }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text("7d", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                    LiquidGlassPill(selected = monthly, onClick = { monthly = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text("30d", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                            }
                            Text(
                                if (monthly) "Six consecutive 5-day blocks through today" else "Last 7 days · oldest to today",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            val values = if (monthly) stats.monthly else stats.weekly
                            val labels = remember(monthly, today) {
                                if (monthly) {
                                    (5 downTo 0).map { today.minusDays((it * 5).toLong()).format(blockDateFormatter) }
                                } else {
                                    (6 downTo 0).map { today.minusDays(it.toLong()).format(shortDayFormatter).take(1) }
                                }
                            }
                            BarChart(values)
                            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                                values.forEachIndexed { idx, value ->
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "${(value * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            labels.getOrElse(idx) { "" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "breakdown", contentType = "heading") {
                    Text("Habit heatmaps", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary, modifier = Modifier.animateItem())
                }

                items(active, key = { "stat-${it.id}" }, contentType = { "breakdown" }) { h ->
                    val data = stats.perHabit[h.id] ?: (0 to 0)
                    val streakVal = streaks[h.id]?.current ?: 0
                    LiquidGlassCard(modifier = Modifier.animateItem(), shape = RoundedCornerShape(30.dp), smoked = true) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${h.emoji}  ${h.name.capitalizeFirst()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    Text("${data.second}% rate · ${data.first} completions", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                                if (streakVal > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = palette.obsidian,
                                        border = BorderStroke(1.dp, palette.accentRimBorder)
                                    ) {
                                        Text(
                                            "⚡ ${streakVal}d",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentAmber,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("Last 30 days", style = MaterialTheme.typography.labelMedium, color = palette.accentAmber)
                            Spacer(Modifier.height(6.dp))
                            Heatmap(h, lookup, today, onGlass = true)
                        }
                    }
                }
            }

            item(key = "todo-section-header", contentType = "heading") {
                Column(
                    Modifier.padding(top = 6.dp).animateItem(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SectionLabel("To-Do metrics", color = palette.accentAmber)
                    Text("To-do follow-through", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }

            item(key = "todo-metrics-cards", contentType = "todo-metrics") {
                Box(Modifier.animateItem()) {
                    TodoMetricsSection(taskStats = taskStats, today = today)
                }
            }
        }
    }

    AnimatedVisibility(
        visible = selectedAchievementGroup != null,
        enter = fadeIn() + slideInVertically { it / 10 },
        exit = fadeOut() + slideOutVertically { it / 10 }
    ) {
        selectedAchievementGroup?.let { group ->
            HabitBadgesDetailSheet(
                group = group,
                onShare = {
                    val unlockedBadges = group.badges.count { it.unlocked }
                    shareAchievementText(
                        context,
                        "${group.habit.name}: ${group.totalRepetitions} repetitions & $unlockedBadges badges unlocked on Pebbleshift!"
                    )
                },
                onDismiss = { selectedAchievementGroupId = null }
            )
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
    val shape = RoundedCornerShape(28.dp)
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
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(26.dp), smoked = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                letterSpacing = 0.7.sp
            )
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = palette.pureWhite
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = palette.accentOrange,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TodoMetricsSection(taskStats: TaskStats, today: LocalDate) {
    val palette = PebbleTheme.palette
    if (taskStats.totalTasks == 0) {
        LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.obsidian,
                    border = BorderStroke(1.dp, palette.glassSubtleBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CheckCircle, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("No to-do tasks yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    Text("Tasks you add and finish on the To-Do tab will show daily follow-through here.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }
        return
    }

    val todayRatio by animateFloatAsState(
        targetValue = (taskStats.todayPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "todo today ratio"
    )
    val dayInitialFormatter = remember { DateTimeFormatter.ofPattern("E") }
    val dayLabels = remember(today) {
        (6 downTo 0).map { today.minusDays(it.toLong()).format(dayInitialFormatter).take(1) }
    }
    val maxWeekly = remember(taskStats.weeklyCompleted) {
        (taskStats.weeklyCompleted.maxOrNull() ?: 0).coerceAtLeast(1)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Today's to-do", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(
                            if (taskStats.todayTotal == 0) "Nothing scheduled for today" else "${taskStats.todayCompleted} of ${taskStats.todayTotal} finished",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            "${taskStats.todayPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { todayRatio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = palette.accentAmber,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TodoMiniMetricTile("Upcoming", "${taskStats.upcomingOpen}", "planned open", Modifier.weight(1f))
                    TodoMiniMetricTile("All-time", "${taskStats.totalCompleted}", "tasks done", Modifier.weight(1f))
                    TodoMiniMetricTile("Follow-through", "${taskStats.overallPercent}%", "${taskStats.totalTasks} total", Modifier.weight(1f))
                }
            }
        }

        LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("7-day tasks finished", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    Text(
                        "${taskStats.weeklyCompleted.sum()} this week",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentAmber
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(92.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    taskStats.weeklyCompleted.forEachIndexed { idx, count ->
                        val ratio = count.toFloat() / maxWeekly
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                "$count",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (count > 0) palette.pureWhite else palette.textMuted
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(ratio.coerceIn(0.18f, 1f))
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange)))
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                dayLabels.getOrElse(idx) { "" },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx == taskStats.weeklyCompleted.lastIndex) palette.accentAmber else palette.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoMiniMetricTile(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.pureWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

internal fun taskEffectiveDate(task: Task, zone: ZoneId = ZoneId.systemDefault()): LocalDate? =
    task.dueAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        ?: task.createdEpochDay.takeIf { it > 0L }?.let(LocalDate::ofEpochDay)

internal fun filterVisibleTasks(
    tasks: List<Task>,
    selected: LocalDate,
    today: LocalDate,
    showAllTasks: Boolean,
    zone: ZoneId = ZoneId.systemDefault()
): List<Task> {
    val filtered = if (showAllTasks) {
        tasks.filter { task ->
            val effective = taskEffectiveDate(task, zone)
            effective != null && !effective.isBefore(today)
        }
    } else {
        tasks.filter { task ->
            taskEffectiveDate(task, zone) == selected
        }
    }
    return filtered.sortedBy { it.completed }
}

@Composable
private fun HabitProgressPopupCard(
    dayLabel: String,
    percent: Int,
    completedHabits: List<Habit>,
    remainingHabits: List<Habit>,
    completedTasks: List<Task>,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    val visibleState = remember { MutableTransitionState(false) }.apply { targetState = true }
    val cardShape = RoundedCornerShape(24.dp)

    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(160)) + scaleIn(
            initialScale = 0.86f,
            transformOrigin = TransformOrigin(0.92f, 0f),
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        )
    ) {
        Surface(
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.accentRimBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .widthIn(min = 248.dp, max = 304.dp)
                .heightIn(max = 340.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(palette.modalGradient, cardShape)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$dayLabel Summary",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.obsidian,
                            border = BorderStroke(1.dp, palette.accentRimBorder)
                        ) {
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = "Close summary", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                val totalHabits = completedHabits.size + remainingHabits.size
                SectionLabel("Completed Habits · ${completedHabits.size}/$totalHabits", color = palette.accentAmber)
                if (completedHabits.isEmpty()) {
                    Text(
                        text = if (totalHabits == 0) "No habits scheduled for this day." else "None completed yet — tap a card to start.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        completedHabits.forEach { h ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(15.dp))
                                Text(
                                    text = "${h.emoji} ${h.name.capitalizeFirst()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (remainingHabits.isNotEmpty()) {
                    SectionLabel("Remaining · ${remainingHabits.size}", color = palette.textSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        remainingHabits.forEach { h ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .border(1.2.dp, palette.textMuted, CircleShape)
                                )
                                Text(
                                    text = "${h.emoji} ${h.name.capitalizeFirst()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                SectionLabel("Completed To-Do · ${completedTasks.size}", color = palette.accentAmber)
                if (completedTasks.isEmpty()) {
                    Text(
                        text = "No tasks completed yet for this day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        completedTasks.forEach { t ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = palette.accentAmber, modifier = Modifier.size(15.dp))
                                Text(
                                    text = t.title.capitalizeFirst(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
