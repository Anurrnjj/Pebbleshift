package com.example.habitflow.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitflow.data.Task
import com.example.habitflow.data.dayNumberInCourse
import com.example.habitflow.data.effectiveDailyTarget
import com.example.habitflow.data.formatScheduleMinutes
import com.example.habitflow.data.formatScheduleMinutesFull
import com.example.habitflow.data.isRecurring
import com.example.habitflow.data.scheduledDaysCount
import com.example.habitflow.data.slotTimeMillis
import com.example.habitflow.data.slotTimesMinutes
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private val taskSheetDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
private val taskSheetTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private val taskSheetDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a")
private val taskDetailSheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

private fun formatRelativeDue(dueAt: Long, nowMillis: Long): String {
    val diffMs = dueAt - nowMillis
    val dur = Duration.ofMillis(abs(diffMs))
    val days = dur.toDays()
    val hours = dur.toHours() % 24
    val mins = dur.toMinutes() % 60
    val span = when {
        days > 0 -> if (hours > 0) "${days}d ${hours}h" else "${days}d"
        hours > 0 -> if (mins > 0) "${hours}h ${mins}m" else "${hours}h"
        mins > 0 -> "${mins}m"
        else -> "now"
    }
    return when {
        span == "now" -> "Due now"
        diffMs < 0 -> "Overdue by $span"
        else -> "Due in $span"
    }
}

@Composable
internal fun TaskDetailSheet(
    task: Task,
    completed: Boolean,
    today: LocalDate,
    nowMillis: Long,
    occurrenceDate: LocalDate? = null,
    completedSlotsForDay: Set<Int> = emptySet(),
    totalCourseCompletedSlots: Int = 0,
    backHandlerEnabled: Boolean = true,
    onToggleComplete: (Boolean) -> Unit,
    onToggleSlot: ((Int, Boolean) -> Unit)? = null,
    onReschedule: (LocalDate) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val sheetShape = taskDetailSheetShape

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val isRec = task.isRecurring
    val target = task.effectiveDailyTarget
    val occDate = occurrenceDate ?: today
    val occEpoch = occDate.toEpochDay()
    val slotTimes = remember(task.dailyTimesMinutes, target, isRec) { task.slotTimesMinutes() }
    val doneSlotsCount = if (isRec) (0 until target).count { it in completedSlotsForDay } else if (completed) 1 else 0
    val effectiveCompleted = if (isRec) doneSlotsCount >= target else completed
    val totalDays = remember(task) { if (isRec) task.scheduledDaysCount() else 0 }
    val totalCourseSlots = totalDays * target
    val dayNumber = remember(task, occEpoch) { if (isRec) task.dayNumberInCourse(occEpoch) else null }

    val effectiveDate = remember(task, zone, occDate, isRec) { if (isRec) occDate else taskEffectiveDate(task, zone) }
    val overdue = if (isRec) {
        !effectiveCompleted && (0 until target).any { slot ->
            slot !in completedSlotsForDay && (task.slotTimeMillis(occEpoch, slot, zone)?.let { it < nowMillis } == true)
        }
    } else {
        !completed && task.dueAt != null && task.dueAt < nowMillis
    }
    val displayTitle = remember(task.title) { task.title.capitalizeFirst() }

    val statusLabel = when {
        isRec && effectiveCompleted -> "All done · $target/$target"
        isRec && doneSlotsCount > 0 -> "In progress · $doneSlotsCount/$target"
        isRec && overdue -> "Check-in due"
        isRec -> "Scheduled course"
        completed -> "Completed"
        overdue -> "Overdue"
        else -> "Open"
    }
    val statusColor = when {
        effectiveCompleted -> Color(0xFF52D17A)
        overdue -> Color(0xFFFFA6AE)
        else -> palette.accentAmber
    }

    val scheduledText = remember(effectiveDate, today) {
        when (effectiveDate) {
            null -> "Unscheduled"
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> effectiveDate.format(taskSheetDateFormatter)
        }
    }

    val dueText = remember(task.dueAt, zone) {
        task.dueAt?.let { Instant.ofEpochMilli(it).atZone(zone).format(taskSheetDateTimeFormatter) }
    }
    val dueRelative = remember(task.dueAt, nowMillis, completed) {
        if (completed || task.dueAt == null) null else formatRelativeDue(task.dueAt, nowMillis)
    }
    val reminderText = remember(task.reminderAt, zone) {
        task.reminderAt?.let { Instant.ofEpochMilli(it).atZone(zone).format(taskSheetDateTimeFormatter) }
    }
    val reminderStatus = remember(task.reminderAt, nowMillis, completed) {
        val rem = task.reminderAt ?: return@remember null
        when {
            completed -> "Paused (completed)"
            rem > nowMillis -> "Upcoming"
            else -> "Already passed"
        }
    }
    val createdText = remember(task.createdEpochDay, today) {
        if (task.createdEpochDay <= 0L) null
        else {
            val d = LocalDate.ofEpochDay(task.createdEpochDay)
            when (d) {
                today -> "Today"
                today.minusDays(1) -> "Yesterday"
                else -> d.format(taskSheetDateFormatter)
            }
        }
    }
    val completedAtText = remember(completed, task.completedAt, today, zone) {
        if (!completed) null
        else task.completedAt?.takeIf { it > 0L }?.let { millis ->
            val zdt = Instant.ofEpochMilli(millis).atZone(zone)
            if (zdt.toLocalDate() == today) {
                "Today · ${zdt.toLocalTime().format(taskSheetTimeFormatter)}"
            } else {
                zdt.format(taskSheetDateTimeFormatter)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 64.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.modalGradient, sheetShape)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Drag handle
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.28f))
                )

                // Top actions bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        SectionLabel(statusLabel, color = statusColor)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Edit,
                            contentDescription = "Edit task",
                            size = 36.dp,
                            iconSize = 17.dp,
                            onClick = onEdit
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Share,
                            contentDescription = "Share task",
                            size = 36.dp,
                            iconSize = 16.dp,
                            onClick = {
                                val text = buildString {
                                    append(if (completed) "✓ " else "○ ")
                                    append(displayTitle)
                                    dueText?.let { append("\nDue: $it") }
                                }
                                shareAchievementText(context, text)
                            }
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Close,
                            contentDescription = "Close",
                            size = 36.dp,
                            iconSize = 17.dp,
                            onClick = onDismiss
                        )
                    }
                }

                // Hero card with title & primary toggle action
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (effectiveCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (effectiveCompleted) palette.pureWhite.copy(alpha = 0.72f) else palette.textPrimary
                            )
                            if (isRec) {
                                val courseSub = buildString {
                                    if (dayNumber != null && totalDays > 0) append("Day $dayNumber of $totalDays")
                                    else if (totalDays > 0) append("$totalDays-day course")
                                    if (totalCourseSlots > 0) {
                                        val pct = (totalCourseCompletedSlots * 100 / totalCourseSlots).coerceIn(0, 100)
                                        if (isNotEmpty()) append(" · ")
                                        append("$totalCourseCompletedSlots/$totalCourseSlots total ($pct%)")
                                    }
                                }
                                if (courseSub.isNotEmpty()) {
                                    Text(
                                        text = courseSub,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accentAmber
                                    )
                                }
                            } else if (dueRelative != null) {
                                Text(
                                    text = dueRelative,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (overdue) Color(0xFFFFA6AE) else palette.accentAmber
                                )
                            }
                        }

                        if (isRec && totalCourseSlots > 0) {
                            LinearProgressIndicator(
                                progress = { (totalCourseCompletedSlots.toFloat() / totalCourseSlots).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                color = palette.accentOrange,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        if (isRec && onToggleSlot != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "$scheduledText · $doneSlotsCount of $target completed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                (0 until target).forEach { slotIdx ->
                                    val isDone = slotIdx in completedSlotsForDay
                                    val slotTimeMs = task.slotTimeMillis(occEpoch, slotIdx, zone)
                                    val slotOverdue = !isDone && slotTimeMs != null && slotTimeMs < nowMillis
                                    val slotLabel = slotTimes.getOrNull(slotIdx)?.let(::formatScheduleMinutesFull)
                                        ?: "Check-in #${slotIdx + 1}"
                                    Surface(
                                        onClick = { onToggleSlot(slotIdx, !isDone) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isDone) palette.obsidian else Color.White.copy(alpha = 0.07f),
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isDone -> palette.accentRimBorder
                                                slotOverdue -> androidx.compose.ui.graphics.SolidColor(Color(0xFFFFA6AE).copy(alpha = 0.55f))
                                                else -> palette.glassSubtleBorder
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    tint = when {
                                                        isDone -> Color(0xFF52D17A)
                                                        slotOverdue -> Color(0xFFFFA6AE)
                                                        else -> palette.textSecondary
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = slotLabel,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isDone) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (isDone) palette.pureWhite.copy(alpha = 0.78f) else palette.textPrimary,
                                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                            }
                                            Text(
                                                text = when {
                                                    isDone -> "Done"
                                                    slotOverdue -> "Overdue"
                                                    else -> "Tap to log"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = when {
                                                    isDone -> Color(0xFF52D17A)
                                                    slotOverdue -> Color(0xFFFFA6AE)
                                                    else -> palette.textMuted
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = { onToggleComplete(!effectiveCompleted) },
                            shape = RoundedCornerShape(50),
                            color = if (effectiveCompleted) palette.pureWhite else palette.obsidian,
                            border = if (effectiveCompleted) null else BorderStroke(1.dp, palette.accentRimBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (effectiveCompleted) Icons.Default.CheckCircle else Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (effectiveCompleted) palette.obsidian else palette.accentAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isRec && effectiveCompleted -> "All done today · Reset"
                                        isRec -> "Log next check-in (${doneSlotsCount + 1}/$target)"
                                        effectiveCompleted -> "Completed · Mark incomplete"
                                        else -> "Mark task complete"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (effectiveCompleted) palette.obsidian else palette.pureWhite
                                )
                            }
                        }
                    }
                }

                // Schedule details card
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (isRec) {
                            val startDate = LocalDate.ofEpochDay(task.repeatStartEpochDay!!)
                            val endDate = LocalDate.ofEpochDay(task.repeatEndEpochDay!!)
                            val rangeFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }
                            val timesSummary = if (slotTimes.isNotEmpty()) {
                                slotTimes.joinToString(", ") { formatScheduleMinutes(it) }
                            } else {
                                "Anytime"
                            }
                            val repeatRemText = when (val off = task.repeatRemindOffsetMinutes) {
                                null -> "Off"
                                0 -> "At each scheduled time"
                                else -> "${off}m before each time"
                            }
                            TaskDetailInfoRow(
                                icon = Icons.Default.Repeat,
                                label = "Course",
                                value = "${startDate.format(rangeFormatter)} – ${endDate.format(rangeFormatter)} ($totalDays days)"
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                            TaskDetailInfoRow(
                                icon = Icons.Default.Schedule,
                                label = "Daily times",
                                value = "${target}×/day · $timesSummary"
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                            TaskDetailInfoRow(
                                icon = Icons.Default.Notifications,
                                label = "Reminders",
                                value = repeatRemText,
                                valueColor = if (task.repeatRemindOffsetMinutes != null) palette.accentAmber else palette.textMuted
                            )
                        } else {
                            TaskDetailInfoRow(
                                icon = Icons.Default.Event,
                                label = "Scheduled",
                                value = scheduledText
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                            TaskDetailInfoRow(
                                icon = Icons.Default.Schedule,
                                label = "Due time",
                                value = dueText ?: "No deadline",
                                valueColor = if (overdue) Color(0xFFFFA6AE) else if (dueText != null) palette.textPrimary else palette.textMuted
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                            TaskDetailInfoRow(
                                icon = Icons.Default.Notifications,
                                label = "Reminder",
                                value = reminderText ?: "No reminder",
                                hint = reminderStatus,
                                valueColor = if (task.reminderAt != null && task.reminderAt > nowMillis && !completed) palette.accentAmber else palette.textMuted
                            )
                            if (completedAtText != null) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                                TaskDetailInfoRow(
                                    icon = Icons.Default.CheckCircle,
                                    label = "Completed",
                                    value = completedAtText,
                                    valueColor = Color(0xFF52D17A)
                                )
                            }
                            if (createdText != null) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                                TaskDetailInfoRow(
                                    icon = Icons.Default.History,
                                    label = "Created",
                                    value = createdText,
                                    valueColor = palette.textSecondary
                                )
                            }
                        }
                    }
                }

                // Quick move / reschedule pills (only for open one-off tasks)
                if (!isRec && !completed) {
                    val moveTargets = remember(today) {
                        listOf(
                            "Today" to today,
                            "Tomorrow" to today.plusDays(1),
                            "+1 week" to today.plusDays(7)
                        )
                    }
                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionLabel("Move to", color = palette.textSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                moveTargets.forEach { (label, targetDate) ->
                                    val isCurrent = effectiveDate == targetDate
                                    LiquidGlassPill(
                                        selected = isCurrent,
                                        onClick = { if (!isCurrent) onReschedule(targetDate) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = palette.pureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Delete action
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFFB2B8), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRec) "Delete schedule" else "Delete task", color = Color(0xFFFFB2B8), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TaskDetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    hint: String? = null,
    valueColor: Color = PebbleTheme.palette.textPrimary
) {
    val palette = PebbleTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.accentAmber, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.widthIn(min = 76.dp)
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!hint.isNullOrBlank()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
    }
}

internal fun rescheduleTaskToDate(task: Task, targetDate: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Task {
    val oldDueZdt = task.dueAt?.let { Instant.ofEpochMilli(it).atZone(zone) }
    val newDueAt = oldDueZdt?.let { existing ->
        LocalDateTime.of(targetDate, existing.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
    }
    val newReminderAt = task.reminderAt?.let { existingRem ->
        val remZdt = Instant.ofEpochMilli(existingRem).atZone(zone)
        val shiftedDate = if (oldDueZdt != null) {
            val dayDelta = ChronoUnit.DAYS.between(oldDueZdt.toLocalDate(), targetDate)
            remZdt.toLocalDate().plusDays(dayDelta)
        } else {
            targetDate
        }
        LocalDateTime.of(shiftedDate, remZdt.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
    }
    return task.copy(
        dueAt = newDueAt,
        reminderAt = newReminderAt,
        createdEpochDay = if (newDueAt == null) targetDate.toEpochDay() else task.createdEpochDay
    )
}
