package com.example.habitflow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.input.pointer.pointerInput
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

private val AmberAccent = Color(0xFFE5A93B)
private val CoralAccent = Color(0xFFE07A5F)
private val PlumAccent = Color(0xFF9B6B9E)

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
    val activeTextColor = MaterialTheme.colorScheme.onBackground
    val filledMutedColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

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
                val weight = if (seg.value.isNotBlank()) FontWeight.Medium else FontWeight.Normal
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
            lineHeight = 35.sp,
            fontWeight = FontWeight.Normal
        ),
        onTextLayout = { layoutResult = it },
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val layout = layoutResult ?: return@drawBehind
                val stroke = 2.dp.toPx()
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        ),
        shadowElevation = if (selected) 0.dp else 1.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
        )
    }
}

@Composable
private fun CreatorBottomInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    canProceed: Boolean,
    onNext: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(AmberAccent, CoralAccent, PlumAccent)))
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { if (canProceed) onNext() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Surface(
                onClick = onNext,
                enabled = canProceed,
                shape = CircleShape,
                color = if (canProceed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (canProceed) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next")
                }
            }
        }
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
@Composable fun HabitCreatorScreen(
    existing: Habit?,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: (Habit) -> Unit
) {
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

    BackHandler {
        if (step > 0) step-- else onDismiss()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Header
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step > 0) {
                        Surface(
                            onClick = { step-- },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text(
                        when {
                            step < 3 && existing == null -> "DEFINE YOUR HABIT"
                            step < 3 -> "EDIT YOUR HABIT"
                            else -> "SCHEDULE & REMINDERS"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close", modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (step < 3) {
                val segments = listOf(
                    BlankSegment("I will ", name, "habit", AmberAccent, 0),
                    BlankSegment(", ", cue, "time/location", CoralAccent, 1),
                    BlankSegment(" so that I can become ", identity, "type of person I want to be", PlumAccent, 2)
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

                        AnimatedContent(targetState = step, label = "habit step") { currentStep ->
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    when (currentStep) {
                                        0 -> "What's the two-minute version of what you want to do?"
                                        1 -> "When and where will you do it?"
                                        else -> "Who is the type of person you want to become?"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                                Text(
                                    "Select from below or type your own",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

                    // Help "?" button
                    Surface(
                        onClick = { showHelp = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 14.dp)
                            .size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.QuestionMark, contentDescription = "Atomic Habits tip", modifier = Modifier.size(18.dp))
                        }
                    }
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
                    onNext = {
                        if (step < 3 && (step != 0 || name.isNotBlank())) step++
                    }
                )
            } else {
                // Step 3: Schedule, Start Date & 12h Reminders Page
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                onClick = { pickEmoji = !pickEmoji },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(emoji.ifBlank { "🌱" }, fontSize = 26.sp)
                                    Text("Icon", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val summary = buildString {
                                    append("I will ")
                                    append(name.trim())
                                    if (cue.isNotBlank()) append(", ${cue.trim()}")
                                    if (identity.isNotBlank()) append(" so that I can become ${identity.trim()}")
                                }
                                Text(summary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text("Tap Back above to edit sentence", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                    // Repeat days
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
                        }
                    }

                    // Start Date
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Event, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Start date", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(startDate.format(dateFormatter), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item(key = "start-today") {
                                    val t = LocalDate.now()
                                    FilterChip(selected = startDate == t, onClick = { startDate = t }, label = { Text("Today") })
                                }
                                item(key = "start-tmw") {
                                    val t = LocalDate.now().plusDays(1)
                                    FilterChip(selected = startDate == t, onClick = { startDate = t }, label = { Text("Tomorrow") })
                                }
                                item(key = "start-pick") {
                                    FilterChip(selected = false, onClick = { pickDate = true }, label = { Text("Pick date") })
                                }
                            }
                        }
                    }

                    // 12h Reminder Time
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Reminder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        minutes?.let { LocalTime.of(it / 60, it % 60).format(timeFormatter) } ?: "No reminder",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (minutes != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { pickTime = true }) {
                                    Text(if (minutes != null) "Change" else "Pick time")
                                }
                                if (minutes != null) TextButton(onClick = { minutes = null }) { Text("Clear") }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(reminderPresets, key = { it.first }) { (mins, label) ->
                                    FilterChip(
                                        selected = minutes == mins,
                                        onClick = { minutes = if (minutes == mins) null else mins },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Extra note (optional)") },
                        placeholder = { Text("Any helpful cue or detail") },
                        shape = RoundedCornerShape(16.dp)
                    )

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
                                    reminderMinutes = minutes,
                                    createdEpochDay = startDate.toEpochDay()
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

@Composable fun TaskCreatorScreen(
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit
) {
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

    BackHandler {
        if (step > 0) step-- else onDismiss()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step > 0) {
                        Surface(
                            onClick = { step-- },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text(
                        if (step == 0) "DEFINE YOUR TASK" else "DATE, TIME & REMINDERS",
                        style = MaterialTheme.typography.labelLarge,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close", modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (step == 0) {
                val segments = listOf(
                    BlankSegment("I need to ", title, "task", AmberAccent, 0),
                    BlankSegment(", due ", format(due) ?: "", "date & time", CoralAccent, 1),
                    BlankSegment(", remind ", format(reminder) ?: "", "reminder", PlumAccent, 1)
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
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        Text(
                            "Select from below or type your own",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

                    Surface(
                        onClick = { showHelp = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 14.dp)
                            .size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.QuestionMark, contentDescription = "Task tip", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                CreatorBottomInputBar(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "task",
                    canProceed = title.isNotBlank(),
                    onNext = { if (title.isNotBlank()) step = 1 }
                )
            } else {
                // Step 1: Due Date, Time & 12h Reminders Page
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("I need to ${title.trim()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Tap Back above to edit task title", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Due Date & Time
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
                                item(key = "due-today") {
                                    FilterChip(selected = false, onClick = { due = withDate(due, LocalDate.now(), 20) }, label = { Text("Today") })
                                }
                                item(key = "due-tmw") {
                                    FilterChip(selected = false, onClick = { due = withDate(due, LocalDate.now().plusDays(1), 9) }, label = { Text("Tomorrow") })
                                }
                                item(key = "due-1h") {
                                    FilterChip(selected = false, onClick = { due = System.currentTimeMillis() + 3_600_000L }, label = { Text("In 1 hour") })
                                }
                                item(key = "due-tmw-pm") {
                                    FilterChip(selected = false, onClick = { due = tomorrowAt(18) }, label = { Text("Tomorrow 6 PM") })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { pickDueDate = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Event, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick date")
                                }
                                OutlinedButton(onClick = { pickDueTime = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Schedule, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick time")
                                }
                            }
                        }
                    }

                    // Reminder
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
                                val d = due
                                if (d == null) emptyList()
                                else listOf(
                                    "At due time" to d,
                                    "15 min before" to (d - 900_000L),
                                    "1 hour before" to (d - 3_600_000L)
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
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { pickRemDate = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Event, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick date")
                                }
                                OutlinedButton(onClick = { pickRemTime = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Schedule, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick time")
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
