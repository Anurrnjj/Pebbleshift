package com.example.habitflow.ui

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitflow.mindset.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val quoteDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
private val TimerPresets = listOf(120 to "2m", 300 to "5m", 600 to "10m")

internal fun String.cleanPrincipleLabel(): String =
    substringBefore(" (PebbleShift").trimEnd('.', ' ')

@Composable
internal fun QuoteOfTheDayDeck(
    quote: MindsetQuote,
    today: LocalDate,
    isShuffled: Boolean,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onShuffle: () -> Unit,
    onResetToToday: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val palette = PebbleTheme.palette

    StackedGlassDeck(cornerRadius = 28.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionLabel(
                text = if (isShuffled) "Shuffled" else "Today · ${today.format(quoteDateFormatter)}",
                color = palette.accentAmber
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isShuffled) {
                    LiquidGlassIconCircle(
                        icon = Icons.Default.Replay,
                        contentDescription = "Back to today's quote",
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = onResetToToday
                    )
                }
                LiquidGlassIconCircle(
                    icon = Icons.Default.Shuffle,
                    contentDescription = "Another quote",
                    size = 32.dp,
                    iconSize = 16.dp,
                    onClick = onShuffle
                )
                LiquidGlassIconCircle(
                    icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save quote",
                    size = 32.dp,
                    iconSize = 16.dp,
                    solidBlack = isBookmarked,
                    onClick = onToggleBookmark
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenDetail),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "“${quote.quoteText}”",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 30.sp,
                color = palette.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val author = quote.source.shortAuthor()
                Text(
                    text = if (author != null) "— $author" else quote.categoryTag,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Read",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentAmber
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = palette.accentAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ContextualCueCard(
    reminder: MindsetReminder,
    contextReason: String,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        smoked = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SectionLabel(contextReason, color = palette.accentAmber)
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = reminder.shortReminder,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun DailyChallengeHeroCard(
    challenge: DailyChallenge,
    doneToday: Boolean,
    onToggleDone: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val palette = PebbleTheme.palette
    val doneColor by animateColorAsState(
        targetValue = if (doneToday) palette.pureWhite else Color.Transparent,
        animationSpec = tween(200),
        label = "challenge orb"
    )
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        smoked = true,
        borderBrush = if (doneToday) palette.glassSubtleBorder else palette.accentRimBorder,
        onClick = onOpenDetail
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                onClick = onToggleDone,
                shape = CircleShape,
                color = doneColor,
                border = if (doneToday) null else BorderStroke(1.5.dp, palette.accentAmber.copy(alpha = 0.7f)),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (doneToday) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Challenge completed",
                            tint = palette.obsidian,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel(
                    text = "Today's Challenge · ${challenge.estimatedMinutes} min",
                    color = if (doneToday) palette.textMuted else palette.accentAmber
                )
                Text(
                    text = challenge.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = challenge.objective,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun FourLawsHubGrid(
    laws: List<FourLawModule>,
    userState: MindsetUserState,
    onSelectLaw: (FourLawModule) -> Unit
) {
    val palette = PebbleTheme.palette
    val lawPairs = remember(laws) { laws.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        lawPairs.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { law ->
                    val checked = law.checklist.indices.count { userState.isLawCheckChecked(law.id, it) }
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        smoked = true,
                        onClick = { onSelectLaw(law) }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "0${law.number}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentAmber
                                )
                                Text(
                                    text = "$checked/${law.checklist.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (law.checklist.isNotEmpty() && checked == law.checklist.size) palette.accentAmber else palette.textMuted
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = law.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = law.inversionTitle.removePrefix("Inversion: "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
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

@Composable
internal fun MindsetTimerWidget(
    initialSeconds: Int = 120,
    title: String = "Two-Minute Timer",
    hapticsEnabled: Boolean = true,
    onWhitePaper: Boolean = false,
    onTimerComplete: (() -> Unit)? = null
) {
    val palette = PebbleTheme.palette
    val haptic = LocalHapticFeedback.current
    val latestHapticsEnabled by rememberUpdatedState(hapticsEnabled)
    val latestOnTimerComplete by rememberUpdatedState(onTimerComplete)
    var totalSeconds by remember(initialSeconds) { mutableIntStateOf(initialSeconds.coerceAtLeast(30)) }
    var remainingSeconds by remember(initialSeconds) { mutableIntStateOf(initialSeconds.coerceAtLeast(30)) }
    var running by remember(initialSeconds) { mutableStateOf(false) }
    var finished by remember(initialSeconds) { mutableStateOf(false) }

    LaunchedEffect(running, initialSeconds) {
        if (!running || remainingSeconds <= 0) return@LaunchedEffect
        val endTimeMs = SystemClock.elapsedRealtime() + remainingSeconds * 1000L
        while (running) {
            val leftMs = endTimeMs - SystemClock.elapsedRealtime()
            if (leftMs <= 0L) {
                remainingSeconds = 0
                running = false
                finished = true
                if (latestHapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                latestOnTimerComplete?.invoke()
                break
            }
            val nextSeconds = ((leftMs + 999L) / 1000L).toInt().coerceAtLeast(1)
            if (nextSeconds != remainingSeconds) {
                remainingSeconds = nextSeconds
            }
            val delayMs = (leftMs - (nextSeconds - 1) * 1000L).coerceIn(50L, 1000L)
            delay(delayMs)
        }
    }

    val progressTarget = if (totalSeconds == 0) 0f else (totalSeconds - remainingSeconds).toFloat() / totalSeconds
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = tween(250),
        label = "mindset timer progress"
    )
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formatted = "%d:%02d".format(mins, secs)

    val cardContent: @Composable () -> Unit = {
        val labelTint = if (onWhitePaper) palette.materialPrimaryLight else palette.accentAmber
        val titleTint = if (onWhitePaper) Color(0xFF14161A) else palette.textPrimary
        val trackTint = if (onWhitePaper) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f)
        val resetSurfaceBg = if (onWhitePaper) Color(0xFFE9EBEE) else Color.Transparent
        val resetIconTint = if (onWhitePaper) Color(0xFF14161A) else palette.pureWhite

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val displayTitle = if (title == "2-Minute Timer" && totalSeconds != 120) "Focus Timer" else title
                    SectionLabel(displayTitle, color = labelTint)
                    Text(
                        text = if (finished) "Done — momentum started" else formatted,
                        style = if (finished) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleTint
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIconCircle(
                        icon = if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (running) "Pause timer" else "Start timer",
                        size = 40.dp,
                        solidBlack = true,
                        onClick = {
                            if (remainingSeconds == 0) {
                                remainingSeconds = totalSeconds
                                finished = false
                            }
                            running = !running
                        }
                    )
                    if (onWhitePaper) {
                        Surface(
                            onClick = {
                                running = false
                                finished = false
                                remainingSeconds = totalSeconds
                            },
                            shape = CircleShape,
                            color = resetSurfaceBg,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Replay, contentDescription = "Reset timer", tint = resetIconTint, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Replay,
                            contentDescription = "Reset timer",
                            size = 40.dp,
                            onClick = {
                                running = false
                                finished = false
                                remainingSeconds = totalSeconds
                            }
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                color = if (onWhitePaper) palette.materialPrimaryLight else palette.accentOrange,
                trackColor = trackTint,
                strokeCap = StrokeCap.Round
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerPresets.forEach { (sec, label) ->
                    val selected = totalSeconds == sec
                    if (onWhitePaper) {
                        Surface(
                            onClick = {
                                running = false
                                finished = false
                                totalSeconds = sec
                                remainingSeconds = sec
                            },
                            shape = RoundedCornerShape(50),
                            color = if (selected) Color(0xFF14161A) else Color(0xFFECEEF1)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else Color(0xFF2D3139),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        LiquidGlassPill(
                            selected = selected,
                            onClick = {
                                running = false
                                finished = false
                                totalSeconds = sec
                                remainingSeconds = sec
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
                        }
                    }
                }
            }
        }
    }

    if (onWhitePaper) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFF6F7F9),
            border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            cardContent()
        }
    } else {
        LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            smoked = false,
            borderBrush = palette.accentRimBorder
        ) {
            cardContent()
        }
    }
}

@Composable
internal fun QuoteListCard(
    quote: MindsetQuote,
    bookmarked: Boolean,
    onBookmark: () -> Unit,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "“${quote.quoteText}”",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 24.sp,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onBookmark, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (bookmarked) palette.accentAmber else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = quote.categoryTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentAmber
                )
                quote.source.shortAuthor()?.let { author ->
                    Text(
                        text = "— $author",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}

@Composable
internal fun PrincipleListCard(
    principle: MindsetPrinciple,
    practiced: Boolean,
    bookmarked: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${principle.category} · ${principle.estimatedMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentAmber
                    )
                    if (practiced) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Applied",
                            tint = palette.accentAmber,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (bookmarked) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "Saved",
                            tint = palette.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = principle.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = principle.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun ReminderListCard(
    reminder: MindsetReminder,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val situationText = remember(reminder.situation) { reminder.situation.label.uppercase() }
                Text(
                    text = situationText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = palette.accentAmber
                )
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = reminder.shortReminder,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun ChallengeListCard(
    challenge: DailyChallenge,
    doneToday: Boolean,
    everDone: Boolean,
    onToggleToday: () -> Unit,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = onToggleToday,
                shape = CircleShape,
                color = if (doneToday) palette.pureWhite else Color.Transparent,
                border = if (doneToday) null else BorderStroke(1.5.dp, palette.glassBorder),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (doneToday) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Completed",
                            tint = palette.obsidian,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = challenge.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = challenge.objective,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val statusText = when {
                    doneToday -> "Done today"
                    everDone -> "Completed before"
                    else -> challenge.difficulty.label
                }
                Text(
                    text = "${challenge.estimatedMinutes} min · $statusText",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (doneToday) palette.accentAmber else palette.textMuted
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun ExampleListCard(
    example: RealLifeExample,
    bookmarked: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val principleLabel = remember(example.principle) { example.principle.cleanPrincipleLabel() }
                    Text(
                        text = principleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentAmber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (bookmarked) {
                        Icon(Icons.Default.Bookmark, null, tint = palette.textMuted, modifier = Modifier.size(13.dp))
                    }
                }
                Text(
                    text = example.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = example.lesson,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun ReflectionListCard(
    exercise: ReflectionExercise,
    completed: Boolean,
    hasSavedEntries: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val meta = when {
                    completed -> "${exercise.estimatedMinutes} min · Done"
                    hasSavedEntries -> "${exercise.estimatedMinutes} min · In progress"
                    else -> "${exercise.estimatedMinutes} min"
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (completed) palette.accentAmber else palette.textMuted
                )
                Text(
                    text = exercise.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = exercise.purpose,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun ChapterListCard(
    chapter: AtomicChapterSummary,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = chapter.numberLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.accentAmber,
                modifier = Modifier.widthIn(min = 42.dp)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = chapter.takeaway,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun BookListCard(
    book: CompanionBookSummary,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = "${book.author} · ${book.focusArea}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentAmber
                )
                Text(
                    text = book.topTakeaway,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun FourLawsCheatSheetCard() {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel("Reference", color = palette.accentAmber)
                Text(
                    text = "Build vs. Break",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
            MindsetFourLawsData.cheatSheetRows.forEachIndexed { idx, row ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = row.lawNumber.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = row.buildGoodTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF9AF0B4)
                            )
                            Text(
                                text = row.buildGoodSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = row.breakBadTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFB2B8)
                            )
                            Text(
                                text = row.breakBadSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
                if (idx < MindsetFourLawsData.cheatSheetRows.lastIndex) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
            }
        }
    }
}
