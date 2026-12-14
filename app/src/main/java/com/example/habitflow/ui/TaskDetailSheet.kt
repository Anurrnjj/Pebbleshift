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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.habitflow.data.Task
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
    backHandlerEnabled: Boolean = true,
    onToggleComplete: (Boolean) -> Unit,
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

    val effectiveDate = remember(task, zone) { taskEffectiveDate(task, zone) }
    val overdue = !completed && task.dueAt != null && task.dueAt < nowMillis
    val displayTitle = remember(task.title) { task.title.capitalizeFirst() }

    val statusLabel = when {
        completed -> "Completed"
        overdue -> "Overdue"
        else -> "Open"
    }
    val statusColor = when {
        completed -> Color(0xFF52D17A)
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
                                textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (completed) palette.pureWhite.copy(alpha = 0.72f) else palette.textPrimary
                            )
                            if (dueRelative != null) {
                                Text(
                                    text = dueRelative,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (overdue) Color(0xFFFFA6AE) else palette.accentAmber
                                )
                            }
                        }

                        Surface(
                            onClick = { onToggleComplete(!completed) },
                            shape = RoundedCornerShape(50),
                            color = if (completed) palette.pureWhite else palette.obsidian,
                            border = if (completed) null else BorderStroke(1.dp, palette.accentRimBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (completed) palette.obsidian else palette.accentAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (completed) "Completed · Mark incomplete" else "Mark task complete",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (completed) palette.obsidian else palette.pureWhite
                                )
                            }
                        }
                    }
                }

                // Schedule details card
                LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                // Quick move / reschedule pills (only for open tasks)
                if (!completed) {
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
                    Text("Delete task", color = Color(0xFFFFB2B8), fontWeight = FontWeight.SemiBold)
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
