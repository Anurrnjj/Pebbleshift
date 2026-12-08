package com.example.habitflow.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
internal fun MindsetOriginBadge(origin: SourceOrigin) {
    val palette = PebbleTheme.palette
    val (bg, tint) = when (origin) {
        SourceOrigin.ATOMIC_HABITS -> palette.obsidian to palette.accentAmber
        SourceOrigin.CLASSIC_BOOK -> Color.White.copy(alpha = 0.14f) to palette.pureWhite
        SourceOrigin.PEBBLESHIFT_ORIGINAL -> palette.accentOrange.copy(alpha = 0.22f) to palette.pureWhite
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, if (origin == SourceOrigin.ATOMIC_HABITS) palette.accentRimBorder else palette.glassSubtleBorder)
    ) {
        Text(
            text = origin.badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun MindsetChipBadge(
    text: String,
    highlighted: Boolean = false,
    icon: ImageVector? = null
) {
    val palette = PebbleTheme.palette
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) palette.obsidian else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, if (highlighted) palette.accentRimBorder else palette.glassSubtleBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (highlighted) palette.accentAmber else palette.textSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) palette.pureWhite else palette.textSecondary,
                maxLines = 1
            )
        }
    }
}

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
    val pulse = rememberInfiniteTransition(label = "quote sparkle")
    val sparkleScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quote sparkle scale"
    )

    StackedGlassDeck {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.obsidian,
                border = BorderStroke(1.dp, palette.accentRimBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accentAmber,
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer { scaleX = sparkleScale; scaleY = sparkleScale }
                    )
                    Text(
                        text = if (isShuffled) "RANDOM QUOTE" else "QUOTE OF THE DAY · ${today.format(quoteDateFormatter).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.pureWhite,
                        maxLines = 1
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassIconCircle(
                    icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save quote",
                    size = 34.dp,
                    iconSize = 17.dp,
                    solidBlack = isBookmarked,
                    onClick = onToggleBookmark
                )
                LiquidGlassIconCircle(
                    icon = Icons.Default.Shuffle,
                    contentDescription = "Random quote",
                    size = 34.dp,
                    iconSize = 17.dp,
                    onClick = onShuffle
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenDetail),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MindsetOriginBadge(quote.source.origin)
                Text(
                    text = quote.categoryTag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accentAmber
                )
            }

            Text(
                text = "“${quote.quoteText}”",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp,
                color = palette.textPrimary
            )

            Text(
                text = quote.meaning,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "— ${quote.source.displayLabel()}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isShuffled) {
                LiquidGlassPill(
                    selected = false,
                    onClick = onResetToToday,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(Icons.Default.Replay, null, tint = palette.pureWhite, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Today's", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                }
            }
            BlackActionPill(
                onClick = onOpenDetail,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Read & Apply",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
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
        shape = RoundedCornerShape(28.dp),
        smoked = true,
        borderBrush = palette.accentRimBorder,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MindsetChipBadge(text = contextReason, highlighted = true, icon = Icons.Default.Bolt)
                MindsetOriginBadge(reminder.source.origin)
            }
            Text(
                text = reminder.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = reminder.shortReminder,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null, tint = palette.accentAmber, modifier = Modifier.size(15.dp))
                Text(
                    text = reminder.practicalAction,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
            }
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
        targetValue = if (doneToday) palette.pureWhite else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(220),
        label = "challenge orb"
    )
    LiquidGlassCard(
        shape = RoundedCornerShape(28.dp),
        smoked = true,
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
                border = if (doneToday) null else BorderStroke(1.5.dp, palette.accentRimBorder),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (doneToday) Icons.Default.Check else Icons.Default.Flag,
                        contentDescription = if (doneToday) "Challenge completed" else "Complete challenge",
                        tint = if (doneToday) palette.obsidian else palette.accentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SectionLabel("Today's Challenge", color = palette.accentAmber)
                    Text(
                        text = "· ${challenge.estimatedMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Text(
                    text = challenge.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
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
            Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary)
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
    val icons = listOf(
        Icons.Default.Visibility,
        Icons.Default.AutoAwesome,
        Icons.Default.Bolt,
        Icons.Default.CheckCircle
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        laws.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { law ->
                    val checked = law.checklist.indices.count { userState.isLawCheckChecked(law.id, it) }
                    val icon = icons.getOrElse(law.number - 1) { Icons.Default.Checklist }
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        smoked = true,
                        onClick = { onSelectLaw(law) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.obsidian,
                                    border = BorderStroke(1.dp, palette.accentRimBorder),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(icon, null, tint = palette.accentAmber, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = "$checked/${law.checklist.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (checked == law.checklist.size) palette.accentAmber else palette.textMuted
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = law.stageName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = palette.accentAmber
                                )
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
    title: String = "Two-Minute Starter Timer",
    hapticsEnabled: Boolean = true,
    onWhitePaper: Boolean = false,
    onTimerComplete: (() -> Unit)? = null
) {
    val palette = PebbleTheme.palette
    val haptic = LocalHapticFeedback.current
    var totalSeconds by remember(initialSeconds) { mutableIntStateOf(initialSeconds.coerceAtLeast(30)) }
    var remainingSeconds by remember(initialSeconds) { mutableIntStateOf(initialSeconds.coerceAtLeast(30)) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(running, remainingSeconds) {
        if (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds == 0) {
                running = false
                finished = true
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTimerComplete?.invoke()
            }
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
        val trackTint = if (onWhitePaper) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.16f)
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
                    SectionLabel(title, color = labelTint)
                    Text(
                        text = if (finished) "Session complete — momentum started!" else formatted,
                        style = if (finished) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleTint
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIconCircle(
                        icon = if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (running) "Pause timer" else "Start timer",
                        size = 42.dp,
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
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Replay, contentDescription = "Reset timer", tint = resetIconTint, modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Replay,
                            contentDescription = "Reset timer",
                            size = 42.dp,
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
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                color = if (onWhitePaper) palette.materialPrimaryLight else palette.accentOrange,
                trackColor = trackTint,
                strokeCap = StrokeCap.Round
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(120 to "2m", 300 to "5m", 600 to "10m").forEach { (sec, label) ->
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
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFFF6F7F9),
            border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            cardContent()
        }
    } else {
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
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
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MindsetOriginBadge(quote.source.origin)
                    Text(quote.categoryTag, style = MaterialTheme.typography.labelSmall, color = palette.accentAmber, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onBookmark, modifier = Modifier.size(30.dp)) {
                    Icon(
                        if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (bookmarked) palette.accentAmber else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = "“${quote.quoteText}”",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = quote.application,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = quote.source.displayLabel(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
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
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindsetOriginBadge(principle.source.origin)
                    MindsetChipBadge("${principle.estimatedMinutes}m")
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (practiced) MindsetChipBadge("Applied", highlighted = true, icon = Icons.Default.Check)
                    if (bookmarked) Icon(Icons.Default.Bookmark, null, tint = palette.accentAmber, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = principle.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = principle.summary,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${principle.category} · ${principle.source.book}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun ReminderListCard(
    reminder: MindsetReminder,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MindsetChipBadge(reminder.situation.label, highlighted = true)
                MindsetOriginBadge(reminder.source.origin)
            }
            Text(
                text = reminder.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = reminder.shortReminder,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Text(
                text = "Try now: ${reminder.practicalAction}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accentAmber,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = onToggleToday,
                shape = CircleShape,
                color = if (doneToday) palette.pureWhite else Color.White.copy(alpha = 0.14f),
                border = if (doneToday) null else BorderStroke(1.5.dp, palette.accentRimBorder),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (doneToday) Icons.Default.Check else Icons.Default.Flag,
                        contentDescription = "Toggle completion",
                        tint = if (doneToday) palette.obsidian else palette.accentAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MindsetChipBadge("${challenge.estimatedMinutes} min")
                    MindsetChipBadge(challenge.difficulty.label, highlighted = challenge.difficulty == DifficultyLevel.INTERMEDIATE)
                    if (everDone && !doneToday) MindsetChipBadge("Done before")
                }
                Text(
                    text = challenge.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = challenge.objective,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = challenge.source.displayLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary)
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
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MindsetOriginBadge(example.source.origin)
                if (bookmarked) Icon(Icons.Default.Bookmark, null, tint = palette.accentAmber, modifier = Modifier.size(16.dp))
            }
            Text(
                text = example.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = example.lesson,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = example.source.displayLabel(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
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
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MindsetChipBadge("${exercise.estimatedMinutes} min")
                    if (exercise.supportsHabitExport || exercise.supportsIdentityMottoExport) {
                        MindsetChipBadge("Actionable", highlighted = true, icon = Icons.Default.AutoAwesome)
                    }
                }
                if (completed) {
                    MindsetChipBadge("Completed", highlighted = true, icon = Icons.Default.Check)
                } else if (hasSavedEntries) {
                    MindsetChipBadge("In Progress")
                }
            }
            Text(
                text = exercise.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = exercise.purpose,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = exercise.source.displayLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary)
            }
        }
    }
}

@Composable
internal fun ChapterListCard(
    chapter: AtomicChapterSummary,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true, onClick = onClick) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.obsidian,
                border = BorderStroke(1.dp, palette.accentRimBorder),
                modifier = Modifier.defaultMinSize(minWidth = 54.dp)
            ) {
                Text(
                    text = chapter.numberLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = chapter.takeaway,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${chapter.lawTag} · ${chapter.pageRange}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary)
        }
    }
}

@Composable
internal fun BookListCard(
    book: CompanionBookSummary,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.obsidian,
                border = BorderStroke(1.dp, palette.accentRimBorder),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${book.rank}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentAmber
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "${book.author} (${book.year}) · ${book.focusArea}",
                    style = MaterialTheme.typography.labelMedium,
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
            Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary)
        }
    }
}

@Composable
internal fun FourLawsCheatSheetCard() {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("Quick Cheat Sheet", color = palette.accentAmber)
            Text(
                text = "Build Good Habits vs. Break Bad Habits",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            MindsetFourLawsData.cheatSheetRows.forEach { row ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = row.lawNumber.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentAmber
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(row.buildGoodTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF9AF0B4))
                                Text(row.buildGoodSummary, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(row.breakBadTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFFFB2B8))
                                Text(row.breakBadSummary, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
