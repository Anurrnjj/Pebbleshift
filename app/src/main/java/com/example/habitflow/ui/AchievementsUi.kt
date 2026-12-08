package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

data class AchievementCelebration(
    val key: String,
    val title: String,
    val subtitle: String,
    val badgeNumber: String,
    val shape: BadgeShape,
    val isStreak: Boolean,
    val shareText: String
)

internal class SeenAchievementsStore(context: Context) {
    private val prefs = context.getSharedPreferences("achievements_seen", Context.MODE_PRIVATE)

    fun isSeeded(): Boolean = prefs.getBoolean("seeded_v1", false)

    fun getSeenKeys(): Set<String> = prefs.getStringSet("seen_keys", emptySet())?.toSet() ?: emptySet()

    fun markSeen(keys: Set<String>, markSeeded: Boolean = false) {
        val merged = getSeenKeys() + keys
        val editor = prefs.edit().putStringSet("seen_keys", merged)
        if (markSeeded) editor.putBoolean("seeded_v1", true)
        editor.apply()
    }
}

private fun roundedHexagonPath(width: Float, height: Float): Path {
    val cx = width / 2f
    val cy = height / 2f
    val radius = minOf(width, height) * 0.46f
    val vertices = Array(6) { i ->
        val angle = Math.toRadians(-90.0 + i * 60.0)
        Offset(
            x = cx + radius * cos(angle).toFloat(),
            y = cy + radius * sin(angle).toFloat()
        )
    }
    val roundFrac = 0.20f
    fun lerp(a: Offset, b: Offset, t: Float) = Offset(
        a.x + (b.x - a.x) * t,
        a.y + (b.y - a.y) * t
    )

    val path = Path()
    val start = lerp(vertices[5], vertices[0], roundFrac)
    path.moveTo(start.x, start.y)
    for (i in 0 until 6) {
        val prev = vertices[(i + 5) % 6]
        val curr = vertices[i]
        val next = vertices[(i + 1) % 6]
        val pIn = lerp(curr, prev, roundFrac)
        val pOut = lerp(curr, next, roundFrac)
        path.lineTo(pIn.x, pIn.y)
        val c1 = lerp(pIn, curr, 2f / 3f)
        val c2 = lerp(pOut, curr, 2f / 3f)
        path.cubicTo(c1.x, c1.y, c2.x, c2.y, pOut.x, pOut.y)
    }
    path.close()
    return path
}

private fun roundedFlamePath(width: Float, height: Float): Path {
    val sx = width / 48f
    val sy = height / 48f
    fun x(v: Float) = v * sx
    fun y(v: Float) = v * sy

    return Path().apply {
        moveTo(x(27.5f), y(4f))
        cubicTo(x(36.5f), y(12f), x(41f), y(20f), x(41f), y(29f))
        cubicTo(x(41f), y(38f), x(33.5f), y(44f), x(24f), y(44f))
        cubicTo(x(14.5f), y(44f), x(7f), y(38f), x(7f), y(29f))
        cubicTo(x(7f), y(22f), x(11f), y(15.5f), x(15.5f), y(12f))
        cubicTo(x(15.8f), y(16f), x(18.2f), y(18f), x(20.6f), y(17f))
        cubicTo(x(20f), y(12f), x(23.2f), y(7f), x(27.5f), y(4f))
        close()
    }
}

@Composable
internal fun AchievementBadgeGraphic(
    badgeNumber: String,
    shape: BadgeShape,
    unlocked: Boolean,
    isStreak: Boolean,
    size: Dp = 76.dp
) {
    val palette = PebbleTheme.palette
    val fillBrush = remember(palette, unlocked, isStreak) {
        when {
            !unlocked -> Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f))
            )
            isStreak -> Brush.linearGradient(
                listOf(palette.accentOrange, palette.accentRed)
            )
            else -> Brush.linearGradient(
                listOf(Color(0xFFFFD86F), palette.accentOrange)
            )
        }
    }
    val strokeColor = if (unlocked) {
        Color.White.copy(alpha = 0.45f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    val textColor = when {
        !unlocked -> Color.White.copy(alpha = 0.34f)
        isStreak -> palette.pureWhite
        else -> Color(0xFF1F1209)
    }
    val fontSize = when {
        badgeNumber.length >= 3 -> (size.value * 0.26f).sp
        badgeNumber.length == 2 -> (size.value * 0.31f).sp
        else -> (size.value * 0.35f).sp
    }

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val path = when (shape) {
                BadgeShape.HEXAGON -> roundedHexagonPath(this.size.width, this.size.height)
                BadgeShape.FLAME -> roundedFlamePath(this.size.width, this.size.height)
            }
            drawPath(path = path, brush = fillBrush)
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Text(
            text = badgeNumber,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            modifier = if (shape == BadgeShape.FLAME) Modifier.padding(top = size * 0.14f) else Modifier
        )
    }
}

@Composable
internal fun HabitAchievementShowcaseCard(
    group: HabitAchievementGroup,
    modifier: Modifier = Modifier,
    onShare: () -> Unit,
    onViewAll: () -> Unit
) {
    val palette = PebbleTheme.palette
    val identityLine = group.habit.identity.trim()
        .ifEmpty { group.habit.cue.trim() }
        .ifEmpty { "Every repetition counts" }
    val unlockedCount = remember(group.badges) { group.badges.count { it.unlocked } }

    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(30.dp), smoked = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${group.habit.emoji} ${group.habit.name.capitalizeFirst()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = identityLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                LiquidGlassPill(
                    selected = false,
                    onClick = onShare,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Share", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.pureWhite)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.Share, contentDescription = "Share habit achievements", tint = palette.pureWhite, modifier = Modifier.size(15.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${group.totalRepetitions}",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                if (group.currentStreak > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder)
                    ) {
                        Text(
                            text = "⚡ ${group.currentStreak}d streak",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                group.showcaseBadges.forEach { badge ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onViewAll)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AchievementBadgeGraphic(
                            badgeNumber = badge.badgeNumber,
                            shape = badge.shape,
                            unlocked = badge.unlocked,
                            isStreak = badge.isStreak,
                            size = 76.dp
                        )
                        Text(
                            text = badge.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (badge.unlocked) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (badge.unlocked) palette.textPrimary else palette.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BlackActionPill(
                    onClick = onViewAll,
                    modifier = Modifier
                ) {
                    Text("View all", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = "$unlockedCount/${group.badges.size} badges",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
internal fun HabitBadgesDetailSheet(
    group: HabitAchievementGroup,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val repBadges = remember(group.badges) { group.badges.filterNot { it.isStreak } }
    val streakBadges = remember(group.badges) { group.badges.filter { it.isStreak } }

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
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiquidGlassPill(
                        selected = false,
                        onClick = onShare,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Share", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.Share, null, tint = palette.pureWhite, modifier = Modifier.size(16.dp))
                    }
                    LiquidGlassIconCircle(
                        icon = Icons.Default.Close,
                        contentDescription = "Close badges",
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = onDismiss
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${group.habit.emoji} ${group.habit.name.capitalizeFirst()}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${group.totalRepetitions} repetitions · Best streak ${group.bestStreak}d",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.accentAmber
                    )
                }

                SectionLabel("Repetition Badges", color = palette.accentAmber)
                BadgeGridRows(badges = repBadges)

                Spacer(Modifier.height(4.dp))
                SectionLabel("Streak Badges", color = palette.accentAmber)
                BadgeGridRows(badges = streakBadges)

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BadgeGridRows(badges: List<HabitBadge>) {
    val palette = PebbleTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        badges.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { badge ->
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        smoked = false,
                        borderBrush = if (badge.unlocked) palette.accentRimBorder else palette.glassSubtleBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AchievementBadgeGraphic(
                                badgeNumber = badge.badgeNumber,
                                shape = badge.shape,
                                unlocked = badge.unlocked,
                                isStreak = badge.isStreak,
                                size = 64.dp
                            )
                            Text(
                                text = badge.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Medium,
                                color = if (badge.unlocked) palette.textPrimary else palette.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Text(
                                text = if (badge.unlocked) "Unlocked" else "${badge.progress}/${badge.target}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = if (badge.unlocked) palette.accentAmber else palette.textMuted
                            )
                        }
                    }
                }
                repeat(3 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun AchievementUnlockPopupOverlay(
    celebration: AchievementCelebration?,
    onShare: (AchievementCelebration) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    val visibleState = remember { MutableTransitionState(false) }
    var displayed by remember { mutableStateOf<AchievementCelebration?>(null) }

    LaunchedEffect(celebration) {
        if (celebration != null) {
            displayed = celebration
            visibleState.targetState = true
            delay(4800L)
            visibleState.targetState = false
        } else {
            visibleState.targetState = false
        }
    }

    LaunchedEffect(visibleState.currentState, visibleState.targetState, visibleState.isIdle) {
        if (!visibleState.currentState && !visibleState.targetState && visibleState.isIdle && displayed != null) {
            displayed = null
            onDismiss()
        }
    }

    val pulse = rememberInfiniteTransition(label = "achievement badge pulse")
    val badgeScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "achievement badge scale"
    )

    val item = displayed
    if (item != null && (visibleState.currentState || visibleState.targetState || !visibleState.isIdle)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInVertically(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { -it / 2 }
                ) + scaleIn(
                    initialScale = 0.80f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    targetOffsetY = { -it / 2 }
                ) + scaleOut(targetScale = 0.88f) + fadeOut(tween(180))
            ) {
                val cardShape = RoundedCornerShape(28.dp)
                Surface(
                    shape = cardShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, palette.accentRimBorder),
                    shadowElevation = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(palette.modalGradient, cardShape)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = badgeScale
                                    scaleY = badgeScale
                                }
                            ) {
                                AchievementBadgeGraphic(
                                    badgeNumber = item.badgeNumber,
                                    shape = item.shape,
                                    unlocked = true,
                                    isStreak = item.isStreak,
                                    size = 64.dp
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                SectionLabel("Achievement Unlocked", color = palette.accentAmber)
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LiquidGlassIconCircle(
                                icon = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                size = 32.dp,
                                iconSize = 16.dp,
                                onClick = { visibleState.targetState = false }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassPill(
                                selected = false,
                                onClick = { onShare(item) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Share, null, tint = palette.pureWhite, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", style = MaterialTheme.typography.labelMedium, color = palette.pureWhite)
                            }
                            BlackActionPill(
                                onClick = { visibleState.targetState = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Awesome!", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun shareAchievementText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    try {
        context.startActivity(Intent.createChooser(intent, "Share achievement"))
    } catch (_: Exception) {
    }
}
