package com.example.habitflow.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitflow.data.Habit
import com.example.habitflow.mindset.*
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
internal fun MindsetDetailSheet(
    selection: MindsetSelection,
    store: MindsetStore,
    userState: MindsetUserState,
    today: LocalDate,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onCreateHabit: (Habit) -> Unit,
    onCreateTask: (String) -> Unit,
    onUpdateIdentityMotto: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val scrollState = rememberScrollState()

    val itemId = remember(selection) {
        when (selection) {
            is MindsetSelection.Quote -> selection.item.id
            is MindsetSelection.Principle -> selection.item.id
            is MindsetSelection.Law -> selection.item.id
            is MindsetSelection.Reminder -> selection.item.id
            is MindsetSelection.Challenge -> selection.item.id
            is MindsetSelection.Example -> selection.item.id
            is MindsetSelection.Reflection -> selection.item.id
            is MindsetSelection.Chapter -> selection.item.id
            is MindsetSelection.Book -> selection.item.id
        }
    }
    val isBookmarked = userState.isBookmarked(itemId)
    val shareSummary = remember(selection) { buildShareText(selection) }

    LaunchedEffect(itemId) {
        scrollState.scrollTo(0)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .statusBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp),
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.modalGradient, sheetShape)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.30f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassIconCircle(
                            icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Save bookmark",
                            size = 38.dp,
                            iconSize = 18.dp,
                            solidBlack = isBookmarked,
                            onClick = {
                                store.toggleBookmark(itemId)
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMessage(if (isBookmarked) "Removed from saved" else "Saved to bookmarks")
                            }
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Share,
                            contentDescription = "Share insight",
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, shareSummary)
                                try {
                                    context.startActivity(Intent.createChooser(intent, "Share from PebbleShift"))
                                } catch (_: Exception) {
                                    onMessage("Unable to open share menu.")
                                }
                            }
                        )
                    }
                    LiquidGlassIconCircle(
                        icon = Icons.Default.Close,
                        contentDescription = "Close detail",
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = onDismiss
                    )
                }

                when (selection) {
                    is MindsetSelection.Quote -> QuoteDetailContent(
                        item = selection.item,
                        practiced = itemId in userState.practicedIds,
                        onTogglePracticed = { store.togglePracticed(itemId) },
                        onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                        onCreateTask = onCreateTask
                    )
                    is MindsetSelection.Principle -> PrincipleDetailContent(
                        item = selection.item,
                        practiced = itemId in userState.practicedIds,
                        onTogglePracticed = { store.togglePracticed(itemId) },
                        onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                        onCreateTask = onCreateTask
                    )
                    is MindsetSelection.Law -> FourLawDetailContent(
                        law = selection.item,
                        userState = userState,
                        onToggleChecklist = { idx ->
                            store.toggleLawChecklist(selection.item.id, idx)
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) }
                    )
                    is MindsetSelection.Reminder -> ReminderDetailContent(
                        item = selection.item,
                        practiced = itemId in userState.practicedIds,
                        onTogglePracticed = { store.togglePracticed(itemId) },
                        onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                        onCreateTask = onCreateTask
                    )
                    is MindsetSelection.Challenge -> ChallengeDetailContent(
                        item = selection.item,
                        doneToday = userState.isChallengeDoneToday(selection.item.id, today),
                        hapticsEnabled = hapticsEnabled,
                        onToggleDone = {
                            val wasDone = userState.isChallengeDoneToday(selection.item.id, today)
                            store.toggleChallengeToday(selection.item.id, today)
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onMessage(if (!wasDone) "Challenge marked complete!" else "Challenge unchecked")
                        },
                        onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                        onCreateTask = onCreateTask
                    )
                    is MindsetSelection.Example -> ExampleDetailContent(
                        item = selection.item,
                        onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                        onCreateTask = onCreateTask
                    )
                    is MindsetSelection.Reflection -> ReflectionDetailContent(
                        exercise = selection.item,
                        store = store,
                        userState = userState,
                        hapticsEnabled = hapticsEnabled,
                        onCreateHabit = onCreateHabit,
                        onCreateTask = onCreateTask,
                        onUpdateIdentityMotto = onUpdateIdentityMotto,
                        onMessage = onMessage
                    )
                    is MindsetSelection.Chapter -> ChapterDetailContent(chapter = selection.item)
                    is MindsetSelection.Book -> BookDetailContent(book = selection.item)
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private fun HabitPrefill.toHabit() = Habit(
    name = name,
    cue = cue,
    identity = identity,
    note = note,
    emoji = emoji
)

@Composable
private fun DetailSectionCard(
    eyebrow: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = false, borderBrush = palette.glassSubtleBorder) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(eyebrow, color = palette.accentAmber)
            content()
        }
    }
}

@Composable
private fun DetailSourceFooter(source: MindsetSource) {
    val palette = PebbleTheme.palette
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, palette.glassSubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MindsetOriginBadge(source.origin)
                Text(source.author, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            }
            Text(
                text = source.displayLabel(),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
            if (source.origin == SourceOrigin.PEBBLESHIFT_ORIGINAL) {
                Text(
                    text = "PebbleShift-original educational cue — not a verbatim book quote.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun NumberedStepsList(steps: List<String>) {
    val palette = PebbleTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { idx, step ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.obsidian,
                    border = BorderStroke(1.dp, palette.accentRimBorder),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                    }
                }
                Text(step, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ImplementActionsRow(
    habitLabel: String? = null,
    onCreateHabit: (() -> Unit)? = null,
    taskLabel: String = "Add to To-Do",
    onCreateTask: (() -> Unit)? = null
) {
    val palette = PebbleTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onCreateHabit != null) {
            BlackActionPill(onClick = onCreateHabit, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(habitLabel ?: "Install as Habit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
        if (onCreateTask != null) {
            LiquidGlassPill(
                selected = false,
                onClick = onCreateTask,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CheckCircle, null, tint = palette.accentAmber, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(taskLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.pureWhite)
            }
        }
    }
}

@Composable
private fun QuoteDetailContent(
    item: MindsetQuote,
    practiced: Boolean,
    onTogglePracticed: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    val palette = PebbleTheme.palette
    MindsetOriginBadge(item.source.origin)
    Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)

    StackedGlassDeck {
        Text(
            text = "“${item.quoteText}”",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            lineHeight = 30.sp,
            color = palette.textPrimary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.source.displayLabel(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.accentAmber
        )
    }

    DetailSectionCard("Simple meaning") {
        Text(item.meaning, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("Core intention") {
        Text(item.authorIntent, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
    DetailSectionCard("Apply today") {
        Text(item.application, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }

    ImplementActionsRow(
        habitLabel = "Turn into a PebbleShift Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add action to Today's To-Do",
        onCreateTask = { onCreateTask(item.taskSuggestion ?: item.application) }
    )

    LiquidGlassPill(
        selected = practiced,
        onClick = onTogglePracticed,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(if (practiced) Icons.Default.Check else Icons.Default.AutoAwesome, null, tint = palette.accentAmber, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            if (practiced) "Applied today" else "Mark as practiced",
            style = MaterialTheme.typography.labelLarge,
            color = palette.pureWhite
        )
    }

    DetailSourceFooter(item.source)
}

@Composable
private fun PrincipleDetailContent(
    item: MindsetPrinciple,
    practiced: Boolean,
    onTogglePracticed: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    val palette = PebbleTheme.palette
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MindsetOriginBadge(item.source.origin)
        MindsetChipBadge("${item.estimatedMinutes} min")
        MindsetChipBadge(item.difficulty.label)
    }
    Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)

    DetailSectionCard("The idea") {
        Text(item.summary, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("Why it works") {
        Text(item.whyItWorks, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
    DetailSectionCard("Step-by-step playbook") {
        NumberedStepsList(item.actionSteps)
    }
    DetailSectionCard("Real example") {
        Text(item.example, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }
    DetailSectionCard("Watch out for") {
        Text(item.commonMistakes, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFFD6DA))
    }
    DetailSectionCard("Quick exercise today (${item.estimatedMinutes} min)") {
        Text(item.quickExercise, style = MaterialTheme.typography.bodyLarge, color = palette.accentAmber)
    }

    ImplementActionsRow(
        habitLabel = "Create Habit from Principle",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Schedule quick exercise in To-Do",
        onCreateTask = { onCreateTask(item.taskSuggestion ?: item.quickExercise) }
    )

    LiquidGlassPill(
        selected = practiced,
        onClick = onTogglePracticed,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(if (practiced) Icons.Default.Check else Icons.Default.AutoAwesome, null, tint = palette.accentAmber, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (practiced) "Applied" else "Mark principle applied", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
    }

    DetailSourceFooter(item.source)
}

@Composable
private fun FourLawDetailContent(
    law: FourLawModule,
    userState: MindsetUserState,
    onToggleChecklist: (Int) -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit
) {
    val palette = PebbleTheme.palette
    var breakBadMode by remember(law.id) { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MindsetOriginBadge(law.source.origin)
        MindsetChipBadge(law.stageName, highlighted = true)
    }
    Text(
        text = if (breakBadMode) law.inversionTitle else "Law ${law.number}: ${law.title}",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary
    )

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LiquidGlassPill(selected = !breakBadMode, onClick = { breakBadMode = false }, modifier = Modifier.weight(1f)) {
            Text("Build Good Habit", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
        }
        LiquidGlassPill(selected = breakBadMode, onClick = { breakBadMode = true }, modifier = Modifier.weight(1f)) {
            Text("Break Bad Habit", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
        }
    }

    DetailSectionCard("Core principle") {
        Text(law.corePrinciple, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }

    DetailSectionCard(if (breakBadMode) "Steps to break an unwanted habit" else "Steps to install a good habit") {
        NumberedStepsList(if (breakBadMode) law.breakBadSteps else law.buildGoodSteps)
    }

    DetailSectionCard(if (breakBadMode) "Inversion example" else "Practical example") {
        Text(if (breakBadMode) law.badExample else law.goodExample, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }

    DetailSectionCard("Core techniques") {
        law.strategies.forEach { strat ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strat.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                        Text(strat.sourceRef, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                    Text(strat.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }
    }

    DetailSectionCard("Common mistakes") {
        law.commonMistakes.forEach { mistake ->
            Text("• $mistake", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFFD6DA))
        }
    }

    val checkedCount = law.checklist.indices.count { userState.isLawCheckChecked(law.id, it) }
    DetailSectionCard("Interactive checklist · $checkedCount / ${law.checklist.size}") {
        law.checklist.forEachIndexed { idx, label ->
            val checked = userState.isLawCheckChecked(law.id, idx)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (checked) 0.11f else 0.04f))
                    .clickable { onToggleChecklist(idx) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (checked) palette.pureWhite else Color.Transparent,
                    border = BorderStroke(1.5.dp, if (checked) palette.accentRimBorder else palette.glassBorder),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (checked) Icon(Icons.Default.Check, null, tint = palette.obsidian, modifier = Modifier.size(15.dp))
                    }
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
            }
        }
    }

    DetailSectionCard("How 20 Classic Books support Law ${law.number}") {
        law.bookCrossReferences.forEach { row ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${row.book} (${row.author})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                Text(row.insight, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            if (row != law.bookCrossReferences.last()) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
            }
        }
    }

    ImplementActionsRow(
        habitLabel = "Design a Habit Using Law ${law.number}",
        onCreateHabit = { onCreateHabit(law.habitPrefill) }
    )

    DetailSourceFooter(law.source)
}

@Composable
private fun ReminderDetailContent(
    item: MindsetReminder,
    practiced: Boolean,
    onTogglePracticed: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    val palette = PebbleTheme.palette
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MindsetOriginBadge(item.source.origin)
        MindsetChipBadge(item.situation.label, highlighted = true)
    }
    Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)

    StackedGlassDeck {
        Text(item.shortReminder, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text("Best moment: ${item.situationLabel}", style = MaterialTheme.typography.labelMedium, color = palette.accentAmber)
    }

    DetailSectionCard("Why it helps") {
        Text(item.explanation, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("Action right now") {
        Text(item.practicalAction, style = MaterialTheme.typography.bodyLarge, color = palette.accentAmber)
    }

    ImplementActionsRow(
        habitLabel = "Create Habit from Reminder",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add this action to Today's To-Do",
        onCreateTask = { onCreateTask(item.taskSuggestion ?: item.practicalAction) }
    )

    LiquidGlassPill(selected = practiced, onClick = onTogglePracticed, modifier = Modifier.fillMaxWidth()) {
        Icon(if (practiced) Icons.Default.Check else Icons.Default.Bolt, null, tint = palette.accentAmber, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (practiced) "Applied" else "Mark reminder acted on", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
    }

    DetailSourceFooter(item.source)
}

@Composable
private fun ChallengeDetailContent(
    item: DailyChallenge,
    doneToday: Boolean,
    hapticsEnabled: Boolean,
    onToggleDone: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    val palette = PebbleTheme.palette
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MindsetOriginBadge(item.source.origin)
        MindsetChipBadge("${item.estimatedMinutes} min")
        MindsetChipBadge(item.difficulty.label, highlighted = true)
    }
    Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)

    DetailSectionCard("Objective") {
        Text(item.objective, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("How to do it") {
        Text(item.instructions, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("Completion target") {
        Text(item.completionCondition, style = MaterialTheme.typography.bodyMedium, color = palette.accentAmber)
    }
    DetailSectionCard("Habit science principle") {
        Text(item.principle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }

    MindsetTimerWidget(
        initialSeconds = if (item.hasTwoMinTimer) 120 else (item.estimatedMinutes.coerceIn(2, 15) * 60),
        title = if (item.hasTwoMinTimer) "2-Minute Starter Timer" else "Challenge Focus Timer",
        hapticsEnabled = hapticsEnabled
    )

    BlackActionPill(onClick = onToggleDone, modifier = Modifier.fillMaxWidth()) {
        Icon(if (doneToday) Icons.Default.Check else Icons.Default.Flag, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            if (doneToday) "Completed Today ✓ (Tap to Undo)" else "Mark Challenge Complete Today",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }

    ImplementActionsRow(
        habitLabel = "Turn Challenge into Recurring Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Schedule Challenge in To-Do",
        onCreateTask = { onCreateTask("${item.title}: ${item.objective}") }
    )

    DetailSourceFooter(item.source)
}

@Composable
private fun ExampleDetailContent(
    item: RealLifeExample,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    val palette = PebbleTheme.palette
    MindsetOriginBadge(item.source.origin)
    Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)

    DetailSectionCard("Situation") {
        Text(item.situation, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }
    DetailSectionCard("The problem") {
        Text(item.problem, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
    DetailSectionCard("What changed") {
        Text(item.whatChanged, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("Key takeaway (${item.principle})") {
        Text(item.lesson, style = MaterialTheme.typography.bodyLarge, color = palette.accentAmber)
    }
    DetailSectionCard("How to apply this") {
        Text(item.practicalApplication, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }

    ImplementActionsRow(
        habitLabel = "Turn Lesson into Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add application to To-Do",
        onCreateTask = { onCreateTask(item.practicalApplication) }
    )

    DetailSourceFooter(item.source)
}

@Composable
private fun ReflectionDetailContent(
    exercise: ReflectionExercise,
    store: MindsetStore,
    userState: MindsetUserState,
    hapticsEnabled: Boolean,
    onCreateHabit: (Habit) -> Unit,
    onCreateTask: (String) -> Unit,
    onUpdateIdentityMotto: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val palette = PebbleTheme.palette
    val haptic = LocalHapticFeedback.current
    val completed = userState.isReflectionCompleted(exercise.id)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MindsetOriginBadge(exercise.source.origin)
        MindsetChipBadge("${exercise.estimatedMinutes} min")
    }
    Text(exercise.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)

    DetailSectionCard("Purpose & instructions") {
        Text(exercise.purpose, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
        Spacer(Modifier.height(4.dp))
        NumberedStepsList(exercise.instructions)
        Spacer(Modifier.height(4.dp))
        Text("Goal: ${exercise.completionCondition}", style = MaterialTheme.typography.labelMedium, color = palette.accentAmber)
    }

    if (exercise.interactiveMode == ReflectionInteractiveMode.SCORECARD_BUILDER) {
        ScorecardInteractiveSection(store = store, items = userState.scorecardItems)
    }

    if (exercise.interactiveMode == ReflectionInteractiveMode.TWO_MIN_SHRINKER) {
        MindsetTimerWidget(
            initialSeconds = 120,
            title = "Run Your 2-Minute Gateway Now",
            hapticsEnabled = hapticsEnabled
        )
    }

    if (exercise.fields.isNotEmpty()) {
        DetailSectionCard("Your reflection workspace (saved automatically)") {
            exercise.fields.forEach { spec ->
                val value = userState.fieldValue(exercise.id, spec.key, if (spec.isSlider) "3" else "")
                if (spec.isSlider) {
                    val numeric = value.toFloatOrNull()?.coerceIn(1f, 5f) ?: 3f
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(spec.label, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            Text("${numeric.roundToInt()}/5", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                        }
                        Slider(
                            value = numeric,
                            onValueChange = { store.setReflectionField(exercise.id, spec.key, it.roundToInt().toString()) },
                            valueRange = 1f..5f,
                            steps = 3,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.pureWhite,
                                activeTrackColor = palette.accentOrange,
                                inactiveTrackColor = Color.White.copy(alpha = 0.20f)
                            )
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(spec.sliderMinLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            Text(spec.sliderMaxLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { store.setReflectionField(exercise.id, spec.key, it) },
                        label = { Text(spec.label) },
                        placeholder = { if (spec.placeholder.isNotBlank()) Text(spec.placeholder) },
                        singleLine = !spec.isMultiline,
                        minLines = if (spec.isMultiline) 2 else 1,
                        maxLines = if (spec.isMultiline) 5 else 2,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.pureWhite,
                            unfocusedTextColor = palette.pureWhite,
                            focusedContainerColor = Color.White.copy(alpha = 0.06f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                            focusedBorderColor = palette.accentOrange,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedLabelColor = palette.accentAmber,
                            unfocusedLabelColor = palette.textSecondary,
                            focusedPlaceholderColor = palette.textMuted,
                            unfocusedPlaceholderColor = palette.textMuted,
                            cursorColor = palette.accentOrange
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            LiveBuilderPreview(exercise = exercise, userState = userState)
        }
    }

    ReflectionExportActions(
        exercise = exercise,
        userState = userState,
        onCreateHabit = onCreateHabit,
        onCreateTask = onCreateTask,
        onUpdateIdentityMotto = onUpdateIdentityMotto,
        onMessage = onMessage
    )

    BlackActionPill(
        onClick = {
            store.toggleReflectionCompleted(exercise.id)
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onMessage(if (!completed) "Reflection marked complete!" else "Reflection marked open")
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(if (completed) Icons.Default.Check else Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            if (completed) "Reflection Completed ✓ (Tap to Undo)" else "Mark Reflection Complete",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }

    DetailSourceFooter(exercise.source)
}

@Composable
private fun ScorecardInteractiveSection(
    store: MindsetStore,
    items: List<ScorecardItem>
) {
    val palette = PebbleTheme.palette
    var newBehavior by remember { mutableStateOf("") }
    var selectedRating by remember { mutableStateOf("+") }

    DetailSectionCard("Interactive Habits Scorecard") {
        val goodCount = items.count { it.rating == "+" }
        val neutralCount = items.count { it.rating == "=" }
        val badCount = items.count { it.rating == "-" }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MindsetChipBadge("+ Good: $goodCount", highlighted = goodCount > 0)
            MindsetChipBadge("= Neutral: $neutralCount")
            MindsetChipBadge("- Drain: $badCount")
        }

        OutlinedTextField(
            value = newBehavior,
            onValueChange = { newBehavior = it },
            label = { Text("Add daily behavior") },
            placeholder = { Text("e.g. Checked phone in bed") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.pureWhite,
                unfocusedTextColor = palette.pureWhite,
                focusedContainerColor = Color.White.copy(alpha = 0.06f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                focusedBorderColor = palette.accentOrange,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                focusedLabelColor = palette.accentAmber,
                unfocusedLabelColor = palette.textSecondary,
                focusedPlaceholderColor = palette.textMuted,
                unfocusedPlaceholderColor = palette.textMuted,
                cursorColor = palette.accentOrange
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("+" to "+ Good", "=" to "= Neutral", "-" to "- Drain").forEach { (symbol, label) ->
                LiquidGlassPill(
                    selected = selectedRating == symbol,
                    onClick = { selectedRating = symbol },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
                }
            }
            Spacer(Modifier.weight(1f))
            LiquidGlassIconCircle(
                icon = Icons.Default.Add,
                contentDescription = "Add scorecard item",
                size = 36.dp,
                solidBlack = newBehavior.isNotBlank(),
                onClick = {
                    if (newBehavior.isNotBlank()) {
                        store.addScorecardItem(newBehavior, selectedRating)
                        newBehavior = ""
                    }
                }
            )
        }

        if (items.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            items.forEachIndexed { idx, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            val next = when (entry.rating) {
                                "+" -> "="
                                "=" -> "-"
                                else -> "+"
                            }
                            store.updateScorecardRating(idx, next)
                        },
                        shape = CircleShape,
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(entry.rating, fontWeight = FontWeight.Bold, color = palette.accentAmber)
                        }
                    }
                    Text(entry.text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = { store.removeScorecardItem(idx) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveBuilderPreview(
    exercise: ReflectionExercise,
    userState: MindsetUserState
) {
    val palette = PebbleTheme.palette
    val preview = when (exercise.interactiveMode) {
        ReflectionInteractiveMode.INTENTION_BUILDER -> {
            val behavior = userState.fieldValue(exercise.id, "behavior").trim().ifEmpty { "[behavior]" }
            val time = userState.fieldValue(exercise.id, "time").trim().ifEmpty { "[time]" }
            val loc = userState.fieldValue(exercise.id, "location").trim().ifEmpty { "[location]" }
            "Preview: I will $behavior at $time in $loc."
        }
        ReflectionInteractiveMode.HABIT_STACK_BUILDER -> {
            val current = userState.fieldValue(exercise.id, "current").trim().ifEmpty { "[current habit]" }
            val next = userState.fieldValue(exercise.id, "new_habit").trim().ifEmpty { "[new habit]" }
            "Preview: After I $current, I will $next."
        }
        ReflectionInteractiveMode.REFRAME_LAB -> {
            val before = userState.fieldValue(exercise.id, "before_res", "3").toIntOrNull() ?: 3
            val after = userState.fieldValue(exercise.id, "after_res", "3").toIntOrNull() ?: 3
            val diff = before - after
            if (diff > 0) "Shift: Resistance dropped by $diff points!" else "Shift resistance after rewriting with 'I get to...'."
        }
        ReflectionInteractiveMode.FRICTION_AUDIT -> {
            val good = userState.fieldValue(exercise.id, "good_steps", "3").toIntOrNull() ?: 3
            val bad = userState.fieldValue(exercise.id, "bad_steps", "3").toIntOrNull() ?: 3
            "Friction check: Good steps = $good (target <= 3) · Bad steps = $bad (target >= 5)."
        }
        ReflectionInteractiveMode.RATING_SLIDERS -> {
            if (exercise.id == "re_duck_01") {
                val p = userState.fieldValue(exercise.id, "passion_score", "3").toIntOrNull() ?: 3
                val s = userState.fieldValue(exercise.id, "perseverance_score", "3").toIntOrNull() ?: 3
                "Grit average: ${"%.1f".format((p + s) / 2.0)} / 5.0"
            } else {
                ""
            }
        }
        else -> ""
    }
    if (preview.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.obsidian,
            border = BorderStroke(1.dp, palette.accentRimBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = preview,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.accentAmber,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun ReflectionExportActions(
    exercise: ReflectionExercise,
    userState: MindsetUserState,
    onCreateHabit: (Habit) -> Unit,
    onCreateTask: (String) -> Unit,
    onUpdateIdentityMotto: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val palette = PebbleTheme.palette

    if (exercise.supportsIdentityMottoExport) {
        val identityVal = userState.fieldValue(exercise.id, "identity").trim()
        LiquidGlassPill(
            selected = false,
            onClick = {
                if (identityVal.isBlank()) {
                    onMessage("Enter your identity statement above first.")
                } else {
                    onUpdateIdentityMotto(identityVal)
                    onMessage("Updated your Profile Identity Motto!")
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Person, null, tint = palette.accentAmber, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Save as Profile Identity Motto", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
        }
    }

    if (exercise.supportsHabitExport) {
        val draftHabit = when (exercise.interactiveMode) {
            ReflectionInteractiveMode.INTENTION_BUILDER -> {
                val b = userState.fieldValue(exercise.id, "behavior").trim().ifEmpty { "practice my new habit" }
                val t = userState.fieldValue(exercise.id, "time").trim()
                val l = userState.fieldValue(exercise.id, "location").trim()
                val cue = listOfNotNull(
                    t.takeIf { it.isNotEmpty() }?.let { "at $it" },
                    l.takeIf { it.isNotEmpty() }?.let { "in $it" }
                ).joinToString(" ")
                Habit(name = b, cue = cue, note = "Implementation Intention", emoji = "⏰")
            }
            ReflectionInteractiveMode.HABIT_STACK_BUILDER -> {
                val c = userState.fieldValue(exercise.id, "current").trim()
                val n = userState.fieldValue(exercise.id, "new_habit").trim().ifEmpty { "do my stacked habit" }
                Habit(name = n, cue = if (c.isNotEmpty()) "after I $c" else "", note = "Habit Stack", emoji = "🔗")
            }
            ReflectionInteractiveMode.TWO_MIN_SHRINKER -> {
                val g = userState.fieldValue(exercise.id, "gateway").trim().ifEmpty { "start my 2-minute gateway" }
                val big = userState.fieldValue(exercise.id, "big_habit").trim()
                Habit(name = g, note = if (big.isNotEmpty()) "Gateway for: $big" else "Two-Minute Rule", emoji = "⚡")
            }
            ReflectionInteractiveMode.IDENTITY_BUILDER -> {
                val id = userState.fieldValue(exercise.id, "identity").trim()
                Habit(name = "cast a daily vote", identity = id, note = "Identity-based habit", emoji = "✦")
            }
            else -> {
                val name = userState.fieldValue(exercise.id, "keystone_choice").trim()
                    .ifEmpty { userState.fieldValue(exercise.id, "location_time").trim() }
                    .ifEmpty { exercise.title }
                Habit(name = name, note = exercise.purpose, emoji = "🌱")
            }
        }
        ImplementActionsRow(
            habitLabel = "Create Habit from This Reflection",
            onCreateHabit = { onCreateHabit(draftHabit) }
        )
    }

    if (exercise.supportsTaskExport) {
        val suggestedTask = when (exercise.id) {
            "re_all_01" -> userState.fieldValue(exercise.id, "next_action").trim()
            "re_02" -> userState.fieldValue(exercise.id, "invisibility_fix").trim()
            "re_08" -> userState.fieldValue(exercise.id, "tweak").trim()
            "re_10" -> userState.fieldValue(exercise.id, "friction_fix").trim()
            "re_15" -> userState.fieldValue(exercise.id, "outreach").trim()
            "re_iki_01" -> userState.fieldValue(exercise.id, "experiment").trim()
            else -> ""
        }.ifEmpty { exercise.title }

        ImplementActionsRow(
            taskLabel = "Add Next Action to To-Do",
            onCreateTask = { onCreateTask(suggestedTask) }
        )
    }
}

@Composable
private fun ChapterDetailContent(chapter: AtomicChapterSummary) {
    val palette = PebbleTheme.palette
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MindsetOriginBadge(SourceOrigin.ATOMIC_HABITS)
        MindsetChipBadge(chapter.numberLabel, highlighted = true)
        MindsetChipBadge(chapter.pageRange)
    }
    Text(chapter.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)

    DetailSectionCard("Story & anchor") {
        Text(chapter.narrativeHook, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("Core frameworks") {
        chapter.keyFrameworks.forEach { fw ->
            Text("• $fw", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
    }
    DetailSectionCard("Chapter takeaway") {
        Text(chapter.takeaway, style = MaterialTheme.typography.bodyLarge, color = palette.accentAmber)
    }
    DetailSourceFooter(MindsetSources.atomicHabits(chapter.numberLabel, chapter.pageRange))
}

@Composable
private fun BookDetailContent(book: CompanionBookSummary) {
    val palette = PebbleTheme.palette
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MindsetOriginBadge(SourceOrigin.CLASSIC_BOOK)
        MindsetChipBadge("#${book.rank} Classic", highlighted = true)
        MindsetChipBadge(book.year)
    }
    Text(book.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
    Text("${book.author} · ${book.focusArea}", style = MaterialTheme.typography.titleSmall, color = palette.accentAmber)

    DetailSectionCard("Core framework") {
        Text(book.coreFramework, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
    }
    DetailSectionCard("Key chapters & tools") {
        book.keyChapters.forEach { ch ->
            Text("• $ch", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        }
    }
    DetailSectionCard("Connection to Atomic Habits") {
        Text(book.atomicParallel, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
    DetailSectionCard("Top takeaway") {
        Text(book.topTakeaway, style = MaterialTheme.typography.bodyLarge, color = palette.accentAmber)
    }
    DetailSourceFooter(MindsetSources.classic(book.title, book.author, "Core Summary"))
}

private fun buildShareText(selection: MindsetSelection): String = when (selection) {
    is MindsetSelection.Quote ->
        "“${selection.item.quoteText}”\n— ${selection.item.source.displayLabel()}\n\nTakeaway: ${selection.item.application}\nShared from PebbleShift"
    is MindsetSelection.Principle ->
        "${selection.item.title}\n${selection.item.summary}\n\nTry today: ${selection.item.quickExercise}\n(${selection.item.source.displayLabel()})"
    is MindsetSelection.Law ->
        "Law ${selection.item.number}: ${selection.item.title}\n${selection.item.corePrinciple}"
    is MindsetSelection.Reminder ->
        "${selection.item.title}: ${selection.item.shortReminder}\nAction: ${selection.item.practicalAction}"
    is MindsetSelection.Challenge ->
        "PebbleShift Challenge — ${selection.item.title} (${selection.item.estimatedMinutes} min)\n${selection.item.objective}"
    is MindsetSelection.Example ->
        "${selection.item.title}\nLesson: ${selection.item.lesson}\n(${selection.item.source.displayLabel()})"
    is MindsetSelection.Reflection ->
        "${selection.item.title}\n${selection.item.purpose}"
    is MindsetSelection.Chapter ->
        "Atomic Habits ${selection.item.numberLabel}: ${selection.item.title}\n${selection.item.takeaway}"
    is MindsetSelection.Book ->
        "${selection.item.title} (${selection.item.author})\n${selection.item.topTakeaway}"
}
