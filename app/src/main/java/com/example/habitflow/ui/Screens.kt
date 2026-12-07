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
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
    var showTaskCreator by remember { mutableStateOf(false) }
    var taskSessionId by remember { mutableIntStateOf(0) }
    var deleteHabitFromCreator by remember { mutableStateOf<Habit?>(null) }
    val profileTransition = remember { MutableTransitionState(false) }.apply { targetState = showProfile }
    val habitTransition = remember { MutableTransitionState(false) }.apply { targetState = showHabitCreator }
    val taskTransition = remember { MutableTransitionState(false) }.apply { targetState = showTaskCreator }
    val overlayBusy =
        profileTransition.currentState || profileTransition.targetState || !profileTransition.isIdle ||
        habitTransition.currentState || habitTransition.targetState || !habitTransition.isIdle ||
        taskTransition.currentState || taskTransition.targetState || !taskTransition.isIdle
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
                    .marsCosmicBackdrop(palette)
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
                        onDismiss = { showTaskCreator = false },
                        onSave = { vm.saveTask(it); showTaskCreator = false }
                    )
                }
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
                    .hoverShadow2D(
                        enabled = palette.isHover2D,
                        isCircle = true,
                        elevation = 7.dp,
                        shadowColor = Color(0xFF040108)
                    )
                    .clip(CircleShape)
                    .background(if (palette.isHover2D) palette.hoverWhiteSurface else palette.pureWhite)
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
                    val unselectedTint = if (palette.isHover2D) Color(0xFFA992BC) else palette.pureWhite.copy(alpha = 0.68f)
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) palette.obsidian else unselectedTint,
                        animationSpec = tween(220),
                        label = "nav icon tint"
                    )
                    val icon = when (index) {
                        0 -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                        1 -> if (selected) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle
                        2 -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
                        else -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                    }
                    val unselectedLabelColor = if (palette.isHover2D) Color(0xFF937BA8) else palette.pureWhite.copy(alpha = 0.50f)
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) palette.pureWhite else unselectedLabelColor,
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
                            selected = palette.isHover2D,
                            onClick = { selected = today }
                        ) {
                            Text(
                                "Today",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = LocalContentColor.current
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
                            color = if (palette.isHover2D) palette.eyebrowColor else palette.textSecondary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (palette.isHover2D) palette.cardSurfaceElevated else palette.obsidian,
                        border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.glassBorder),
                        shadowElevation = if (palette.isHover2D) 0.dp else 4.dp,
                        modifier = Modifier
                            .size(60.dp)
                            .hoverShadow2D(
                                enabled = palette.isHover2D,
                                isCircle = true,
                                elevation = 8.dp,
                                shadowColor = palette.shadowColor
                            )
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
                                trackColor = Color.White.copy(alpha = if (palette.isHover2D) 0.14f else 0.16f)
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
                }
            }

            item(key = "week-dates", contentType = "week-dates") {
                LazyRow(
                    state = dayListState,
                    contentPadding = if (palette.isHover2D) PaddingValues(top = 4.dp, bottom = 10.dp) else PaddingValues(0.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(days, key = { it.toEpochDay() }, contentType = { "date" }) { date ->
                        val chosen = date == selected
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                palette.isHover2D && chosen -> palette.hoverWhiteSurface
                                palette.isHover2D -> palette.cardSurface
                                chosen -> palette.obsidian
                                else -> Color.Transparent
                            },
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
                            contentColor = if (palette.isHover2D && chosen) palette.hoverWhiteContent else palette.pureWhite,
                            border = when {
                                palette.isHover2D && chosen -> null
                                palette.isHover2D -> BorderStroke(1.dp, palette.cardBorderColor)
                                else -> BorderStroke(1.dp, if (chosen) palette.accentRimBorder else palette.glassSubtleBorder)
                            },
                            shadowElevation = if (!palette.isHover2D && chosen) 3.dp else 0.dp,
                            modifier = Modifier
                                .widthIn(min = 54.dp)
                                .hoverShadow2D(
                                    enabled = palette.isHover2D,
                                    cornerRadius = 50.dp,
                                    elevation = if (chosen) 8.dp else 4.dp,
                                    shadowColor = palette.shadowColor
                                )
                                .graphicsLayer { scaleX = pillScale; scaleY = pillScale }
                        ) {
                            Column(
                                modifier = Modifier
                                    .then(if (chosen || palette.isHover2D) Modifier else Modifier.background(palette.glassFill, pillShape))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    date.format(DateTimeFormatter.ofPattern("EEE")),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        palette.isHover2D && chosen -> palette.hoverWhiteMuted
                                        chosen -> palette.pureWhite.copy(alpha = 0.85f)
                                        else -> palette.textSecondary
                                    }
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "${date.dayOfMonth}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (palette.isHover2D && chosen) palette.hoverWhiteContent else palette.pureWhite
                                )
                                Text(
                                    if (date == today) "●" else " ",
                                    fontSize = 8.sp,
                                    color = when {
                                        palette.isHover2D && chosen -> palette.accentRed
                                        chosen -> palette.accentOrange
                                        else -> palette.accentAmber
                                    }
                                )
                            }
                        }
                    }
                }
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

        val fabInteraction = remember { MutableInteractionSource() }
        val fabPressed by fabInteraction.collectIsPressedAsState()
        val fabDropY by animateDpAsState(
            targetValue = if (palette.isHover2D && fabPressed) 2.5.dp else 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "fab hover press"
        )
        Surface(
            onClick = { onOpenHabitCreator(null) },
            interactionSource = fabInteraction,
            shape = CircleShape,
            color = if (palette.isHover2D) palette.hoverWhiteSurface else palette.obsidian,
            contentColor = if (palette.isHover2D) palette.hoverWhiteContent else palette.pureWhite,
            border = if (palette.isHover2D) null else BorderStroke(1.2.dp, palette.accentRimBorder),
            shadowElevation = if (palette.isHover2D) 0.dp else 8.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
                .size(58.dp)
                .hoverShadow2D(
                    enabled = palette.isHover2D,
                    isCircle = true,
                    elevation = if (fabPressed) 4.dp else 11.dp,
                    shadowColor = palette.shadowColor
                )
                .graphicsLayer { translationY = fabDropY.toPx() }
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
    val tileSize = if (compact) 42.dp else 46.dp
    val corner = if (compact) 14.dp else 15.dp
    Surface(
        shape = RoundedCornerShape(corner),
        color = when {
            palette.isHover2D && done -> palette.cardSurfaceElevated
            palette.isHover2D -> palette.cardSurfaceCalm.copy(alpha = 0.85f)
            else -> palette.obsidian.copy(alpha = if (done) 0.94f else 0.56f)
        },
        border = when {
            palette.isHover2D && done -> BorderStroke(1.dp, palette.accentRimBorder)
            palette.isHover2D -> BorderStroke(1.dp, palette.cardBorderColor)
            else -> BorderStroke(1.dp, if (done) palette.accentRimBorder else palette.glassSubtleBorder)
        },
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
        targetValue = when {
            done -> palette.pureWhite
            palette.isHover2D -> palette.cardSurfaceElevated
            else -> palette.obsidian.copy(alpha = 0.78f)
        },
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
        border = when {
            done -> null
            palette.isHover2D -> BorderStroke(1.dp, palette.cardBorderColor)
            else -> BorderStroke(1.dp, palette.accentRimBorder)
        },
        modifier = Modifier.hoverShadow2D(
            enabled = palette.isHover2D && done,
            cornerRadius = 50.dp,
            elevation = 4.dp,
            shadowColor = palette.shadowColor
        )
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
        targetValue = when {
            done -> palette.pureWhite
            palette.isHover2D -> palette.cardSurfaceElevated
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = tween(240),
        label = "habit orb bg"
    )
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = when {
            done -> null
            palette.isHover2D -> BorderStroke(1.5.dp, palette.accentOrange.copy(alpha = 0.78f))
            else -> BorderStroke(1.5.dp, palette.accentRimBorder)
        },
        shadowElevation = if (!palette.isHover2D && done) 4.dp else 0.dp,
        modifier = Modifier
            .size(size)
            .hoverShadow2D(
                enabled = palette.isHover2D,
                isCircle = true,
                elevation = if (done) 6.dp else 3.dp,
                shadowColor = palette.shadowColor
            )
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
            color = when {
                compact -> Color.Transparent
                palette.isHover2D -> palette.cardSurfaceElevated
                else -> Color.White.copy(alpha = 0.13f)
            },
            border = when {
                compact -> null
                palette.isHover2D -> BorderStroke(1.dp, palette.cardBorderColor)
                else -> BorderStroke(1.dp, palette.glassSubtleBorder)
            },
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
        targetValue = if (compact) 22.dp else 28.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "habit card corner"
    )
    val cardShape = RoundedCornerShape(cornerRadius)
    val cardAlpha = if (future && !done) 0.84f else 1f
    val identityText = h.identity.ifBlank { h.cue.ifBlank { "A better me" } }
    val reminderLabel = remember(h.reminderMinutes) {
        h.reminderMinutes?.let { LocalTime.of(it / 60, it % 60).format(habitTimeFormatter) }
    }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardPressed by cardInteraction.collectIsPressedAsState()
    val cardDropY by animateDpAsState(
        targetValue = if (palette.isHover2D && !future && cardPressed) 2.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "habit card press"
    )

    Surface(
        onClick = onToggle,
        enabled = !future,
        interactionSource = cardInteraction,
        shape = cardShape,
        color = Color.Transparent,
        border = when {
            done -> BorderStroke(1.2.dp, palette.accentRimBorder)
            palette.isHover2D -> BorderStroke(1.dp, palette.cardBorderColor)
            else -> BorderStroke(1.dp, palette.glassBorder)
        },
        shadowElevation = if (!palette.isHover2D && done) 5.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .hoverShadow2D(
                enabled = palette.isHover2D,
                cornerRadius = cornerRadius,
                elevation = when {
                    cardPressed && !future -> 3.dp
                    done -> 5.dp
                    else -> 9.dp
                },
                shadowColor = palette.shadowColor
            )
            .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value; alpha = cardAlpha; translationY = cardDropY.toPx() }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                .then(
                    if (palette.isHover2D) {
                        Modifier
                            .background(palette.cardSurface, cardShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        palette.accentOrange.copy(alpha = 0.11f * (1f - doneFraction)),
                                        Color.Transparent
                                    ),
                                    center = Offset(72f, 64f),
                                    radius = if (compact) 240f else 420f
                                )
                            )
                            .background(palette.cardSurfaceCalm.copy(alpha = doneFraction * 0.96f), cardShape)
                    } else {
                        Modifier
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
                    }
                )
        ) {
            if (compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 72.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (done) palette.doneGradient
                                else Brush.verticalGradient(
                                    listOf(palette.accentAmber.copy(alpha = 0.72f), palette.accentOrange.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Spacer(Modifier.width(10.dp))
                    HabitEmojiTile(emoji = h.emoji, done = done, compact = true)
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = h.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (done) palette.pureWhite.copy(alpha = 0.82f) else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detail = buildString {
                            append(identityText)
                            if (reminderLabel != null) append(" · $reminderLabel")
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (done) palette.accentAmber.copy(alpha = 0.88f) else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (streak > 0) HabitStreakBadge(streak = streak, done = done)
                        HabitCompletionOrb(done = done, future = future, scale = iconScale, habitName = h.name, size = 36.dp)
                        HabitMenuButton(
                            habitName = h.name,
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
                                text = h.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (done) palette.pureWhite.copy(alpha = 0.86f) else palette.textPrimary,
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
                                habitName = h.name,
                                compact = false,
                                onEdit = onEdit,
                                onHistory = onHistory,
                                onArchive = onArchive,
                                onDelete = onDelete
                            )
                            HabitCompletionOrb(done = done, future = future, scale = iconScale, habitName = h.name, size = 40.dp)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (palette.isHover2D) {
                            palette.cardSurfaceCalm.copy(alpha = if (done) 0.72f else 0.84f)
                        } else {
                            Color.White.copy(alpha = if (done) 0.055f else 0.085f)
                        },
                        border = if (palette.isHover2D) {
                            BorderStroke(1.dp, palette.cardBorderColor.copy(alpha = if (done) 0.45f else 0.72f))
                        } else {
                            BorderStroke(1.dp, Color.White.copy(alpha = if (done) 0.10f else 0.15f))
                        },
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
                                    letterSpacing = if (palette.isHover2D) 1.4.sp else 1.1.sp,
                                    color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber.copy(alpha = 0.90f)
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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deleteTask: (Task) -> Unit = { task ->
        vm.deleteTask(task)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar("Task deleted", actionLabel = "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) vm.saveTask(task)
        }
    }
    val activeCount = remember(tasks) { tasks.count { !it.completed } }
    val doneCount = tasks.size - activeCount
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "task-heading", contentType = "heading") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TabTopBar(profile = profile, onOpenProfile = onOpenProfile) {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Add,
                            contentDescription = "Add task",
                            onClick = onOpenTaskCreator,
                            solidBlack = true,
                            size = 46.dp,
                            iconSize = 22.dp
                        )
                    }
                    ScreenHeading(
                        "Make space",
                        "To-do list",
                        if (profile.bio.isNotBlank()) "Becoming: ${profile.bio}" else "Every action is a vote for who you become."
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val badgeShape = RoundedCornerShape(50)
                        Surface(
                            shape = badgeShape,
                            color = if (palette.isHover2D) palette.cardSurfaceElevated else Color.Transparent,
                            border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.glassBorder),
                            modifier = Modifier.hoverShadow2D(
                                enabled = palette.isHover2D,
                                cornerRadius = 50.dp,
                                elevation = 4.dp,
                                shadowColor = palette.shadowColor
                            )
                        ) {
                            Text(
                                "$activeCount open · $doneCount done",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.pureWhite,
                                modifier = Modifier
                                    .then(if (palette.isHover2D) Modifier else Modifier.background(palette.glassFill, badgeShape))
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
            }

            if (tasks.isEmpty()) {
                item(key = "empty", contentType = "heading") {
                    Box(Modifier.animateItem()) {
                        EmptyState(
                            "A fresh start",
                            "Add a task and give your ideas a place to land.",
                            "✓"
                        )
                    }
                }
            }

            items(tasks, key = { "task-${it.id}" }, contentType = { "task" }) { task ->
                TaskRow(
                    task = task,
                    compact = compactMode,
                    identityMotto = profile.bio,
                    modifier = Modifier.animateItem(),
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(50),
                containerColor = if (palette.isHover2D) palette.cardSurfaceElevated else palette.obsidian,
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
        targetValue = when {
            task.completed -> palette.pureWhite
            palette.isHover2D -> palette.cardSurfaceElevated
            else -> Color.White.copy(alpha = 0.16f)
        },
        animationSpec = tween(240),
        label = "task circle color"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (task.completed) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "task check scale"
    )
    val cardCorner = if (compact) 24.dp else 30.dp
    val cardShape = RoundedCornerShape(cardCorner)
    val taskInteraction = remember { MutableInteractionSource() }
    val taskPressed by taskInteraction.collectIsPressedAsState()
    val taskDropY by animateDpAsState(
        targetValue = if (palette.isHover2D && taskPressed) 2.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "task hover press"
    )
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
            interactionSource = taskInteraction,
            shape = cardShape,
            color = Color.Transparent,
            border = when {
                task.completed -> BorderStroke(1.dp, palette.accentRimBorder)
                palette.isHover2D -> BorderStroke(1.dp, palette.cardBorderColor)
                else -> BorderStroke(1.dp, palette.glassBorder)
            },
            shadowElevation = if (!palette.isHover2D && task.completed) 4.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .hoverShadow2D(
                    enabled = palette.isHover2D,
                    cornerRadius = cardCorner,
                    elevation = when {
                        taskPressed -> 3.dp
                        task.completed -> 4.dp
                        else -> 8.dp
                    },
                    shadowColor = palette.shadowColor
                )
                .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value; translationY = taskDropY.toPx() }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (palette.isHover2D) {
                            Modifier
                                .background(palette.cardSurface, cardShape)
                                .background(palette.cardSurfaceCalm.copy(alpha = doneFraction * 0.96f), cardShape)
                        } else {
                            Modifier
                                .background(palette.glassSmokedFill, cardShape)
                                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f * (1f - doneFraction)), Color.Transparent)), cardShape)
                                .background(palette.obsidian.copy(alpha = doneFraction), cardShape)
                        }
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
                            .hoverShadow2D(
                                enabled = palette.isHover2D,
                                isCircle = true,
                                elevation = if (task.completed) 5.dp else 2.dp,
                                shadowColor = palette.shadowColor
                            )
                            .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                            .clip(CircleShape)
                            .background(circleColor)
                            .then(
                                if (palette.isHover2D && !task.completed) {
                                    Modifier.border(1.2.dp, palette.accentOrange.copy(alpha = 0.72f), CircleShape)
                                } else {
                                    Modifier
                                }
                            ),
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
                                color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber.copy(alpha = 0.92f)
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
                TabTopBar(profile = profile, onOpenProfile = onOpenProfile)
                ScreenHeading(
                    eyebrow = "Your analytics",
                    title = "Habit progress",
                    subtitle = "Great work! Every action you take is a vote for the type of person you wish to become."
                )
            }
        }

        item(key = "segmented-tab", contentType = "tabs") {
            val containerShape = RoundedCornerShape(50)
            Surface(
                shape = containerShape,
                color = if (palette.isHover2D) palette.cardSurface else Color.Transparent,
                border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.glassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .hoverShadow2D(
                        enabled = palette.isHover2D,
                        cornerRadius = 50.dp,
                        elevation = 6.dp,
                        shadowColor = palette.shadowColor
                    )
            ) {
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .then(if (palette.isHover2D) Modifier else Modifier.background(palette.glassFill, containerShape))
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
                        color = if (palette.isHover2D) palette.hoverWhiteSurface else palette.obsidian,
                        border = if (palette.isHover2D) null else BorderStroke(1.dp, palette.accentRimBorder),
                        shadowElevation = if (palette.isHover2D) 0.dp else 2.dp,
                        modifier = Modifier
                            .offset(x = pillOffset)
                            .width(pillWidth)
                            .height(46.dp)
                            .hoverShadow2D(
                                enabled = palette.isHover2D,
                                cornerRadius = 50.dp,
                                elevation = 6.dp,
                                shadowColor = palette.shadowColor
                            )
                    ) {}
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Progress", "Milestones").forEachIndexed { index, label ->
                            val selected = subTab == index
                            val textColor by animateColorAsState(
                                targetValue = when {
                                    palette.isHover2D && selected -> palette.hoverWhiteContent
                                    selected -> palette.pureWhite
                                    else -> palette.textSecondary
                                },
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
                        SectionLabel("Your milestones", color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                        Text("Milestones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.pureWhite,
                        modifier = Modifier.hoverShadow2D(
                            enabled = palette.isHover2D,
                            cornerRadius = 50.dp,
                            elevation = 5.dp,
                            shadowColor = palette.shadowColor
                        )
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
                val dotColors = remember(palette) {
                    listOf(palette.accentOrange, palette.accentAmber, Color(0xFF5AD47A), Color(0xFF60A5FA))
                }
                Box(Modifier.animateItem()) {
                StackedGlassDeck {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total repetitions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Surface(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, "I've cast $voteText towards becoming a better me on PebbleShift!")
                                try { context.startActivity(Intent.createChooser(shareIntent, "Share progress")) } catch (_: Exception) {}
                            },
                            shape = RoundedCornerShape(50),
                            color = if (palette.isHover2D) palette.hoverWhiteSurface else palette.obsidian,
                            border = if (palette.isHover2D) null else BorderStroke(1.dp, palette.accentRimBorder),
                            modifier = Modifier.hoverShadow2D(
                                enabled = palette.isHover2D,
                                cornerRadius = 50.dp,
                                elevation = 5.dp,
                                shadowColor = palette.shadowColor
                            )
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val shareTint = if (palette.isHover2D) palette.hoverWhiteContent else palette.pureWhite
                                Text("Share", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = shareTint)
                                Icon(Icons.Default.Share, contentDescription = "Share progress", tint = shareTint, modifier = Modifier.size(16.dp))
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
                    if (palette.isHover2D) {
                        Box(Modifier.fillMaxWidth().height(98.dp)) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(palette.cardSurfaceCalm)
                                    .border(1.dp, palette.cardBorderColor, RoundedCornerShape(22.dp))
                                    .drawBehind {
                                        drawMarsGradientOrb(
                                            palette = palette,
                                            center = Offset(size.width * 0.48f, size.height * 0.95f),
                                            radius = size.width * 0.42f,
                                            alpha = 0.96f
                                        )
                                    }
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.hoverWhiteSurface,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 14.dp, bottom = 9.dp)
                                    .hoverShadow2D(
                                        enabled = true,
                                        cornerRadius = 14.dp,
                                        elevation = 7.dp,
                                        shadowColor = palette.shadowColor
                                    )
                            ) {
                                Text(
                                    text = voteText.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = palette.hoverWhiteContent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    } else {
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
                    }
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        active.forEachIndexed { idx, h ->
                            val count = stats.perHabit[h.id]?.first ?: 0
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (palette.isHover2D) palette.cardSurfaceElevated.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.09f),
                                border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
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
                        color = if (palette.isHover2D) palette.cardSurfaceElevated else palette.obsidian,
                        border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.accentRimBorder),
                        modifier = Modifier.hoverShadow2D(
                            enabled = palette.isHover2D,
                            cornerRadius = 50.dp,
                            elevation = 5.dp,
                            shadowColor = palette.shadowColor
                        )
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
                                Text("7 days", style = MaterialTheme.typography.labelLarge, color = LocalContentColor.current)
                            }
                            LiquidGlassPill(selected = monthly, onClick = { monthly = true }) {
                                Text("30 days", style = MaterialTheme.typography.labelLarge, color = LocalContentColor.current)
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
            color = if (palette.isHover2D) palette.cardSurfaceCalm else palette.obsidian,
            border = BorderStroke(1.dp, palette.accentRimBorder),
            shadowElevation = if (palette.isHover2D) 0.dp else 4.dp,
            modifier = modifier
                .fillMaxWidth()
                .hoverShadow2D(
                    enabled = palette.isHover2D,
                    cornerRadius = 24.dp,
                    elevation = 7.dp,
                    shadowColor = palette.shadowColor
                )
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
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.pureWhite,
                        modifier = Modifier.hoverShadow2D(
                            enabled = palette.isHover2D,
                            cornerRadius = 50.dp,
                            elevation = 4.dp,
                            shadowColor = palette.shadowColor
                        )
                    ) {
                        Text(
                            if (palette.isHover2D) "EARNED" else "Earned",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (palette.isHover2D) 0.9.sp else 0.1.sp,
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
                fontWeight = if (palette.isHover2D) FontWeight.Bold else FontWeight.Medium,
                color = if (palette.isHover2D) palette.eyebrowColor else palette.textSecondary,
                letterSpacing = if (palette.isHover2D) 1.2.sp else 0.7.sp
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
        if (palette.isHover2D) {
            Brush.verticalGradient(listOf(palette.orbHighlight, palette.orbMid, palette.orbDeep))
        } else {
            Brush.verticalGradient(listOf(palette.pureWhite, palette.accentOrange))
        }
    }
    val trackColor = if (palette.isHover2D) palette.cardSurfaceElevated else Color.White.copy(alpha = 0.12f)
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
                            !scheduled(habit, day) -> when {
                                onGlass && palette.isHover2D -> palette.cardSurfaceCalm
                                onGlass -> Color.White.copy(alpha = 0.06f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            else -> when {
                                onGlass && palette.isHover2D -> palette.cardSurfaceElevated
                                onGlass -> Color.White.copy(alpha = 0.22f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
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
