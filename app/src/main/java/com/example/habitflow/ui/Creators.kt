package com.example.habitflow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitflow.data.Habit
import com.example.habitflow.data.Task
import kotlinx.coroutines.delay
import java.time.*
import java.time.format.DateTimeFormatter

private data class BlankSegment(
    val prefix: String,
    val value: String,
    val placeholder: String,
    val accent: Color,
    val stepIndex: Int
)

private data class SegmentRange(
    val range: IntRange,
    val stepIndex: Int,
    val accent: Color
)

@Composable
private fun UnderlinedSentence(
    segments: List<BlankSegment>,
    activeStep: Int,
    onStepClick: (Int) -> Unit
) {
    val palette = PebbleTheme.palette
    val activeTextColor = palette.pureWhite
    val filledMutedColor = palette.pureWhite.copy(alpha = 0.88f)
    val placeholderColor = palette.pureWhite.copy(alpha = 0.50f)

    val (annotated, ranges) = remember(segments, activeStep, activeTextColor, filledMutedColor, placeholderColor) {
        val list = mutableListOf<SegmentRange>()
        val text = buildAnnotatedString {
            segments.forEach { seg ->
                withStyle(SpanStyle(color = activeTextColor)) { append(seg.prefix) }
                val display = seg.value.trim().ifEmpty { seg.placeholder }
                val start = length
                val color = when {
                    seg.value.isNotBlank() && seg.stepIndex == activeStep -> activeTextColor
                    seg.value.isNotBlank() -> filledMutedColor
                    seg.stepIndex == activeStep -> placeholderColor
                    else -> activeTextColor.copy(alpha = 0.72f)
                }
                val weight = if (seg.value.isNotBlank()) FontWeight.Bold else FontWeight.Normal
                withStyle(SpanStyle(color = color, fontWeight = weight)) { append(display) }
                val end = length - 1
                if (end >= start) list.add(SegmentRange(start..end, seg.stepIndex, seg.accent))
            }
        }
        text to list.toList()
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val currentOnStepClick by rememberUpdatedState(onStepClick)

    Text(
        text = annotated,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 25.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Normal
        ),
        onTextLayout = { layoutResult = it },
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val layout = layoutResult ?: return@drawBehind
                if (layout.layoutInput.text != annotated) return@drawBehind
                val textLen = layout.layoutInput.text.length
                if (textLen == 0) return@drawBehind
                val stroke = 2.2.dp.toPx()
                val yOffset = 1.dp.toPx()
                ranges.forEach { segRange ->
                    val startOffset = segRange.range.first.coerceIn(0, textLen - 1)
                    val endOffset = segRange.range.last.coerceIn(startOffset, textLen - 1)
                    val firstLine = layout.getLineForOffset(startOffset)
                    val lastLine = layout.getLineForOffset(endOffset)
                    for (line in firstLine..lastLine) {
                        val lineStart = if (line == firstLine) startOffset else layout.getLineStart(line)
                        val lineEnd = if (line == lastLine) {
                            (endOffset + 1).coerceAtMost(textLen)
                        } else {
                            layout.getLineEnd(line, visibleEnd = true).coerceAtMost(textLen)
                        }
                        if (lineEnd > lineStart) {
                            val left = layout.getHorizontalPosition(lineStart, usePrimaryDirection = true)
                            val right = layout.getHorizontalPosition(lineEnd, usePrimaryDirection = true)
                            val startX = minOf(left, right)
                            val endX = maxOf(left, right)
                            val y = layout.getLineBottom(line) - yOffset
                            if (endX > startX) {
                                drawLine(
                                    color = segRange.accent,
                                    start = Offset(startX, y),
                                    end = Offset(endX, y),
                                    strokeWidth = stroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
            .pointerInput(annotated, ranges) {
                detectTapGestures { offset ->
                    val layout = layoutResult ?: return@detectTapGestures
                    if (layout.layoutInput.text != annotated) return@detectTapGestures
                    val pos = layout.getOffsetForPosition(offset)
                    ranges.firstOrNull { pos in it.range }?.let { currentOnStepClick(it.stepIndex) }
                }
            }
    )
}

@Composable
private fun CreatorSuggestionPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassPill(selected = selected, onClick = onClick) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = palette.pureWhite
        )
    }
}

@Composable
private fun CreatorBottomInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    canProceed: Boolean,
    isFinalTextStep: Boolean = false,
    onNext: () -> Unit
) {
    val palette = PebbleTheme.palette
    val barGradient = remember(palette) {
        Brush.horizontalGradient(listOf(palette.accentAmber, palette.accentOrange, palette.accentRed))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(palette.dockBlack)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(barGradient)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textMuted
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.pureWhite),
                    cursorBrush = SolidColor(palette.accentOrange),
                    keyboardOptions = KeyboardOptions(imeAction = if (isFinalTextStep) ImeAction.Done else ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { if (canProceed) onNext() },
                        onDone = { if (canProceed) onNext() }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Surface(
                onClick = onNext,
                enabled = canProceed,
                shape = CircleShape,
                color = if (canProceed) palette.pureWhite else Color.White.copy(alpha = 0.14f),
                contentColor = if (canProceed) palette.obsidian else palette.pureWhite.copy(alpha = 0.45f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next")
                }
            }
        }
    }
}

@Composable
private fun creatorFieldColors(borderless: Boolean = false): TextFieldColors {
    val palette = PebbleTheme.palette
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.pureWhite,
        unfocusedTextColor = palette.pureWhite,
        focusedContainerColor = if (borderless) Color.Transparent else palette.obsidian.copy(alpha = 0.45f),
        unfocusedContainerColor = if (borderless) Color.Transparent else palette.obsidian.copy(alpha = 0.30f),
        focusedBorderColor = if (borderless) Color.Transparent else palette.pureWhite,
        unfocusedBorderColor = if (borderless) Color.Transparent else Color.White.copy(alpha = 0.34f),
        focusedLabelColor = palette.accentAmber,
        unfocusedLabelColor = palette.textSecondary,
        focusedPlaceholderColor = palette.textMuted,
        unfocusedPlaceholderColor = palette.textMuted,
        cursorColor = palette.accentAmber
    )
}

@Composable
private fun CompactGlassActionPill(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassPill(
        selected = selected,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.pureWhite
        )
    }
}

@Composable
private fun ScheduleCardHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    subtitleHighlighted: Boolean,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = PebbleTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = palette.accentAmber, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (subtitleHighlighted) palette.accentAmber else palette.textSecondary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions
        )
    }
}

private data class CreatorHabitHint(val emoji: String, val label: String)

private val creatorTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val creatorDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
private val creatorDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a")
private val creatorDayInitials = listOf("M", "T", "W", "T", "F", "S", "S")
private val habitReminderPresets = listOf(420 to "7:00 AM", 540 to "9:00 AM", 750 to "12:30 PM", 1080 to "6:00 PM", 1260 to "9:00 PM")

private val habitCreatorHints = listOf(
    CreatorHabitHint("👟", "put on my running shoes"),
    CreatorHabitHint("🌬️", "take a deep breath"),
    CreatorHabitHint("🧘", "meditate for 5 mins"),
    CreatorHabitHint("🥬", "eat one healthy snack"),
    CreatorHabitHint("📖", "read 1 page"),
    CreatorHabitHint("💧", "drink a glass of water"),
    CreatorHabitHint("📝", "write 3 sentences")
)
private val habitCreatorHintEmojis = habitCreatorHints.map { it.emoji }.toSet() + "🌱"

private val cueCreatorHints = listOf(
    "at 7:00 AM in the kitchen",
    "after morning coffee at my desk",
    "at 12:30 PM outside",
    "after work in the living room",
    "at 9:30 PM by my bed",
    "right after brushing my teeth"
)

private val identityCreatorHints = listOf(
    "a runner",
    "a calm and mindful person",
    "a lifelong reader",
    "a consistent writer",
    "an active and healthy person",
    "someone who keeps promises"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitCreatorScreen(
    existing: Habit?,
    initialDate: LocalDate? = null,
    prefill: Habit? = null,
    backHandlerEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: (Habit) -> Unit
) {
    val palette = PebbleTheme.palette
    val seed = existing ?: prefill
    var step by remember {
        mutableIntStateOf(
            if (existing == null && prefill != null && prefill.name.isNotBlank()) {
                when {
                    prefill.cue.isBlank() -> 1
                    prefill.identity.isBlank() -> 2
                    else -> 3
                }
            } else {
                0
            }
        )
    }
    var name by remember { mutableStateOf(seed?.name ?: "") }
    var cue by remember { mutableStateOf(seed?.cue ?: "") }
    var identity by remember { mutableStateOf(seed?.identity ?: "") }
    var note by remember { mutableStateOf(seed?.note ?: "") }
    var emoji by remember { mutableStateOf(seed?.emoji ?: "🌱") }
    var mask by remember { mutableIntStateOf(seed?.daysMask ?: 127) }
    var minutes by remember { mutableStateOf(seed?.reminderMinutes) }
    var startDate by remember {
        mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.createdEpochDay) } ?: initialDate ?: LocalDate.now())
    }
    var pickEmoji by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var submitted by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step >= 3) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    BackHandler(enabled = backHandlerEnabled) {
        if (step > 0) step-- else onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.screenGradient)
            .drawWithCache {
                val glowBrush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlow, Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.08f),
                    radius = (size.width * 0.90f).coerceAtLeast(1f)
                )
                onDrawBehind { drawCircle(brush = glowBrush) }
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .statusBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (step > 0) {
                        LiquidGlassIconCircle(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            size = 36.dp,
                            iconSize = 18.dp,
                            onClick = { step-- }
                        )
                    }
                    SectionLabel(
                        text = when {
                            step < 3 && existing == null -> "Define your habit"
                            step < 3 -> "Edit your habit"
                            else -> "Schedule & reminders"
                        }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step < 3 && name.isNotBlank()) {
                        CompactGlassActionPill(label = "Schedule") { step = 3 }
                    }
                    LiquidGlassIconCircle(
                        icon = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Close",
                        size = 36.dp,
                        iconSize = 20.dp,
                        onClick = onDismiss
                    )
                }
            }

            AnimatedContent(
                targetState = step < 3,
                transitionSpec = {
                    val forward = !targetState // false means entering step 3
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(160)))
                        .using(SizeTransform(clip = false))
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "habit creator stage"
            ) { sentenceStage ->
                if (sentenceStage) {
                    Column(Modifier.fillMaxSize()) {
                        val segments = listOf(
                            BlankSegment("I will ", name, "habit", palette.accentAmber, 0),
                            BlankSegment(", ", cue, "time/location", palette.pureWhite, 1),
                            BlankSegment(" so that I can become ", identity, "type of person I want to be", palette.accentOrange, 2)
                        )
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 22.dp)
                                    .padding(bottom = 84.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                UnderlinedSentence(
                                    segments = segments,
                                    activeStep = step,
                                    onStepClick = { target ->
                                        if (target == 0 || name.isNotBlank()) step = target
                                    }
                                )

                                AnimatedContent(
                                    targetState = step,
                                    transitionSpec = {
                                        val forward = targetState > initialState
                                        (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(200)))
                                            .togetherWith(slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(150)))
                                            .using(SizeTransform(clip = false))
                                    },
                                    label = "habit step"
                                ) { currentStep ->
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Text(
                                            when (currentStep) {
                                                0 -> "What's the two-minute version of what you want to do?"
                                                1 -> "When and where will you do it?"
                                                else -> "Who is the type of person you want to become?"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.20f))
                                        Text(
                                            "Select from below or type your own",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textSecondary
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            when (currentStep) {
                                                0 -> habitCreatorHints.forEach { hint ->
                                                    CreatorSuggestionPill(
                                                        text = hint.label,
                                                        selected = name.trim().equals(hint.label, ignoreCase = true),
                                                        onClick = {
                                                            if (name.trim().equals(hint.label, ignoreCase = true)) {
                                                                name = ""
                                                            } else {
                                                                name = hint.label
                                                                if (emoji in habitCreatorHintEmojis) emoji = hint.emoji
                                                            }
                                                        }
                                                    )
                                                }
                                                1 -> cueCreatorHints.forEach { option ->
                                                    CreatorSuggestionPill(
                                                        text = option,
                                                        selected = cue.trim().equals(option, ignoreCase = true),
                                                        onClick = { cue = if (cue.trim().equals(option, ignoreCase = true)) "" else option }
                                                    )
                                                }
                                                else -> identityCreatorHints.forEach { option ->
                                                    CreatorSuggestionPill(
                                                        text = option,
                                                        selected = identity.trim().equals(option, ignoreCase = true),
                                                        onClick = { identity = if (identity.trim().equals(option, ignoreCase = true)) "" else option }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            LiquidGlassIconCircle(
                                icon = Icons.Default.QuestionMark,
                                contentDescription = "Habit tip",
                                size = 40.dp,
                                iconSize = 18.dp,
                                onClick = { showHelp = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 18.dp, bottom = 14.dp)
                            )
                        }

                        CreatorBottomInputBar(
                            value = when (step) { 0 -> name; 1 -> cue; else -> identity },
                            onValueChange = {
                                when (step) {
                                    0 -> name = it
                                    1 -> cue = it
                                    else -> identity = it
                                }
                            },
                            placeholder = when (step) { 0 -> "habit"; 1 -> "time/location"; else -> "type of person I want to be" },
                            canProceed = step != 0 || name.isNotBlank(),
                            isFinalTextStep = step == 2,
                            onNext = {
                                if (step < 3 && (step != 0 || name.isNotBlank())) step++
                            }
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                onClick = { pickEmoji = !pickEmoji },
                                shape = RoundedCornerShape(18.dp),
                                color = palette.obsidian,
                                border = BorderStroke(1.dp, palette.accentRimBorder)
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(emoji.ifBlank { "🌱" }, fontSize = 26.sp)
                                    Text("Icon", style = MaterialTheme.typography.labelSmall, color = palette.accentAmber)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val summary = buildString {
                                    append("I will ")
                                    append(name.trim())
                                    if (cue.isNotBlank()) append(", ${cue.trim()}")
                                    if (identity.isNotBlank()) append(" so that I can become ${identity.trim()}")
                                }
                                Text(summary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                Text("Tap Back above to edit sentence", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = pickEmoji,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = emoji,
                                    onValueChange = { emoji = it.take(8) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Or enter any emoji") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = creatorFieldColors()
                                )
                                Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    emojiGroups.forEach { (group, symbols) ->
                                        val symbolList = remember(symbols) { symbols.split(" ") }
                                        Text(group, style = MaterialTheme.typography.labelLarge, color = palette.accentAmber)
                                        FlowRow {
                                            symbolList.forEach { symbol ->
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

                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Repeat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CompactGlassActionPill(label = "Daily", selected = mask == 127) { mask = 127 }
                                    CompactGlassActionPill(label = "Weekdays", selected = mask == 31) { mask = 31 }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                creatorDayInitials.forEachIndexed { i, day ->
                                    val selected = mask and (1 shl i) != 0
                                    LiquidGlassPill(
                                        selected = selected,
                                        onClick = { mask = mask xor (1 shl i) },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.weight(1f).height(38.dp)
                                    ) {
                                        Text(day, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.pureWhite)
                                    }
                                }
                            }
                            Text(
                                when (mask) { 0 -> "Select at least one day"; 127 -> "Every day"; 31 -> "Monday – Friday"; else -> "Selected days" },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (mask == 0) Color(0xFFFFD6DA) else palette.textSecondary
                            )
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        val todayDate = LocalDate.now()
                        val tomorrowDate = todayDate.plusDays(1)
                        val customStart = startDate != todayDate && startDate != tomorrowDate
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ScheduleCardHeader(
                                icon = Icons.Default.Event,
                                title = "Start date",
                                subtitle = startDate.format(creatorDateFormatter),
                                subtitleHighlighted = true
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPill(
                                    selected = startDate == todayDate,
                                    onClick = { startDate = todayDate },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Today", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                }
                                LiquidGlassPill(
                                    selected = startDate == tomorrowDate,
                                    onClick = { startDate = tomorrowDate },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tomorrow", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                }
                                LiquidGlassPill(
                                    selected = customStart,
                                    onClick = { pickDate = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Pick date", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                }
                            }
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Notifications,
                                    title = "Reminder",
                                    subtitle = minutes?.coerceIn(0, 1439)?.let { LocalTime.of(it / 60, it % 60).format(creatorTimeFormatter) } ?: "No reminder",
                                    subtitleHighlighted = minutes != null
                                ) {
                                    CompactGlassActionPill(
                                        label = if (minutes != null) "Change" else "Pick time",
                                        selected = minutes != null && habitReminderPresets.none { it.first == minutes }
                                    ) {
                                        pickTime = true
                                    }
                                    if (minutes != null) {
                                        CompactGlassActionPill(label = "Clear") { minutes = null }
                                    }
                                }
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(habitReminderPresets, key = { it.first }) { (mins, label) ->
                                    LiquidGlassPill(
                                        selected = minutes == mins,
                                        onClick = { minutes = if (minutes == mins) null else mins }
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                            }
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            label = { Text("Extra note (optional)") },
                            placeholder = { Text("Any helpful cue or detail") },
                            minLines = 1,
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            colors = creatorFieldColors(borderless = true)
                        )
                    }

                    BlackActionPill(
                        onClick = {
                            if (!submitted) {
                                submitted = true
                                focusManager.clearFocus()
                                keyboard?.hide()
                                onSave(
                                    (existing ?: Habit(name = "")).copy(
                                        name = name.capitalizeFirst(),
                                        cue = cue.trim(),
                                        identity = identity.trim(),
                                        note = note.trim(),
                                        emoji = emoji.trim().ifBlank { "🌱" },
                                        daysMask = mask,
                                        reminderMinutes = minutes,
                                        createdEpochDay = startDate.toEpochDay()
                                    )
                                )
                            }
                        },
                        enabled = name.isNotBlank() && mask != 0 && !submitted,
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Text(
                            if (existing == null) "Create habit" else "Save changes",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (existing != null) {
                        TextButton(onClick = { onDelete(existing) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Delete habit", color = Color(0xFFFFD6DA), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    }
                }
            }
        }
    }

    if (pickDate) {
        PebbleDatePickerDialog(
            initialDate = startDate,
            onDismiss = { pickDate = false },
            onConfirm = { startDate = it; pickDate = false }
        )
    }
    if (pickTime) {
        val m = minutes ?: 540
        PebbleTimePickerDialog(
            initialHour = m / 60,
            initialMinute = m % 60,
            onDismiss = { pickTime = false },
            onConfirm = { hour, min -> minutes = hour * 60 + min; pickTime = false }
        )
    }
    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = {
                Text(
                    when (step) {
                        0 -> "The Two-Minute Rule"
                        1 -> "Implementation Intention"
                        else -> "Identity-Based Habits"
                    }
                )
            },
            text = {
                Text(
                    when (step) {
                        0 -> "Scale a new habit down until it takes two minutes or less to start — like 'put on my running shoes' or 'read 1 page'. Make showing up effortless."
                        1 -> "Linking your habit to a specific time and place ('at 7:00 AM in the kitchen') gives your brain an obvious cue to act."
                        else -> "Every repetition is a vote for the type of person you want to become. Focus on who you are building, not just the outcome."
                    }
                )
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Got it") } }
        )
    }
}

private val taskCreatorHints = listOf(
    "reply to important emails",
    "review weekly goals",
    "clean workspace for 10 mins",
    "plan tomorrow's top 3",
    "pay monthly bills",
    "pick up groceries"
)

@Composable
fun TaskCreatorScreen(
    existing: Task? = null,
    initialDate: LocalDate? = null,
    prefillTitle: String? = null,
    backHandlerEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: ((Task) -> Unit)? = null
) {
    val palette = PebbleTheme.palette
    var step by remember {
        mutableIntStateOf(if (existing == null && !prefillTitle.isNullOrBlank()) 1 else 0)
    }
    var title by remember { mutableStateOf(existing?.title ?: prefillTitle.orEmpty()) }
    var due by remember {
        mutableStateOf(
            if (existing != null) existing.dueAt
            else initialDate
                ?.takeIf { it != LocalDate.now() }
                ?.atTime(9, 0)
                ?.atZone(ZoneId.systemDefault())
                ?.toInstant()
                ?.toEpochMilli()
        )
    }
    var reminder by remember { mutableStateOf(existing?.reminderAt) }
    var pickDueDate by remember { mutableStateOf(false) }
    var pickDueTime by remember { mutableStateOf(false) }
    var pickRemDate by remember { mutableStateOf(false) }
    var pickRemTime by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(due, reminder) {
        while (true) {
            val current = System.currentTimeMillis()
            now = current
            val nextBoundary = listOfNotNull(
                reminder?.takeIf { it > current },
                due?.takeIf { it > current },
                due?.let { it - 900_000L }?.takeIf { it > current },
                due?.let { it - 3_600_000L }?.takeIf { it > current }
            ).minOrNull() ?: break
            delay((nextBoundary - current + 50L).coerceIn(250L, 60_000L))
        }
    }

    fun format(v: Long?) = v?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(creatorDateTimeFormatter) }
    fun zoned(v: Long?) = Instant.ofEpochMilli(v ?: System.currentTimeMillis()).atZone(ZoneId.systemDefault())
    fun smartTodayTime(preferredHour: Int, ensureFuture: Boolean): LocalTime {
        val current = LocalTime.now()
        val nowMin = current.hour * 60 + current.minute
        val prefMin = preferredHour * 60
        if (!ensureFuture || prefMin > nowMin + 5) return LocalTime.of(preferredHour, 0)
        val nextMin = ((current.hour + 1) * 60).coerceAtMost(23 * 60 + 59)
        return LocalTime.of(nextMin / 60, nextMin % 60)
    }
    fun withDate(existingMillis: Long?, date: LocalDate, defaultHour: Int = 18, ensureFutureIfToday: Boolean = false): Long {
        val isToday = date == LocalDate.now()
        val existingTime = existingMillis?.let { zoned(it).toLocalTime() }
        val time = when {
            existingTime != null && (!ensureFutureIfToday || !isToday || existingTime.isAfter(LocalTime.now())) -> existingTime
            isToday -> smartTodayTime(defaultHour, ensureFuture = ensureFutureIfToday)
            else -> LocalTime.of(defaultHour, 0)
        }
        return LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    fun withTime(existingMillis: Long?, hour: Int, minute: Int): Long {
        val base = existingMillis?.let { zoned(it).toLocalDate() } ?: initialDate ?: LocalDate.now()
        return LocalDateTime.of(base, LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    fun tomorrowAt(hour: Int, minute: Int = 0): Long =
        LocalDate.now().plusDays(1).atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val isUnchangedPastReminder = existing != null && reminder != null && reminder == existing.reminderAt && reminder!! <= now
    val hasInvalidPastReminder = reminder != null && reminder!! <= now && !isUnchangedPastReminder

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var submitted by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step > 0) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    BackHandler(enabled = backHandlerEnabled) {
        if (step > 0) step-- else onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.screenGradient)
            .drawWithCache {
                val glowBrush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlow, Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.08f),
                    radius = (size.width * 0.90f).coerceAtLeast(1f)
                )
                onDrawBehind { drawCircle(brush = glowBrush) }
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .statusBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (step > 0) {
                        LiquidGlassIconCircle(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            size = 36.dp,
                            iconSize = 18.dp,
                            onClick = { step-- }
                        )
                    }
                    SectionLabel(
                        text = when {
                            step == 0 && existing == null -> "Define your task"
                            step == 0 -> "Edit your task"
                            else -> "Date, time & reminders"
                        }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step == 0 && title.isNotBlank()) {
                        CompactGlassActionPill(label = "Schedule") { step = 1 }
                    }
                    LiquidGlassIconCircle(
                        icon = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Close",
                        size = 36.dp,
                        iconSize = 20.dp,
                        onClick = onDismiss
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(160)))
                        .using(SizeTransform(clip = false))
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "task creator stage"
            ) { currentStep ->
                if (currentStep == 0) {
                    Column(Modifier.fillMaxSize()) {
                        val segments = listOf(
                            BlankSegment("I need to ", title, "task", palette.accentAmber, 0),
                            BlankSegment(", due ", format(due) ?: "", "date & time", palette.pureWhite, 1),
                            BlankSegment(", remind ", format(reminder) ?: "", "reminder", palette.accentOrange, 1)
                        )
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 22.dp)
                                    .padding(bottom = 84.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                UnderlinedSentence(
                                    segments = segments,
                                    activeStep = 0,
                                    onStepClick = { target ->
                                        if (target == 1 && title.isNotBlank()) step = 1
                                    }
                                )
                                Text(
                                    "What's one clear next action you want to get done?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.20f))
                                Text(
                                    "Select from below or type your own",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textSecondary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    taskCreatorHints.forEach { hint ->
                                        CreatorSuggestionPill(
                                            text = hint,
                                            selected = title.trim().equals(hint, ignoreCase = true),
                                            onClick = { title = if (title.trim().equals(hint, ignoreCase = true)) "" else hint }
                                        )
                                    }
                                }
                            }

                            LiquidGlassIconCircle(
                                icon = Icons.Default.QuestionMark,
                                contentDescription = "Task tip",
                                size = 40.dp,
                                iconSize = 18.dp,
                                onClick = { showHelp = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 18.dp, bottom = 14.dp)
                            )
                        }

                        CreatorBottomInputBar(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = "task",
                            canProceed = title.isNotBlank(),
                            isFinalTextStep = true,
                            onNext = { if (title.isNotBlank()) step = 1 }
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("I need to ${title.trim()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            Text("Tap Back above to edit task title", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Event,
                                    title = "Due date & time",
                                    subtitle = format(due) ?: "Optional deadline",
                                    subtitleHighlighted = due != null
                                ) {
                                    if (due != null) CompactGlassActionPill("Clear") { due = null }
                                }
                            }
                            val dueDate = due?.let { zoned(it).toLocalDate() }
                            val dueTime = due?.let { zoned(it).toLocalTime() }
                            val todayDate = LocalDate.now()
                            val tomorrowDate = todayDate.plusDays(1)
                            val isTomorrow6Pm = dueDate == tomorrowDate && dueTime?.hour == 18 && dueTime.minute == 0
                            val isCustomDueDate = dueDate != null && dueDate != todayDate && dueDate != tomorrowDate
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "due-today") {
                                    LiquidGlassPill(selected = dueDate == todayDate, onClick = { due = withDate(due, todayDate, 20, ensureFutureIfToday = true) }) {
                                        Text("Today", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                                item(key = "due-tmw") {
                                    LiquidGlassPill(selected = dueDate == tomorrowDate && !isTomorrow6Pm, onClick = { due = withDate(due, tomorrowDate, 9) }) {
                                        Text("Tomorrow", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                                item(key = "due-1h") {
                                    LiquidGlassPill(selected = false, onClick = { due = System.currentTimeMillis() + 3_600_000L }) {
                                        Text("In 1 hour", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                                item(key = "due-tmw-pm") {
                                    LiquidGlassPill(selected = isTomorrow6Pm, onClick = { due = tomorrowAt(18) }) {
                                        Text("Tomorrow 6 PM", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPill(selected = isCustomDueDate, onClick = { pickDueDate = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Event, null, tint = palette.pureWhite, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick date", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                }
                                LiquidGlassPill(selected = false, onClick = { pickDueTime = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Schedule, null, tint = palette.pureWhite, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick time", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                }
                            }
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
                        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Notifications,
                                    title = "Reminder",
                                    subtitle = format(reminder) ?: "No reminder set",
                                    subtitleHighlighted = reminder != null
                                ) {
                                    if (reminder != null) CompactGlassActionPill("Clear") { reminder = null }
                                }
                            }
                            val duePresets = remember(due, now) {
                                val d = due
                                if (d == null) emptyList()
                                else listOf(
                                    "At due time" to d,
                                    "15 min before" to (d - 900_000L),
                                    "1 hour before" to (d - 3_600_000L)
                                ).filter { it.second > now }
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(duePresets, key = { "rel-${it.first}" }) { (label, target) ->
                                    LiquidGlassPill(
                                        selected = reminder == target,
                                        onClick = { reminder = target; now = System.currentTimeMillis() }
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                                item(key = "rem-30m") {
                                    LiquidGlassPill(selected = false, onClick = { reminder = System.currentTimeMillis() + 1_800_000L; now = System.currentTimeMillis() }) {
                                        Text("In 30 min", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                                item(key = "rem-2h") {
                                    LiquidGlassPill(selected = false, onClick = { reminder = System.currentTimeMillis() + 7_200_000L; now = System.currentTimeMillis() }) {
                                        Text("In 2 hours", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                                item(key = "rem-tmw-am") {
                                    LiquidGlassPill(selected = false, onClick = { reminder = tomorrowAt(9); now = System.currentTimeMillis() }) {
                                        Text("Tomorrow 9 AM", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPill(selected = false, onClick = { pickRemDate = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Event, null, tint = palette.pureWhite, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick date", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                }
                                LiquidGlassPill(selected = false, onClick = { pickRemTime = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Schedule, null, tint = palette.pureWhite, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick time", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                                }
                            }
                            if (hasInvalidPastReminder) {
                                Text(
                                    "Choose a future reminder time or tap Clear.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFFD6DA),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            } else if (isUnchangedPastReminder) {
                                Text(
                                    "This reminder already passed and will be cleared when saved.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }

                    BlackActionPill(
                        onClick = {
                            val current = System.currentTimeMillis()
                            val unchangedPast = existing != null && reminder != null && reminder == existing.reminderAt && reminder!! <= current
                            val effectiveReminder = if (unchangedPast) null else reminder
                            if (!submitted && (effectiveReminder == null || effectiveReminder > current)) {
                                submitted = true
                                focusManager.clearFocus()
                                keyboard?.hide()
                                val fallbackCreatedDay = (initialDate ?: LocalDate.now()).toEpochDay()
                                val baseTask = existing ?: Task(title = "", createdEpochDay = fallbackCreatedDay)
                                val safeCreatedDay = if (baseTask.createdEpochDay <= 0L && due == null) {
                                    fallbackCreatedDay
                                } else {
                                    baseTask.createdEpochDay
                                }
                                onSave(
                                    baseTask.copy(
                                        title = title.capitalizeFirst(),
                                        dueAt = due,
                                        reminderAt = effectiveReminder,
                                        createdEpochDay = safeCreatedDay
                                    )
                                )
                            } else if (reminder != null && reminder!! <= current && !unchangedPast) {
                                now = current
                            }
                        },
                        enabled = title.isNotBlank() && !submitted && !hasInvalidPastReminder,
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Text(
                            if (existing == null) "Add task" else "Save changes",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (existing != null && onDelete != null) {
                        TextButton(onClick = { onDelete(existing) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Delete task", color = Color(0xFFFFD6DA), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    }
                }
            }
        }
    }

    if (pickDueDate) {
        PebbleDatePickerDialog(
            initialDate = due?.let { zoned(it).toLocalDate() } ?: initialDate ?: LocalDate.now(),
            onDismiss = { pickDueDate = false },
            onConfirm = { date -> due = withDate(due, date, ensureFutureIfToday = due == null); pickDueDate = false }
        )
    }
    if (pickDueTime) {
        val z = zoned(due)
        PebbleTimePickerDialog(
            initialHour = z.hour,
            initialMinute = z.minute,
            onDismiss = { pickDueTime = false },
            onConfirm = { hour, min -> due = withTime(due, hour, min); pickDueTime = false }
        )
    }
    if (pickRemDate) {
        PebbleDatePickerDialog(
            initialDate = zoned(reminder ?: due).toLocalDate(),
            onDismiss = { pickRemDate = false },
            onConfirm = { date ->
                reminder = withDate(reminder ?: due, date, 9, ensureFutureIfToday = true)
                now = System.currentTimeMillis()
                pickRemDate = false
            }
        )
    }
    if (pickRemTime) {
        val z = zoned(reminder ?: due)
        PebbleTimePickerDialog(
            initialHour = z.hour,
            initialMinute = z.minute,
            onDismiss = { pickRemTime = false },
            onConfirm = { hour, min -> reminder = withTime(reminder ?: due, hour, min); now = System.currentTimeMillis(); pickRemTime = false }
        )
    }
    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("Clear next action") },
            text = { Text("Write a specific, concrete action you can start right away. On the next screen you can set its due date, time, and reminder.") },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Got it") } }
        )
    }
}
