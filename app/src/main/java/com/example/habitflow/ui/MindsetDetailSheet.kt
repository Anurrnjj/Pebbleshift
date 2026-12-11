package com.example.habitflow.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.habitflow.data.Habit
import com.example.habitflow.mindset.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.roundToInt

private val PaperInk = Color(0xFF14161A)
private val PaperBody = Color(0xFF2B303A)
private val PaperMuted = Color(0xFF666C78)
private val PaperPillBg = Color(0xFFECEEF1)
private val PaperButtonBg = Color(0xFFEAECEF)
private val PaperCardBg = Color(0xFFF6F7F9)
private val PaperDivider = Color(0x18000000)
private val PaperObsidian = Color(0xFF111216)
private val LawModeTabs = listOf(false to "Build Good", true to "Break Bad")
private val ScorecardRatings = listOf("+" to "+ Good", "=" to "= Neutral", "-" to "- Drain")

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
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val cardShape = RoundedCornerShape(30.dp)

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
    val (headerIcon, headerTitle) = remember(selection) { headerMetaFor(selection) }
    val isBookmarked = userState.isBookmarked(itemId)
    val shareSummary = remember(selection) { buildShareText(selection) }
    val accentInk = palette.materialPrimaryLight

    LaunchedEffect(itemId) {
        scrollState.scrollTo(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (palette.isDark) 0.68f else 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val maxPopupHeight = (maxHeight * 0.90f).coerceAtLeast(360.dp)

        Surface(
            shape = cardShape,
            color = Color.White,
            contentColor = PaperInk,
            shadowElevation = 22.dp,
            border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.08f)),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = maxPopupHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            val glowColor = palette.materialContainerLight.copy(alpha = 0.42f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .drawWithCache {
                        val radius = (size.width * 0.78f).coerceAtLeast(1f)
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.14f),
                            radius = radius
                        )
                        onDrawBehind {
                            drawRect(brush = glowBrush)
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = PaperInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PaperInk
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = PaperButtonBg,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = PaperInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = PaperDivider, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    key(itemId) {
                    when (selection) {
                        is MindsetSelection.Quote -> QuoteDetailContent(
                            item = selection.item,
                            practiced = itemId in userState.practicedIds,
                            accentInk = accentInk,
                            onTogglePracticed = { store.togglePracticed(itemId) },
                            onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                            onCreateTask = onCreateTask
                        )
                        is MindsetSelection.Principle -> PrincipleDetailContent(
                            item = selection.item,
                            practiced = itemId in userState.practicedIds,
                            accentInk = accentInk,
                            onTogglePracticed = { store.togglePracticed(itemId) },
                            onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                            onCreateTask = onCreateTask
                        )
                        is MindsetSelection.Law -> FourLawDetailContent(
                            law = selection.item,
                            userState = userState,
                            accentInk = accentInk,
                            onToggleChecklist = { idx ->
                                store.toggleLawChecklist(selection.item.id, idx)
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) }
                        )
                        is MindsetSelection.Reminder -> ReminderDetailContent(
                            item = selection.item,
                            practiced = itemId in userState.practicedIds,
                            accentInk = accentInk,
                            onTogglePracticed = { store.togglePracticed(itemId) },
                            onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                            onCreateTask = onCreateTask
                        )
                        is MindsetSelection.Challenge -> ChallengeDetailContent(
                            item = selection.item,
                            doneToday = userState.isChallengeDoneToday(selection.item.id, today),
                            hapticsEnabled = hapticsEnabled,
                            accentInk = accentInk,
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
                            accentInk = accentInk,
                            onCreateHabit = { prefill -> onCreateHabit(prefill.toHabit()) },
                            onCreateTask = onCreateTask
                        )
                        is MindsetSelection.Reflection -> ReflectionDetailContent(
                            exercise = selection.item,
                            store = store,
                            userState = userState,
                            hapticsEnabled = hapticsEnabled,
                            accentInk = accentInk,
                            onCreateHabit = onCreateHabit,
                            onCreateTask = onCreateTask,
                            onUpdateIdentityMotto = onUpdateIdentityMotto,
                            onMessage = onMessage
                        )
                        is MindsetSelection.Chapter -> ChapterDetailContent(chapter = selection.item, accentInk = accentInk)
                        is MindsetSelection.Book -> BookDetailContent(book = selection.item, accentInk = accentInk)
                    }
                    }
                }

                HorizontalDivider(color = PaperDivider, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            store.toggleBookmark(itemId)
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMessage(if (isBookmarked) "Removed from saved" else "Saved to bookmarks")
                        },
                        shape = CircleShape,
                        color = if (isBookmarked) palette.materialContainerLight else PaperButtonBg,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove bookmark" else "Save bookmark",
                                tint = if (isBookmarked) accentInk else PaperInk,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            clipboard.setText(AnnotatedString(shareSummary))
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMessage("Copied to clipboard")
                        },
                        shape = CircleShape,
                        color = PaperButtonBg,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy text",
                                tint = PaperInk,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, shareSummary)
                            try {
                                context.startActivity(Intent.createChooser(intent, "Share from PebbleShift"))
                            } catch (_: Exception) {
                                onMessage("Unable to open share menu.")
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = PaperObsidian,
                        contentColor = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun headerMetaFor(selection: MindsetSelection): Pair<ImageVector, String> = when (selection) {
    is MindsetSelection.Quote -> Icons.Default.FormatQuote to "Quote"
    is MindsetSelection.Principle -> Icons.Default.Lightbulb to "Guide"
    is MindsetSelection.Law -> Icons.Default.CheckCircle to "4 Laws"
    is MindsetSelection.Reminder -> Icons.Default.Notifications to "Cue"
    is MindsetSelection.Challenge -> Icons.Default.Flag to "Challenge"
    is MindsetSelection.Example -> Icons.Default.Explore to "Story"
    is MindsetSelection.Reflection -> Icons.Default.Psychology to "Exercise"
    is MindsetSelection.Chapter -> Icons.Default.MenuBook to "Chapter Notes"
    is MindsetSelection.Book -> Icons.Default.MenuBook to "Book Notes"
}

private fun HabitPrefill.toHabit() = Habit(
    name = name,
    cue = cue,
    identity = identity,
    note = note,
    emoji = emoji
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaperTagRow(vararg tags: String, accentInk: Color? = null) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tags.filter { it.isNotBlank() }.forEachIndexed { idx, label ->
            Surface(
                shape = RoundedCornerShape(50),
                color = PaperPillBg
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (idx == 0 && accentInk != null) accentInk else PaperBody,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun PaperHeadline(text: String) {
    Text(
        text = text,
        fontFamily = FontFamily.Serif,
        fontSize = 25.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Normal,
        color = PaperInk
    )
}

@Composable
private fun PaperLeadParagraph(lead: String, body: String) {
    val annotated = remember(lead, body) {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = PaperInk)) {
                append(lead)
                append(" ")
            }
            append(body)
        }
    }
    Text(
        text = annotated,
        fontFamily = FontFamily.Serif,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        color = PaperBody
    )
}

@Composable
private fun PaperParagraph(text: String, accentColor: Color = PaperBody) {
    Text(
        text = text,
        fontFamily = FontFamily.Serif,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        color = accentColor
    )
}

@Composable
private fun PaperSectionBox(
    title: String,
    accentInk: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PaperCardBg.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.07f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = accentInk
            )
            content()
        }
    }
}

@Composable
private fun PaperQuietAttribution(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = PaperMuted,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun PaperNumberedSteps(steps: List<String>, accentInk: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { idx, step ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = PaperPillBg,
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accentInk)
                    }
                }
                Text(
                    text = step,
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.5.sp,
                    lineHeight = 23.sp,
                    color = PaperBody,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PaperImplementActions(
    habitLabel: String? = null,
    onCreateHabit: (() -> Unit)? = null,
    taskLabel: String = "Add to To-Do",
    onCreateTask: (() -> Unit)? = null,
    accentInk: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onCreateHabit != null) {
            Surface(
                onClick = onCreateHabit,
                shape = RoundedCornerShape(50),
                color = PaperObsidian,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(habitLabel ?: "Install as Habit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        if (onCreateTask != null) {
            Surface(
                onClick = onCreateTask,
                shape = RoundedCornerShape(50),
                color = PaperCardBg,
                border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = accentInk, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(taskLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = PaperInk)
                }
            }
        }
    }
}

@Composable
private fun PaperPracticedToggle(
    practiced: Boolean,
    labelActive: String,
    labelInactive: String,
    accentInk: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (practiced) accentInk.copy(alpha = 0.12f) else PaperCardBg,
        border = BorderStroke(1.dp, if (practiced) accentInk.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (practiced) Icons.Default.Check else Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = accentInk,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (practiced) labelActive else labelInactive,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (practiced) accentInk else PaperInk
            )
        }
    }
}

@Composable
private fun QuoteDetailContent(
    item: MindsetQuote,
    practiced: Boolean,
    accentInk: Color,
    onTogglePracticed: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    PaperTagRow(item.categoryTag, accentInk = accentInk)
    PaperHeadline(item.title)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PaperCardBg.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(accentInk)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "“${item.quoteText}”",
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium,
                    color = PaperInk
                )
                item.source.quietCredit()?.let { credit ->
                    Text(
                        text = "— $credit",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = PaperMuted
                    )
                }
            }
        }
    }

    PaperLeadParagraph("In plain words:", item.meaning)
    PaperLeadParagraph("Why it matters:", item.authorIntent)
    PaperLeadParagraph("Apply today:", item.application)

    PaperImplementActions(
        habitLabel = "Add as Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add to Today's To-Do",
        onCreateTask = { onCreateTask(item.taskSuggestion ?: item.application) },
        accentInk = accentInk
    )

    PaperPracticedToggle(
        practiced = practiced,
        labelActive = "Practiced",
        labelInactive = "Mark as practiced",
        accentInk = accentInk,
        onClick = onTogglePracticed
    )
}

@Composable
private fun PrincipleDetailContent(
    item: MindsetPrinciple,
    practiced: Boolean,
    accentInk: Color,
    onTogglePracticed: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    PaperTagRow("${item.estimatedMinutes} min", item.category, accentInk = accentInk)
    PaperHeadline(item.title)

    PaperParagraph(item.summary)
    PaperLeadParagraph("How it works:", item.whyItWorks)
    PaperLeadParagraph("Example:", item.example)

    PaperSectionBox("Steps", accentInk = accentInk) {
        PaperNumberedSteps(item.actionSteps, accentInk = accentInk)
    }

    PaperLeadParagraph("Watch out for:", item.commonMistakes)

    PaperSectionBox("Quick try (${item.estimatedMinutes} min)", accentInk = accentInk) {
        PaperParagraph(item.quickExercise, accentColor = PaperInk)
    }

    PaperImplementActions(
        habitLabel = "Add as Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add to To-Do",
        onCreateTask = { onCreateTask(item.taskSuggestion ?: item.quickExercise) },
        accentInk = accentInk
    )

    PaperPracticedToggle(
        practiced = practiced,
        labelActive = "Applied",
        labelInactive = "Mark as applied",
        accentInk = accentInk,
        onClick = onTogglePracticed
    )
    item.source.quietCredit()?.let { credit ->
        PaperQuietAttribution("From $credit")
    }
}

@Composable
private fun FourLawDetailContent(
    law: FourLawModule,
    userState: MindsetUserState,
    accentInk: Color,
    onToggleChecklist: (Int) -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit
) {
    var breakBadMode by remember(law.id) { mutableStateOf(false) }

    PaperTagRow("Law ${law.number}", law.stageName, accentInk = accentInk)
    PaperHeadline(if (breakBadMode) law.inversionTitle.removePrefix("Inversion: ") else law.title)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LawModeTabs.forEach { (isBreak, label) ->
            val selected = breakBadMode == isBreak
            Surface(
                onClick = { breakBadMode = isBreak },
                shape = RoundedCornerShape(50),
                color = if (selected) PaperObsidian else PaperPillBg,
                modifier = Modifier.weight(1f)
            ) {
                Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else PaperBody
                    )
                }
            }
        }
    }

    PaperLeadParagraph("Core idea:", law.corePrinciple)

    PaperSectionBox(
        title = if (breakBadMode) "How to break a bad habit" else "How to build a good habit",
        accentInk = accentInk
    ) {
        PaperNumberedSteps(if (breakBadMode) law.breakBadSteps else law.buildGoodSteps, accentInk = accentInk)
    }

    PaperLeadParagraph(
        lead = "Example:",
        body = if (breakBadMode) law.badExample else law.goodExample
    )

    PaperSectionBox("Key techniques", accentInk = accentInk) {
        law.strategies.forEach { strat ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(strat.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentInk)
                    Text(strat.description, style = MaterialTheme.typography.bodySmall, color = PaperBody)
                }
            }
        }
    }

    PaperSectionBox("Common pitfalls", accentInk = accentInk) {
        law.commonMistakes.forEach { mistake ->
            Text("• $mistake", fontFamily = FontFamily.Serif, fontSize = 15.sp, lineHeight = 22.sp, color = Color(0xFF9F1239))
        }
    }

    val checkedCount = remember(law.id, law.checklist.size, userState.checkedLawSteps) {
        law.checklist.indices.count { userState.isLawCheckChecked(law.id, it) }
    }
    PaperSectionBox("Checklist · $checkedCount / ${law.checklist.size}", accentInk = accentInk) {
        law.checklist.forEachIndexed { idx, label ->
            val checked = userState.isLawCheckChecked(law.id, idx)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (checked) accentInk.copy(alpha = 0.10f) else Color.White)
                    .clickable { onToggleChecklist(idx) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (checked) accentInk else Color.Transparent,
                    border = BorderStroke(1.5.dp, if (checked) accentInk else Color.Black.copy(alpha = 0.28f)),
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (checked) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, color = PaperInk, modifier = Modifier.weight(1f))
            }
        }
    }

    PaperImplementActions(
        habitLabel = "Create Habit with Law ${law.number}",
        onCreateHabit = { onCreateHabit(law.habitPrefill) },
        accentInk = accentInk
    )
}

@Composable
private fun ReminderDetailContent(
    item: MindsetReminder,
    practiced: Boolean,
    accentInk: Color,
    onTogglePracticed: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    PaperTagRow(item.situation.label, accentInk = accentInk)
    PaperHeadline(item.title)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PaperCardBg.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = item.shortReminder,
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Medium,
                color = PaperInk
            )
            Text(
                text = item.situationLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = accentInk
            )
        }
    }

    PaperLeadParagraph("How it helps:", item.explanation)
    PaperLeadParagraph("Try now:", item.practicalAction)

    PaperImplementActions(
        habitLabel = "Add as Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add to Today's To-Do",
        onCreateTask = { onCreateTask(item.taskSuggestion ?: item.practicalAction) },
        accentInk = accentInk
    )

    PaperPracticedToggle(
        practiced = practiced,
        labelActive = "Applied",
        labelInactive = "Mark as applied",
        accentInk = accentInk,
        onClick = onTogglePracticed
    )
    item.source.quietCredit()?.let { credit ->
        PaperQuietAttribution("From $credit")
    }
}

@Composable
private fun ChallengeDetailContent(
    item: DailyChallenge,
    doneToday: Boolean,
    hapticsEnabled: Boolean,
    accentInk: Color,
    onToggleDone: () -> Unit,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    PaperTagRow("${item.estimatedMinutes} min", item.difficulty.label, accentInk = accentInk)
    PaperHeadline(item.title)

    PaperLeadParagraph("Goal:", item.objective)
    PaperLeadParagraph("What to do:", item.instructions)
    PaperLeadParagraph("Done when:", item.completionCondition)
    PaperLeadParagraph("How it works:", item.principle)

    MindsetTimerWidget(
        initialSeconds = if (item.hasTwoMinTimer) 120 else (item.estimatedMinutes.coerceIn(2, 45) * 60),
        title = if (item.hasTwoMinTimer) "2-Minute Timer" else "Focus Timer",
        hapticsEnabled = hapticsEnabled,
        onWhitePaper = true
    )

    Surface(
        onClick = onToggleDone,
        shape = RoundedCornerShape(50),
        color = if (doneToday) accentInk else PaperObsidian,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(if (doneToday) Icons.Default.Check else Icons.Default.Flag, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (doneToday) "Completed Today (Tap to Undo)" else "Mark Complete",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }

    PaperImplementActions(
        habitLabel = "Turn into Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add to To-Do",
        onCreateTask = { onCreateTask("${item.title}: ${item.objective}") },
        accentInk = accentInk
    )
    item.source.quietCredit()?.let { credit ->
        PaperQuietAttribution("From $credit")
    }
}

@Composable
private fun ExampleDetailContent(
    item: RealLifeExample,
    accentInk: Color,
    onCreateHabit: (HabitPrefill) -> Unit,
    onCreateTask: (String) -> Unit
) {
    val cleanPrinciple = remember(item.principle) { item.principle.cleanPrincipleLabel() }
    val topicTag = remember(item.tags) {
        item.tags.firstOrNull { !it.equals("pebbleshift", ignoreCase = true) }
            ?.replaceFirstChar { it.uppercase() }
            ?: "Story"
    }
    if (item.source.origin == SourceOrigin.PEBBLESHIFT_ORIGINAL) {
        PaperTagRow(topicTag, "Illustrative story", accentInk = accentInk)
    } else {
        PaperTagRow(topicTag, accentInk = accentInk)
    }
    PaperHeadline(item.title)

    if (cleanPrinciple.isNotBlank()) {
        PaperLeadParagraph("Key idea:", cleanPrinciple)
    }
    PaperLeadParagraph("Context:", item.situation)
    PaperLeadParagraph(
        lead = if (item.problem.trimEnd().endsWith("?")) "Question:" else "Challenge:",
        body = item.problem
    )
    PaperLeadParagraph("What happened:", item.whatChanged)
    PaperLeadParagraph("Takeaway:", item.lesson)
    PaperLeadParagraph("Apply it:", item.practicalApplication)

    PaperImplementActions(
        habitLabel = "Add as Habit",
        onCreateHabit = item.habitPrefill?.let { prefill -> { onCreateHabit(prefill) } },
        taskLabel = "Add to To-Do",
        onCreateTask = { onCreateTask(item.practicalApplication) },
        accentInk = accentInk
    )
    val attribution = item.source.quietCredit()?.let { "From $it" } ?: "Illustrative PebbleShift story"
    PaperQuietAttribution(attribution)
}

@Composable
private fun ReflectionDetailContent(
    exercise: ReflectionExercise,
    store: MindsetStore,
    userState: MindsetUserState,
    hapticsEnabled: Boolean,
    accentInk: Color,
    onCreateHabit: (Habit) -> Unit,
    onCreateTask: (String) -> Unit,
    onUpdateIdentityMotto: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val completed = userState.isReflectionCompleted(exercise.id)

    LaunchedEffect(userState.reflectionInputs) {
        delay(250L)
        store.flushReflectionInputs()
    }
    DisposableEffect(lifecycleOwner, store) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                store.flushReflectionInputs()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            store.flushReflectionInputs()
        }
    }

    PaperTagRow("${exercise.estimatedMinutes} min", exercise.category, accentInk = accentInk)
    PaperHeadline(exercise.title)

    PaperParagraph(exercise.purpose)
    PaperSectionBox("Instructions", accentInk = accentInk) {
        PaperNumberedSteps(exercise.instructions, accentInk = accentInk)
        Spacer(Modifier.height(4.dp))
        Text("Goal: ${exercise.completionCondition}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accentInk)
    }

    if (exercise.interactiveMode == ReflectionInteractiveMode.SCORECARD_BUILDER) {
        ScorecardInteractiveSection(store = store, items = userState.scorecardItems, accentInk = accentInk)
    }

    if (exercise.fields.isNotEmpty()) {
        PaperSectionBox("Workspace (auto-saved)", accentInk = accentInk) {
            exercise.fields.forEach { spec ->
                val value = userState.fieldValue(exercise.id, spec.key, if (spec.isSlider) "3" else "")
                if (spec.isSlider) {
                    val numeric = value.toFloatOrNull()?.coerceIn(1f, 5f) ?: 3f
                    val stepInt = numeric.roundToInt()
                    val readout = when {
                        exercise.id == "re_10" -> when (stepInt) {
                            1 -> "1 step"
                            5 -> "5+ steps"
                            else -> "$stepInt steps"
                        }
                        exercise.id == "re_14" && stepInt == 3 -> "3/5 · Sweet spot"
                        else -> "$stepInt/5"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(spec.label, style = MaterialTheme.typography.labelLarge, color = PaperInk, modifier = Modifier.weight(1f))
                            Text(readout, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentInk)
                        }
                        Slider(
                            value = numeric,
                            onValueChange = {
                                store.setReflectionField(exercise.id, spec.key, it.roundToInt().toString(), persist = false)
                            },
                            onValueChangeFinished = { store.flushReflectionInputs() },
                            valueRange = 1f..5f,
                            steps = 3,
                            colors = SliderDefaults.colors(
                                thumbColor = PaperObsidian,
                                activeTrackColor = accentInk,
                                inactiveTrackColor = Color.Black.copy(alpha = 0.14f)
                            )
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(spec.sliderMinLabel, style = MaterialTheme.typography.labelSmall, color = PaperMuted)
                            Text(spec.sliderMaxLabel, style = MaterialTheme.typography.labelSmall, color = PaperMuted)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { store.setReflectionField(exercise.id, spec.key, it, persist = false) },
                        label = { Text(spec.label) },
                        placeholder = { if (spec.placeholder.isNotBlank()) Text(spec.placeholder) },
                        singleLine = !spec.isMultiline,
                        minLines = if (spec.isMultiline) 2 else 1,
                        maxLines = if (spec.isMultiline) 5 else 2,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PaperInk,
                            unfocusedTextColor = PaperInk,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = accentInk,
                            unfocusedBorderColor = Color.Black.copy(alpha = 0.20f),
                            focusedLabelColor = accentInk,
                            unfocusedLabelColor = PaperMuted,
                            focusedPlaceholderColor = PaperMuted,
                            unfocusedPlaceholderColor = PaperMuted,
                            cursorColor = accentInk
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            LiveBuilderPreview(exercise = exercise, userState = userState, accentInk = accentInk)
        }
    }

    if (exercise.interactiveMode == ReflectionInteractiveMode.TWO_MIN_SHRINKER) {
        MindsetTimerWidget(
            initialSeconds = 120,
            title = "2-Minute Timer",
            hapticsEnabled = hapticsEnabled,
            onWhitePaper = true
        )
    }

    ReflectionExportActions(
        exercise = exercise,
        userState = userState,
        accentInk = accentInk,
        onCreateHabit = onCreateHabit,
        onCreateTask = onCreateTask,
        onUpdateIdentityMotto = onUpdateIdentityMotto,
        onMessage = onMessage
    )

    Surface(
        onClick = {
            store.toggleReflectionCompleted(exercise.id)
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onMessage(if (!completed) "Marked complete" else "Marked open")
        },
        shape = RoundedCornerShape(50),
        color = if (completed) accentInk else PaperObsidian,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(if (completed) Icons.Default.Check else Icons.Default.Edit, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (completed) "Completed (Tap to Undo)" else "Mark Complete",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ScorecardInteractiveSection(
    store: MindsetStore,
    items: List<ScorecardItem>,
    accentInk: Color
) {
    var newBehavior by remember { mutableStateOf("") }
    var selectedRating by remember { mutableStateOf("+") }

    PaperSectionBox("Interactive Habits Scorecard", accentInk = accentInk) {
        val (goodCount, neutralCount, badCount) = remember(items) {
            var good = 0
            var neutral = 0
            var bad = 0
            items.forEach {
                when (it.rating) {
                    "+" -> good++
                    "=" -> neutral++
                    "-" -> bad++
                }
            }
            Triple(good, neutral, bad)
        }
        PaperTagRow("+ Good: $goodCount", "= Neutral: $neutralCount", "- Drain: $badCount")

        OutlinedTextField(
            value = newBehavior,
            onValueChange = { newBehavior = it },
            label = { Text("Add daily behavior") },
            placeholder = { Text("e.g. Checked phone in bed") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PaperInk,
                unfocusedTextColor = PaperInk,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = accentInk,
                unfocusedBorderColor = Color.Black.copy(alpha = 0.20f),
                focusedLabelColor = accentInk,
                unfocusedLabelColor = PaperMuted,
                focusedPlaceholderColor = PaperMuted,
                unfocusedPlaceholderColor = PaperMuted,
                cursorColor = accentInk
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScorecardRatings.forEach { (symbol, label) ->
                val selected = selectedRating == symbol
                Surface(
                    onClick = { selectedRating = symbol },
                    shape = RoundedCornerShape(50),
                    color = if (selected) PaperObsidian else PaperPillBg
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else PaperBody,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(
                onClick = {
                    if (newBehavior.isNotBlank()) {
                        store.addScorecardItem(newBehavior, selectedRating)
                        newBehavior = ""
                    }
                },
                shape = CircleShape,
                color = if (newBehavior.isNotBlank()) PaperObsidian else PaperButtonBg,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add scorecard item",
                        tint = if (newBehavior.isNotBlank()) Color.White else PaperInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (items.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            items.forEachIndexed { idx, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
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
                        color = PaperPillBg,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(entry.rating, fontWeight = FontWeight.Bold, color = accentInk)
                        }
                    }
                    Text(entry.text, style = MaterialTheme.typography.bodyMedium, color = PaperInk, modifier = Modifier.weight(1f))
                    IconButton(onClick = { store.removeScorecardItem(idx) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = PaperMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveBuilderPreview(
    exercise: ReflectionExercise,
    userState: MindsetUserState,
    accentInk: Color
) {
    val preview = when (exercise.interactiveMode) {
        ReflectionInteractiveMode.INTENTION_BUILDER -> {
            val behavior = userState.fieldValue(exercise.id, "behavior").trim().ifEmpty { "[behavior]" }
            val rawTime = userState.fieldValue(exercise.id, "time").trim()
            val timePhrase = when {
                rawTime.isEmpty() -> "at [time]"
                rawTime.startsWith("at ", ignoreCase = true) -> rawTime
                else -> "at $rawTime"
            }
            val rawLoc = userState.fieldValue(exercise.id, "location").trim()
            val locPhrase = when {
                rawLoc.isEmpty() -> "in [location]"
                rawLoc.startsWith("in ", ignoreCase = true) ||
                    rawLoc.startsWith("at ", ignoreCase = true) ||
                    rawLoc.startsWith("on ", ignoreCase = true) -> rawLoc
                else -> "in $rawLoc"
            }
            "Preview: I will $behavior $timePhrase $locPhrase."
        }
        ReflectionInteractiveMode.HABIT_STACK_BUILDER -> {
            val rawCurrent = userState.fieldValue(exercise.id, "current").trim()
                .replace(Regex("^(after\\s+)?i\\s+", RegexOption.IGNORE_CASE), "")
            val rawNext = userState.fieldValue(exercise.id, "new_habit").trim()
                .replace(Regex("^i\\s+will\\s+", RegexOption.IGNORE_CASE), "")
            val current = rawCurrent.ifEmpty { "[current habit]" }
            val next = rawNext.ifEmpty { "[new habit]" }
            "Preview: After I $current, I will $next."
        }
        ReflectionInteractiveMode.IDENTITY_BUILDER -> {
            val rawId = userState.fieldValue(exercise.id, "identity").trim()
            if (rawId.isEmpty()) {
                ""
            } else {
                val formatted = if (rawId.startsWith("I am", ignoreCase = true) || rawId.startsWith("I'm", ignoreCase = true)) {
                    rawId
                } else {
                    "I am $rawId"
                }
                "Preview: ${formatted.trimEnd('.')}."
            }
        }
        ReflectionInteractiveMode.REFRAME_LAB -> {
            val before = userState.fieldValue(exercise.id, "before_res", "3").toIntOrNull() ?: 3
            val after = userState.fieldValue(exercise.id, "after_res", "3").toIntOrNull() ?: 3
            val diff = before - after
            if (diff > 0) {
                val unit = if (diff == 1) "point" else "points"
                "Shift: Resistance dropped by $diff $unit!"
            } else if (diff < 0) {
                "Resistance rose slightly — try naming a benefit that genuinely matters to you after “because…”."
            } else {
                "Rewrite using “I get to… because…” above, then slide the after score to compare."
            }
        }
        ReflectionInteractiveMode.FRICTION_AUDIT -> {
            val good = userState.fieldValue(exercise.id, "good_steps", "3").toIntOrNull() ?: 3
            val bad = userState.fieldValue(exercise.id, "bad_steps", "3").toIntOrNull() ?: 3
            val goodLabel = if (good >= 5) "5+" else "$good"
            val badLabel = if (bad >= 5) "5+" else "$bad"
            "Friction check: Good steps = $goodLabel (aim ≤ 3) · Bad steps = $badLabel (aim ≥ 5)."
        }
        ReflectionInteractiveMode.RATING_SLIDERS -> {
            when (exercise.id) {
                "re_duck_01" -> {
                    val p = userState.fieldValue(exercise.id, "passion_score", "3").toIntOrNull() ?: 3
                    val s = userState.fieldValue(exercise.id, "perseverance_score", "3").toIntOrNull() ?: 3
                    "Grit average: ${"%.1f".format((p + s) / 2.0)} / 5.0"
                }
                "re_14" -> {
                    when (userState.fieldValue(exercise.id, "difficulty_feel", "3").toIntOrNull() ?: 3) {
                        1, 2 -> "A bit too easy — try nudging difficulty up ~4–5% to prevent boredom."
                        3 -> "Right in the Goldilocks sweet spot — keep clear feedback so progress stays visible."
                        else -> "A bit too steep — scale back slightly so showing up stays steady."
                    }
                }
                "re_pink_01" -> {
                    val scores = listOf(
                        "Autonomy" to (userState.fieldValue(exercise.id, "autonomy", "3").toIntOrNull() ?: 3),
                        "Mastery" to (userState.fieldValue(exercise.id, "mastery", "3").toIntOrNull() ?: 3),
                        "Purpose" to (userState.fieldValue(exercise.id, "purpose", "3").toIntOrNull() ?: 3)
                    )
                    val lowest = scores.minBy { it.second }
                    "Lowest lever: ${lowest.first} (${lowest.second}/5) — aim today's tweak there."
                }
                "re_bro_01" -> {
                    val scores = listOf(
                        "Boundaries" to (userState.fieldValue(exercise.id, "boundaries", "3").toIntOrNull() ?: 3),
                        "Reliability" to (userState.fieldValue(exercise.id, "reliability", "3").toIntOrNull() ?: 3),
                        "Accountability" to (userState.fieldValue(exercise.id, "accountability", "3").toIntOrNull() ?: 3)
                    )
                    val lowest = scores.minBy { it.second }
                    "Focus pillar: ${lowest.first} (${lowest.second}/5) — pick one small promise there."
                }
                else -> ""
            }
        }
        else -> {
            if (exercise.id == "re_12") {
                val habit = userState.fieldValue(exercise.id, "contract_habit").trim()
                val witness = userState.fieldValue(exercise.id, "witness").trim()
                val penalty = userState.fieldValue(exercise.id, "penalty").trim()
                if (habit.isNotEmpty() || witness.isNotEmpty() || penalty.isNotEmpty()) {
                    "Contract: I will ${habit.ifEmpty { "[habit]" }}, witnessed by ${witness.ifEmpty { "[witness]" }}. If I miss: ${penalty.ifEmpty { "[consequence]" }}."
                } else {
                    ""
                }
            } else {
                ""
            }
        }
    }
    if (preview.isNotBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accentInk.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, accentInk.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = preview,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = accentInk,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun ReflectionExportActions(
    exercise: ReflectionExercise,
    userState: MindsetUserState,
    accentInk: Color,
    onCreateHabit: (Habit) -> Unit,
    onCreateTask: (String) -> Unit,
    onUpdateIdentityMotto: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    if (exercise.supportsIdentityMottoExport) {
        val identityVal = userState.fieldValue(exercise.id, "identity").trim()
            .ifEmpty { userState.fieldValue(exercise.id, "next_identity").trim() }
        Surface(
            onClick = {
                if (identityVal.isBlank()) {
                    onMessage("Fill in your statement above first.")
                } else {
                    val formattedMotto = if (
                        exercise.id == "re_07" &&
                        !identityVal.startsWith("I am", ignoreCase = true) &&
                        !identityVal.startsWith("I'm", ignoreCase = true)
                    ) {
                        "I am $identityVal"
                    } else {
                        identityVal
                    }
                    onUpdateIdentityMotto(formattedMotto)
                    onMessage("Updated your Profile Identity Motto!")
                }
            },
            shape = RoundedCornerShape(50),
            color = PaperCardBg,
            border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Person, null, tint = accentInk, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save as Profile Identity Motto", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = PaperInk)
            }
        }
    }

    if (exercise.supportsHabitExport) {
        val draftHabit = when (exercise.interactiveMode) {
            ReflectionInteractiveMode.INTENTION_BUILDER -> {
                val b = userState.fieldValue(exercise.id, "behavior").trim().ifEmpty { "practice my new habit" }
                val t = userState.fieldValue(exercise.id, "time").trim()
                val l = userState.fieldValue(exercise.id, "location").trim()
                val cue = listOfNotNull(
                    t.takeIf { it.isNotEmpty() }?.let { if (it.startsWith("at ", ignoreCase = true)) it else "at $it" },
                    l.takeIf { it.isNotEmpty() }?.let {
                        if (it.startsWith("in ", ignoreCase = true) || it.startsWith("at ", ignoreCase = true) || it.startsWith("on ", ignoreCase = true)) it else "in $it"
                    }
                ).joinToString(" ")
                Habit(name = b, cue = cue, note = "Implementation Intention", emoji = "⏰")
            }
            ReflectionInteractiveMode.HABIT_STACK_BUILDER -> {
                val c = userState.fieldValue(exercise.id, "current").trim()
                    .replace(Regex("^(after\\s+)?i\\s+", RegexOption.IGNORE_CASE), "")
                val n = userState.fieldValue(exercise.id, "new_habit").trim()
                    .replace(Regex("^i\\s+will\\s+", RegexOption.IGNORE_CASE), "")
                    .ifEmpty { "do my stacked habit" }
                Habit(name = n, cue = if (c.isNotEmpty()) "after I $c" else "", note = "Habit Stack", emoji = "🔗")
            }
            ReflectionInteractiveMode.TWO_MIN_SHRINKER -> {
                val g = userState.fieldValue(exercise.id, "gateway").trim().ifEmpty { "start my 2-minute gateway" }
                val big = userState.fieldValue(exercise.id, "big_habit").trim()
                Habit(name = g, note = if (big.isNotEmpty()) "Gateway for: $big" else "Two-Minute Rule", emoji = "⚡")
            }
            ReflectionInteractiveMode.IDENTITY_BUILDER -> {
                val id = userState.fieldValue(exercise.id, "identity").trim()
                val firstProof = userState.fieldValue(exercise.id, "proofs")
                    .lineSequence()
                    .map { it.trim().replace(Regex("^(\\d+[.)]|[-•*])\\s*"), "") }
                    .firstOrNull { it.isNotEmpty() }
                    ?: "cast a daily vote"
                Habit(name = firstProof, identity = id, note = "Identity-based habit", emoji = "✦")
            }
            else -> {
                if (exercise.id == "re_new_01") {
                    val slot = userState.fieldValue(exercise.id, "location_time").trim()
                    val rules = userState.fieldValue(exercise.id, "rules").trim()
                    Habit(
                        name = "deep work session",
                        cue = slot,
                        note = rules.ifEmpty { exercise.purpose },
                        emoji = "🧠"
                    )
                } else {
                    val name = userState.fieldValue(exercise.id, "keystone_choice").trim()
                        .ifEmpty { exercise.title }
                    Habit(name = name, note = exercise.purpose, emoji = "🌱")
                }
            }
        }
        PaperImplementActions(
            habitLabel = "Create Habit from This Reflection",
            onCreateHabit = { onCreateHabit(draftHabit) },
            accentInk = accentInk
        )
    }

    if (exercise.supportsTaskExport) {
        val suggestedTask = when (exercise.id) {
            "re_01" -> userState.fieldValue(exercise.id, "top_insight").trim()
            "re_02" -> userState.fieldValue(exercise.id, "invisibility_fix").trim()
            "re_05" -> userState.fieldValue(exercise.id, "desk_change").trim()
                .ifEmpty { userState.fieldValue(exercise.id, "kitchen_change").trim() }
                .ifEmpty { userState.fieldValue(exercise.id, "bedroom_change").trim() }
            "re_08" -> userState.fieldValue(exercise.id, "tweak").trim()
            "re_09" -> userState.fieldValue(exercise.id, "bundle_rule").trim()
                .ifEmpty { userState.fieldValue(exercise.id, "need_task").trim() }
            "re_10" -> userState.fieldValue(exercise.id, "friction_fix").trim()
            "re_11" -> userState.fieldValue(exercise.id, "activation").trim()
            "re_12" -> {
                val habit = userState.fieldValue(exercise.id, "contract_habit").trim()
                val witness = userState.fieldValue(exercise.id, "witness").trim()
                val penalty = userState.fieldValue(exercise.id, "penalty").trim()
                listOfNotNull(
                    habit.takeIf { it.isNotEmpty() },
                    witness.takeIf { it.isNotEmpty() }?.let { "witness: $it" },
                    penalty.takeIf { it.isNotEmpty() }?.let { "if missed: $it" }
                ).joinToString(" · ")
            }
            "re_15" -> userState.fieldValue(exercise.id, "outreach").trim()
            "re_new_02" -> userState.fieldValue(exercise.id, "cut_plan").trim()
            "re_covey_02" -> userState.fieldValue(exercise.id, "q2_blocks").trim()
            "re_duck_02" -> userState.fieldValue(exercise.id, "experiment").trim()
            "re_hou_01" -> userState.fieldValue(exercise.id, "reasonable_plan").trim()
            "re_iki_01" -> userState.fieldValue(exercise.id, "experiment").trim()
            "re_all_01" -> userState.fieldValue(exercise.id, "next_action").trim()
            else -> ""
        }.ifEmpty { exercise.title }

        PaperImplementActions(
            taskLabel = if (exercise.id == "re_01") "Save Note to To-Do" else "Add Next Action to To-Do",
            onCreateTask = { onCreateTask(suggestedTask) },
            accentInk = accentInk
        )
    }
}

@Composable
private fun ChapterDetailContent(chapter: AtomicChapterSummary, accentInk: Color) {
    PaperTagRow(chapter.numberLabel, chapter.lawTag, accentInk = accentInk)
    PaperHeadline(chapter.title)

    PaperLeadParagraph("Overview:", chapter.narrativeHook)

    PaperSectionBox("Key ideas", accentInk = accentInk) {
        chapter.keyFrameworks.forEach { fw ->
            Text("• $fw", fontFamily = FontFamily.Serif, fontSize = 15.5.sp, lineHeight = 23.sp, color = PaperBody)
        }
    }

    PaperLeadParagraph("Takeaway:", chapter.takeaway)
    PaperQuietAttribution("From Atomic Habits by James Clear")
}

@Composable
private fun BookDetailContent(book: CompanionBookSummary, accentInk: Color) {
    PaperTagRow(book.focusArea, book.year, accentInk = accentInk)
    PaperHeadline(book.title)
    Text(book.author, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = accentInk)

    PaperLeadParagraph("Core idea:", book.coreFramework)

    PaperSectionBox("Key chapters & ideas", accentInk = accentInk) {
        book.keyChapters.forEach { ch ->
            Text("• $ch", fontFamily = FontFamily.Serif, fontSize = 15.5.sp, lineHeight = 23.sp, color = PaperBody)
        }
    }

    PaperLeadParagraph("Habit connection:", book.atomicParallel)
    PaperLeadParagraph("Takeaway:", book.topTakeaway)
}

private fun buildShareText(selection: MindsetSelection): String = when (selection) {
    is MindsetSelection.Quote -> buildString {
        append("“${selection.item.quoteText}”")
        selection.item.source.quietCredit()?.let { append("\n— $it") }
        append("\n\nTakeaway: ${selection.item.application}")
    }
    is MindsetSelection.Principle ->
        "${selection.item.title}\n${selection.item.summary}\n\nTry today: ${selection.item.quickExercise}"
    is MindsetSelection.Law ->
        "Law ${selection.item.number}: ${selection.item.title}\n${selection.item.corePrinciple}"
    is MindsetSelection.Reminder ->
        "${selection.item.title}: ${selection.item.shortReminder}\nAction: ${selection.item.practicalAction}"
    is MindsetSelection.Challenge ->
        "${selection.item.title} (${selection.item.estimatedMinutes} min)\n${selection.item.objective}"
    is MindsetSelection.Example ->
        "${selection.item.title}\nTakeaway: ${selection.item.lesson}"
    is MindsetSelection.Reflection ->
        "${selection.item.title}\n${selection.item.purpose}"
    is MindsetSelection.Chapter ->
        "${selection.item.numberLabel}: ${selection.item.title}\n${selection.item.takeaway}"
    is MindsetSelection.Book ->
        "${selection.item.title} (${selection.item.author})\n${selection.item.topTakeaway}"
}
