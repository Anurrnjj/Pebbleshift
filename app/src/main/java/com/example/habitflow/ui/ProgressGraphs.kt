package com.example.habitflow.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val weekdayShortLabels = listOf("M", "T", "W", "T", "F", "S", "S")
private val weekdayFullNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val hourlyTicks = listOf("12a", "6a", "12p", "6p", "11p")
private val guideFractions = floatArrayOf(0f, 0.5f, 1f)
private val mottoWhitespaceRegex = Regex("\\s+")
private val trendShortDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("E")
private val trendBlockDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")
private val timeOfDayWindows = listOf(
    "Morning" to "5a–12p",
    "Afternoon" to "12p–5p",
    "Evening" to "5p–9p",
    "Night" to "9p–5a"
)

internal fun pluralVotes(count: Int): String = if (count == 1) "1 vote" else "$count votes"

internal fun buildTodayVotesAnnotated(
    stats: Stats,
    profileMotto: String,
    emphasisColor: Color,
    identityColor: Color
): AnnotatedString = buildAnnotatedString {
    val strong = SpanStyle(color = emphasisColor, fontWeight = FontWeight.SemiBold)
    val accent = SpanStyle(color = identityColor, fontWeight = FontWeight.SemiBold)
    val namedToday = stats.identityVotes.filter { it.todayVotes > 0 }
    val namedSum = namedToday.sumOf { it.todayVotes }

    when {
        stats.todayCompleted > 0 -> {
            append("Today you cast ")
            withStyle(strong) { append(pluralVotes(stats.todayCompleted)) }
            when {
                namedToday.size == 1 && namedSum == stats.todayCompleted -> {
                    append(" toward becoming ")
                    withStyle(accent) { append(namedToday[0].label) }
                    append(".")
                }
                namedToday.size == 1 -> {
                    append(" — including ")
                    withStyle(strong) { append(pluralVotes(namedSum)) }
                    append(" toward becoming ")
                    withStyle(accent) { append(namedToday[0].label) }
                    append(".")
                }
                namedToday.size >= 2 -> {
                    append(" toward becoming ")
                    withStyle(accent) { append(namedToday[0].label) }
                    val extraIdentities = namedToday.size - 2
                    if (extraIdentities == 0 && namedSum == stats.todayCompleted) {
                        append(" and ")
                        withStyle(accent) { append(namedToday[1].label) }
                    } else if (extraIdentities > 0) {
                        append(", ")
                        withStyle(accent) { append(namedToday[1].label) }
                        append(" & $extraIdentities more")
                    } else {
                        append(", ")
                        withStyle(accent) { append(namedToday[1].label) }
                        append(" & more")
                    }
                    append(".")
                }
                else -> {
                    val cleanMotto = profileMotto.trim().replace(mottoWhitespaceRegex, " ").trimEnd('.')
                    if (cleanMotto.isNotEmpty()) {
                        append(" toward ")
                        withStyle(accent) { append("“$cleanMotto”") }
                        append(".")
                    } else {
                        append(" for the person you're becoming.")
                    }
                }
            }
        }
        stats.todayTotal == 0 -> {
            append("Rest day today · ")
            withStyle(strong) { append(pluralVotes(stats.weekVotes)) }
            append(" banked in the last 7 days.")
        }
        stats.comebackHabitIds.isNotEmpty() -> {
            val count = stats.comebackHabitIds.size
            val word = if (count == 1) "habit is" else "habits are"
            withStyle(accent) { append("$count $word") }
            append(" ready for a comeback today — never miss twice.")
        }
        else -> {
            withStyle(strong) { append(pluralVotes(stats.todayTotal)) }
            append(" waiting today — one tiny rep starts the ballot.")
        }
    }
}

internal fun buildShareVotesText(stats: Stats): String {
    val topIdentity = stats.identityVotes.firstOrNull { it.todayVotes > 0 }
        ?: stats.identityVotes.firstOrNull { it.totalVotes > 0 }
    return buildString {
        append("I've cast ${pluralVotes(stats.completed)}")
        if (topIdentity != null) {
            append(" (including ${pluralVotes(topIdentity.totalVotes)} toward becoming ${topIdentity.label})")
        }
        if (stats.todayCompleted > 0) {
            append(" — ${stats.todayCompleted} today")
        }
        append(" on PebbleShift!")
    }
}

internal fun buildBeliefTakeaway(stats: Stats): Pair<String, String> {
    val recentPct = if (stats.recentBallotTotal == 0) 0 else stats.recentBallotDone * 100 / stats.recentBallotTotal
    return when {
        stats.comebackHabitIds.isNotEmpty() ->
            "NEVER MISS TWICE" to "Missing once is an accident. Showing up for even two minutes today protects your identity."
        stats.todayTotal > 0 && stats.todayCompleted == stats.todayTotal ->
            "PROMISE KEPT" to "Clean sweep today. Self-belief grows fastest from real proof that you follow through."
        stats.prevWeekVotes > 0 && stats.weekVotes > stats.prevWeekVotes -> {
            val delta = stats.weekVotes - stats.prevWeekVotes
            "BUILDING MOMENTUM" to "You're up +${pluralVotes(delta)} over last week — small repeatable reps are compounding."
        }
        stats.recentBallotTotal > 0 && recentPct in 51..99 ->
            "MAJORITY WINS" to "You won $recentPct% of your recent ballots. You don't need perfection to win the election — just a majority."
        stats.resolvedMisses > 0 && stats.bounceBacks * 100 / stats.resolvedMisses >= 70 -> {
            val rate = stats.bounceBacks * 100 / stats.resolvedMisses
            "RESILIENT IDENTITY" to "You bounced back after $rate% of single slips — consistency belongs to fast recoverers, not flawless streaks."
        }
        stats.activeDays in 1..20 ->
            "EARLY ROOTS" to "You've shown up on ${stats.activeDays} ${if (stats.activeDays == 1) "day" else "days"}. Quiet early effort builds automaticity long before results feel dramatic."
        stats.completed > 0 ->
            "EVIDENCE BANK" to "You hold ${pluralVotes(stats.completed)} of real proof — let past follow-through answer doubt on low-energy days."
        else ->
            "START SMALL" to "Every action is a vote for who you want to become. Cast one tiny vote today to start your record."
    }
}

@Composable
internal fun IdentityVotesHeroCard(
    stats: Stats,
    profileMotto: String,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val todayRatio = if (stats.todayTotal == 0) 0f else stats.todayCompleted.toFloat() / stats.todayTotal
    val animatedTodayRatio by animateFloatAsState(
        targetValue = todayRatio.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "progress hero today ring"
    )
    val recentPct = if (stats.recentBallotTotal == 0) 0 else stats.recentBallotDone * 100 / stats.recentBallotTotal
    val recentFraction = if (stats.recentBallotTotal == 0) 0f else stats.recentBallotDone.toFloat() / stats.recentBallotTotal
    val narrative = remember(stats, profileMotto, palette.pureWhite, palette.accentAmber) {
        buildTodayVotesAnnotated(
            stats = stats,
            profileMotto = profileMotto,
            emphasisColor = palette.pureWhite,
            identityColor = palette.accentAmber
        )
    }
    val majorityHeading = when {
        stats.recentBallotTotal == 0 -> "Start today's ballot"
        recentPct > 50 -> "Winning the majority · $recentPct%"
        recentPct == 50 -> "Split ballot · 50%"
        else -> "Building your majority · $recentPct%"
    }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        smoked = true,
        borderBrush = if (stats.todayCompleted > 0) palette.accentRimBorder else palette.glassBorder
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionLabel("Votes cast", color = palette.accentAmber)
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Share,
                            contentDescription = "Share progress",
                            size = 28.dp,
                            iconSize = 14.dp,
                            onClick = onShare
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${stats.completed}",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (stats.completed == 1) "vote" else "votes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Text(
                        text = narrative,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp,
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
                            strokeWidth = 4.5.dp,
                            strokeCap = StrokeCap.Round,
                            color = palette.accentOrange,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (stats.todayTotal == 0) "Rest" else "${stats.todayCompleted}/${stats.todayTotal}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.pureWhite,
                                maxLines = 1
                            )
                            Text(
                                text = if (stats.todayTotal == 0) "day" else "today",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = palette.textMuted
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = majorityHeading,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (recentPct > 50) palette.accentAmber else palette.textPrimary
                    )
                    if (stats.recentBallotTotal > 0) {
                        Text(
                            text = "${stats.recentBallotDone}/${stats.recentBallotTotal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                MajorityBallotBar(fraction = recentFraction)
                if (stats.recentBallotTotal > 0) {
                    Text(
                        text = "Last 14 days · No need for 100% — winning >50% shifts identity.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProgressInlineStat("This week", "${stats.weekVotes}", Modifier.weight(1f))
                ProgressInlineStat("Current", "${stats.current}d", Modifier.weight(1f))
                ProgressInlineStat("Best", "${stats.best}d", Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun MajorityBallotBar(fraction: Float, modifier: Modifier = Modifier) {
    val palette = PebbleTheme.palette
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "majority ballot bar"
    )
    val fillBrush = remember(palette) {
        Brush.horizontalGradient(listOf(palette.accentOrange, palette.accentAmber))
    }
    val trackColor = Color.White.copy(alpha = 0.11f)
    val markerColor = palette.pureWhite.copy(alpha = 0.72f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val barH = 7.dp.toPx()
        val topY = (size.height - barH) / 2f
        val radius = CornerRadius(barH / 2f, barH / 2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, topY),
            size = Size(size.width, barH),
            cornerRadius = radius
        )
        if (animated > 0f) {
            drawRoundRect(
                brush = fillBrush,
                topLeft = Offset(0f, topY),
                size = Size((size.width * animated).coerceAtLeast(barH), barH),
                cornerRadius = radius
            )
        }
        val midX = size.width / 2f
        drawLine(
            color = markerColor,
            start = Offset(midX, 0f),
            end = Offset(midX, size.height),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun ProgressInlineStat(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = PebbleTheme.palette
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.pureWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted
        )
    }
}

@Composable
internal fun IdentityBallotCard(
    identities: List<IdentityVoteSummary>,
    unlinkedCount: Int,
    totalVotes: Int,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val barBrush = remember(palette) {
        Brush.horizontalGradient(listOf(palette.accentOrange, palette.accentAmber))
    }

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Who you're becoming",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Every completed habit casts a vote",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                val votedTodayCount = remember(identities) { identities.sumOf { it.todayVotes } }
                if (votedTodayCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            text = "+$votedTodayCount today",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (identities.isEmpty()) {
                Text(
                    text = if (totalVotes > 0) {
                        "Who are your ${pluralVotes(totalVotes)} for? Open any habit and fill in “who I want to become” to watch each identity grow here."
                    } else {
                        "Add “who I want to become” to any habit and watch every rep stack up as proof."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 19.sp,
                    color = palette.textSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    identities.forEachIndexed { index, item ->
                        val ratio = (item.totalVotes.toFloat() / item.nextMilestone.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val animatedRatio by animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = tween(460, easing = FastOutSlowInEasing),
                            label = "identity vote bar ${item.key}"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassHabitIconCircle(
                                    iconValue = item.emoji,
                                    size = 34.dp,
                                    iconSize = 16.dp
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Becoming ${item.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = buildString {
                                        append(pluralVotes(item.totalVotes))
                                        if (item.scheduledTotal > 0) append(" · ${item.majorityPercent}%")
                                        if (item.habitCount > 1) append(" · ${item.habitCount} habits")
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.scheduledTotal > 0 && item.majorityPercent > 50) {
                                            palette.textSecondary
                                        } else {
                                            palette.textMuted
                                        }
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (item.todayVotes > 0) {
                                        Text(
                                            text = "+${item.todayVotes} today",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentAmber
                                        )
                                    }
                                    Text(
                                        text = "${item.totalVotes}/${item.nextMilestone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.09f))
                            ) {
                                if (animatedRatio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedRatio.coerceAtLeast(0.03f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(barBrush)
                                    )
                                }
                            }
                        }
                        if (index < identities.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        }
                    }
                }
                if (unlinkedCount > 0) {
                    val word = if (unlinkedCount == 1) "habit doesn't" else "habits don't"
                    Text(
                        text = "$unlinkedCount more $word have an identity label yet.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}

@Composable
internal fun SelfBeliefInsightsRow(
    stats: Stats,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val comebackCount = stats.comebackHabitIds.size
    val bounceLabel = if (comebackCount > 0) "Bounce back" else "Never miss twice"
    val bounceValue = when {
        comebackCount > 0 -> "$comebackCount ready"
        stats.resolvedMisses > 0 -> "${stats.bounceBacks * 100 / stats.resolvedMisses}%"
        stats.completed > 0 -> "100%"
        else -> "Ready"
    }
    val bounceSub = when {
        comebackCount > 0 -> "Missed once — 1 rep today keeps it alive"
        stats.resolvedMisses > 0 -> "Recovered ${stats.bounceBacks}/${stats.resolvedMisses} slips next time"
        stats.completed > 0 -> "No missed scheduled days yet"
        else -> "Slip once? Just return the next day"
    }
    val daysWord = if (stats.majorityDays == 1) "winning day" else "winning days"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LiquidGlassCard(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(22.dp),
            smoked = true,
            borderBrush = if (comebackCount > 0) palette.accentRimBorder else palette.glassSubtleBorder
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SectionLabel(
                    text = bounceLabel,
                    color = if (comebackCount > 0) palette.accentAmber else palette.textSecondary
                )
                Text(
                    text = bounceValue,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.pureWhite,
                    maxLines = 1
                )
                Text(
                    text = bounceSub,
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 15.sp,
                    color = palette.textMuted
                )
            }
        }

        LiquidGlassCard(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = RoundedCornerShape(22.dp),
            smoked = true,
            borderBrush = palette.glassSubtleBorder
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SectionLabel(text = "Days shown up", color = palette.textSecondary)
                Text(
                    text = "${stats.activeDays}d",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.pureWhite,
                    maxLines = 1
                )
                Text(
                    text = "${stats.majorityDays} $daysWord (≥50%)",
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 15.sp,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
internal fun BeliefReflectionStrip(
    stats: Stats,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val (eyebrow, message) = remember(
        stats.comebackHabitIds.size,
        stats.todayCompleted,
        stats.todayTotal,
        stats.weekVotes,
        stats.prevWeekVotes,
        stats.recentBallotDone,
        stats.recentBallotTotal,
        stats.bounceBacks,
        stats.resolvedMisses,
        stats.activeDays,
        stats.completed
    ) { buildBeliefTakeaway(stats) }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        smoked = true,
        borderBrush = palette.glassSubtleBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(palette.accentAmber)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = palette.accentAmber
                )
                Text(
                    text = message,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = palette.textPrimary
                )
            }
        }
    }
}

internal fun formatHourShort(hour: Int): String {
    val h = ((hour % 24) + 24) % 24
    return when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }
}

internal fun formatMinuteOfDay(totalMinutes: Int): String {
    val clamped = ((totalMinutes % 1440) + 1440) % 1440
    val hour24 = clamped / 60
    val min = clamped % 60
    val suffix = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "%d:%02d %s".format(hour12, min, suffix)
}

@Composable
internal fun ConsistencyTrendCard(
    values: List<Float>,
    monthly: Boolean,
    today: LocalDate,
    onToggleMonthly: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val labels = remember(monthly, today) {
        if (monthly) {
            (5 downTo 0).map { today.minusDays((it * 5).toLong()).format(trendBlockDateFormatter) }
        } else {
            (6 downTo 0).map { today.minusDays(it.toLong()).format(trendShortDayFormatter).take(1) }
        }
    }
    val avgPct = remember(values) {
        if (values.isEmpty()) 0 else (values.average() * 100.0).roundToInt()
    }

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Consistency trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "$avgPct% avg · ${if (monthly) "last 30 days" else "last 7 days"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrendTogglePill("7d", selected = !monthly, onClick = { onToggleMonthly(false) })
                    TrendTogglePill("30d", selected = monthly, onClick = { onToggleMonthly(true) })
                }
            }

            SmoothAreaTrendChart(values = values)

            Row(Modifier.fillMaxWidth()) {
                values.forEachIndexed { idx, value ->
                    val isLast = idx == values.lastIndex
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(value * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                            color = if (isLast) palette.accentAmber else palette.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = labels.getOrElse(idx) { "" },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (isLast) palette.textPrimary else palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrendTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val bg by animateColorAsState(
        targetValue = if (selected) palette.pureWhite else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(160),
        label = "trend toggle bg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) palette.obsidian else palette.textSecondary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
internal fun SmoothAreaTrendChart(values: List<Float>) {
    val palette = PebbleTheme.palette
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "area chart progress"
    )

    val lineColor = palette.accentOrange
    val dotOuter = palette.pureWhite
    val fillBrush = remember(palette) {
        Brush.verticalGradient(
            listOf(
                palette.accentOrange.copy(alpha = 0.34f),
                palette.accentOrange.copy(alpha = 0.02f)
            )
        )
    }
    val guideColor = Color.White.copy(alpha = 0.09f)
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val guideStroke = 1.dp.toPx()

        // Subtle horizontal 100%, 50%, 0% guide lines
        for (frac in guideFractions) {
            val y = topPad + usableHeight * frac
            drawLine(
                color = guideColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = guideStroke
            )
        }

        val count = values.size
        if (count == 0) return@Canvas

        val slot = size.width / count
        val currentProgress = progress
        fun pointX(i: Int) = i * slot + slot / 2f
        fun pointY(i: Int) = topPad + usableHeight * (1f - values[i].coerceIn(0f, 1f) * currentProgress)

        if (count >= 2) {
            linePath.reset()
            val firstX = pointX(0)
            val firstY = pointY(0)
            linePath.moveTo(firstX, firstY)
            var prevX = firstX
            var prevY = firstY
            for (i in 1 until count) {
                val curX = pointX(i)
                val curY = pointY(i)
                val midX = (prevX + curX) / 2f
                linePath.cubicTo(midX, prevY, midX, curY, curX, curY)
                prevX = curX
                prevY = curY
            }
            fillPath.reset()
            fillPath.addPath(linePath)
            fillPath.lineTo(prevX, topPad + usableHeight)
            fillPath.lineTo(firstX, topPad + usableHeight)
            fillPath.close()
            drawPath(path = fillPath, brush = fillBrush)
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        val latestOuterRadius = 4.5.dp.toPx()
        val regularRadius = 3.2.dp.toPx()
        val latestInnerRadius = 2.2.dp.toPx()
        for (idx in 0 until count) {
            val pt = Offset(pointX(idx), pointY(idx))
            val isLatest = idx == count - 1
            drawCircle(
                color = if (isLatest) dotOuter else lineColor,
                radius = if (isLatest) latestOuterRadius else regularRadius,
                center = pt
            )
            if (isLatest) {
                drawCircle(
                    color = lineColor,
                    radius = latestInnerRadius,
                    center = pt
                )
            }
        }
    }
}

@Composable
internal fun CompletionTimeCard(
    hourlyCompletions: List<Int>,
    timeOfDayCounts: List<Int>,
    peakHour: Int?,
    avgCompletionMinute: Int?,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val totalTimed = remember(timeOfDayCounts) { timeOfDayCounts.sum() }
    val maxHourCount = remember(hourlyCompletions) { (hourlyCompletions.maxOrNull() ?: 0).coerceAtLeast(1) }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val animScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "hourly graph scale"
    )

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Completion time",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when {
                            avgCompletionMinute != null && peakHour != null ->
                                "Avg ${formatMinuteOfDay(avgCompletionMinute)} · best window to stack habits"
                            avgCompletionMinute != null ->
                                "Avg ${formatMinuteOfDay(avgCompletionMinute)}"
                            else -> "When you cast votes"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                if (peakHour != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            text = "Peak · ${formatHourShort(peakHour)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (totalTimed == 0) {
                // Clean minimal 24h empty state
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Canvas(Modifier.fillMaxWidth().height(54.dp)) {
                        val barCount = 24
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                        for (h in 0 until barCount) {
                            val x = h * (barW + gap)
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.09f),
                                topLeft = Offset(x, size.height - 8.dp.toPx()),
                                size = Size(barW, 8.dp.toPx()),
                                cornerRadius = CornerRadius(4f)
                            )
                        }
                    }
                    Text(
                        text = "Complete a habit to start mapping your peak hours.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            } else {
                // 24-hour distribution bar chart
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val activeBrush = remember(palette) {
                        Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
                    }
                    Canvas(Modifier.fillMaxWidth().height(88.dp)) {
                        val barCount = 24
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                        val baselineY = size.height

                        for (h in 0 until barCount) {
                            val count = hourlyCompletions.getOrElse(h) { 0 }
                            val x = h * (barW + gap)
                            // Track
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.07f),
                                topLeft = Offset(x, 0f),
                                size = Size(barW, baselineY),
                                cornerRadius = CornerRadius(5f)
                            )
                            if (count > 0) {
                                val frac = (count.toFloat() / maxHourCount).coerceIn(0.14f, 1f) * animScale
                                val barH = (baselineY * frac).coerceAtLeast(4.dp.toPx())
                                val isPeak = h == peakHour
                                if (isPeak) {
                                    drawRoundRect(
                                        color = palette.pureWhite,
                                        topLeft = Offset(x, baselineY - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(5f)
                                    )
                                } else {
                                    drawRoundRect(
                                        brush = activeBrush,
                                        topLeft = Offset(x, baselineY - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(5f)
                                    )
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        hourlyTicks.forEach { tick ->
                            Text(
                                text = tick,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // 4-window time-of-day breakdown
                val windowBarBrush = remember(palette) {
                    Brush.horizontalGradient(listOf(palette.accentOrange, palette.accentAmber))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    timeOfDayWindows.forEachIndexed { idx, (windowName, hoursHint) ->
                        val count = timeOfDayCounts.getOrElse(idx) { 0 }
                        val pct = if (totalTimed == 0) 0 else (count * 100f / totalTimed).roundToInt()
                        val ratio = if (totalTimed == 0) 0f else count.toFloat() / totalTimed
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = windowName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (count > 0) palette.textPrimary else palette.textMuted,
                                modifier = Modifier.width(72.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.09f))
                            ) {
                                if (ratio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((ratio * animScale).coerceIn(0.04f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(windowBarBrush)
                                    )
                                }
                            }
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (pct > 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (pct > 0) palette.textPrimary else palette.textMuted,
                                modifier = Modifier.width(34.dp)
                            )
                            Text(
                                text = hoursHint,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = palette.textMuted,
                                modifier = Modifier.width(44.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeekdayRhythmCard(
    weekdayRates: List<Float>,
    bestWeekday: Int?,
    lowestWeekday: Int? = null,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val animScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(460, easing = FastOutSlowInEasing),
        label = "weekday rhythm scale"
    )

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(24.dp), smoked = true) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Weekly rhythm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (lowestWeekday != null) {
                            "Plan an easier 2-min version on ${weekdayFullNames.getOrElse(lowestWeekday) { "" }}"
                        } else {
                            "Completion rate by day"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                if (bestWeekday != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            text = "Best · ${weekdayFullNames.getOrElse(bestWeekday) { "" }}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            val bestBarBrush = remember(palette) {
                Brush.verticalGradient(listOf(palette.pureWhite, palette.accentAmber))
            }
            val regularBarBrush = remember(palette) {
                Brush.verticalGradient(listOf(palette.accentAmber, palette.accentOrange))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                (0..6).forEach { idx ->
                    val rate = weekdayRates.getOrElse(idx) { 0f }.coerceIn(0f, 1f)
                    val isBest = idx == bestWeekday && rate > 0f
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "${(rate * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Normal,
                            color = if (isBest) palette.accentAmber else palette.textMuted,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (rate > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight((rate * animScale).coerceIn(0.10f, 1f))
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isBest) bestBarBrush else regularBarBrush)
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = weekdayShortLabels[idx],
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Medium,
                            color = if (isBest) palette.pureWhite else palette.textMuted
                        )
                    }
                }
            }
        }
    }
}
