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
        val list = mutableListOf<Pair<IntRange, Int>>()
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
                if (end >= start) list.add((start..end) to seg.stepIndex)
            }
        }
        text to list.toList()
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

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
                val stroke = 2.2.dp.toPx()
                val yOffset = 1.dp.toPx()
                ranges.forEachIndexed { idx, (range, _) ->
                    val accent = segments[idx].accent
                    val firstLine = layout.getLineForOffset(range.first)
                    val lastLine = layout.getLineForOffset(range.last)
                    for (line in firstLine..lastLine) {
                        val lineStart = if (line == firstLine) range.first else layout.getLineStart(line)
                        val lineEnd = if (line == lastLine) range.last + 1 else layout.getLineEnd(line, visibleEnd = true)
                        val left = layout.getHorizontalPosition(lineStart, usePrimaryDirection = true)
                        val right = layout.getHorizontalPosition(lineEnd, usePrimaryDirection = true)
                        val y = layout.getLineBottom(line) - yOffset
                        if (right > left) {
                            drawLine(
                                color = accent,
                                start = Offset(left, y),
                                end = Offset(right, y),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
            .pointerInput(ranges) {
                detectTapGestures { offset ->
                    val layout = layoutResult ?: return@detectTapGestures
                    val pos = layout.getOffsetForPosition(offset)
                    ranges.firstOrNull { pos in it.first }?.let { onStepClick(it.second) }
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
    LiquidGlassPill(selected = selected, onClick = onClick) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = LocalContentColor.current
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
                .background(
                    if (palette.isHover2D) palette.doneGradient
                    else Brush.horizontalGradient(listOf(palette.accentAmber, palette.accentOrange, palette.accentRed))
                )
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
            val nextBg = when {
                palette.isHover2D && canProceed -> palette.hoverWhiteSurface
                palette.isHover2D -> palette.cardSurfaceElevated
                canProceed -> palette.pureWhite
                else -> Color.White.copy(alpha = 0.14f)
            }
            val nextFg = when {
                palette.isHover2D && canProceed -> palette.hoverWhiteContent
                palette.isHover2D -> palette.textMuted
                canProceed -> palette.obsidian
                else -> palette.pureWhite.copy(alpha = 0.45f)
            }
            Surface(
                onClick = onNext,
                enabled = canProceed,
                shape = CircleShape,
                color = nextBg,
                contentColor = nextFg,
                modifier = Modifier
                    .size(44.dp)
                    .hoverShadow2D(
                        enabled = palette.isHover2D && canProceed,
                        isCircle = true,
                        elevation = 6.dp,
                        shadowColor = palette.shadowColor
                    )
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
        focusedContainerColor = when {
            borderless -> Color.Transparent
            palette.isHover2D -> palette.cardSurfaceCalm
            else -> palette.obsidian.copy(alpha = 0.45f)
        },
        unfocusedContainerColor = when {
            borderless -> Color.Transparent
            palette.isHover2D -> palette.cardSurfaceCalm.copy(alpha = 0.85f)
            else -> palette.obsidian.copy(alpha = 0.30f)
        },
        focusedBorderColor = when {
            borderless -> Color.Transparent
            palette.isHover2D -> palette.accentOrange
            else -> palette.pureWhite
        },
        unfocusedBorderColor = when {
            borderless -> Color.Transparent
            palette.isHover2D -> palette.cardBorderColor
            else -> Color.White.copy(alpha = 0.34f)
        },
        focusedLabelColor = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber,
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
    LiquidGlassPill(
        selected = selected,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = LocalContentColor.current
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
        Icon(icon, contentDescription = null, tint = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber, modifier = Modifier.size(20.dp))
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

private val habitCreatorHints = listOf(
    CreatorHabitHint("👟", "put on my running shoes"),
    CreatorHabitHint("🌬️", "take a deep breath"),
    CreatorHabitHint("🧘", "meditate for 5 mins"),
    CreatorHabitHint("🥬", "eat one healthy snack"),
    CreatorHabitHint("📖", "read 1 page"),
    CreatorHabitHint("💧", "drink a glass of water"),
    CreatorHabitHint("📝", "write 3 sentences")
)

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
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: (Habit) -> Unit
) {
    val palette = PebbleTheme.palette
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var cue by remember { mutableStateOf(existing?.cue ?: "") }
    var identity by remember { mutableStateOf(existing?.identity ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var emoji by remember { mutableStateOf(existing?.emoji ?: "🌱") }
    var mask by remember { mutableIntStateOf(existing?.daysMask ?: 127) }
    var minutes by remember { mutableStateOf(existing?.reminderMinutes) }
    var startDate by remember {
        mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.createdEpochDay) } ?: LocalDate.now())
    }
    var pickEmoji by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

    val hintEmojis = remember { habitCreatorHints.map { it.emoji }.toSet() + "🌱" }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy") }
    val reminderPresets = remember { listOf(420 to "7:00 AM", 540 to "9:00 AM", 750 to "12:30 PM", 1080 to "6:00 PM", 1260 to "9:00 PM") }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var submitted by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step >= 3) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    BackHandler {
        if (step > 0) step-- else onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.screenGradient)
            .marsCosmicBackdrop(
                palette = palette,
                orbCenterYFraction = 0.96f,
                orbRadiusFraction = 0.58f,
                orbAlpha = if (step < 3) 0.96f else 0.72f
            )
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
                LiquidGlassIconCircle(
                    icon = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Close",
                    size = 36.dp,
                    iconSize = 20.dp,
                    onClick = onDismiss
                )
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
                                        HorizontalDivider(color = palette.dividerColor)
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
                                                                if (emoji in hintEmojis) emoji = hint.emoji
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
                                contentDescription = "Atomic Habits tip",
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
                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                onClick = { pickEmoji = !pickEmoji },
                                shape = RoundedCornerShape(18.dp),
                                color = if (palette.isHover2D) palette.cardSurfaceCalm else palette.obsidian,
                                border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.accentRimBorder)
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
                                    onValueChange = { emoji = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Or enter any emoji") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = creatorFieldColors()
                                )
                                Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    emojiGroups.forEach { (group, symbols) ->
                                        Text(group, style = MaterialTheme.typography.labelLarge, color = palette.accentAmber)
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

                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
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
                                listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, day ->
                                    val selected = mask and (1 shl i) != 0
                                    LiquidGlassPill(
                                        selected = selected,
                                        onClick = { mask = mask xor (1 shl i) },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.weight(1f).height(38.dp)
                                    ) {
                                        Text(day, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = LocalContentColor.current)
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

                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                        val todayDate = LocalDate.now()
                        val tomorrowDate = todayDate.plusDays(1)
                        val customStart = startDate != todayDate && startDate != tomorrowDate
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ScheduleCardHeader(
                                icon = Icons.Default.Event,
                                title = "Start date",
                                subtitle = startDate.format(dateFormatter),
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
                                    Text("Today", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                }
                                LiquidGlassPill(
                                    selected = startDate == tomorrowDate,
                                    onClick = { startDate = tomorrowDate },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tomorrow", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                }
                                LiquidGlassPill(
                                    selected = customStart,
                                    onClick = { pickDate = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Pick date", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                }
                            }
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.padding(horizontal = 16.dp)) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Notifications,
                                    title = "Reminder",
                                    subtitle = minutes?.let { LocalTime.of(it / 60, it % 60).format(timeFormatter) } ?: "No reminder",
                                    subtitleHighlighted = minutes != null
                                ) {
                                    CompactGlassActionPill(
                                        label = if (minutes != null) "Change" else "Pick time",
                                        selected = minutes != null && reminderPresets.none { it.first == minutes }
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
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(reminderPresets, key = { it.first }) { (mins, label) ->
                                    LiquidGlassPill(
                                        selected = minutes == mins,
                                        onClick = { minutes = if (minutes == mins) null else mins }
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                            }
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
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
                                        name = name.trim(),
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
                        val ctaLabel = if (existing == null) "Create habit" else "Save changes"
                        Text(
                            if (palette.isHover2D) ctaLabel.uppercase() else ctaLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (palette.isHover2D) 0.9.sp else 0.sp
                        )
                        if (palette.isHover2D) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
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
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit
) {
    val palette = PebbleTheme.palette
    var step by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf<Long?>(null) }
    var reminder by remember { mutableStateOf<Long?>(null) }
    var pickDueDate by remember { mutableStateOf(false) }
    var pickDueTime by remember { mutableStateOf(false) }
    var pickRemDate by remember { mutableStateOf(false) }
    var pickRemTime by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(reminder) {
        now = System.currentTimeMillis()
        while (reminder != null && reminder!! > now) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    val dateTimeFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a") }
    fun format(v: Long?) = v?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(dateTimeFormatter) }
    fun zoned(v: Long?) = Instant.ofEpochMilli(v ?: System.currentTimeMillis()).atZone(ZoneId.systemDefault())
    fun withDate(existing: Long?, date: LocalDate, defaultHour: Int = 18): Long {
        val time = existing?.let { zoned(it).toLocalTime() } ?: LocalTime.of(defaultHour, 0)
        return LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    fun withTime(existing: Long?, hour: Int, minute: Int): Long {
        val base = existing?.let { zoned(it).toLocalDate() } ?: LocalDate.now()
        return LocalDateTime.of(base, LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    fun tomorrowAt(hour: Int, minute: Int = 0): Long =
        LocalDate.now().plusDays(1).atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var submitted by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step > 0) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    BackHandler {
        if (step > 0) step-- else onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.screenGradient)
            .marsCosmicBackdrop(
                palette = palette,
                orbCenterYFraction = 0.96f,
                orbRadiusFraction = 0.58f,
                orbAlpha = if (step == 0) 0.96f else 0.72f
            )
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
                        text = if (step == 0) "Define your task" else "Date, time & reminders"
                    )
                }
                LiquidGlassIconCircle(
                    icon = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Close",
                    size = 36.dp,
                    iconSize = 20.dp,
                    onClick = onDismiss
                )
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
                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("I need to ${title.trim()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            Text("Tap Back above to edit task title", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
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
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "due-today") {
                                    LiquidGlassPill(selected = dueDate == todayDate, onClick = { due = withDate(due, todayDate, 20) }) {
                                        Text("Today", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                                item(key = "due-tmw") {
                                    LiquidGlassPill(selected = dueDate == tomorrowDate && !isTomorrow6Pm, onClick = { due = withDate(due, tomorrowDate, 9) }) {
                                        Text("Tomorrow", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                                item(key = "due-1h") {
                                    LiquidGlassPill(selected = false, onClick = { due = System.currentTimeMillis() + 3_600_000L }) {
                                        Text("In 1 hour", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                                item(key = "due-tmw-pm") {
                                    LiquidGlassPill(selected = isTomorrow6Pm, onClick = { due = tomorrowAt(18) }) {
                                        Text("Tomorrow 6 PM", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPill(selected = false, onClick = { pickDueDate = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Event, null, tint = LocalContentColor.current, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick date", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                }
                                LiquidGlassPill(selected = false, onClick = { pickDueTime = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Schedule, null, tint = LocalContentColor.current, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick time", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                }
                            }
                        }
                    }

                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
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
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(duePresets, key = { "rel-${it.first}" }) { (label, target) ->
                                    LiquidGlassPill(
                                        selected = reminder == target,
                                        onClick = { reminder = target; now = System.currentTimeMillis() }
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                                item(key = "rem-30m") {
                                    LiquidGlassPill(selected = false, onClick = { reminder = System.currentTimeMillis() + 1_800_000L; now = System.currentTimeMillis() }) {
                                        Text("In 30 min", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                                item(key = "rem-2h") {
                                    LiquidGlassPill(selected = false, onClick = { reminder = System.currentTimeMillis() + 7_200_000L; now = System.currentTimeMillis() }) {
                                        Text("In 2 hours", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                                item(key = "rem-tmw-am") {
                                    LiquidGlassPill(selected = false, onClick = { reminder = tomorrowAt(9); now = System.currentTimeMillis() }) {
                                        Text("Tomorrow 9 AM", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPill(selected = false, onClick = { pickRemDate = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Event, null, tint = LocalContentColor.current, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick date", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                }
                                LiquidGlassPill(selected = false, onClick = { pickRemTime = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Schedule, null, tint = LocalContentColor.current, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick time", style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
                                }
                            }
                            if (reminder != null && reminder!! <= now) {
                                Text(
                                    "Choose a future reminder time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFFD6DA),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }

                    BlackActionPill(
                        onClick = {
                            val current = System.currentTimeMillis()
                            if (!submitted && (reminder == null || reminder!! > current)) {
                                submitted = true
                                focusManager.clearFocus()
                                keyboard?.hide()
                                onSave(Task(title = title.trim(), dueAt = due, reminderAt = reminder))
                            } else if (reminder != null && reminder!! <= current) {
                                now = current
                            }
                        },
                        enabled = title.isNotBlank() && !submitted && (reminder == null || reminder!! > now),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Text(
                            if (palette.isHover2D) "ADD TASK" else "Add task",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (palette.isHover2D) 0.9.sp else 0.sp
                        )
                        if (palette.isHover2D) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    }
                }
            }
        }
    }

    if (pickDueDate) {
        PebbleDatePickerDialog(
            initialDate = zoned(due).toLocalDate(),
            onDismiss = { pickDueDate = false },
            onConfirm = { date -> due = withDate(due, date); pickDueDate = false }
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
            onConfirm = { date -> reminder = withDate(reminder ?: due, date, 9); now = System.currentTimeMillis(); pickRemDate = false }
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
