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
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.habitflow.R
import com.example.habitflow.data.*
import com.example.habitflow.widget.WidgetDestination
import com.example.habitflow.widget.WidgetNavRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private val bottomBarItems = listOf("Habits", "To-Do", "Progress", "Mindset")
private val streakMilestoneIds = setOf("seven", "thirty", "week")
private val habitMenuItems = listOf("View insights", "Edit habit", "Archive habit", "Delete habit")
private val statsSubTabs = listOf("Habits", "To-Do", "Badges")
private val FullPillShape = RoundedCornerShape(50)
private val HabitCardTopSheenBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.09f), Color.Transparent)
)
private val shortMonthDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

private data class WeekDayMeta(
    val date: LocalDate,
    val epochDay: Long,
    val label: String,
    val isSelected: Boolean,
    val isFuture: Boolean
)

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
fun AppRoot(
    vm: HabitViewModel,
    widgetNavRequest: WidgetNavRequest? = null,
    onConsumeWidgetNav: (Long) -> Unit = {}
) {
    val readerVm: ReaderViewModel = viewModel()
    val readerBadgeFlow = remember(readerVm) {
        readerVm.timerState
            .map { it.isActive || it.lastCompletion != null }
            .distinctUntilChanged()
    }
    val readerBadgeActive by readerBadgeFlow.collectAsStateWithLifecycle(
        initialValue = readerVm.timerState.value.let { it.isActive || it.lastCompletion != null }
    )
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm, readerVm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshDate()
                readerVm.refreshDate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(vm, readerVm) {
        while (true) {
            val zone = ZoneId.systemDefault()
            val nextMidnightMs = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val waitMs = (nextMidnightMs - System.currentTimeMillis() + 500L).coerceAtLeast(1_000L)
            delay(waitMs)
            vm.refreshDate()
            readerVm.refreshDate()
        }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var showReader by rememberSaveable { mutableStateOf(false) }
    var showHabitCreator by remember { mutableStateOf(false) }
    var habitSessionId by remember { mutableIntStateOf(0) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var habitInitialDate by remember { mutableStateOf<LocalDate?>(null) }
    var prefillHabit by remember { mutableStateOf<Habit?>(null) }
    var showTaskCreator by remember { mutableStateOf(false) }
    var taskSessionId by remember { mutableIntStateOf(0) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var taskInitialDate by remember { mutableStateOf<LocalDate?>(null) }
    var prefillTaskTitle by remember { mutableStateOf<String?>(null) }
    var deleteHabitFromCreator by remember { mutableStateOf<Habit?>(null) }
    var deleteTaskFromCreator by remember { mutableStateOf<Task?>(null) }
    var pendingMindsetQuoteId by remember { mutableStateOf<String?>(null) }
    val profileTransition = remember { MutableTransitionState(false) }.apply { targetState = showProfile }
    val readerTransition = remember { MutableTransitionState(false) }.apply { targetState = showReader }
    val habitTransition = remember { MutableTransitionState(false) }.apply { targetState = showHabitCreator }
    val taskTransition = remember { MutableTransitionState(false) }.apply { targetState = showTaskCreator }
    val overlayBusy =
        profileTransition.currentState || profileTransition.targetState || !profileTransition.isIdle ||
        readerTransition.currentState || readerTransition.targetState || !readerTransition.isIdle ||
        habitTransition.currentState || habitTransition.targetState || !habitTransition.isIdle ||
        taskTransition.currentState || taskTransition.targetState || !taskTransition.isIdle

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val settingsPrefs = remember(context) { context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val appDataLoaded by vm.dataLoaded.collectAsStateWithLifecycle()
    val trackedHabits by vm.habits.collectAsStateWithLifecycle()
    val habitAchievements by vm.habitAchievements.collectAsStateWithLifecycle()
    val globalMilestones by vm.achievements.collectAsStateWithLifecycle()
    val seenStore = remember(context) { SeenAchievementsStore(context.applicationContext) }
    var celebrationQueue by remember { mutableStateOf<List<AchievementCelebration>>(emptyList()) }

    LaunchedEffect(appDataLoaded, trackedHabits, habitAchievements, globalMilestones) {
        if (!appDataLoaded || globalMilestones.isEmpty()) return@LaunchedEffect
        if (trackedHabits.any { !it.archived } && habitAchievements.isEmpty()) return@LaunchedEffect
        if (!seenStore.isSeeded()) {
            val allUnlockedKeys = buildSet {
                habitAchievements.forEach { g ->
                    g.badges.filter { it.unlocked }.forEach { add(it.id) }
                }
                globalMilestones.filter { it.unlocked }.forEach { add("milestone_${it.id}") }
            }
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

    LaunchedEffect(widgetNavRequest?.requestId) {
        val req = widgetNavRequest ?: return@LaunchedEffect
        vm.refreshDate()
        readerVm.refreshDate()
        showProfile = false
        showReader = false
        showHabitCreator = false
        showTaskCreator = false
        when (req.destination) {
            WidgetDestination.HABITS -> tab = 0
            WidgetDestination.HABITS_CREATE -> {
                tab = 0
                editingHabit = null
                habitInitialDate = vm.today.value
                prefillHabit = null
                habitSessionId++
                showHabitCreator = true
            }
            WidgetDestination.TASKS -> tab = 1
            WidgetDestination.TASKS_CREATE -> {
                tab = 1
                editingTask = null
                taskInitialDate = vm.today.value
                prefillTaskTitle = null
                taskSessionId++
                showTaskCreator = true
            }
            WidgetDestination.MINDSET -> {
                tab = 3
                pendingMindsetQuoteId = req.quoteId
            }
        }
        onConsumeWidgetNav(req.requestId)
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
                    .drawWithCache {
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(palette.ambientGlow, Color.Transparent),
                            center = Offset(size.width * 0.20f, size.height * 0.06f),
                            radius = (size.width * 0.90f).coerceAtLeast(1f)
                        )
                        onDrawBehind { drawCircle(brush = glowBrush) }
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
                        val openProfileSafe = { if (!overlayBusy) showProfile = true }
                        val openReaderSafe = { if (!overlayBusy) showReader = true }
                        when (currentTab) {
                            0 -> HabitsScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe,
                                onOpenReader = openReaderSafe,
                                readerTimerActive = readerBadgeActive,
                                onOpenHabitCreator = { habitToEdit, initialDate ->
                                    if (!showProfile && !showReader && !showHabitCreator && !showTaskCreator) {
                                        editingHabit = habitToEdit
                                        habitInitialDate = initialDate
                                        prefillHabit = null
                                        habitSessionId++
                                        showHabitCreator = true
                                    }
                                }
                            )
                            1 -> TasksScreen(
                                vm = vm,
                                onOpenProfile = openProfileSafe,
                                onOpenReader = openReaderSafe,
                                readerTimerActive = readerBadgeActive,
                                onOpenTaskCreator = { taskToEdit, initialDate ->
                                    if (!showProfile && !showReader && !showHabitCreator && !showTaskCreator) {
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
                                pendingQuoteId = pendingMindsetQuoteId,
                                onConsumePendingQuote = { pendingMindsetQuoteId = null },
                                onCreateHabit = { draft ->
                                    if (!showProfile && !showReader && !showHabitCreator && !showTaskCreator) {
                                        editingHabit = null
                                        habitInitialDate = null
                                        prefillHabit = draft
                                        habitSessionId++
                                        showHabitCreator = true
                                    }
                                },
                                onCreateTask = { title ->
                                    if (!showProfile && !showReader && !showHabitCreator && !showTaskCreator) {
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
            BackHandler(enabled = showProfile && !showHabitCreator && !showTaskCreator && !showReader) {
                showProfile = false
            }
            Box(Modifier.fillMaxSize()) {
                OverlayTouchBarrier()
                ProfileScreen(vm, onBack = { showProfile = false })
            }
        }
        AnimatedVisibility(
            visibleState = readerTransition,
            enter = fadeIn() + slideInVertically { it / 12 },
            exit = fadeOut() + slideOutVertically { it / 12 }
        ) {
            Box(Modifier.fillMaxSize()) {
                OverlayTouchBarrier()
                ReaderOverlayScreen(
                    habitVm = vm,
                    readerVm = readerVm,
                    backHandlerEnabled = showReader && !showHabitCreator && !showTaskCreator && !showProfile,
                    onCreateReadingHabit = { draft ->
                        if (!showProfile && !showHabitCreator && !showTaskCreator) {
                            editingHabit = null
                            habitInitialDate = null
                            prefillHabit = draft
                            habitSessionId++
                            showHabitCreator = true
                        }
                    },
                    onBack = { showReader = false }
                )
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
                        initialDate = habitInitialDate,
                        prefill = prefillHabit,
                        backHandlerEnabled = showHabitCreator,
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
                        backHandlerEnabled = showTaskCreator,
                        onDismiss = { showTaskCreator = false },
                        onSave = { vm.saveTask(it); showTaskCreator = false },
                        onDelete = { showTaskCreator = false; deleteTaskFromCreator = it }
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
            text = { Text("${h.name.capitalizeFirst()} and its history will be permanently deleted.") },
            confirmButton = { TextButton(onClick = { vm.deleteHabit(h); deleteHabitFromCreator = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteHabitFromCreator = null }) { Text("Cancel") } }
        )
    }
    deleteTaskFromCreator?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTaskFromCreator = null },
            title = { Text("Delete task?") },
            text = { Text("${t.title.capitalizeFirst()} will be permanently deleted.") },
            confirmButton = { TextButton(onClick = { vm.deleteTask(t); deleteTaskFromCreator = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteTaskFromCreator = null }) { Text("Cancel") } }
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
                isStreak = milestone.id in streakMilestoneIds,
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
    val items = bottomBarItems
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
            val indicatorOffsetState = animateDpAsState(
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
                    .offset { IntOffset(indicatorOffsetState.value.roundToPx(), 0) }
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
                    val iconScaleState = animateFloatAsState(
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
                                .graphicsLayer {
                                    val s = iconScaleState.value
                                    scaleX = s
                                    scaleY = s
                                },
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

/** Generates a bounded date strip window so picking a distant calendar year never allocates thousands of items. */
private fun buildDateStripWindow(
    today: LocalDate,
    selected: LocalDate,
    pastDays: Long,
    futureDays: Long,
    maxSpanDays: Long = 120L
): List<LocalDate> {
    val defaultStart = today.minusDays(pastDays)
    val defaultEnd = today.plusDays(futureDays)
    val desiredStart = minOf(defaultStart, selected.minusDays(7))
    val desiredEnd = maxOf(defaultEnd, selected.plusDays(14))
    val (start, end) = if (ChronoUnit.DAYS.between(desiredStart, desiredEnd) > maxSpanDays) {
        selected.minusDays(30) to selected.plusDays(30)
    } else {
        desiredStart to desiredEnd
    }
    val count = ChronoUnit.DAYS.between(start, end).toInt().coerceAtLeast(0)
    return (0..count).map { start.plusDays(it.toLong()) }
}

@Composable
fun HabitsScreen(
    vm: HabitViewModel,
    onOpenProfile: () -> Unit = {},
    onOpenReader: () -> Unit = {},
    readerTimerActive: Boolean = false,
    onOpenHabitCreator: (Habit?, LocalDate?) -> Unit = { _, _ -> }
) {
    val palette = PebbleTheme.palette
    val profile = rememberProfileIdentity()
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var hapticsEnabled by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var compactMode by remember { mutableStateOf(prefs.isHabitsCompact()) }
    DisposableEffect(prefs) {
        fun syncPrefs() {
            hapticsEnabled = prefs.getBoolean("haptics", true)
            soundEnabled = prefs.getBoolean("sound", true)
            compactMode = prefs.isHabitsCompact()
        }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                null -> syncPrefs()
                "haptics" -> hapticsEnabled = prefs.getBoolean("haptics", true)
                "sound" -> soundEnabled = prefs.getBoolean("sound", true)
                PREF_COMPACT_HABITS, PREF_COMPACT_MODE_LEGACY -> compactMode = prefs.isHabitsCompact()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        syncPrefs()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var soundReady by remember { mutableStateOf(false) }
    var soundId by remember { mutableIntStateOf(0) }
    var soundPool by remember { mutableStateOf<SoundPool?>(null) }
    DisposableEffect(soundEnabled, context) {
        if (!soundEnabled) {
            soundReady = false
            soundId = 0
            soundPool = null
            onDispose {}
        } else {
            val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            ).build()
            var loadedId = 0
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (sampleId == loadedId) soundReady = status == 0
            }
            loadedId = pool.load(context.applicationContext, R.raw.task_complete, 1)
            soundId = loadedId
            soundPool = pool
            onDispose {
                soundReady = false
                soundId = 0
                soundPool = null
                pool.setOnLoadCompleteListener(null)
                pool.release()
            }
        }
    }
    fun playCompletionSound() {
        val activePool = soundPool
        if (soundReady && soundEnabled && activePool != null && soundId != 0) {
            activePool.play(soundId, 0.65f, 0.65f, 1, 0, 1f)
        }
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
    var detailHabitId by rememberSaveable { mutableStateOf<Long?>(null) }
    val detailHabit = remember(detailHabitId, habits) { habits.firstOrNull { it.id == detailHabitId && !it.archived } }
    var delete by remember { mutableStateOf<Habit?>(null) }
    var pickHomeDate by remember { mutableStateOf(false) }
    var showViewHelp by remember { mutableStateOf(false) }
    var showProgressPopup by remember { mutableStateOf(false) }
    val zone = remember { ZoneId.systemDefault() }
    val visible = remember(habits, selected) { habits.filter { !it.archived && scheduled(it, selected) } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    val completedAtLookup = remember(entries) {
        entries.mapNotNull { e ->
            if (e.completedAt != null && e.completedAt > 0L) (e.habitId to e.epochDay) to e.completedAt else null
        }.toMap()
    }
    val habitAchievements by vm.habitAchievements.collectAsStateWithLifecycle()
    val overrides = remember { mutableStateMapOf<Pair<Long, Long>, Boolean>() }
    LaunchedEffect(entries, habits) {
        val activeIds = habits.asSequence().filterNot { it.archived }.map { it.id }.toSet()
        overrides.toMap().forEach { (key, value) ->
            if (key.first !in activeIds || (lookup[key] == 1) == value) overrides.remove(key)
        }
    }
    val selectedEpochDay = selected.toEpochDay()
    val habitPartition by remember(visible, lookup, selectedEpochDay) {
        derivedStateOf {
            visible.partition { overrides[it.id to selectedEpochDay] ?: (lookup[it.id to selectedEpochDay] == 1) }
        }
    }
    val completedHabits = habitPartition.first
    val remainingHabits = habitPartition.second
    val completed = completedHabits.size
    val selectedWeekDays = remember(selected, today) {
        (6 downTo 0).map { offset ->
            val d = selected.minusDays(offset.toLong())
            WeekDayMeta(
                date = d,
                epochDay = d.toEpochDay(),
                label = d.format(stripWeekdayFormatter).take(1),
                isSelected = offset == 0,
                isFuture = d.isAfter(today)
            )
        }
    }
    val completedTasksForDay = remember(tasks, selected, zone) {
        tasks.filter { it.completed && taskEffectiveDate(it, zone) == selected }
    }
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val days = remember(today, selected) {
        buildDateStripWindow(today = today, selected = selected, pastDays = 30L, futureDays = 14L)
    }
    val dayListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (days.indexOf(selected) - 2).coerceAtLeast(0)
    )
    var scrollRequest by remember { mutableIntStateOf(0) }
    LaunchedEffect(selected, days, scrollRequest) {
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
                            onClick = {
                                vm.refreshDate()
                                selected = LocalDate.now()
                                scrollRequest++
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
                        icon = Icons.Default.MenuBook,
                        contentDescription = "Reading library",
                        onClick = onOpenReader,
                        badgeDot = readerTimerActive
                    )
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
                                "${selected.format(headerDateFormatter)} · $completed/${visible.size}"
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
                                    dayLabel = if (selected == today) "Today's" else selected.format(shortMonthDayFormatter),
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
                    onSelectDate = {
                        vm.refreshDate()
                        selected = it
                    }
                )
            }

            item(key = "view-toggle", contentType = "toggle") {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.QuestionMark,
                            contentDescription = "How habit cards work",
                            size = 30.dp,
                            iconSize = 14.dp,
                            onClick = { showViewHelp = true }
                        )
                        Text(
                            text = "Tap for details · Hold to finish",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Compact",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Switch(
                            checked = compactMode,
                            onCheckedChange = {
                                compactMode = it
                                prefs.edit().putBoolean(PREF_COMPACT_HABITS, it).apply()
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
                            "No habits scheduled for this day. Tap + to build a new habit.",
                            "✦"
                        )
                    }
                }
            }

            val toggleHabitForSelected: (Habit, Boolean) -> Unit = { habit, currentDone ->
                if (!selected.isAfter(LocalDate.now())) {
                    val entryKey = habit.id to selected.toEpochDay()
                    val nextDone = !currentDone
                    overrides[entryKey] = nextDone
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (nextDone) playCompletionSound()
                    vm.setDone(habit.id, entryKey.second, nextDone)
                } else {
                    vm.refreshDate()
                }
            }
            val archiveHabit: (Habit) -> Unit = { habit ->
                if (detailHabitId == habit.id) detailHabitId = null
                vm.saveHabit(habit.copy(archived = true))
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    if (snackbar.showSnackbar("Habit archived", actionLabel = "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                        vm.saveHabit(habit.copy(archived = false))
                    }
                }
            }

            items(visible, key = { "habit-${it.id}" }, contentType = { "habit" }) { h ->
                val key = h.id to selectedEpochDay
                val done = overrides[key] ?: (lookup[key] == 1)
                val finishedAtText = remember(done, completedAtLookup[key], zone) {
                    if (!done) null
                    else completedAtLookup[key]?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime().format(habitTimeFormatter) }
                }
                val weekDots by remember(h, selectedWeekDays, lookup, compactMode) {
                    derivedStateOf {
                        if (compactMode) emptyList()
                        else selectedWeekDays.map { meta ->
                            val k = h.id to meta.epochDay
                            HabitWeekDot(
                                label = meta.label,
                                done = overrides[k] ?: (lookup[k] == 1),
                                scheduled = scheduled(h, meta.date),
                                isSelected = meta.isSelected,
                                isFuture = meta.isFuture
                            )
                        }
                    }
                }
                HabitCard(
                    h = h,
                    dayKey = selectedEpochDay,
                    isToday = selected == today,
                    done = done,
                    finishedAtText = finishedAtText,
                    future = selected.isAfter(today),
                    streak = streaks[h.id]?.current ?: 0,
                    weekDots = weekDots,
                    compact = compactMode,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.animateItem(),
                    onToggle = { toggleHabitForSelected(h, done) },
                    onOpenDetail = { detailHabitId = h.id },
                    onEdit = { onOpenHabitCreator(h, null) },
                    onHistory = { detailHabitId = h.id },
                    onArchive = { archiveHabit(h) },
                    onDelete = { delete = h }
                )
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
            contentDescription = "Add habit",
            onClick = { onOpenHabitCreator(null, selected) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
        )

        AnimatedVisibility(
            visible = detailHabit != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 8 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 8 }
        ) {
            detailHabit?.let { h ->
                val detailKey = h.id to selected.toEpochDay()
                val detailDone = overrides[detailKey] ?: (lookup[detailKey] == 1)
                val group = remember(h.id, habitAchievements) {
                    habitAchievements.firstOrNull { it.habit.id == h.id }
                }
                HabitDetailSheet(
                    habit = h,
                    entries = entries,
                    selectedDate = selected,
                    today = today,
                    doneOnSelected = detailDone,
                    achievementGroup = group,
                    backHandlerEnabled = detailHabit != null,
                    onToggleSelected = {
                        if (!selected.isAfter(LocalDate.now())) {
                            val nextDone = !detailDone
                            overrides[detailKey] = nextDone
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (nextDone) playCompletionSound()
                            vm.setDone(h.id, detailKey.second, nextDone)
                        } else {
                            vm.refreshDate()
                        }
                    },
                    onEdit = {
                        detailHabitId = null
                        onOpenHabitCreator(h, null)
                    },
                    onArchive = {
                        detailHabitId = null
                        vm.saveHabit(h.copy(archived = true))
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            if (snackbar.showSnackbar("Habit archived", actionLabel = "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                                vm.saveHabit(h.copy(archived = false))
                            }
                        }
                    },
                    onDelete = {
                        detailHabitId = null
                        delete = h
                    },
                    onDismiss = { detailHabitId = null }
                )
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
    delete?.let { h ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete habit?") },
            text = { Text("${h.name.capitalizeFirst()} and its history will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (detailHabitId == h.id) detailHabitId = null
                        vm.deleteHabit(h)
                        delete = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }
        )
    }
    if (showViewHelp) {
        AlertDialog(
            onDismissRequest = { showViewHelp = false },
            title = { Text("Habit cards") },
            text = { Text("Tap the round button or press and hold anywhere on a habit card to mark it complete or undo it. Tap anywhere else on the card to open its progress, finish times, graphs, and badges.") },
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
    GlassHabitIconCircle(
        iconValue = emoji,
        size = if (compact) 38.dp else 44.dp,
        iconSize = if (compact) 18.dp else 20.dp,
        highlighted = done
    )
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

data class HabitWeekDot(
    val label: String,
    val done: Boolean,
    val scheduled: Boolean,
    val isSelected: Boolean,
    val isFuture: Boolean
)

@Composable
private fun HabitCompletionOrb(
    done: Boolean,
    future: Boolean,
    scaleProvider: () -> Float,
    showHoldRing: Boolean,
    holdProgressProvider: () -> Float,
    habitName: String,
    size: Dp,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (done) palette.pureWhite else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(220),
        label = "habit orb bg"
    )
    val ringColor = if (done) palette.accentAmber else palette.pureWhite
    Box(
        modifier = Modifier
            .size(size + 6.dp)
            .graphicsLayer {
                val s = scaleProvider()
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center
    ) {
        if (showHoldRing) {
            Canvas(Modifier.fillMaxSize()) {
                val progress = holdProgressProvider().coerceIn(0f, 1f)
                if (progress > 0.01f) {
                    val stroke = 2.6.dp.toPx()
                    val pad = stroke / 2f
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(this.size.width - stroke, this.size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }
        Surface(
            onClick = onClick,
            enabled = !future,
            shape = CircleShape,
            color = bgColor,
            border = if (done || showHoldRing) null else BorderStroke(1.5.dp, palette.accentRimBorder),
            shadowElevation = if (done) 4.dp else 0.dp,
            modifier = Modifier.size(size)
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
                            else -> Icons.Default.Check
                        },
                        contentDescription = if (isDone) "Undo $habitName" else "Complete $habitName",
                        tint = when {
                            future -> palette.pureWhite.copy(alpha = 0.40f)
                            isDone -> palette.obsidian
                            else -> palette.pureWhite.copy(alpha = 0.52f)
                        },
                        modifier = Modifier.size(if (size >= 40.dp) 20.dp else 17.dp)
                    )
                }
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
            color = Color.Transparent,
            modifier = Modifier.size(if (compact) 28.dp else 30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options for $habitName",
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            habitMenuItems.forEachIndexed { i, label ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        menu = false
                        when (i) { 0 -> onHistory(); 1 -> onEdit(); 2 -> onArchive(); else -> onDelete() }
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
    isToday: Boolean = true,
    done: Boolean,
    finishedAtText: String? = null,
    future: Boolean,
    streak: Int,
    weekDots: List<HabitWeekDot> = emptyList(),
    compact: Boolean = false,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit = {},
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PebbleTheme.palette
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pulse = remember { Animatable(1f) }
    val holdProgress = remember(h.id, dayKey) { Animatable(0f) }
    var isHolding by remember(h.id, dayKey) { mutableStateOf(false) }
    var wasDone by remember(h.id, dayKey) { mutableStateOf(done) }

    LaunchedEffect(dayKey, done) {
        if (done != wasDone) {
            wasDone = done
            pulse.snapTo(1f)
            pulse.animateTo(0.96f, tween(70))
            pulse.animateTo(1.015f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            pulse.animateTo(1f, tween(120))
        }
    }

    val holdScaleState = animateFloatAsState(
        targetValue = if (isHolding) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "habit hold scale"
    )
    val doneFractionState = animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = tween(260),
        label = "habit done morph"
    )
    val iconScaleState = animateFloatAsState(
        targetValue = when {
            isHolding -> 1.12f
            done -> 1.06f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "habit check scale"
    )
    val showHoldRing by remember(h.id, dayKey) { derivedStateOf { holdProgress.value > 0.01f } }
    val cornerRadius by animateDpAsState(
        targetValue = if (compact) 24.dp else 26.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "habit card corner"
    )
    val cardShape = RoundedCornerShape(cornerRadius)
    val cardAlpha = if (future && !done) 0.82f else 1f
    val displayName = remember(h.name) { h.name.capitalizeFirst() }
    val reminderLabel = remember(h.reminderMinutes) {
        h.reminderMinutes?.coerceIn(0, 1439)?.let { LocalTime.of(it / 60, it % 60).format(habitTimeFormatter) }
    }
    val subtitleText = when {
        isHolding && !done -> "Hold to complete…"
        isHolding && done -> "Hold to undo…"
        done && finishedAtText != null -> "Done at $finishedAtText"
        done -> if (isToday) "Completed today" else "Completed"
        future -> "Scheduled ahead"
        else -> listOfNotNull(
            h.cue.trim().takeIf { it.isNotEmpty() },
            reminderLabel
        ).joinToString(" · ")
    }
    val subtitleColor = when {
        isHolding -> palette.pureWhite
        done -> palette.accentAmber.copy(alpha = 0.92f)
        else -> palette.textMuted
    }

    val currentOnToggle by rememberUpdatedState(onToggle)
    val currentOnOpenDetail by rememberUpdatedState(onOpenDetail)
    val currentFuture by rememberUpdatedState(future)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    // Press-and-hold fills across the whole card to complete; short tap opens the detail sheet.
    val holdAndTapModifier = Modifier.pointerInput(h.id, dayKey) {
        var activeHoldJob: Job? = null
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val downPos = down.position
            val slop = viewConfiguration.touchSlop
            var holdCompleted = false
            var movedOrCancelled = false
            activeHoldJob?.cancel()
            activeHoldJob = null
            var holdJob: Job? = null

            try {
                if (!currentFuture) {
                    holdJob = scope.launch {
                        delay(140L)
                        isHolding = true
                        holdProgress.snapTo(0f)
                        holdProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 440, easing = LinearOutSlowInEasing)
                        )
                        holdCompleted = true
                        isHolding = false
                        if (currentHaptics) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        currentOnToggle()
                        delay(70L)
                        holdProgress.animateTo(0f, tween(200))
                    }
                    activeHoldJob = holdJob
                }

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) {
                        movedOrCancelled = true
                        break
                    }
                    val dx = change.position.x - downPos.x
                    val dy = change.position.y - downPos.y
                    if (dx * dx + dy * dy > slop * slop) {
                        movedOrCancelled = true
                        break
                    }
                    if (change.changedToUpIgnoreConsumed()) {
                        break
                    }
                }

                if (!holdCompleted) {
                    val reachedProgress = holdProgress.value
                    holdJob?.cancel()
                    isHolding = false
                    if (reachedProgress > 0f) {
                        activeHoldJob = scope.launch {
                            holdProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        }
                    }
                    if (!movedOrCancelled && reachedProgress < 0.18f) {
                        currentOnOpenDetail()
                    }
                }
            } finally {
                if (!holdCompleted) {
                    holdJob?.cancel()
                    isHolding = false
                }
            }
        }
    }

    val fillBrush = remember(palette, done) {
        if (done) {
            Brush.horizontalGradient(
                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f))
            )
        } else {
            Brush.horizontalGradient(
                listOf(
                    palette.accentOrange.copy(alpha = 0.58f),
                    palette.accentAmber.copy(alpha = 0.44f)
                )
            )
        }
    }

    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (done || isHolding) 1.2.dp else 1.dp,
            brush = if (done || isHolding) palette.accentRimBorder else palette.glassSubtleBorder
        ),
        shadowElevation = if (done) 4.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val totalScale = pulse.value * holdScaleState.value
                scaleX = totalScale
                scaleY = totalScale
                alpha = cardAlpha
            }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                .background(palette.glassSmokedFill, cardShape)
                .drawBehind {
                    val df = doneFractionState.value
                    val sheenAlpha = (1f - df).coerceIn(0f, 1f)
                    if (sheenAlpha > 0.001f) {
                        drawRect(brush = HabitCardTopSheenBrush, alpha = sheenAlpha)
                    }
                    val doneAlpha = (df * 0.88f).coerceIn(0f, 1f)
                    if (doneAlpha > 0.001f) {
                        drawRect(color = palette.obsidian, alpha = doneAlpha)
                    }
                    val frac = holdProgress.value.coerceIn(0f, 1f)
                    if (frac > 0.005f) {
                        val fillWidth = size.width * frac
                        drawRect(
                            brush = fillBrush,
                            topLeft = Offset.Zero,
                            size = Size(fillWidth, size.height)
                        )
                        // Subtle bright leading edge while filling
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f * (1f - frac * 0.3f)),
                            start = Offset(fillWidth, 0f),
                            end = Offset(fillWidth, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
        ) {
            if (compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .defaultMinSize(minHeight = 62.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(holdAndTapModifier)
                            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HabitEmojiTile(emoji = h.emoji, done = done, compact = true)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (done) palette.pureWhite.copy(alpha = 0.72f) else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isHolding || (done && finishedAtText != null)) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (streak > 0) {
                            Text(
                                text = "⚡$streak",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentAmber,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                        }
                        HabitCompletionOrb(
                            done = done,
                            future = future,
                            scaleProvider = { iconScaleState.value },
                            showHoldRing = showHoldRing,
                            holdProgressProvider = { holdProgress.value },
                            habitName = displayName,
                            size = 34.dp,
                            onClick = onToggle
                        )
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(holdAndTapModifier)
                            .padding(start = 16.dp, top = 15.dp, bottom = 15.dp, end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HabitEmojiTile(emoji = h.emoji, done = done, compact = false)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (done) palette.pureWhite.copy(alpha = 0.74f) else palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (subtitleText.isNotEmpty()) {
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subtitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (h.identity.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.accentAmber.copy(alpha = 0.85f))
                                )
                                Text(
                                    text = "Becoming ${h.identity.trim()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (weekDots.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                weekDots.forEach { dot ->
                                    val dotBg = when {
                                        dot.done -> Color(0xFF52D17A)
                                        dot.isSelected && !dot.isFuture -> Color.White.copy(alpha = 0.28f)
                                        dot.scheduled && !dot.isFuture -> Color.White.copy(alpha = 0.14f)
                                        else -> Color.White.copy(alpha = 0.05f)
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 16.dp, height = 6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(dotBg)
                                        )
                                        Text(
                                            text = dot.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = if (dot.isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (dot.isSelected) palette.textPrimary else palette.textMuted.copy(alpha = 0.7f),
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (streak > 0) {
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = "⚡${streak}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentAmber,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 12.dp, top = 12.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        HabitCompletionOrb(
                            done = done,
                            future = future,
                            scaleProvider = { iconScaleState.value },
                            showHoldRing = showHoldRing,
                            holdProgressProvider = { holdProgress.value },
                            habitName = displayName,
                            size = 42.dp,
                            onClick = onToggle
                        )
                        HabitMenuButton(
                            habitName = displayName,
                            compact = false,
                            onEdit = onEdit,
                            onHistory = onHistory,
                            onArchive = onArchive,
                            onDelete = onDelete
                        )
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
            val pillScaleState = animateFloatAsState(
                targetValue = if (chosen) 1.04f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "date pill scale"
            )
            val weekdayLabel = remember(date) { date.format(stripWeekdayFormatter) }
            Surface(
                onClick = { onSelectDate(date) },
                shape = FullPillShape,
                color = bgColor,
                contentColor = palette.pureWhite,
                border = BorderStroke(1.dp, if (chosen) palette.accentRimBorder else palette.glassSubtleBorder),
                shadowElevation = if (chosen) 3.dp else 0.dp,
                modifier = Modifier
                    .widthIn(min = 54.dp)
                    .graphicsLayer {
                        val s = pillScaleState.value
                        scaleX = s
                        scaleY = s
                    }
            ) {
                Column(
                    modifier = Modifier
                        .then(if (chosen) Modifier else Modifier.background(palette.glassFill, FullPillShape))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        weekdayLabel,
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
            color = Color.Transparent,
            modifier = Modifier.size(if (compact) 28.dp else 30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options for $taskTitle",
                    tint = palette.textMuted,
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

private enum class TaskDayFilter(val label: String) {
    ALL("All"),
    OPEN("Open"),
    DONE("Done")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    vm: HabitViewModel,
    onOpenProfile: () -> Unit = {},
    onOpenReader: () -> Unit = {},
    readerTimerActive: Boolean = false,
    onOpenTaskCreator: (Task?, LocalDate?) -> Unit = { _, _ -> }
) {
    val palette = PebbleTheme.palette
    val profile = rememberProfileIdentity()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val taskLogs by vm.taskLogs.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(today) }
    var trackedToday by rememberSaveable { mutableStateOf(today) }
    LaunchedEffect(today) {
        if (selected == trackedToday) selected = today
        trackedToday = today
    }
    var dayFilter by rememberSaveable { mutableStateOf(TaskDayFilter.ALL) }
    var showUpcoming by rememberSaveable { mutableStateOf(false) }
    var detailTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailOccurrenceEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    val detailTask = remember(detailTaskId, tasks) { tasks.firstOrNull { it.id == detailTaskId } }
    var pickTaskDate by remember { mutableStateOf(false) }
    var showTaskHelp by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var hapticsEnabled by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    var compactMode by remember { mutableStateOf(prefs.isTasksCompact()) }
    DisposableEffect(prefs) {
        fun syncPrefs() {
            soundEnabled = prefs.getBoolean("sound", true)
            hapticsEnabled = prefs.getBoolean("haptics", true)
            compactMode = prefs.isTasksCompact()
        }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                null -> syncPrefs()
                "sound" -> soundEnabled = prefs.getBoolean("sound", true)
                "haptics" -> hapticsEnabled = prefs.getBoolean("haptics", true)
                PREF_COMPACT_TASKS, PREF_COMPACT_MODE_LEGACY -> compactMode = prefs.isTasksCompact()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        syncPrefs()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var soundReady by remember { mutableStateOf(false) }
    var soundId by remember { mutableIntStateOf(0) }
    var soundPool by remember { mutableStateOf<SoundPool?>(null) }
    DisposableEffect(soundEnabled, context) {
        if (!soundEnabled) {
            soundReady = false
            soundId = 0
            soundPool = null
            onDispose {}
        } else {
            val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            ).build()
            var loadedId = 0
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (sampleId == loadedId) soundReady = status == 0
            }
            loadedId = pool.load(context.applicationContext, R.raw.task_complete, 1)
            soundId = loadedId
            soundPool = pool
            onDispose {
                soundReady = false
                soundId = 0
                soundPool = null
                pool.setOnLoadCompleteListener(null)
                pool.release()
            }
        }
    }
    // Optimistic completion overrides prevent double-taps from re-playing sound or sending stale values.
    val taskOverrides = remember { mutableStateMapOf<Long, Boolean>() }
    val slotOverrides = remember { mutableStateMapOf<Triple<Long, Long, Int>, Boolean>() }
    val taskSlotLookup = remember(taskLogs) {
        val map = HashMap<Triple<Long, Long, Int>, Boolean>(taskLogs.size * 2)
        for (log in taskLogs) {
            if (log.status == 1) map[Triple(log.taskId, log.epochDay, log.slotIndex)] = true
        }
        map
    }
    val totalCompletedSlotsByTask = remember(taskLogs) {
        val counts = HashMap<Long, Int>()
        for (log in taskLogs) {
            if (log.status == 1) counts[log.taskId] = (counts[log.taskId] ?: 0) + 1
        }
        counts
    }
    LaunchedEffect(tasks) {
        val byId = tasks.associateBy { it.id }
        taskOverrides.toMap().forEach { (id, value) ->
            val current = byId[id]
            if (current == null || current.completed == value) taskOverrides.remove(id)
        }
    }
    LaunchedEffect(taskLogs, tasks) {
        val validIds = tasks.mapTo(HashSet()) { it.id }
        slotOverrides.toMap().forEach { (key, value) ->
            val current = taskSlotLookup[key] == true
            if (key.first !in validIds || current == value) slotOverrides.remove(key)
        }
    }
    fun completedSlotsFor(task: Task, epochDay: Long): Set<Int> {
        val target = task.effectiveDailyTarget
        val result = HashSet<Int>(target)
        for (slot in 0 until target) {
            val key = Triple(task.id, epochDay, slot)
            val isDone = slotOverrides[key] ?: (taskSlotLookup[key] == true)
            if (isDone) result.add(slot)
        }
        return result
    }
    fun isTaskDoneOn(task: Task, epochDay: Long): Boolean =
        if (task.isRecurring) completedSlotsFor(task, epochDay).size >= task.effectiveDailyTarget
        else taskOverrides[task.id] ?: task.completed
    // Tracks per-task restore version so SwipeToDismissBox starts cleanly Settled after Undo.
    val restoreVersions = remember { mutableStateMapOf<Long, Int>() }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tasks, today) {
        nowMillis = System.currentTimeMillis()
    }
    LaunchedEffect(vm) {
        while (true) {
            delay(60_000L)
            vm.refreshDate()
            nowMillis = System.currentTimeMillis()
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deleteTask: (Task) -> Unit = { task ->
        if (detailTaskId == task.id) detailTaskId = null
        taskOverrides.remove(task.id)
        vm.deleteTask(task)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar("Task deleted", actionLabel = "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                restoreVersions[task.id] = (restoreVersions[task.id] ?: 0) + 1
                vm.saveTask(task)
            }
        }
    }
    val toggleTask: (Task, Boolean) -> Unit = { task, checked ->
        taskOverrides[task.id] = checked
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val activePool = soundPool
        if (checked && soundReady && soundEnabled && activePool != null && soundId != 0) {
            activePool.play(soundId, 0.65f, 0.65f, 1, 0, 1f)
        }
        vm.saveTask(task.copy(completed = checked))
    }
    val toggleTaskSlot: (Task, Long, Int, Boolean) -> Unit = { task, epochDay, slotIdx, done ->
        slotOverrides[Triple(task.id, epochDay, slotIdx)] = done
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val activePool = soundPool
        if (done && soundReady && soundEnabled && activePool != null && soundId != 0) {
            activePool.play(soundId, 0.65f, 0.65f, 1, 0, 1f)
        }
        vm.setTaskSlotDone(task, epochDay, slotIdx, done)
    }
    val toggleNextSlotForTask: (Task, Long) -> Unit = { task, epochDay ->
        val target = task.effectiveDailyTarget
        val doneSet = completedSlotsFor(task, epochDay)
        val nextPending = (0 until target).firstOrNull { it !in doneSet }
        if (nextPending != null) {
            slotOverrides[Triple(task.id, epochDay, nextPending)] = true
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val activePool = soundPool
            if (soundReady && soundEnabled && activePool != null && soundId != 0) {
                activePool.play(soundId, 0.65f, 0.65f, 1, 0, 1f)
            }
        } else {
            for (slot in 0 until target) {
                slotOverrides[Triple(task.id, epochDay, slot)] = false
            }
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        vm.toggleNextTaskSlot(task, epochDay)
    }
    val zone = remember { ZoneId.systemDefault() }
    val dueDateByTaskId = remember(tasks, zone) {
        tasks.mapNotNull { t -> t.dueAt?.let { t.id to Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } }.toMap()
    }
    val days = remember(today, selected) {
        buildDateStripWindow(today = today, selected = selected, pastDays = 7L, futureDays = 60L)
    }
    val markedDates = remember(tasks, taskSlotLookup, days, zone) {
        val set = HashSet<LocalDate>()
        val minEpoch = days.firstOrNull()?.toEpochDay() ?: today.toEpochDay()
        val maxEpoch = days.lastOrNull()?.toEpochDay() ?: today.toEpochDay()
        for (t in tasks) {
            if (t.isRecurring) {
                val start = maxOf(t.repeatStartEpochDay!!, minEpoch)
                val end = minOf(t.repeatEndEpochDay!!, maxEpoch)
                val target = t.effectiveDailyTarget
                for (d in start..end) {
                    if (!t.isScheduledOn(d)) continue
                    val doneCount = (0 until target).count { taskSlotLookup[Triple(t.id, d, it)] == true }
                    if (doneCount < target) set.add(LocalDate.ofEpochDay(d))
                }
            } else if (!t.completed) {
                taskEffectiveDate(t, zone)?.let(set::add)
            }
        }
        set
    }
    val pastOpenTasks = remember(tasks, today, zone) {
        tasks.mapNotNull { t ->
            if (t.isRecurring || t.completed) null
            else taskEffectiveDate(t, zone)?.takeIf { it.isBefore(today) }?.let { t to it }
        }
    }
    val earliestPastOpenDate = remember(pastOpenTasks) { pastOpenTasks.minOfOrNull { it.second } }
    val dayListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (days.indexOf(selected) - 2).coerceAtLeast(0)
    )
    var scrollRequest by remember { mutableIntStateOf(0) }
    LaunchedEffect(selected, showUpcoming, days, scrollRequest) {
        val idx = days.indexOf(selected)
        if (idx >= 0) dayListState.animateScrollToItem((idx - 2).coerceAtLeast(0))
    }

    // Strictly scoped to `selected` date when not in grouped Upcoming view.
    val selectedDayTasks = remember(tasks, selected, today, zone) {
        filterVisibleTasks(
            tasks = tasks,
            selected = selected,
            today = today,
            showAllTasks = false,
            zone = zone
        )
    }
    val upcomingGrouped = remember(tasks, taskSlotLookup, today, zone) {
        val grouped = sortedMapOf<LocalDate, MutableList<Task>>()
        val todayEpoch = today.toEpochDay()
        val horizonEnd = todayEpoch + 13L
        for (t in tasks) {
            if (t.isRecurring) {
                val start = maxOf(t.repeatStartEpochDay!!, todayEpoch)
                val end = minOf(t.repeatEndEpochDay!!, horizonEnd)
                for (d in start..end) {
                    if (t.isScheduledOn(d)) {
                        grouped.getOrPut(LocalDate.ofEpochDay(d)) { mutableListOf() }.add(t)
                    }
                }
            } else {
                val effective = taskEffectiveDate(t, zone)
                if (effective != null && !effective.isBefore(today)) {
                    grouped.getOrPut(effective) { mutableListOf() }.add(t)
                }
            }
        }
        grouped.map { (date, list) ->
            val epoch = date.toEpochDay()
            date to list.sortedBy { task ->
                if (task.isRecurring) {
                    val target = task.effectiveDailyTarget
                    (0 until target).all { taskSlotLookup[Triple(task.id, epoch, it)] == true }
                } else {
                    task.completed
                }
            }
        }
    }
    val selectedEpoch = selected.toEpochDay()
    val activeCount by remember(showUpcoming, upcomingGrouped, selectedDayTasks, selectedEpoch) {
        derivedStateOf {
            if (showUpcoming) {
                upcomingGrouped.sumOf { (date, list) ->
                    val ep = date.toEpochDay()
                    list.count { !isTaskDoneOn(it, ep) }
                }
            } else {
                selectedDayTasks.count { !isTaskDoneOn(it, selectedEpoch) }
            }
        }
    }
    val totalScopedCount by remember(showUpcoming, upcomingGrouped, selectedDayTasks) {
        derivedStateOf {
            if (showUpcoming) upcomingGrouped.sumOf { it.second.size } else selectedDayTasks.size
        }
    }
    val doneCount = (totalScopedCount - activeCount).coerceAtLeast(0)
    val visibleDayTasks by remember(selectedDayTasks, dayFilter, selectedEpoch) {
        derivedStateOf {
            selectedDayTasks
                .filter { task ->
                    val done = isTaskDoneOn(task, selectedEpoch)
                    when (dayFilter) {
                        TaskDayFilter.ALL -> true
                        TaskDayFilter.OPEN -> !done
                        TaskDayFilter.DONE -> done
                    }
                }
                .sortedBy { isTaskDoneOn(it, selectedEpoch) }
        }
    }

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
                            visible = selected != today || showUpcoming,
                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
                        ) {
                            LiquidGlassPill(
                                selected = false,
                                onClick = {
                                    vm.refreshDate()
                                    selected = LocalDate.now()
                                    showUpcoming = false
                                    scrollRequest++
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    "Today",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.pureWhite,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        LiquidGlassPill(
                            selected = showUpcoming,
                            onClick = { showUpcoming = !showUpcoming },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "Upcoming",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.pureWhite,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        LiquidGlassIconCircle(
                            icon = Icons.Default.MenuBook,
                            contentDescription = "Reading library",
                            onClick = onOpenReader,
                            badgeDot = readerTimerActive
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Event,
                            contentDescription = "Pick date",
                            onClick = { pickTaskDate = true },
                            badgeDot = selected != today && !showUpcoming
                        )
                    }
                    ScreenHeading(
                        eyebrow = when {
                            showUpcoming -> "Upcoming · $activeCount open · $doneCount done"
                            selected == today -> "Today · $activeCount open · $doneCount done"
                            else -> "${selected.format(headerDateFormatter)} · $activeCount open · $doneCount done"
                        },
                        title = "To-do list",
                        subtitle = profile.bio.trim().takeIf { it.isNotEmpty() }
                    )
                }
            }

            item(key = "task-dates", contentType = "week-dates") {
                ScrollableDateStrip(
                    days = days,
                    selected = selected,
                    today = today,
                    dayListState = dayListState,
                    activeSelection = !showUpcoming,
                    markedDates = markedDates,
                    onSelectDate = {
                        vm.refreshDate()
                        selected = it
                        showUpcoming = false
                    }
                )
            }

            item(key = "task-controls", contentType = "toggle") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (showUpcoming) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassIconCircle(
                                    icon = Icons.Default.QuestionMark,
                                    contentDescription = "How task cards work",
                                    size = 30.dp,
                                    iconSize = 14.dp,
                                    onClick = { showTaskHelp = true }
                                )
                                Text(
                                    text = "Grouped by date · Hold to finish",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            LazyRow(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item(key = "task-help-icon") {
                                    LiquidGlassIconCircle(
                                        icon = Icons.Default.QuestionMark,
                                        contentDescription = "How task cards work",
                                        size = 30.dp,
                                        iconSize = 14.dp,
                                        onClick = { showTaskHelp = true }
                                    )
                                }
                                items(TaskDayFilter.entries, key = { it.name }) { filter ->
                                    val count = when (filter) {
                                        TaskDayFilter.ALL -> selectedDayTasks.size
                                        TaskDayFilter.OPEN -> activeCount
                                        TaskDayFilter.DONE -> doneCount
                                    }
                                    LiquidGlassPill(
                                        selected = dayFilter == filter,
                                        onClick = { dayFilter = filter },
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (filter == TaskDayFilter.ALL) "All ($count)" else "${filter.label} ($count)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.pureWhite,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (pastOpenTasks.isNotEmpty() && earliestPastOpenDate != null) {
                                    item(key = "task-earlier-chip") {
                                        LiquidGlassPill(
                                            selected = selected.isBefore(today),
                                            onClick = {
                                                selected = earliestPastOpenDate
                                                dayFilter = TaskDayFilter.OPEN
                                                showUpcoming = false
                                                scrollRequest++
                                            },
                                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                "${pastOpenTasks.size} earlier",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFFFB2B8),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Compact", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            Switch(
                                checked = compactMode,
                                onCheckedChange = { compactMode = it; prefs.edit().putBoolean(PREF_COMPACT_TASKS, it).apply() },
                                colors = pebbleSwitchColors()
                            )
                        }
                    }
                }
            }

            if (showUpcoming) {
                if (upcomingGrouped.isEmpty()) {
                    item(key = "empty-upcoming", contentType = "heading") {
                        Box(Modifier.animateItem()) {
                            EmptyState(
                                title = "Nothing upcoming",
                                description = "Add a task and give your ideas a place to land.",
                                symbol = "✓"
                            )
                        }
                    }
                } else {
                    upcomingGrouped.forEach { (date, dayList) ->
                        val headerText = when (date) {
                            today -> "Today"
                            today.plusDays(1) -> "Tomorrow"
                            else -> date.format(headerDateFormatter)
                        }
                        item(key = "grp-${date.toEpochDay()}", contentType = "group-header") {
                            Box(Modifier.padding(top = 6.dp).animateItem()) {
                                SectionLabel("$headerText · ${dayList.size}", color = palette.accentAmber)
                            }
                        }
                        items(
                            items = dayList,
                            key = { "task-${it.id}-${date.toEpochDay()}-${restoreVersions[it.id] ?: 0}" },
                            contentType = { "task" }
                        ) { task ->
                            val occEpoch = date.toEpochDay()
                            val doneSlots = if (task.isRecurring) completedSlotsFor(task, occEpoch) else emptySet()
                            val isCompleted = isTaskDoneOn(task, occEpoch)
                            val dueDate = dueDateByTaskId[task.id]
                            val overdue = if (task.isRecurring) {
                                !isCompleted && (0 until task.effectiveDailyTarget).any { slot ->
                                    slot !in doneSlots && (task.slotTimeMillis(occEpoch, slot, zone)?.let { it < nowMillis } == true)
                                }
                            } else {
                                !isCompleted && task.dueAt != null && task.dueAt < nowMillis
                            }
                            TaskRow(
                                task = if (task.isRecurring) task else task.copy(completed = isCompleted),
                                compact = compactMode,
                                overdue = overdue,
                                isSameDayAsHeader = dueDate == date,
                                nowMillis = nowMillis,
                                hapticsEnabled = hapticsEnabled,
                                occurrenceEpochDay = if (task.isRecurring) occEpoch else null,
                                completedSlots = doneSlots,
                                onToggleSlot = if (task.isRecurring) {
                                    { slotIdx, done -> toggleTaskSlot(task, occEpoch, slotIdx, done) }
                                } else null,
                                modifier = Modifier.animateItem(),
                                onOpenDetail = {
                                    detailTaskId = task.id
                                    detailOccurrenceEpoch = occEpoch
                                },
                                onEdit = { onOpenTaskCreator(task, dueDate ?: date) },
                                onDelete = { deleteTask(task) },
                                onCheckedChange = { checked ->
                                    if (task.isRecurring) toggleNextSlotForTask(task, occEpoch)
                                    else toggleTask(task, checked)
                                }
                            )
                        }
                    }
                }
            } else if (visibleDayTasks.isEmpty()) {
                item(key = "empty", contentType = "heading") {
                    Box(Modifier.animateItem()) {
                        EmptyState(
                            title = when {
                                selectedDayTasks.isNotEmpty() && dayFilter == TaskDayFilter.OPEN -> "All done!"
                                selectedDayTasks.isNotEmpty() && dayFilter == TaskDayFilter.DONE -> "None completed yet"
                                selected == today -> "A fresh start"
                                else -> "Clear for ${selected.format(headerDateFormatter)}"
                            },
                            description = when {
                                selectedDayTasks.isNotEmpty() && dayFilter == TaskDayFilter.OPEN -> "Every task for this date is finished."
                                selectedDayTasks.isNotEmpty() && dayFilter == TaskDayFilter.DONE -> "Hold a task bar or tap its circle to finish one."
                                selected == today -> "Add a task and give your ideas a place to land."
                                else -> "No tasks scheduled for this date. Tap + to plan ahead."
                            },
                            symbol = "✓"
                        )
                    }
                }
            } else {
                items(
                    items = visibleDayTasks,
                    key = { "task-${it.id}-${restoreVersions[it.id] ?: 0}" },
                    contentType = { "task" }
                ) { task ->
                    val doneSlots = if (task.isRecurring) completedSlotsFor(task, selectedEpoch) else emptySet()
                    val isCompleted = isTaskDoneOn(task, selectedEpoch)
                    val dueDate = dueDateByTaskId[task.id]
                    val effectiveDate = remember(task, zone) { taskEffectiveDate(task, zone) }
                    val overdue = if (task.isRecurring) {
                        !isCompleted && (0 until task.effectiveDailyTarget).any { slot ->
                            slot !in doneSlots && (task.slotTimeMillis(selectedEpoch, slot, zone)?.let { it < nowMillis } == true)
                        }
                    } else {
                        !isCompleted && task.dueAt != null && task.dueAt < nowMillis
                    }
                    TaskRow(
                        task = if (task.isRecurring) task else task.copy(completed = isCompleted),
                        compact = compactMode,
                        overdue = overdue,
                        isSameDayAsHeader = dueDate == selected,
                        nowMillis = nowMillis,
                        hapticsEnabled = hapticsEnabled,
                        occurrenceEpochDay = if (task.isRecurring) selectedEpoch else null,
                        completedSlots = doneSlots,
                        onToggleSlot = if (task.isRecurring) {
                            { slotIdx, done -> toggleTaskSlot(task, selectedEpoch, slotIdx, done) }
                        } else null,
                        modifier = Modifier.animateItem(),
                        onOpenDetail = {
                            detailTaskId = task.id
                            detailOccurrenceEpoch = selectedEpoch
                        },
                        onEdit = { onOpenTaskCreator(task, dueDate ?: effectiveDate ?: selected) },
                        onDelete = { deleteTask(task) },
                        onCheckedChange = { checked ->
                            if (task.isRecurring) toggleNextSlotForTask(task, selectedEpoch)
                            else toggleTask(task, checked)
                        }
                    )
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
            onClick = { onOpenTaskCreator(null, if (showUpcoming) null else selected) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
        )

        AnimatedVisibility(
            visible = detailTask != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 8 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 8 }
        ) {
            detailTask?.let { t ->
                val occEpoch = detailOccurrenceEpoch ?: selectedEpoch
                val occDate = LocalDate.ofEpochDay(occEpoch)
                val doneSlots = if (t.isRecurring) completedSlotsFor(t, occEpoch) else emptySet()
                val isCompleted = isTaskDoneOn(t, occEpoch)
                val dueDate = dueDateByTaskId[t.id]
                val effectiveDate = remember(t, zone) { taskEffectiveDate(t, zone) }
                TaskDetailSheet(
                    task = t,
                    completed = isCompleted,
                    today = today,
                    nowMillis = nowMillis,
                    occurrenceDate = occDate,
                    completedSlotsForDay = doneSlots,
                    totalCourseCompletedSlots = totalCompletedSlotsByTask[t.id] ?: 0,
                    backHandlerEnabled = detailTask != null,
                    onToggleComplete = { checked ->
                        if (t.isRecurring) toggleNextSlotForTask(t, occEpoch)
                        else toggleTask(t, checked)
                    },
                    onToggleSlot = if (t.isRecurring) {
                        { slotIdx, done -> toggleTaskSlot(t, occEpoch, slotIdx, done) }
                    } else null,
                    onReschedule = { targetDate ->
                        val updated = rescheduleTaskToDate(t, targetDate, zone)
                        vm.saveTask(updated)
                        detailTaskId = null
                        val label = when (targetDate) {
                            today -> "Today"
                            today.plusDays(1) -> "Tomorrow"
                            else -> targetDate.format(headerDateFormatter)
                        }
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar("Moved to $label", duration = SnackbarDuration.Short)
                        }
                    },
                    onEdit = {
                        detailTaskId = null
                        onOpenTaskCreator(t, dueDate ?: effectiveDate ?: occDate)
                    },
                    onDelete = { deleteTask(t) },
                    onDismiss = { detailTaskId = null }
                )
            }
        }
    }

    if (pickTaskDate) {
        PebbleDatePickerDialog(
            initialDate = selected,
            onDismiss = { pickTaskDate = false },
            onConfirm = {
                selected = it
                showUpcoming = false
                pickTaskDate = false
            }
        )
    }
    if (showTaskHelp) {
        AlertDialog(
            onDismissRequest = { showTaskHelp = false },
            title = { Text("To-do cards") },
            text = { Text("Tap the round circle or press and hold on a task bar to mark it done (or log the next dose on multi-times-a-day schedules). Tap any time pill to check off that specific dose, tap the bar for details, or swipe left to delete.") },
            confirmButton = { TextButton(onClick = { showTaskHelp = false }) { Text("Got it") } }
        )
    }
}

@Composable
private fun TaskCheckOrb(
    completed: Boolean,
    scaleProvider: () -> Float,
    showHoldRing: Boolean,
    holdProgressProvider: () -> Float,
    taskTitle: String,
    size: Dp,
    progressFraction: Float = 0f,
    progressText: String? = null,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (completed) palette.pureWhite else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(220),
        label = "task circle color"
    )
    val animatedSlotArc by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "task slot progress ring"
    )
    val ringColor = if (completed) palette.accentAmber else palette.pureWhite
    val showSlotRing = !completed && progressFraction > 0f && !showHoldRing
    Box(
        modifier = Modifier
            .size(size + 6.dp)
            .graphicsLayer {
                val s = scaleProvider()
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center
    ) {
        if (showHoldRing || showSlotRing) {
            Canvas(Modifier.fillMaxSize()) {
                val progress = if (showHoldRing) holdProgressProvider().coerceIn(0f, 1f) else animatedSlotArc
                if (progress > 0.01f) {
                    val stroke = 2.6.dp.toPx()
                    val pad = stroke / 2f
                    if (showSlotRing) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.14f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(this.size.width - stroke, this.size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    drawArc(
                        color = if (showHoldRing) ringColor else palette.accentAmber,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(this.size.width - stroke, this.size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bgColor,
            border = if (completed || showHoldRing || showSlotRing) null else BorderStroke(1.5.dp, palette.accentRimBorder),
            shadowElevation = if (completed) 4.dp else 0.dp,
            modifier = Modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = completed,
                    enter = scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.55f) + fadeIn(tween(180)),
                    exit = scaleOut(targetScale = 0.55f) + fadeOut(tween(120))
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Mark $taskTitle incomplete",
                        tint = palette.obsidian,
                        modifier = Modifier.size(if (size >= 38.dp) 18.dp else 16.dp)
                    )
                }
                if (!completed && progressText != null) {
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (size >= 36.dp) 10.sp else 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (progressFraction > 0f) palette.accentAmber else palette.pureWhite.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskRow(
    task: Task,
    compact: Boolean = false,
    overdue: Boolean = false,
    isSameDayAsHeader: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
    hapticsEnabled: Boolean = true,
    occurrenceEpochDay: Long? = null,
    completedSlots: Set<Int> = emptySet(),
    onToggleSlot: ((Int, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    onOpenDetail: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = PebbleTheme.palette
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val zone = remember { ZoneId.systemDefault() }

    val isRec = task.isRecurring
    val dailyTarget = task.effectiveDailyTarget
    val doneSlotsCount = if (isRec) (0 until dailyTarget).count { it in completedSlots } else if (task.completed) 1 else 0
    val isFullyDone = if (isRec) doneSlotsCount >= dailyTarget else task.completed
    val slotProgressFraction = if (isRec && dailyTarget > 1) doneSlotsCount.toFloat() / dailyTarget else 0f
    val slotTimes = remember(task.dailyTimesMinutes, dailyTarget, isRec) { task.slotTimesMinutes() }
    val courseDayNum = remember(task, occurrenceEpochDay) {
        if (isRec && occurrenceEpochDay != null) task.dayNumberInCourse(occurrenceEpochDay) else null
    }
    val courseTotalDays = remember(task) { if (isRec) task.scheduledDaysCount() else 0 }

    val dismiss = rememberSwipeToDismissBoxState(
        confirmValueChange = { it == SwipeToDismissBoxValue.EndToStart }
    )
    val currentOnDelete by rememberUpdatedState(onDelete)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val currentOnOpenDetail by rememberUpdatedState(onOpenDetail)
    val currentCompleted by rememberUpdatedState(isFullyDone)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    var deleteDispatched by remember(task.id) { mutableStateOf(false) }
    LaunchedEffect(task.id, dismiss.currentValue) {
        if (!deleteDispatched && dismiss.currentValue == SwipeToDismissBoxValue.EndToStart) {
            deleteDispatched = true
            currentOnDelete()
        }
    }

    val pulse = remember { Animatable(1f) }
    val holdProgress = remember(task.id) { Animatable(0f) }
    var isHolding by remember(task.id) { mutableStateOf(false) }
    var wasCompleted by remember(task.id) { mutableStateOf(isFullyDone) }
    LaunchedEffect(task.id, isFullyDone) {
        if (isFullyDone != wasCompleted) {
            wasCompleted = isFullyDone
            pulse.snapTo(1f)
            pulse.animateTo(0.96f, tween(70))
            pulse.animateTo(1.015f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            pulse.animateTo(1f, tween(120))
        }
    }
    val holdScaleState = animateFloatAsState(
        targetValue = if (isHolding) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "task hold scale"
    )
    val doneFractionState = animateFloatAsState(
        targetValue = if (isFullyDone) 1f else 0f,
        animationSpec = tween(260),
        label = "task done morph"
    )
    val iconScaleState = animateFloatAsState(
        targetValue = when {
            isHolding -> 1.12f
            isFullyDone -> 1.06f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "task check scale"
    )
    val showHoldRing by remember(task.id) { derivedStateOf { holdProgress.value > 0.01f } }
    val cornerRadius by animateDpAsState(
        targetValue = if (compact) 24.dp else 26.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "task card corner"
    )
    val cardShape = RoundedCornerShape(cornerRadius)
    val displayTitle = remember(task.title) { task.title.capitalizeFirst() }

    val holdAndTapModifier = Modifier.pointerInput(task.id) {
        var activeHoldJob: Job? = null
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val downPos = down.position
            val slop = viewConfiguration.touchSlop
            var holdCompleted = false
            var movedOrCancelled = false
            activeHoldJob?.cancel()
            activeHoldJob = null
            val holdJob = scope.launch {
                delay(140L)
                isHolding = true
                holdProgress.snapTo(0f)
                holdProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 440, easing = LinearOutSlowInEasing)
                )
                holdCompleted = true
                isHolding = false
                if (currentHaptics) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                currentOnCheckedChange(!currentCompleted)
                delay(70L)
                holdProgress.animateTo(0f, tween(200))
            }
            activeHoldJob = holdJob

            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) {
                        movedOrCancelled = true
                        break
                    }
                    val dx = change.position.x - downPos.x
                    val dy = change.position.y - downPos.y
                    if (dx * dx + dy * dy > slop * slop) {
                        movedOrCancelled = true
                        break
                    }
                    if (change.changedToUpIgnoreConsumed()) {
                        break
                    }
                }

                if (!holdCompleted) {
                    val reachedProgress = holdProgress.value
                    holdJob.cancel()
                    isHolding = false
                    if (reachedProgress > 0f) {
                        activeHoldJob = scope.launch {
                            holdProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        }
                    }
                    if (!movedOrCancelled && reachedProgress < 0.18f) {
                        currentOnOpenDetail()
                    }
                }
            } finally {
                if (!holdCompleted) {
                    holdJob.cancel()
                    isHolding = false
                }
            }
        }
    }

    val fillBrush = remember(palette, isFullyDone) {
        if (isFullyDone) {
            Brush.horizontalGradient(
                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f))
            )
        } else {
            Brush.horizontalGradient(
                listOf(
                    palette.accentOrange.copy(alpha = 0.58f),
                    palette.accentAmber.copy(alpha = 0.44f)
                )
            )
        }
    }
    val dueLabel = remember(task.dueAt, isSameDayAsHeader, overdue, zone) {
        task.dueAt?.let { millis ->
            val zdt = Instant.ofEpochMilli(millis).atZone(zone)
            val fmt = if (isSameDayAsHeader) habitTimeFormatter else taskDueFormatter
            val formatted = zdt.format(fmt)
            if (overdue) "Overdue · $formatted" else "Due $formatted"
        }
    }
    val remLabel = remember(task.reminderAt, isSameDayAsHeader, zone) {
        task.reminderAt?.let { millis ->
            val zdt = Instant.ofEpochMilli(millis).atZone(zone)
            val fmt = if (isSameDayAsHeader && zdt.toLocalDate() == taskEffectiveDate(task, zone)) {
                habitTimeFormatter
            } else {
                taskDueFormatter
            }
            zdt.format(fmt)
        }
    }
    val finishedAtLabel = remember(task.completed, task.completedAt, zone) {
        if (!task.completed) null
        else task.completedAt?.takeIf { it > 0L }?.let { millis ->
            "Done at ${Instant.ofEpochMilli(millis).atZone(zone).toLocalTime().format(habitTimeFormatter)}"
        }
    }

    SwipeToDismissBox(
        state = dismiss,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            if (dismiss.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF6B1016).copy(alpha = 0.88f), cardShape)
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, "Delete", tint = palette.pureWhite)
                }
            } else {
                Box(Modifier.fillMaxSize())
            }
        }
    ) {
        Surface(
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isFullyDone || isHolding) 1.2.dp else 1.dp,
                brush = if (isFullyDone || isHolding) palette.accentRimBorder else palette.glassSubtleBorder
            ),
            shadowElevation = if (isFullyDone) 4.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val totalScale = pulse.value * holdScaleState.value
                    scaleX = totalScale
                    scaleY = totalScale
                }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                    .background(palette.glassSmokedFill, cardShape)
                    .drawBehind {
                        val df = doneFractionState.value
                        val sheenAlpha = (1f - df).coerceIn(0f, 1f)
                        if (sheenAlpha > 0.001f) {
                            drawRect(brush = HabitCardTopSheenBrush, alpha = sheenAlpha)
                        }
                        val doneAlpha = (df * 0.88f).coerceIn(0f, 1f)
                        if (doneAlpha > 0.001f) {
                            drawRect(color = palette.obsidian, alpha = doneAlpha)
                        }
                        val frac = holdProgress.value.coerceIn(0f, 1f)
                        if (frac > 0.005f) {
                            val fillWidth = size.width * frac
                            drawRect(
                                brush = fillBrush,
                                topLeft = Offset.Zero,
                                size = Size(fillWidth, size.height)
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.55f * (1f - frac * 0.3f)),
                                start = Offset(fillWidth, 0f),
                                end = Offset(fillWidth, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .defaultMinSize(minHeight = if (compact) 58.dp else 70.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.padding(start = if (compact) 10.dp else 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TaskCheckOrb(
                                completed = isFullyDone,
                                scaleProvider = { iconScaleState.value },
                                showHoldRing = showHoldRing,
                                holdProgressProvider = { holdProgress.value },
                                taskTitle = displayTitle,
                                size = if (compact) 32.dp else 36.dp,
                                progressFraction = slotProgressFraction,
                                progressText = if (isRec && dailyTarget > 1) "$doneSlotsCount/$dailyTarget" else null,
                                onClick = { onCheckedChange(!isFullyDone) }
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(holdAndTapModifier)
                                .padding(
                                    start = 10.dp,
                                    end = 6.dp,
                                    top = if (compact) 10.dp else 13.dp,
                                    bottom = if (compact) 10.dp else if (isRec && onToggleSlot != null && (dailyTarget > 1 || slotTimes.isNotEmpty())) 6.dp else 13.dp
                                ),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = displayTitle,
                                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                fontWeight = if (compact) FontWeight.SemiBold else FontWeight.Bold,
                                textDecoration = if (isFullyDone) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (isFullyDone) palette.pureWhite.copy(alpha = 0.72f) else palette.textPrimary,
                                maxLines = if (compact) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isHolding) {
                                Text(
                                    text = when {
                                        isRec && isFullyDone -> "Hold to reset…"
                                        isRec -> "Hold to log next…"
                                        isFullyDone -> "Hold to undo…"
                                        else -> "Hold to complete…"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.pureWhite,
                                    maxLines = 1
                                )
                            } else if (isRec) {
                                val recSub = buildString {
                                    if (courseDayNum != null && courseTotalDays > 1) {
                                        append("Day $courseDayNum/$courseTotalDays")
                                    } else {
                                        append("Scheduled")
                                    }
                                    if (isFullyDone) {
                                        append(if (dailyTarget > 1) " · All $dailyTarget done" else " · Done")
                                    } else if (dailyTarget > 1) {
                                        append(" · $doneSlotsCount/$dailyTarget done")
                                    }
                                }
                                if (!compact) Spacer(Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = if (overdue) Color(0xFFFFA6AE) else palette.accentAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = recSub,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = if (compact) 10.sp else MaterialTheme.typography.labelSmall.fontSize,
                                        color = when {
                                            isFullyDone -> palette.accentAmber.copy(alpha = 0.92f)
                                            overdue -> Color(0xFFFFA6AE)
                                            else -> palette.textSecondary
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (task.repeatRemindOffsetMinutes != null && !isFullyDone) {
                                        Icon(
                                            imageVector = Icons.Default.Notifications,
                                            contentDescription = "Reminders active",
                                            tint = palette.accentAmber.copy(alpha = 0.85f),
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            } else if (finishedAtLabel != null) {
                                if (!compact) Spacer(Modifier.height(3.dp))
                                Text(
                                    text = finishedAtLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = if (compact) 10.sp else MaterialTheme.typography.labelSmall.fontSize,
                                    color = palette.accentAmber.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (!compact && (dueLabel != null || remLabel != null)) {
                                Spacer(Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (dueLabel != null) {
                                        Text(
                                            text = dueLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (overdue) Color(0xFFFFA6AE) else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    if (remLabel != null) {
                                        val isUpcoming = (task.reminderAt ?: 0L) > nowMillis && !task.completed
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Notifications,
                                                contentDescription = "Reminder",
                                                tint = if (isUpcoming) palette.accentAmber else palette.textMuted,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = remLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isUpcoming) palette.accentAmber else palette.textMuted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            } else if (compact && overdue && dueLabel != null) {
                                Text(
                                    text = dueLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFA6AE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(modifier = Modifier.padding(end = 10.dp), contentAlignment = Alignment.Center) {
                            TaskMenuButton(
                                taskTitle = displayTitle,
                                compact = compact,
                                onEdit = onEdit,
                                onDelete = onDelete
                            )
                        }
                    }

                    // Inline interactive dose/check-in chips for multi-dose or timed recurring tasks
                    if (!compact && isRec && onToggleSlot != null && (dailyTarget > 1 || slotTimes.isNotEmpty())) {
                        val occEpoch = occurrenceEpochDay ?: LocalDate.now().toEpochDay()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp, top = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (0 until dailyTarget).toList().chunked(3).forEach { rowSlots ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowSlots.forEach { slotIdx ->
                                        val isDone = slotIdx in completedSlots
                                        val slotMs = task.slotTimeMillis(occEpoch, slotIdx, zone)
                                        val slotOverdue = !isDone && slotMs != null && slotMs < nowMillis
                                        val chipLabel = slotTimes.getOrNull(slotIdx)?.let(::formatScheduleMinutes)
                                            ?: "#${slotIdx + 1}"
                                        Surface(
                                            onClick = { onToggleSlot(slotIdx, !isDone) },
                                            shape = FullPillShape,
                                            color = when {
                                                isDone -> palette.pureWhite.copy(alpha = 0.92f)
                                                slotOverdue -> Color(0xFFFFA6AE).copy(alpha = 0.14f)
                                                else -> Color.White.copy(alpha = 0.08f)
                                            },
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = when {
                                                    isDone -> palette.pureWhite
                                                    slotOverdue -> Color(0xFFFFA6AE).copy(alpha = 0.52f)
                                                    else -> Color.White.copy(alpha = 0.16f)
                                                }
                                            ),
                                            modifier = Modifier.weight(1f).height(30.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isDone) Icons.Default.Check else Icons.Default.Schedule,
                                                    contentDescription = null,
                                                    tint = when {
                                                        isDone -> palette.obsidian
                                                        slotOverdue -> Color(0xFFFFA6AE)
                                                        else -> palette.accentAmber
                                                    },
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = chipLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = when {
                                                        isDone -> palette.obsidian
                                                        slotOverdue -> Color(0xFFFFC5CA)
                                                        else -> palette.pureWhite
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (dailyTarget > 1) {
                                        repeat(3 - rowSlots.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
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
    val unlocked = remember(unlockedHabitBadges, milestones) {
        unlockedHabitBadges + milestones.count { it.unlocked }
    }
    val totalAchievements = totalHabitBadges + milestones.size
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Habits, 1 = To-Do, 2 = Badges
    var selectedAchievementGroupId by remember { mutableStateOf<Long?>(null) }
    val selectedAchievementGroup = remember(selectedAchievementGroupId, habitAchievements) {
        habitAchievements.firstOrNull { it.habit.id == selectedAchievementGroupId }
    }
    BackHandler(enabled = selectedAchievementGroup != null) { selectedAchievementGroupId = null }
    var monthly by rememberSaveable { mutableStateOf(false) }
    val today by vm.today.collectAsStateWithLifecycle()
    val active = remember(habits) { habits.filterNot { it.archived } }
    val lookup = remember(entries) { entries.associate { (it.habitId to it.epochDay) to it.status } }
    val comebackHabits = remember(active, stats.comebackHabitIds) {
        active.filter { it.id in stats.comebackHabitIds }
    }
    val orderedActiveHabits = remember(active, stats.comebackHabitIds, stats.perHabitStrength) {
        active.sortedWith(
            compareByDescending<Habit> { it.id in stats.comebackHabitIds }
                .thenByDescending { stats.perHabitStrength[it.id] ?: 0 }
                .thenBy { it.name }
        )
    }
    val todoWeeklySum = remember(taskStats.weeklyCompleted) { taskStats.weeklyCompleted.sum() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "title", contentType = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TabTopBar(profile = profile, onOpenProfile = onOpenProfile)
                    ScreenHeading(
                        eyebrow = when (subTab) {
                            0 -> "Atomic system"
                            1 -> "Execution"
                            else -> "Milestones"
                        },
                        title = "Progress",
                        subtitle = when (subTab) {
                            0 -> when {
                                active.isEmpty() -> "Cast small votes for who you're becoming."
                                stats.todayTotal == 0 -> "${stats.systemStrength}% strength · ${pluralVotes(stats.completed)} · rest day"
                                else -> "${stats.systemStrength}% strength · ${stats.todayCompleted}/${stats.todayTotal} votes today"
                            }
                            1 -> when {
                                taskStats.totalTasks == 0 -> "Track follow-through, velocity, and multi-day courses."
                                taskStats.todayTotal == 0 -> "$todoWeeklySum done this week · ${taskStats.rolling30Percent}% 30d rate"
                                else -> "${taskStats.todayCompleted}/${taskStats.todayTotal} today · $todoWeeklySum done this week"
                            }
                            else -> "$unlocked of $totalAchievements badges unlocked"
                        }
                    )
                }
            }

            item(key = "segmented-tab", contentType = "tabs") {
                Surface(
                    shape = FullPillShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, palette.glassSubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(
                        Modifier
                            .fillMaxWidth()
                            .background(palette.glassSmokedFill, FullPillShape)
                            .padding(4.dp)
                    ) {
                        val pillWidth = maxWidth / statsSubTabs.size
                        val clampedTab = subTab.coerceIn(0, statsSubTabs.lastIndex)
                        val pillOffsetState = animateDpAsState(
                            targetValue = pillWidth * clampedTab,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "stats subtab glide"
                        )
                        Surface(
                            shape = FullPillShape,
                            color = palette.obsidian,
                            border = BorderStroke(1.dp, palette.accentRimBorder),
                            modifier = Modifier
                                .offset { IntOffset(pillOffsetState.value.roundToPx(), 0) }
                                .width(pillWidth)
                                .height(40.dp)
                        ) {}
                        Row(Modifier.fillMaxWidth()) {
                            statsSubTabs.forEachIndexed { index, label ->
                                val selected = clampedTab == index
                                val textColor by animateColorAsState(
                                    targetValue = if (selected) palette.pureWhite else palette.textSecondary,
                                    animationSpec = tween(180),
                                    label = "subtab text"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { subTab = index },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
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

            when (subTab) {
                2 -> {
                    item(key = "achievements-summary", contentType = "summary") {
                        val ratio = if (totalAchievements == 0) 0f else unlocked.toFloat() / totalAchievements
                        val animatedRatio by animateFloatAsState(
                            targetValue = ratio.coerceIn(0f, 1f),
                            animationSpec = tween(420, easing = FastOutSlowInEasing),
                            label = "achievements ratio"
                        )
                        LiquidGlassCard(modifier = Modifier.animateItem(), shape = RoundedCornerShape(22.dp), smoked = true) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Unlocked",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "$unlocked / $totalAchievements",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentAmber
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedRatio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                    color = palette.accentOrange,
                                    trackColor = Color.White.copy(alpha = 0.12f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    if (habitAchievements.isEmpty()) {
                        item(key = "habit-achievements-empty", contentType = "empty") {
                            Box(Modifier.animateItem()) {
                                EmptyState(
                                    "No badges yet",
                                    "Add an active habit to start earning repetition and streak badges.",
                                    "✦"
                                )
                            }
                        }
                    } else {
                        item(key = "habit-badges-label", contentType = "heading") {
                            SectionLabel("Habit badges", color = palette.textSecondary)
                        }
                        items(habitAchievements, key = { "habit-ach-${it.habit.id}" }, contentType = { "habit-achievement" }) { group ->
                            HabitAchievementShowcaseCard(
                                group = group,
                                modifier = Modifier.animateItem(),
                                onShare = {
                                    val unlockedBadges = group.badges.count { it.unlocked }
                                    shareAchievementText(
                                        context,
                                        "${group.habit.name}: ${group.totalRepetitions} completions & $unlockedBadges badges unlocked on PebbleShift!"
                                    )
                                },
                                onViewAll = { selectedAchievementGroupId = group.habit.id }
                            )
                        }
                    }

                    item(key = "milestones-header", contentType = "heading") {
                        Box(Modifier.padding(top = 6.dp).animateItem()) {
                            SectionLabel("Milestones", color = palette.textSecondary)
                        }
                    }
                    items(milestones, key = { "milestone-${it.id}" }, contentType = { "milestone" }) { milestone ->
                        MilestoneCard(milestone, modifier = Modifier.animateItem())
                    }
                }

                1 -> {
                    if (taskStats.totalTasks == 0) {
                        item(key = "todo-empty", contentType = "empty") {
                            Box(Modifier.animateItem()) {
                                EmptyState(
                                    "No tasks tracked yet",
                                    "Add a one-off task or a multi-day schedule on the To-Do tab to track follow-through and velocity.",
                                    "✓"
                                )
                            }
                        }
                    } else {
                        item(key = "todo-pulse-hero", contentType = "hero") {
                            TodoPulseHeroCard(
                                taskStats = taskStats,
                                modifier = Modifier.animateItem()
                            )
                        }

                        if (taskStats.activeCourses.isNotEmpty()) {
                            item(key = "todo-active-courses", contentType = "courses") {
                                ActiveCoursesProgressCard(
                                    courses = taskStats.activeCourses,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        item(key = "todo-throughput-load", contentType = "chart") {
                            TodoThroughputAndLoadCard(
                                taskStats = taskStats,
                                today = today,
                                modifier = Modifier.animateItem()
                            )
                        }

                        if (taskStats.peakTaskHour != null) {
                            item(key = "todo-peak-window", contentType = "chart") {
                                TodoPeakWindowCard(
                                    taskStats = taskStats,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (active.isEmpty()) {
                        item(key = "habits-empty", contentType = "empty") {
                            Box(Modifier.animateItem()) {
                                EmptyState(
                                    "No active habits",
                                    "Add a habit to build system strength, cast identity votes, and map your 12-week consistency.",
                                    "✦"
                                )
                            }
                        }
                    } else {
                        if (comebackHabits.isNotEmpty()) {
                            item(key = "never-miss-twice", contentType = "alert") {
                                NeverMissTwiceCard(
                                    comebackHabits = comebackHabits,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        item(key = "system-strength-hero", contentType = "hero") {
                            SystemStrengthHeroCard(
                                stats = stats,
                                profileMotto = profile.bio,
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND)
                                        .setType("text/plain")
                                        .putExtra(Intent.EXTRA_TEXT, buildShareVotesText(stats))
                                    try { context.startActivity(Intent.createChooser(shareIntent, "Share progress")) } catch (_: Exception) {}
                                },
                                modifier = Modifier.animateItem()
                            )
                        }

                        item(key = "macro-heatmap-12w", contentType = "heatmap") {
                            MacroConsistencyHeatmapCard(
                                stats = stats,
                                today = today,
                                modifier = Modifier.animateItem()
                            )
                        }

                        item(key = "identity-ballot", contentType = "identity") {
                            IdentityBallotCard(
                                identities = stats.identityVotes,
                                unlinkedCount = stats.unlinkedIdentityHabitCount,
                                totalVotes = stats.completed,
                                modifier = Modifier.animateItem()
                            )
                        }

                        item(key = "rhythm-insights-deck", contentType = "chart") {
                            HabitInsightsDeckCard(
                                stats = stats,
                                monthly = monthly,
                                today = today,
                                onToggleMonthly = { monthly = it },
                                modifier = Modifier.animateItem()
                            )
                        }

                        item(key = "breakdown", contentType = "heading") {
                            Column(
                                modifier = Modifier.padding(top = 6.dp).animateItem(),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                SectionLabel("Habit strength & 28-day log", color = palette.textSecondary)
                                Text(
                                    text = "Stages: Seeding · Growing (18+) · Rooting (45+) · Anchored (66+ reps)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = palette.textMuted
                                )
                            }
                        }

                        items(orderedActiveHabits, key = { "stat-${it.id}" }, contentType = { "breakdown" }) { h ->
                            val data = stats.perHabit[h.id] ?: (0 to 0)
                            HabitStrengthEvidenceCard(
                                habit = h,
                                totalVotes = data.first,
                                recent14Pct = stats.perHabitRecent14[h.id] ?: 0,
                                strength = stats.perHabitStrength[h.id] ?: 0,
                                strengthDelta = stats.perHabitStrengthDelta[h.id] ?: 0,
                                currentStreak = streaks[h.id]?.current ?: 0,
                                isComeback = h.id in stats.comebackHabitIds,
                                lookup = lookup,
                                today = today,
                                modifier = Modifier.animateItem()
                            )
                        }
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
                            "${group.habit.name}: ${group.totalRepetitions} completions & $unlockedBadges badges unlocked on PebbleShift!"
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
    val progress = milestone.progress.coerceIn(0, milestone.target.coerceAtLeast(0))
    val animatedRatio by animateFloatAsState(
        targetValue = if (milestone.target <= 0) 0f else progress.toFloat() / milestone.target,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "milestone progress"
    )
    val shape = RoundedCornerShape(22.dp)
    LiquidGlassCard(
        modifier = modifier,
        shape = shape,
        smoked = true,
        borderBrush = if (milestone.unlocked) palette.accentRimBorder else palette.glassSubtleBorder
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (milestone.unlocked) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = if (milestone.unlocked) palette.accentAmber else palette.textMuted,
                    modifier = Modifier.size(20.dp)
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = milestone.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = milestone.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Text(
                    text = if (milestone.unlocked) "Earned" else "$progress/${milestone.target}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (milestone.unlocked) palette.accentAmber else palette.textMuted
                )
            }
            if (!milestone.unlocked) {
                LinearProgressIndicator(
                    progress = { animatedRatio },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                    color = palette.accentOrange,
                    trackColor = Color.White.copy(alpha = 0.12f),
                    strokeCap = StrokeCap.Round
                )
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
    val cells = remember(habit.id, habit.daysMask, habit.createdEpochDay, lookup, today) {
        IntArray(30) { i ->
            val day = today.minusDays((29 - i).toLong())
            when (lookup[habit.id to day.toEpochDay()] ?: 0) {
                1 -> 1
                2 -> 2
                else -> if (scheduled(habit, day)) 3 else 0
            }
        }
    }
    val hasFailed = remember(cells) { cells.any { it == 2 } }
    val doneColor = Color(0xFF52D17A)
    val failedColor = Color(0xFFE56B6B)
    val unscheduledColor = if (onGlass) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
    val missedColor = if (onGlass) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.size(width = 192.dp, height = 136.dp)) {
            val cellSize = 24.dp.toPx()
            val gap = 4.dp.toPx()
            val step = cellSize + gap
            val radius = CornerRadius(6.dp.toPx())
            val boxSize = Size(cellSize, cellSize)
            for (i in 0 until 30) {
                val row = i / 7
                val col = i % 7
                val color = when (cells[i]) {
                    1 -> doneColor
                    2 -> failedColor
                    0 -> unscheduledColor
                    else -> missedColor
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(col * step, row * step),
                    size = boxSize,
                    cornerRadius = radius
                )
            }
        }
        Text(
            if (hasFailed) "Green = done  ·  Red = failed  ·  Gray = missed" else "Green = done  ·  Gray = missed",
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
    val selectedEpoch = selected.toEpochDay()
    val todayEpoch = today.toEpochDay()
    val filtered = if (showAllTasks && selected == today) {
        tasks.filter { task ->
            if (task.isRecurring) {
                (task.repeatEndEpochDay ?: Long.MIN_VALUE) >= todayEpoch
            } else {
                val effective = taskEffectiveDate(task, zone)
                effective != null && !effective.isBefore(today)
            }
        }
    } else {
        tasks.filter { task ->
            if (task.isRecurring) {
                task.isScheduledOn(selectedEpoch)
            } else {
                taskEffectiveDate(task, zone) == selected
            }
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
                                GlassHabitGlyph(iconValue = h.emoji, size = 14.dp, tint = palette.pureWhite)
                                Text(
                                    text = h.name.capitalizeFirst(),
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
                                GlassHabitGlyph(iconValue = h.emoji, size = 14.dp, tint = palette.textSecondary)
                                Text(
                                    text = h.name.capitalizeFirst(),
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
