package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.habitflow.HabitApp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitflow.data.Habit
import com.example.habitflow.data.MAX_TASK_DAILY_TARGET
import com.example.habitflow.data.Task
import com.example.habitflow.data.defaultTimesForDailyTarget
import com.example.habitflow.data.encodeDailyTimesMinutes
import com.example.habitflow.data.formatRecurringSummary
import com.example.habitflow.data.formatScheduleMinutes
import com.example.habitflow.data.isRecurring
import com.example.habitflow.data.slotTimesMinutes
import com.example.habitflow.reminders.CHANNEL_HABITS
import com.example.habitflow.reminders.CHANNEL_TASKS
import com.example.habitflow.reminders.nextExactMinuteMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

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
    fontSize: TextUnit = 21.sp,
    lineHeight: TextUnit = 31.sp,
    onStepClick: (Int) -> Unit
) {
    val palette = PebbleTheme.palette
    val activeTextColor = palette.pureWhite
    val filledMutedColor = palette.pureWhite.copy(alpha = 0.88f)
    val activePlaceholderColor = palette.pureWhite.copy(alpha = 0.72f)
    val inactivePlaceholderColor = palette.pureWhite.copy(alpha = 0.45f)

    val (annotated, ranges) = remember(
        segments,
        activeStep,
        activeTextColor,
        filledMutedColor,
        activePlaceholderColor,
        inactivePlaceholderColor
    ) {
        val list = mutableListOf<SegmentRange>()
        val text = buildAnnotatedString {
            segments.forEach { seg ->
                withStyle(SpanStyle(color = activeTextColor)) { append(seg.prefix) }
                val display = seg.value.trim().ifEmpty { seg.placeholder }
                val start = length
                val color = when {
                    seg.value.isNotBlank() && seg.stepIndex == activeStep -> activeTextColor
                    seg.value.isNotBlank() -> filledMutedColor
                    seg.stepIndex == activeStep -> activePlaceholderColor
                    else -> inactivePlaceholderColor
                }
                val weight = if (seg.value.isNotBlank() || seg.stepIndex == activeStep) FontWeight.Bold else FontWeight.Normal
                withStyle(SpanStyle(color = color, fontWeight = weight)) { append(display) }
                val end = length - 1
                if (end >= start) list.add(SegmentRange(start..end, seg.stepIndex, seg.accent))
            }
        }
        text to list.toList()
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val currentOnStepClick by rememberUpdatedState(onStepClick)
    val currentActiveStep by rememberUpdatedState(activeStep)

    Text(
        text = annotated,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = fontSize,
            lineHeight = lineHeight,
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
                val activeStroke = 2.4.dp.toPx()
                val inactiveStroke = 1.5.dp.toPx()
                val yOffset = 1.dp.toPx()
                val padH = 4.dp.toPx()
                val padTop = 3.dp.toPx()
                val padBottom = 1.5.dp.toPx()
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                ranges.forEach { segRange ->
                    val isActive = segRange.stepIndex == activeStep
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
                            val lineTop = layout.getLineTop(line)
                            val lineBottom = layout.getLineBottom(line)
                            val y = lineBottom - yOffset
                            if (endX > startX) {
                                if (isActive) {
                                    val boxLeft = (startX - padH).coerceAtLeast(0f)
                                    val boxWidth = (endX + padH - boxLeft).coerceAtMost(size.width - boxLeft)
                                    val boxHeight = (lineBottom - lineTop - padTop - padBottom).coerceAtLeast(0f)
                                    if (boxWidth > 0f && boxHeight > 0f) {
                                        drawRoundRect(
                                            color = segRange.accent.copy(alpha = 0.13f),
                                            topLeft = Offset(boxLeft, lineTop + padTop),
                                            size = Size(boxWidth, boxHeight),
                                            cornerRadius = corner
                                        )
                                    }
                                }
                                drawLine(
                                    color = if (isActive) segRange.accent else segRange.accent.copy(alpha = 0.42f),
                                    start = Offset(startX, y),
                                    end = Offset(endX, y),
                                    strokeWidth = if (isActive) activeStroke else inactiveStroke,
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
                    val hit = ranges.firstOrNull { pos in it.range }
                        ?: ranges.firstOrNull { pos == it.range.last + 1 || (pos > 0 && (pos - 1) in it.range) }
                    currentOnStepClick(hit?.stepIndex ?: currentActiveStep)
                }
            }
    )
}

private data class CreatorArcOption(
    val icon: String,
    val label: String,
    val tag: String
)

private fun arcCurveOffsetPx(delta: Float, maxCurvePx: Float): Float {
    val cosVal = cos((delta * 0.56f).coerceIn(-1.45f, 1.45f))
    return (cosVal * cosVal) * maxCurvePx
}

private fun wrappedArcDelta(index: Int, scroll: Float, count: Int): Float {
    val n = count.toFloat()
    var d = (index - scroll) % n
    if (d > n / 2f) d -= n
    if (d < -n / 2f) d += n
    return d
}

private fun positiveMod(value: Int, mod: Int): Int {
    val r = value % mod
    return if (r < 0) r + mod else r
}

@Composable
private fun CreatorIdeasDivider(label: String = "Ideas · swipe or tap") {
    val palette = PebbleTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                letterSpacing = 0.9.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.textMuted,
            maxLines = 1
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = Color.White.copy(alpha = 0.14f)
        )
    }
}

/**
 * Compact infinite-looping curved arc selector inspired by React Bits Pro's Arc List:
 * wraps seamlessly so upper and lower slots stay balanced even above an open keyboard,
 * pairing a frosted-glass preview medallion on the left with a parallel fading orbit track.
 */
@Composable
private fun CreatorArcList(
    items: List<CreatorArcOption>,
    selectedLabel: String,
    onSelect: (CreatorArcOption) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val palette = PebbleTheme.palette
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val count = items.size

    val initialIndex = remember(items) {
        items.indexOfFirst { selectedLabel.trim().equals(it.label, ignoreCase = true) }.coerceAtLeast(0)
    }
    val scrollIndex = remember(items) { Animatable(initialIndex.toFloat()) }
    val focusedIndex by remember(items) {
        derivedStateOf { positiveMod(scrollIndex.value.roundToInt(), count) }
    }
    var lastHapticIndex by remember(items) { mutableIntStateOf(initialIndex) }
    LaunchedEffect(focusedIndex) {
        if (focusedIndex != lastHapticIndex) {
            lastHapticIndex = focusedIndex
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val focusedOption = items[focusedIndex]
    val focusedApplied = selectedLabel.trim().equals(focusedOption.label, ignoreCase = true)
    val containerHeightDp = 176.dp
    val spacingPx = with(density) { 35.dp.toPx() }
    val rowHeightDp = 34.dp
    val rowHeightPx = with(density) { rowHeightDp.toPx() }
    val baseLeftPx = with(density) { 7.dp.toPx() }
    val maxCurvePx = with(density) { 18.dp.toPx() }
    val guideGapPx = with(density) { 6.dp.toPx() }
    val defaultHeightPx = with(density) { containerHeightDp.roundToPx() }
    var arcHeightPx by remember { mutableIntStateOf(defaultHeightPx) }

    val previewGlow = remember(palette) {
        Brush.radialGradient(
            listOf(
                palette.accentOrange.copy(alpha = 0.28f),
                palette.accentAmber.copy(alpha = 0.08f),
                Color.Transparent
            )
        )
    }
    val orbitBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.14f),
                Color.Transparent
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeightDp)
            .pointerInput(items, spacingPx) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        scope.launch { scrollIndex.stop() }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val next = scrollIndex.value - dragAmount / spacingPx
                        scope.launch { scrollIndex.snapTo(next) }
                    },
                    onDragEnd = {
                        val velY = velocityTracker.calculateVelocity().y
                        val projected = scrollIndex.value - (velY / spacingPx) * 0.14f
                        val target = projected.roundToInt().toFloat()
                        scope.launch {
                            scrollIndex.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = 0.84f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    },
                    onDragCancel = {
                        val target = scrollIndex.value.roundToInt().toFloat()
                        scope.launch {
                            scrollIndex.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = 0.84f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left frosted-glass preview medallion
        Box(
            modifier = Modifier
                .width(82.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(previewGlow, CircleShape)
            )
            Surface(
                onClick = { onSelect(focusedOption) },
                shape = RoundedCornerShape(23.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (focusedApplied) 1.5.dp else 1.dp,
                    brush = if (focusedApplied) palette.accentRimBorder else palette.glassBorder
                ),
                modifier = Modifier.size(76.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (focusedApplied) palette.obsidian else Color.Transparent)
                        .background(palette.glassStrongFill),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = focusedOption,
                        transitionSpec = {
                            (fadeIn(tween(170)) + scaleIn(tween(170), initialScale = 0.86f))
                                .togetherWith(fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.90f))
                        },
                        label = "arc preview medallion"
                    ) { current ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(5.dp)
                        ) {
                            GlassHabitGlyph(
                                iconValue = current.icon,
                                size = 27.dp,
                                tint = if (focusedApplied) palette.accentAmber else palette.pureWhite
                            )
                            Text(
                                text = current.tag,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (focusedApplied) palette.accentAmber else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (focusedApplied) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(palette.accentAmber),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = palette.obsidian,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }

        // Right curved looping arc of titles with exact parallel guide line
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clipToBounds()
                .onSizeChanged { if (it.height > 0) arcHeightPx = it.height }
                .drawBehind {
                    val midY = size.height / 2f
                    val path = Path()
                    val steps = 28
                    val maxDelta = 2.35f
                    for (s in 0..steps) {
                        val d = -maxDelta + (2f * maxDelta * s / steps)
                        val x = baseLeftPx + arcCurveOffsetPx(d, maxCurvePx) - guideGapPx
                        val y = midY + d * spacingPx
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        brush = orbitBrush,
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
        ) {
            val centerYPx = arcHeightPx / 2f
            val currentScroll = scrollIndex.value
            val maxShiftDp = 28.dp
            items.forEachIndexed { index, option ->
                val delta = wrappedArcDelta(index, currentScroll, count)
                val absDelta = abs(delta)
                if (absDelta <= 2.45f) {
                    val arcX = baseLeftPx + arcCurveOffsetPx(delta, maxCurvePx)
                    val itemY = centerYPx + delta * spacingPx
                    val scale = (1f - absDelta * 0.11f).coerceIn(0.72f, 1f)
                    val alpha = (1f - absDelta * 0.35f).coerceIn(0f, 1f)
                    val isCentered = absDelta < 0.45f
                    val isApplied = selectedLabel.trim().equals(option.label, ignoreCase = true)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeightDp)
                            .offset {
                                IntOffset(
                                    x = arcX.roundToInt(),
                                    y = (itemY - rowHeightPx / 2f).roundToInt()
                                )
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val shortest = wrappedArcDelta(index, scrollIndex.value, count)
                                val target = (scrollIndex.value + shortest).roundToInt().toFloat()
                                scope.launch {
                                    scrollIndex.animateTo(
                                        targetValue = target,
                                        animationSpec = spring(
                                            dampingRatio = 0.84f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                                onSelect(option)
                            }
                            .padding(start = 4.dp, end = maxShiftDp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isCentered || isApplied) 6.5.dp else 4.5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isApplied -> palette.accentAmber
                                        isCentered -> palette.pureWhite
                                        else -> Color.White.copy(alpha = 0.30f)
                                    }
                                )
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (isCentered) 15.5.sp else 14.5.sp,
                                fontWeight = if (isCentered || isApplied) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isApplied) palette.accentAmber else palette.pureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorBottomInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    canProceed: Boolean,
    focusRequester: FocusRequester,
    isFinalTextStep: Boolean = false,
    onNext: () -> Unit
) {
    val palette = PebbleTheme.palette
    val keyboard = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = {
                    focusRequester.requestFocus()
                    keyboard?.show()
                },
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = if (isFocused) 0.13f else 0.08f),
                border = BorderStroke(
                    width = if (isFocused) 1.4.dp else 1.dp,
                    color = if (isFocused) palette.accentOrange else Color.White.copy(alpha = 0.24f)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = if (isFocused) palette.accentAmber else palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textSecondary.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused }
                        )
                    }
                    if (value.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable {
                                    onValueChange("")
                                    focusRequester.requestFocus()
                                    keyboard?.show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear text",
                                tint = palette.pureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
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

private val CreatorGlassTopSheenBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.09f), Color.Transparent)
)

/**
 * Matches the liquid-glass card recipe used on the Habits & To-Do tabs:
 * smoked translucent glass + soft top sheen + subtle frosted rim border.
 */
@Composable
private fun CreatorGlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    val cardShape = RoundedCornerShape(24.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        contentColor = palette.textPrimary,
        border = BorderStroke(
            width = if (highlighted) 1.2.dp else 1.dp,
            brush = if (highlighted) palette.accentRimBorder else palette.glassSubtleBorder
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(palette.glassSmokedFill, cardShape)
                .background(CreatorGlassTopSheenBrush, cardShape),
            content = content
        )
    }
}

@Composable
private fun CreatorGlassPill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    content: @Composable RowScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    val pillShape = RoundedCornerShape(50)
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.obsidian else Color.Transparent,
        animationSpec = tween(160),
        label = "creator glass pill bg"
    )
    Surface(
        onClick = onClick,
        shape = pillShape,
        color = bgColor,
        contentColor = palette.pureWhite,
        border = BorderStroke(
            width = 1.dp,
            brush = if (selected) palette.accentRimBorder else palette.glassSubtleBorder
        ),
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .then(if (selected) Modifier else Modifier.background(palette.glassFill, pillShape))
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

@Composable
private fun CompactGlassActionPill(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    CreatorGlassPill(
        selected = selected,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) palette.pureWhite else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ScheduleIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.glassSubtleBorder),
        modifier = modifier.size(38.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.glassFill, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accentAmber,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ScheduleCardHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    subtitleHighlighted: Boolean,
    subtitleColor: Color? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = PebbleTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScheduleIconBadge(icon = icon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (subtitleHighlighted) FontWeight.Medium else FontWeight.Normal,
                color = subtitleColor ?: if (subtitleHighlighted) palette.accentAmber else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions
        )
    }
}

@Composable
private fun ScheduleInlineFieldCard(
    icon: ImageVector,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4
) {
    val palette = PebbleTheme.palette
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    CreatorGlassCard(highlighted = focused) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { runCatching { focusRequester.requestFocus() } }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScheduleIconBadge(icon = icon)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (focused) palette.accentAmber else palette.textMuted
                    )
                }
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textMuted
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            color = palette.pureWhite
                        ),
                        cursorBrush = SolidColor(palette.accentOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatorPrimaryCta(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val ctaShape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ctaShape,
        color = if (enabled) palette.obsidian else Color.Transparent,
        contentColor = if (enabled) palette.pureWhite else palette.pureWhite.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (enabled) 1.2.dp else 1.dp,
            brush = if (enabled) palette.accentRimBorder else palette.glassSubtleBorder
        ),
        shadowElevation = if (enabled) 6.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (enabled) Modifier.background(CreatorGlassTopSheenBrush, ctaShape)
                    else Modifier.background(palette.glassFill, ctaShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatRepeatSummary(mask: Int): String = when (mask) {
    0 -> "Select at least one day"
    127 -> "Every day"
    31 -> "Mon – Fri"
    96 -> "Weekends"
    else -> {
        val count = Integer.bitCount(mask and 127)
        if (count == 1) "1 day a week" else "$count days a week"
    }
}

private val creatorTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val creatorDateShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
private val creatorDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
private val creatorDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d · h:mm a")
private val creatorDayInitials = listOf("M", "T", "W", "T", "F", "S", "S")
private val habitReminderPresets = listOf(420 to "7 AM", 540 to "9 AM", 1080 to "6 PM", 1260 to "9 PM")

private val habitCreatorHints = listOf(
    CreatorArcOption(glassIconToken("run"), "put on my running shoes", "Movement"),
    CreatorArcOption(glassIconToken("air"), "take a deep breath", "Calm"),
    CreatorArcOption(glassIconToken("yoga"), "meditate for 5 mins", "Mindful"),
    CreatorArcOption(glassIconToken("meal"), "eat one healthy snack", "Nutrition"),
    CreatorArcOption(glassIconToken("book"), "read 1 page", "Reading"),
    CreatorArcOption(glassIconToken("water"), "drink a glass of water", "Hydrate"),
    CreatorArcOption(glassIconToken("edit"), "write 3 sentences", "Journal")
)
private val habitCreatorHintEmojis = habitCreatorHints.map { it.icon }.toSet() +
    setOf(DEFAULT_HABIT_ICON_TOKEN, "🌱", "👟", "🌬️", "🧘", "🥬", "📖", "💧", "📝")

private val cueCreatorHints = listOf(
    CreatorArcOption(glassIconToken("kitchen"), "at 7:00 AM in the kitchen", "Morning"),
    CreatorArcOption(glassIconToken("coffee"), "after morning coffee at my desk", "Coffee"),
    CreatorArcOption(glassIconToken("sunlight"), "at 12:30 PM outside", "Midday"),
    CreatorArcOption(glassIconToken("home"), "after work in the living room", "Evening"),
    CreatorArcOption(glassIconToken("bed"), "at 9:30 PM by my bed", "Night"),
    CreatorArcOption(glassIconToken("wash_hands"), "right after brushing my teeth", "Anchor")
)

private val identityCreatorHints = listOf(
    CreatorArcOption(glassIconToken("run"), "a runner", "Athlete"),
    CreatorArcOption(glassIconToken("spa"), "a calm and mindful person", "Mindful"),
    CreatorArcOption(glassIconToken("book"), "a lifelong reader", "Reader"),
    CreatorArcOption(glassIconToken("essay"), "a consistent writer", "Writer"),
    CreatorArcOption(glassIconToken("heart"), "an active and healthy person", "Healthy"),
    CreatorArcOption(glassIconToken("task_alt"), "someone who keeps promises", "Reliable")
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
    var emoji by remember { mutableStateOf(seed?.emoji ?: DEFAULT_HABIT_ICON_TOKEN) }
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
    val inputFocusRequester = remember { FocusRequester() }
    var submitted by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step >= 3) {
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            delay(120L)
            runCatching { inputFocusRequester.requestFocus() }
            keyboard?.show()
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
                onDrawBehind { drawRect(brush = glowBrush) }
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
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                            step < 3 && existing == null -> "New habit"
                            step < 3 -> "Edit habit"
                            else -> "Schedule & reminders"
                        }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (step < 3 && name.isNotBlank()) {
                        CompactGlassActionPill(label = "Schedule") { step = 3 }
                    }
                    if (step < 3) {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.QuestionMark,
                            contentDescription = "Habit tip",
                            size = 36.dp,
                            iconSize = 16.dp,
                            onClick = { showHelp = true }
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
                            BlankSegment(" so I become ", identity, "who I want to be", palette.accentOrange, 2)
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(top = 2.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UnderlinedSentence(
                                segments = segments,
                                activeStep = step,
                                fontSize = 21.sp,
                                lineHeight = 31.sp,
                                onStepClick = { target ->
                                    if (target == 0 || name.isNotBlank()) {
                                        step = target
                                    }
                                    runCatching { inputFocusRequester.requestFocus() }
                                    keyboard?.show()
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
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        when (currentStep) {
                                            0 -> "Start with a 2-minute version of your habit"
                                            1 -> "When and where will you do it?"
                                            else -> "Who do you want to become?"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = palette.textSecondary
                                    )
                                    CreatorIdeasDivider()
                                    when (currentStep) {
                                        0 -> CreatorArcList(
                                            items = habitCreatorHints,
                                            selectedLabel = name,
                                            onSelect = { hint ->
                                                if (name.trim().equals(hint.label, ignoreCase = true)) {
                                                    name = ""
                                                } else {
                                                    name = hint.label
                                                    if (emoji in habitCreatorHintEmojis) emoji = hint.icon
                                                }
                                            }
                                        )
                                        1 -> CreatorArcList(
                                            items = cueCreatorHints,
                                            selectedLabel = cue,
                                            onSelect = { option ->
                                                cue = if (cue.trim().equals(option.label, ignoreCase = true)) "" else option.label
                                            }
                                        )
                                        else -> CreatorArcList(
                                            items = identityCreatorHints,
                                            selectedLabel = identity,
                                            onSelect = { option ->
                                                identity = if (identity.trim().equals(option.label, ignoreCase = true)) "" else option.label
                                            }
                                        )
                                    }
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
                            placeholder = when (step) {
                                0 -> "Type your own habit…"
                                1 -> "Type when & where…"
                                else -> "Type who you want to become…"
                            },
                            canProceed = step != 0 || name.isNotBlank(),
                            focusRequester = inputFocusRequester,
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
                            .padding(top = 2.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CreatorGlassCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    GlassHabitIconCircle(
                                        iconValue = emoji,
                                        size = 48.dp,
                                        iconSize = 22.dp,
                                        highlighted = pickEmoji,
                                        accentIconTint = pickEmoji,
                                        contentDescription = "Choose habit icon",
                                        onClick = { pickEmoji = !pickEmoji }
                                    )
                                    Text(
                                        text = if (pickEmoji) "Close" else "Icon",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.accentAmber
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { step = 0 }
                                        .padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val summary = buildString {
                                        append("I will ")
                                        append(name.trim())
                                        if (cue.isNotBlank()) append(", ${cue.trim()}")
                                        if (identity.isNotBlank()) append(" so I become ${identity.trim()}")
                                    }
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Tap to edit sentence",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = pickEmoji,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            GlassHabitIconPicker(
                                selectedValue = emoji,
                                onSelect = {
                                    emoji = it
                                    pickEmoji = false
                                }
                            )
                        }

                        CreatorGlassCard {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Repeat,
                                    title = "Repeat",
                                    subtitle = formatRepeatSummary(mask),
                                    subtitleHighlighted = mask != 0,
                                    subtitleColor = if (mask == 0) Color(0xFFFFB2B8) else null
                                ) {
                                    CompactGlassActionPill(label = "Daily", selected = mask == 127) { mask = 127 }
                                    CompactGlassActionPill(label = "Weekdays", selected = mask == 31) { mask = 31 }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    creatorDayInitials.forEachIndexed { i, day ->
                                        val selected = mask and (1 shl i) != 0
                                        CreatorGlassPill(
                                            selected = selected,
                                            onClick = { mask = mask xor (1 shl i) },
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Text(
                                                text = day,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) palette.pureWhite else palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        CreatorGlassCard {
                            val todayDate = LocalDate.now()
                            val tomorrowDate = todayDate.plusDays(1)
                            val customStart = startDate != todayDate && startDate != tomorrowDate
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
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
                                    CreatorGlassPill(
                                        selected = startDate == todayDate,
                                        onClick = { startDate = todayDate },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1f).height(38.dp)
                                    ) {
                                        Text(
                                            text = "Today",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (startDate == todayDate) FontWeight.Bold else FontWeight.Medium,
                                            color = if (startDate == todayDate) palette.pureWhite else palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    CreatorGlassPill(
                                        selected = startDate == tomorrowDate,
                                        onClick = { startDate = tomorrowDate },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1f).height(38.dp)
                                    ) {
                                        Text(
                                            text = "Tomorrow",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (startDate == tomorrowDate) FontWeight.Bold else FontWeight.Medium,
                                            color = if (startDate == tomorrowDate) palette.pureWhite else palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    CreatorGlassPill(
                                        selected = customStart,
                                        onClick = { pickDate = true },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1f).height(38.dp)
                                    ) {
                                        Text(
                                            text = if (customStart) startDate.format(creatorDateShortFormatter) else "Pick date",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (customStart) FontWeight.Bold else FontWeight.Medium,
                                            color = if (customStart) palette.pureWhite else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        CreatorGlassCard {
                            val isCustomTime = minutes != null && habitReminderPresets.none { it.first == minutes }
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Notifications,
                                    title = "Reminder",
                                    subtitle = minutes?.coerceIn(0, 1439)?.let { LocalTime.of(it / 60, it % 60).format(creatorTimeFormatter) } ?: "Off",
                                    subtitleHighlighted = minutes != null
                                ) {
                                    CompactGlassActionPill(
                                        label = if (isCustomTime) "Custom" else "Pick time",
                                        selected = isCustomTime
                                    ) {
                                        pickTime = true
                                    }
                                    if (minutes != null) {
                                        CompactGlassActionPill(label = "Clear") { minutes = null }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    habitReminderPresets.forEach { (mins, label) ->
                                        val selected = minutes == mins
                                        CreatorGlassPill(
                                            selected = selected,
                                            onClick = { minutes = if (selected) null else mins },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.weight(1f).height(38.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) palette.pureWhite else palette.textSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                ReminderReliabilityHint(visible = minutes != null, channelId = CHANNEL_HABITS)
                            }
                        }

                        ScheduleInlineFieldCard(
                            icon = Icons.AutoMirrored.Filled.Article,
                            value = note,
                            onValueChange = { note = it },
                            placeholder = "Extra note (optional)",
                            singleLine = false,
                            maxLines = 4
                        )

                        Spacer(Modifier.height(2.dp))
                        CreatorPrimaryCta(
                            label = if (existing == null) "Create habit" else "Save changes",
                            enabled = name.isNotBlank() && mask != 0 && !submitted,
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
                            }
                        )

                        if (existing != null) {
                            TextButton(onClick = { onDelete(existing) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text("Delete habit", color = Color(0xFFFFB2B8), fontWeight = FontWeight.SemiBold)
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
    CreatorArcOption(glassIconToken("email"), "reply to important emails", "Inbox"),
    CreatorArcOption(glassIconToken("chart"), "review weekly goals", "Planning"),
    CreatorArcOption(glassIconToken("clean"), "clean workspace for 10 mins", "Reset"),
    CreatorArcOption(glassIconToken("checklist"), "plan tomorrow's top 3", "Focus"),
    CreatorArcOption(glassIconToken("bills"), "pay monthly bills", "Finance"),
    CreatorArcOption(glassIconToken("groceries"), "pick up groceries", "Errands")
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
    var repeatEnabled by remember { mutableStateOf(existing?.isRecurring == true) }
    var repeatStart by remember {
        mutableStateOf(
            existing?.repeatStartEpochDay?.let(LocalDate::ofEpochDay)
                ?: initialDate
                ?: LocalDate.now()
        )
    }
    var repeatEnd by remember {
        mutableStateOf(
            existing?.repeatEndEpochDay?.let(LocalDate::ofEpochDay)
                ?: (existing?.repeatStartEpochDay?.let(LocalDate::ofEpochDay) ?: initialDate ?: LocalDate.now()).plusDays(6)
        )
    }
    var repeatDaysMask by remember { mutableIntStateOf(existing?.repeatDaysMask?.takeIf { it in 1..127 } ?: 127) }
    var dailyTarget by remember { mutableIntStateOf(existing?.dailyTarget?.coerceIn(1, MAX_TASK_DAILY_TARGET) ?: 1) }
    var useSpecificTimes by remember {
        mutableStateOf(
            if (existing?.isRecurring == true) existing.slotTimesMinutes().isNotEmpty() else true
        )
    }
    var dailyTimes by remember {
        mutableStateOf(
            existing?.takeIf { it.isRecurring }?.slotTimesMinutes()?.takeIf { it.isNotEmpty() }
                ?: defaultTimesForDailyTarget(existing?.dailyTarget ?: 1)
        )
    }
    var repeatRemindOffset by remember {
        mutableStateOf<Int?>(
            if (existing?.isRecurring == true) existing.repeatRemindOffsetMinutes else 0
        )
    }
    var pickDueDate by remember { mutableStateOf(false) }
    var pickDueTime by remember { mutableStateOf(false) }
    var pickRemDate by remember { mutableStateOf(false) }
    var pickRemTime by remember { mutableStateOf(false) }
    var pickRepeatStart by remember { mutableStateOf(false) }
    var pickRepeatEnd by remember { mutableStateOf(false) }
    var editingSlotIndex by remember { mutableStateOf<Int?>(null) }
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

    fun formatFriendly(v: Long?): String? = v?.let { millis ->
        val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val todayDate = LocalDate.now()
        val timeText = zdt.toLocalTime().format(creatorTimeFormatter)
        when (zdt.toLocalDate()) {
            todayDate -> "Today · $timeText"
            todayDate.plusDays(1) -> "Tomorrow · $timeText"
            else -> zdt.format(creatorDateTimeFormatter)
        }
    }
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

    val isUnchangedPastReminder = !repeatEnabled && existing != null && reminder != null && reminder == existing.reminderAt && reminder!! <= now
    val hasInvalidPastReminder = !repeatEnabled && reminder != null && reminder!! <= now && !isUnchangedPastReminder

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val inputFocusRequester = remember { FocusRequester() }
    var submitted by remember { mutableStateOf(false) }

    fun submitTask() {
        val current = System.currentTimeMillis()
        if (title.isBlank()) return
        if (repeatEnabled) {
            if (!submitted) {
                submitted = true
                focusManager.clearFocus()
                keyboard?.hide()
                val safeEnd = if (repeatEnd.isBefore(repeatStart)) repeatStart else repeatEnd
                val safeMask = repeatDaysMask.takeIf { it in 1..127 } ?: 127
                val safeTarget = dailyTarget.coerceIn(1, MAX_TASK_DAILY_TARGET)
                val normalizedTimes = if (useSpecificTimes) {
                    val base = if (dailyTimes.size == safeTarget) dailyTimes else defaultTimesForDailyTarget(safeTarget)
                    encodeDailyTimesMinutes(base)
                } else {
                    ""
                }
                val effectiveRepeatReminder = if (useSpecificTimes) repeatRemindOffset else null
                val baseTask = existing ?: Task(title = "", createdEpochDay = repeatStart.toEpochDay())
                onSave(
                    baseTask.copy(
                        title = title.capitalizeFirst(),
                        completed = false,
                        dueAt = null,
                        reminderAt = null,
                        createdEpochDay = repeatStart.toEpochDay(),
                        repeatStartEpochDay = repeatStart.toEpochDay(),
                        repeatEndEpochDay = safeEnd.toEpochDay(),
                        repeatDaysMask = safeMask,
                        dailyTarget = safeTarget,
                        dailyTimesMinutes = normalizedTimes,
                        repeatRemindOffsetMinutes = effectiveRepeatReminder
                    )
                )
            }
            return
        }
        val unchangedPast = existing != null && reminder != null && reminder == existing.reminderAt && reminder!! <= current
        val effectiveReminder = if (unchangedPast) null else reminder
        if (effectiveReminder != null && effectiveReminder <= current) {
            now = current
            step = 1
            return
        }
        if (!submitted) {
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
                    createdEpochDay = safeCreatedDay,
                    repeatStartEpochDay = null,
                    repeatEndEpochDay = null,
                    repeatDaysMask = 127,
                    dailyTarget = 1,
                    dailyTimesMinutes = "",
                    repeatRemindOffsetMinutes = null
                )
            )
        }
    }

    LaunchedEffect(step) {
        if (step > 0) {
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            delay(120L)
            runCatching { inputFocusRequester.requestFocus() }
            keyboard?.show()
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
                onDrawBehind { drawRect(brush = glowBrush) }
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
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                            step == 0 && existing == null -> "New task"
                            step == 0 -> "Edit task"
                            else -> "Schedule & reminders"
                        }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (step == 0 && title.isNotBlank()) {
                        CompactGlassActionPill(label = "Schedule") { step = 1 }
                    }
                    if (step == 0) {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.QuestionMark,
                            contentDescription = "Task tip",
                            size = 36.dp,
                            iconSize = 16.dp,
                            onClick = { showHelp = true }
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
                            BlankSegment("I need to ", title, "do something…", palette.accentAmber, 0)
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(top = 2.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UnderlinedSentence(
                                segments = segments,
                                activeStep = 0,
                                fontSize = 24.sp,
                                lineHeight = 34.sp,
                                onStepClick = {
                                    runCatching { inputFocusRequester.requestFocus() }
                                    keyboard?.show()
                                }
                            )
                            Text(
                                "What's one clear next action to get done?",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.textSecondary
                            )
                            CreatorIdeasDivider()
                            CreatorArcList(
                                items = taskCreatorHints,
                                selectedLabel = title,
                                onSelect = { hint ->
                                    title = if (title.trim().equals(hint.label, ignoreCase = true)) "" else hint.label
                                }
                            )
                        }

                        CreatorBottomInputBar(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = "Type your task…",
                            canProceed = title.isNotBlank(),
                            focusRequester = inputFocusRequester,
                            isFinalTextStep = false,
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
                            .padding(top = 2.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ScheduleInlineFieldCard(
                            icon = Icons.Default.Edit,
                            value = title,
                            onValueChange = { title = it },
                            placeholder = "What needs to get done?",
                            label = "Task",
                            singleLine = true
                        )

                        // Due Date (or Start Date when repeating) — zero clutter for one-off tasks
                        CreatorGlassCard {
                            val dueDate = due?.let { zoned(it).toLocalDate() }
                            val dueTime = due?.let { zoned(it).toLocalTime() }
                            val activeDate = if (repeatEnabled) repeatStart else dueDate
                            val todayDate = LocalDate.now()
                            val tomorrowDate = todayDate.plusDays(1)
                            val nextWeekDate = todayDate.plusDays(7)
                            val isCustomDueDate = activeDate != null &&
                                activeDate != todayDate &&
                                activeDate != tomorrowDate &&
                                activeDate != nextWeekDate
                            val presetHours = listOf(9 to "9 AM", 13 to "1 PM", 18 to "6 PM")
                            val isPresetDueTime = dueTime != null && dueTime.minute == 0 && presetHours.any { it.first == dueTime.hour }
                            val isCustomDueTime = dueTime != null && !isPresetDueTime

                            fun selectStartOrDueDate(target: LocalDate, defaultHour: Int, ensureFuture: Boolean = false) {
                                if (repeatEnabled) {
                                    val currentSpan = (repeatEnd.toEpochDay() - repeatStart.toEpochDay()).coerceAtLeast(0L)
                                    repeatStart = target
                                    repeatEnd = target.plusDays(currentSpan)
                                } else {
                                    due = withDate(due, target, defaultHour, ensureFutureIfToday = ensureFuture)
                                }
                            }

                            val headerSubtitle = if (repeatEnabled) {
                                when (repeatStart) {
                                    todayDate -> "Starts today"
                                    tomorrowDate -> "Starts tomorrow"
                                    else -> "Starts ${repeatStart.format(creatorDateShortFormatter)}"
                                }
                            } else {
                                formatFriendly(due) ?: "No due date"
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Event,
                                    title = if (repeatEnabled) "Start date" else "Due date",
                                    subtitle = headerSubtitle,
                                    subtitleHighlighted = repeatEnabled || due != null
                                ) {
                                    if (!repeatEnabled && due != null) CompactGlassActionPill("Clear") { due = null }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CreatorGlassPill(
                                        selected = activeDate == todayDate,
                                        onClick = { selectStartOrDueDate(todayDate, 18, ensureFuture = true) },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(0.95f).height(38.dp)
                                    ) {
                                        Text(
                                            text = "Today",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (activeDate == todayDate) FontWeight.Bold else FontWeight.Medium,
                                            color = if (activeDate == todayDate) palette.pureWhite else palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    CreatorGlassPill(
                                        selected = activeDate == tomorrowDate,
                                        onClick = { selectStartOrDueDate(tomorrowDate, 9) },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1.22f).height(38.dp)
                                    ) {
                                        Text(
                                            text = "Tomorrow",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (activeDate == tomorrowDate) FontWeight.Bold else FontWeight.Medium,
                                            color = if (activeDate == tomorrowDate) palette.pureWhite else palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    CreatorGlassPill(
                                        selected = activeDate == nextWeekDate,
                                        onClick = { selectStartOrDueDate(nextWeekDate, 9) },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1.03f).height(38.dp)
                                    ) {
                                        Text(
                                            text = "+1 week",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (activeDate == nextWeekDate) FontWeight.Bold else FontWeight.Medium,
                                            color = if (activeDate == nextWeekDate) palette.pureWhite else palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    CreatorGlassPill(
                                        selected = isCustomDueDate,
                                        onClick = { if (repeatEnabled) pickRepeatStart = true else pickDueDate = true },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(0.85f).height(38.dp)
                                    ) {
                                        Text(
                                            text = if (isCustomDueDate && activeDate != null) activeDate.format(creatorDateShortFormatter) else "Pick",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isCustomDueDate) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCustomDueDate) palette.pureWhite else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = !repeatEnabled && due != null,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            presetHours.forEach { (hour, label) ->
                                                val selected = dueTime?.hour == hour && dueTime.minute == 0
                                                CreatorGlassPill(
                                                    selected = selected,
                                                    onClick = { due = withTime(due, hour, 0) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) palette.pureWhite else palette.textSecondary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            CreatorGlassPill(
                                                selected = isCustomDueTime,
                                                onClick = { pickDueTime = true },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                modifier = Modifier.weight(1.25f).height(38.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Schedule,
                                                    null,
                                                    tint = if (isCustomDueTime) palette.pureWhite else palette.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (isCustomDueTime) dueTime.format(creatorTimeFormatter) else "Time",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isCustomDueTime) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCustomDueTime) palette.pureWhite else palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Progressive-disclosure Multi-day & Multi-times-per-day card (e.g. meds 3x/day for 7 days)
                        CreatorGlassCard(highlighted = repeatEnabled) {
                            val spanDays = (repeatEnd.toEpochDay() - repeatStart.toEpochDay() + 1L).coerceAtLeast(1L).toInt()
                            val durationPresets = listOf(3 to "3d", 5 to "5d", 7 to "7d", 14 to "2w", 21 to "3w", 30 to "30d")
                            val isCustomSpan = durationPresets.none { it.first == spanDays }
                            val activeTimes = if (useSpecificTimes) dailyTimes else emptyList()
                            val summaryText = remember(repeatStart, repeatEnd, repeatDaysMask, dailyTarget, activeTimes) {
                                formatRecurringSummary(repeatStart, repeatEnd, repeatDaysMask, dailyTarget, activeTimes)
                            }
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Repeat,
                                    title = "Multi-day & daily times",
                                    subtitle = if (repeatEnabled) "${dailyTarget}×/day · $spanDays ${if (spanDays == 1) "day" else "days"}" else "One-time task",
                                    subtitleHighlighted = repeatEnabled
                                ) {
                                    Switch(
                                        checked = repeatEnabled,
                                        onCheckedChange = { enabled ->
                                            repeatEnabled = enabled
                                            if (enabled) {
                                                val baseStart = due?.let { zoned(it).toLocalDate() } ?: initialDate ?: LocalDate.now()
                                                repeatStart = baseStart
                                                if (repeatEnd.isBefore(baseStart)) {
                                                    repeatEnd = baseStart.plusDays(6)
                                                }
                                                if (dailyTimes.size != dailyTarget) {
                                                    dailyTimes = defaultTimesForDailyTarget(dailyTarget)
                                                }
                                            }
                                        },
                                        colors = pebbleSwitchColors()
                                    )
                                }

                                AnimatedVisibility(
                                    visible = repeatEnabled,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                        // 1. Course duration presets + custom end date picker
                                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Duration",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary
                                                )
                                                Text(
                                                    text = "Ends ${repeatEnd.format(creatorDateShortFormatter)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.accentAmber
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                durationPresets.forEach { (daysCount, label) ->
                                                    val selected = spanDays == daysCount
                                                    CreatorGlassPill(
                                                        selected = selected,
                                                        onClick = { repeatEnd = repeatStart.plusDays((daysCount - 1).toLong()) },
                                                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                                                        modifier = Modifier.weight(1f).height(34.dp)
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (selected) palette.pureWhite else palette.textSecondary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                                CreatorGlassPill(
                                                    selected = isCustomSpan,
                                                    onClick = { pickRepeatEnd = true },
                                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                                    modifier = Modifier.weight(1.25f).height(34.dp)
                                                ) {
                                                    Text(
                                                        text = if (isCustomSpan) "${spanDays}d" else "End",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isCustomSpan) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isCustomSpan) palette.pureWhite else palette.textSecondary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        // 2. Times per day selector + smart auto-spaced time pills
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Times per day",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary
                                                )
                                                CompactGlassActionPill(
                                                    label = if (useSpecificTimes) "Specific times" else "Anytime",
                                                    selected = useSpecificTimes
                                                ) {
                                                    useSpecificTimes = !useSpecificTimes
                                                    if (useSpecificTimes && dailyTimes.size != dailyTarget) {
                                                        dailyTimes = defaultTimesForDailyTarget(dailyTarget)
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                (1..MAX_TASK_DAILY_TARGET).forEach { count ->
                                                    val selected = dailyTarget == count
                                                    CreatorGlassPill(
                                                        selected = selected,
                                                        onClick = {
                                                            dailyTarget = count
                                                            dailyTimes = defaultTimesForDailyTarget(count)
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                                                        modifier = Modifier.weight(1f).height(36.dp)
                                                    ) {
                                                        Text(
                                                            text = "${count}×",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (selected) palette.pureWhite else palette.textSecondary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                            if (useSpecificTimes) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    dailyTimes.chunked(3).forEachIndexed { rowIdx, rowTimes ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            rowTimes.forEachIndexed { colIdx, mins ->
                                                                val slotIdx = rowIdx * 3 + colIdx
                                                                CreatorGlassPill(
                                                                    selected = true,
                                                                    onClick = { editingSlotIndex = slotIdx },
                                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                                    modifier = Modifier.weight(1f).height(34.dp)
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.Schedule,
                                                                        contentDescription = null,
                                                                        tint = palette.accentAmber,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text(
                                                                        text = formatScheduleMinutes(mins),
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = palette.pureWhite,
                                                                        maxLines = 1
                                                                    )
                                                                }
                                                            }
                                                            repeat(3 - rowTimes.size) {
                                                                Spacer(Modifier.weight(1f))
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = "Tap any time to adjust",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textMuted
                                                    )
                                                }
                                            }
                                        }

                                        // 3. Days of week filter (defaults to Every day)
                                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Days",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary
                                                )
                                                Text(
                                                    text = formatRepeatSummary(repeatDaysMask),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted
                                                )
                                            }
                                            val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                dayLetters.forEachIndexed { idx, letter ->
                                                    val bit = 1 shl idx
                                                    val on = (repeatDaysMask and bit) != 0
                                                    CreatorGlassPill(
                                                        selected = on,
                                                        onClick = {
                                                            val next = repeatDaysMask xor bit
                                                            if (next != 0) repeatDaysMask = next
                                                        },
                                                        contentPadding = PaddingValues(0.dp),
                                                        modifier = Modifier.weight(1f).height(34.dp)
                                                    ) {
                                                        Text(
                                                            text = letter,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (on) palette.pureWhite else palette.textMuted,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // 4. Live human-readable summary safety net
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White.copy(alpha = 0.06f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = summaryText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accentAmber,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Reminder card — adapts cleanly for one-off vs multi-dose recurring tasks
                        CreatorGlassCard {
                            if (repeatEnabled) {
                                val repeatRemOn = useSpecificTimes && repeatRemindOffset != null
                                val offsetLabel = when (repeatRemindOffset) {
                                    null -> "Off"
                                    0 -> "At each scheduled time"
                                    else -> "${repeatRemindOffset}m before each time"
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ScheduleCardHeader(
                                        icon = Icons.Default.Notifications,
                                        title = "Reminders",
                                        subtitle = if (useSpecificTimes) offsetLabel else "Needs specific times",
                                        subtitleHighlighted = repeatRemOn
                                    ) {
                                        Switch(
                                            checked = repeatRemOn,
                                            enabled = useSpecificTimes,
                                            onCheckedChange = { enabled ->
                                                repeatRemindOffset = if (enabled) 0 else null
                                            },
                                            colors = pebbleSwitchColors()
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = repeatRemOn,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        val offsets = listOf(0 to "At time", 5 to "5m early", 15 to "15m early", 30 to "30m early")
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                offsets.forEach { (mins, label) ->
                                                    val selected = repeatRemindOffset == mins
                                                    CreatorGlassPill(
                                                        selected = selected,
                                                        onClick = { repeatRemindOffset = mins },
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                                        modifier = Modifier.weight(1f).height(36.dp)
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (selected) palette.pureWhite else palette.textSecondary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                            ReminderReliabilityHint(visible = true, channelId = CHANNEL_TASKS)
                                        }
                                    }
                                }
                            } else {
                            val reminderEnabled = reminder != null
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ScheduleCardHeader(
                                    icon = Icons.Default.Notifications,
                                    title = "Reminder",
                                    subtitle = formatFriendly(reminder) ?: "Off",
                                    subtitleHighlighted = reminderEnabled
                                ) {
                                    Switch(
                                        checked = reminderEnabled,
                                        onCheckedChange = { enabled ->
                                            val current = System.currentTimeMillis()
                                            now = current
                                            reminder = if (enabled) {
                                                due?.takeIf { it > current } ?: nextExactMinuteMillis(current, 60)
                                            } else {
                                                null
                                            }
                                        },
                                        colors = pebbleSwitchColors()
                                    )
                                }

                                AnimatedVisibility(
                                    visible = reminderEnabled,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    val remPresets = remember(due, now) {
                                        val d = due
                                        val relative = if (d != null) {
                                            listOf(
                                                "At due" to d,
                                                "15m before" to (d - 900_000L),
                                                "1h before" to (d - 3_600_000L)
                                            ).filter { it.second > now }
                                        } else {
                                            emptyList()
                                        }
                                        if (relative.isNotEmpty()) relative
                                        else listOf(
                                            "In 30m" to nextExactMinuteMillis(now, 30),
                                            "In 2h" to nextExactMinuteMillis(now, 120),
                                            "Tmrw 9 AM" to tomorrowAt(9)
                                        )
                                    }
                                    val remZoned = reminder?.let { zoned(it) }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            remPresets.forEach { (label, target) ->
                                                val selected = reminder == target
                                                CreatorGlassPill(
                                                    selected = selected,
                                                    onClick = {
                                                        reminder = target
                                                        now = System.currentTimeMillis()
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) palette.pureWhite else palette.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CreatorGlassPill(
                                                selected = false,
                                                onClick = { pickRemDate = true },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                modifier = Modifier.weight(1f).height(38.dp)
                                            ) {
                                                Icon(Icons.Default.Event, null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = remZoned?.toLocalDate()?.format(creatorDateShortFormatter) ?: "Pick date",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            CreatorGlassPill(
                                                selected = false,
                                                onClick = { pickRemTime = true },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                modifier = Modifier.weight(1f).height(38.dp)
                                            ) {
                                                Icon(Icons.Default.Schedule, null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = remZoned?.toLocalTime()?.format(creatorTimeFormatter) ?: "Pick time",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (hasInvalidPastReminder) {
                                            Text(
                                                "Choose a future reminder time or turn Reminder off.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFFFD6DA)
                                            )
                                        } else if (isUnchangedPastReminder) {
                                            Text(
                                                "This reminder already passed and will be cleared when saved.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textMuted
                                            )
                                        }
                                        ReminderReliabilityHint(
                                            visible = !hasInvalidPastReminder && !isUnchangedPastReminder,
                                            channelId = CHANNEL_TASKS
                                        )
                                    }
                                }
                            }
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        CreatorPrimaryCta(
                            label = if (existing == null) "Add task" else "Save changes",
                            enabled = title.isNotBlank() && !submitted && !hasInvalidPastReminder,
                            onClick = { submitTask() }
                        )

                        if (existing != null && onDelete != null) {
                            TextButton(onClick = { onDelete(existing) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text("Delete task", color = Color(0xFFFFB2B8), fontWeight = FontWeight.SemiBold)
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
    if (pickRepeatStart) {
        PebbleDatePickerDialog(
            initialDate = repeatStart,
            onDismiss = { pickRepeatStart = false },
            onConfirm = { date ->
                val span = (repeatEnd.toEpochDay() - repeatStart.toEpochDay()).coerceAtLeast(0L)
                repeatStart = date
                repeatEnd = date.plusDays(span)
                pickRepeatStart = false
            }
        )
    }
    if (pickRepeatEnd) {
        PebbleDatePickerDialog(
            initialDate = repeatEnd,
            onDismiss = { pickRepeatEnd = false },
            onConfirm = { date ->
                repeatEnd = if (date.isBefore(repeatStart)) repeatStart else date
                pickRepeatEnd = false
            }
        )
    }
    editingSlotIndex?.let { slotIdx ->
        val currentMins = dailyTimes.getOrElse(slotIdx) { 9 * 60 }
        PebbleTimePickerDialog(
            initialHour = currentMins / 60,
            initialMinute = currentMins % 60,
            onDismiss = { editingSlotIndex = null },
            onConfirm = { hour, min ->
                val picked = (hour * 60 + min).coerceIn(0, 1439)
                val updated = dailyTimes.toMutableList()
                if (slotIdx in updated.indices) {
                    updated[slotIdx] = picked
                }
                // Keep unique sorted slots; nudge by 1 minute if user picked an exact duplicate.
                val deduped = mutableListOf<Int>()
                updated.sorted().forEach { m ->
                    var candidate = m
                    while (candidate in deduped && candidate < 1439) candidate++
                    while (candidate in deduped && candidate > 0) candidate--
                    deduped.add(candidate)
                }
                dailyTimes = deduped.sorted()
                editingSlotIndex = null
            }
        )
    }
    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("Clear next action") },
            text = { Text("Write a specific, concrete action. On the next screen you can set a due date, or turn on Multi-day & daily times for courses like taking meds multiple times a day.") },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Got it") } }
        )
    }
}

@Composable
private fun ReminderReliabilityHint(visible: Boolean, channelId: String) {
    if (!visible) return
    val context = LocalContext.current
    val app = context.applicationContext as? HabitApp ?: return
    val palette = PebbleTheme.palette
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var appEnabled by remember { mutableStateOf(app.reminders.notificationsEnabled()) }
    var sysEnabled by remember { mutableStateOf(app.reminders.areSystemNotificationsEnabled()) }
    var channelEnabled by remember(channelId) { mutableStateOf(app.reminders.isChannelEnabled(channelId)) }
    var exactAllowed by remember { mutableStateOf(app.reminders.canScheduleExact()) }

    DisposableEffect(lifecycleOwner, app, channelId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val prevExact = exactAllowed
                val prevReady = sysEnabled && channelEnabled
                appEnabled = app.reminders.notificationsEnabled()
                sysEnabled = app.reminders.areSystemNotificationsEnabled()
                channelEnabled = app.reminders.isChannelEnabled(channelId)
                exactAllowed = app.reminders.canScheduleExact()
                if ((!prevExact && exactAllowed) || (!prevReady && sysEnabled && channelEnabled)) {
                    scope.launch { app.reminders.reschedule() }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val channelLabel = if (channelId == CHANNEL_HABITS) "Habit reminders" else "To-do reminders"
    val issue: Triple<String, String, () -> Unit>? = when {
        !appEnabled -> Triple(
            "Reminders are turned off in Profile settings.",
            "Enable"
        ) {
            app.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("notifications", true)
                .apply()
            appEnabled = true
            scope.launch { app.reminders.reschedule() }
        }
        !sysEnabled -> Triple(
            "Notifications are off in system settings.",
            "Settings"
        ) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }
        }
        !channelEnabled -> Triple(
            "$channelLabel are muted in system settings.",
            "Settings"
        ) {
            val channelIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            runCatching { context.startActivity(channelIntent) }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }
        }
        !exactAllowed && Build.VERSION.SDK_INT >= 31 -> Triple(
            "Exact alarms are off — reminders may arrive late.",
            "Allow"
        ) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        }
        else -> null
    }

    if (issue != null) {
        val (message, actionLabel, onAction) = issue
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.accentAmber.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, palette.accentAmber.copy(alpha = 0.34f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsOff,
                    contentDescription = null,
                    tint = palette.accentAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                CompactGlassActionPill(
                    label = actionLabel,
                    selected = true,
                    onClick = onAction
                )
            }
        }
    }
}
