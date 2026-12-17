package com.example.habitflow.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.habitflow.HabitApp
import com.example.habitflow.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class IdentityVoteSummary(
    val key: String,
    val label: String,
    val emoji: String,
    val todayVotes: Int,
    val weekVotes: Int,
    val totalVotes: Int,
    val scheduledTotal: Int,
    val majorityPercent: Int,
    val nextMilestone: Int,
    val habitCount: Int
)

private val identityLeadingPrefixRegex = Regex(
    "^(?:i\\s+am\\s+becoming|i['’]m\\s+becoming|becoming|to\\s+become|become|i\\s+am|i['’]m)\\s+",
    RegexOption.IGNORE_CASE
)
private val multiSpaceRegex = Regex("\\s+")
private val voteMilestoneLadder = intArrayOf(5, 10, 21, 30, 50, 66, 100, 150, 200, 365)

internal fun normalizeIdentityLabel(raw: String): String {
    val collapsed = raw.trim().replace(multiSpaceRegex, " ").trimEnd('.', '!')
    if (collapsed.isEmpty()) return ""
    val stripped = collapsed.replaceFirst(identityLeadingPrefixRegex, "").trim()
    return stripped.ifEmpty { collapsed }
}

internal fun nextVoteMilestone(totalVotes: Int): Int {
    for (milestone in voteMilestoneLadder) {
        if (milestone > totalVotes) return milestone
    }
    return ((totalVotes / 100) + 1) * 100
}

/**
 * Coarse repetition stages informed by Lally et al. (2009), where habit automaticity
 * plateaued at a median of 66 days (range 18–254 depending on complexity).
 */
internal fun habitStageLabel(totalVotes: Int): String? = when {
    totalVotes <= 0 -> null
    totalVotes < 18 -> "Seeding"
    totalVotes < 45 -> "Growing"
    totalVotes < 66 -> "Rooting"
    else -> "Anchored"
}

data class Stats(
    val completed: Int = 0,
    val percent: Int = 0,
    val current: Int = 0,
    val best: Int = 0,
    val neverMissTwice: Boolean = true,
    val weekly: List<Float> = emptyList(),
    val monthly: List<Float> = emptyList(),
    val perHabit: Map<Long, Pair<Int, Int>> = emptyMap(),
    val todayCompleted: Int = 0,
    val todayTotal: Int = 0,
    val hourlyCompletions: List<Int> = List(24) { 0 },
    val timeOfDayCounts: List<Int> = List(4) { 0 },
    val peakHour: Int? = null,
    val avgCompletionMinute: Int? = null,
    val weekdayRates: List<Float> = List(7) { 0f },
    val bestWeekday: Int? = null,
    val lowestWeekday: Int? = null,
    val weekVotes: Int = 0,
    val prevWeekVotes: Int = 0,
    val recentBallotDone: Int = 0,
    val recentBallotTotal: Int = 0,
    val activeDays: Int = 0,
    val majorityDays: Int = 0,
    val bounceBacks: Int = 0,
    val resolvedMisses: Int = 0,
    val comebackHabitIds: Set<Long> = emptySet(),
    val identityVotes: List<IdentityVoteSummary> = emptyList(),
    val unlinkedIdentityHabitCount: Int = 0,
    val systemStrength: Int = 0,
    val systemStrengthDelta: Int = 0,
    val perHabitStrength: Map<Long, Int> = emptyMap(),
    val perHabitStrengthDelta: Map<Long, Int> = emptyMap(),
    val perHabitRecent14: Map<Long, Int> = emptyMap(),
    val heatmap84: List<Float> = List(84) { -1f }
)

data class CourseProgressSummary(
    val taskId: Long,
    val title: String,
    val dailyTarget: Int,
    val currentDay: Int,
    val totalDays: Int,
    val todayDone: Int,
    val dueSoFarSlots: Int,
    val completedSoFarSlots: Int,
    val totalCourseSlots: Int,
    val adherencePercent: Int,
    val isActiveToday: Boolean,
    val isFinished: Boolean
)

data class TaskStats(
    val todayCompleted: Int = 0,
    val todayTotal: Int = 0,
    val todayPercent: Int = 0,
    val upcomingOpen: Int = 0,
    val totalCompleted: Int = 0,
    val totalTasks: Int = 0,
    val overallPercent: Int = 0,
    val weeklyCompleted: List<Int> = emptyList(),
    val prevWeekCompleted: Int = 0,
    val rolling30Done: Int = 0,
    val rolling30Total: Int = 0,
    val rolling30Percent: Int = 0,
    val onTimeCompleted: Int = 0,
    val dueTrackedCompleted: Int = 0,
    val onTimePercent: Int? = null,
    val carryOverOpen: Int = 0,
    val next7DaysLoad: List<Int> = List(7) { 0 },
    val taskTimeOfDayCounts: List<Int> = List(4) { 0 },
    val peakTaskHour: Int? = null,
    val activeCourses: List<CourseProgressSummary> = emptyList()
)
class HabitViewModel(app: Application) : AndroidViewModel(app) {
    private val application = app as HabitApp
    private val repo = application.repository
    private val habitMutex = Mutex()
    private val taskMutex = Mutex()
    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val habitsSource = repo.habits.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)
    private val entriesSource = repo.entries.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)
    private val tasksSource = repo.tasks.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)
    private val taskLogsSource = repo.taskLogs.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)
    val today: StateFlow<LocalDate> = todayFlow.asStateFlow()
    val habits = habitsSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entries = entriesSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = tasksSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val taskLogs = taskLogsSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val streaks = combine(habitsSource, entriesSource, todayFlow) { habits, entries, currentDay ->
        val doneByHabit = buildDoneDaysByHabit(entries)
        val todayEpoch = currentDay.toEpochDay()
        habits.associate { it.id to habitStreakFromDoneDays(it, doneByHabit[it.id], todayEpoch) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val achievements = combine(habitsSource, entriesSource, todayFlow) { h, e, currentDay -> calculateAchievements(h, e, currentDay) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val habitAchievements = combine(habitsSource, entriesSource, todayFlow) { h, e, currentDay -> calculateHabitAchievements(h, e, currentDay) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dataLoaded: StateFlow<Boolean> = combine(habitsSource, entriesSource) { _, _ -> true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val stats = combine(habitsSource, entriesSource, todayFlow) { h, e, currentDay -> calculateStats(h, e, currentDay) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Stats())
    val taskStats = combine(tasksSource, taskLogsSource, todayFlow) { t, logs, currentDay ->
        calculateTaskStats(t, currentDay, taskLogs = logs)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TaskStats())
    fun refreshDate() { val now = LocalDate.now(); if (todayFlow.value != now) todayFlow.value = now }
    fun setDone(id: Long, day: Long, done: Boolean) {
        refreshDate()
        if (day <= todayFlow.value.toEpochDay()) {
            viewModelScope.launch {
                habitMutex.withLock {
                    repo.setDone(id, day, done)
                    if (done && day == LocalDate.now().toEpochDay()) {
                        withContext(Dispatchers.IO) { application.reminders.dismiss("habit", id) }
                    }
                }
            }
        }
    }
    fun saveHabit(h: Habit) {
        viewModelScope.launch {
            habitMutex.withLock {
                val id = repo.saveHabit(h)
                val target = if (h.id == 0L) h.copy(id = id) else h
                withContext(Dispatchers.IO) { application.reminders.habit(target) }
            }
        }
    }
    fun deleteHabit(h: Habit) {
        viewModelScope.launch {
            habitMutex.withLock {
                repo.deleteHabit(h)
                withContext(Dispatchers.IO) { application.reminders.cancel("habit", h.id) }
            }
        }
    }
    fun saveTask(t: Task) {
        viewModelScope.launch {
            taskMutex.withLock {
                val id = repo.saveTask(t)
                val target = if (t.id == 0L) t.copy(id = id) else t
                withContext(Dispatchers.IO) {
                    if (target.isRecurring) {
                        val completed = application.db.tasks().allLogs()
                            .filter { it.taskId == target.id && it.status == 1 }
                            .mapTo(HashSet()) { it.epochDay to it.slotIndex }
                        application.reminders.task(target, completedSlots = completed)
                    } else {
                        application.reminders.task(target)
                    }
                }
            }
        }
    }
    fun deleteTask(t: Task) {
        viewModelScope.launch {
            taskMutex.withLock {
                repo.deleteTask(t)
                withContext(Dispatchers.IO) { application.reminders.cancel("task", t.id) }
            }
        }
    }
    fun setTaskSlotDone(task: Task, epochDay: Long, slotIndex: Int, done: Boolean) {
        refreshDate()
        viewModelScope.launch {
            taskMutex.withLock {
                repo.setTaskSlotDone(task.id, epochDay, slotIndex, done)
                withContext(Dispatchers.IO) {
                    if (done && epochDay == LocalDate.now().toEpochDay()) {
                        application.reminders.dismiss("task", task.id)
                    }
                    val completed = application.db.tasks().allLogs()
                        .filter { it.taskId == task.id && it.status == 1 }
                        .mapTo(HashSet()) { it.epochDay to it.slotIndex }
                    application.reminders.task(task, completedSlots = completed)
                }
            }
        }
    }
    fun toggleNextTaskSlot(task: Task, epochDay: Long) {
        refreshDate()
        viewModelScope.launch {
            taskMutex.withLock {
                val markedDone = repo.toggleNextTaskSlot(task, epochDay)
                withContext(Dispatchers.IO) {
                    if (markedDone && epochDay == LocalDate.now().toEpochDay()) {
                        application.reminders.dismiss("task", task.id)
                    }
                    val completed = application.db.tasks().allLogs()
                        .filter { it.taskId == task.id && it.status == 1 }
                        .mapTo(HashSet()) { it.epochDay to it.slotIndex }
                    application.reminders.task(task, completedSlots = completed)
                }
            }
        }
    }
}

private fun dayOfWeekIndex(epochDay: Long): Int {
    val rem = ((epochDay + 3L) % 7L).toInt()
    return if (rem < 0) rem + 7 else rem
}

private fun scheduledEpochDay(h: Habit, epochDay: Long): Boolean =
    epochDay >= h.createdEpochDay && (h.daysMask and (1 shl dayOfWeekIndex(epochDay))) != 0

private fun buildDoneDaysByHabit(entries: List<HabitEntry>): Map<Long, HashSet<Long>> {
    val map = HashMap<Long, HashSet<Long>>()
    for (entry in entries) {
        if (entry.status == 1) {
            map.getOrPut(entry.habitId) { HashSet() }.add(entry.epochDay)
        }
    }
    return map
}

private fun habitStreakFromDoneDays(h: Habit, doneDays: Set<Long>?, todayEpoch: Long): HabitStreak {
    if (doneDays.isNullOrEmpty() || h.createdEpochDay > todayEpoch || (h.daysMask and 127) == 0) {
        return HabitStreak(0, 0)
    }
    var current = 0
    var best = 0
    var dow = dayOfWeekIndex(h.createdEpochDay)
    for (epochDay in h.createdEpochDay..todayEpoch) {
        if ((h.daysMask and (1 shl dow)) != 0) {
            if (doneDays.contains(epochDay)) {
                current++
                if (current > best) best = current
            } else if (epochDay != todayEpoch) {
                current = 0
            }
        }
        dow = if (dow == 6) 0 else dow + 1
    }
    return HabitStreak(current, best)
}

data class HabitStreak(val current: Int, val best: Int)
fun habitStreak(h: Habit, entries: Map<Pair<Long, Long>, Int>, today: LocalDate): HabitStreak {
    val todayEpoch = today.toEpochDay()
    if (entries.isEmpty() || h.createdEpochDay > todayEpoch || (h.daysMask and 127) == 0) {
        return HabitStreak(0, 0)
    }
    var current = 0
    var best = 0
    var dow = dayOfWeekIndex(h.createdEpochDay)
    for (epochDay in h.createdEpochDay..todayEpoch) {
        if ((h.daysMask and (1 shl dow)) != 0) {
            if (entries[h.id to epochDay] == 1) {
                current++
                if (current > best) best = current
            } else if (epochDay != todayEpoch) {
                current = 0
            }
        }
        dow = if (dow == 6) 0 else dow + 1
    }
    return HabitStreak(current, best)
}
fun scheduled(h: Habit, day: LocalDate) = day.toEpochDay() >= h.createdEpochDay && h.daysMask and (1 shl (day.dayOfWeek.value - 1)) != 0
fun calculateStats(
    habits: List<Habit>,
    entries: List<HabitEntry>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): Stats {
    val active = habits.filterNot { it.archived }
    val activeCount = active.size
    val activeIds = HashSet<Long>(activeCount * 2)
    for (h in active) activeIds.add(h.id)

    val doneByHabit = HashMap<Long, HashSet<Long>>(activeCount * 2)
    val hourly = IntArray(24)
    val tod = IntArray(4) // 0: Morning (5-11), 1: Afternoon (12-16), 2: Evening (17-20), 3: Night (21-4)
    var sinSum = 0.0
    var cosSum = 0.0
    var timedCount = 0
    for (entry in entries) {
        if (entry.status != 1 || entry.habitId !in activeIds) continue
        doneByHabit.getOrPut(entry.habitId) { HashSet() }.add(entry.epochDay)
        val ts = entry.completedAt
        if (ts != null && ts > 0L) {
            val lt = Instant.ofEpochMilli(ts).atZone(zone).toLocalTime()
            val h = lt.hour
            hourly[h]++
            val bucket = when (h) {
                in 5..11 -> 0
                in 12..16 -> 1
                in 17..20 -> 2
                else -> 3
            }
            tod[bucket]++
            val mins = h * 60 + lt.minute
            val angle = (mins / 1440.0) * 2.0 * PI
            sinSum += sin(angle)
            cosSum += cos(angle)
            timedCount++
        }
    }

    val activeDoneSets = Array(activeCount) { i -> doneByHabit[active[i].id] }
    val perDone = IntArray(activeCount)
    val perTotal = IntArray(activeCount)
    val perTodayDone = IntArray(activeCount)
    val perWeekDone = IntArray(activeCount)
    val perRecent14Done = IntArray(activeCount)
    val perRecent14Total = IntArray(activeCount)
    // Exponential Moving Average (EMA) habit strength (0.0..1.0); alpha = 0.052 matches
    // Loop Habit Tracker's 13-day half-life so consistency compounds and a single slip never resets to 0.
    val emaAlpha = 0.052
    val perEma = DoubleArray(activeCount)
    val perEma7DaysAgo = DoubleArray(activeCount)
    val curStreak = IntArray(activeCount)
    val bestStreak = IntArray(activeCount)
    val consecutiveMisses = IntArray(activeCount)
    val comebackHabitIds = HashSet<Long>()
    val weekdayDone = IntArray(7)
    val weekdayTotal = IntArray(7)
    val last30Done = IntArray(30)
    val last30Total = IntArray(30)
    val last84Done = IntArray(84)
    val last84Total = IntArray(84)

    val todayEpoch = today.toEpochDay()
    val first = active.minOfOrNull { it.createdEpochDay } ?: todayEpoch
    val startEpoch = first.coerceAtMost(todayEpoch)
    var done = 0
    var total = 0
    var misses = 0
    var todayDone = 0
    var todayScheduled = 0
    var activeDays = 0
    var majorityDays = 0
    var bounceBacks = 0
    var resolvedMisses = 0
    var dow = dayOfWeekIndex(startEpoch)

    for (epochDay in startEpoch..todayEpoch) {
        val dayBit = 1 shl dow
        val daysAgo = todayEpoch - epochDay
        var dayDone = 0
        var dayTotal = 0
        for (i in 0 until activeCount) {
            val h = active[i]
            if (epochDay >= h.createdEpochDay && (h.daysMask and dayBit) != 0) {
                dayTotal++
                perTotal[i]++
                val doneSet = activeDoneSets[i]
                val isDone = doneSet != null && doneSet.contains(epochDay)
                if (daysAgo in 0L..13L) {
                    perRecent14Total[i]++
                    if (isDone) perRecent14Done[i]++
                }
                if (isDone || epochDay < todayEpoch) {
                    perEma[i] = perEma[i] * (1.0 - emaAlpha) + if (isDone) emaAlpha else 0.0
                }
                if (consecutiveMisses[i] == 1) {
                    if (isDone) {
                        bounceBacks++
                        resolvedMisses++
                    } else if (epochDay < todayEpoch) {
                        resolvedMisses++
                    } else {
                        comebackHabitIds.add(h.id)
                    }
                }
                if (isDone) {
                    dayDone++
                    perDone[i]++
                    if (daysAgo in 0L..6L) perWeekDone[i]++
                    if (epochDay == todayEpoch) perTodayDone[i] = 1
                    consecutiveMisses[i] = 0
                    val nextCur = curStreak[i] + 1
                    curStreak[i] = nextCur
                    if (nextCur > bestStreak[i]) bestStreak[i] = nextCur
                } else if (epochDay != todayEpoch) {
                    curStreak[i] = 0
                    consecutiveMisses[i]++
                }
            }
            if (daysAgo == 7L) {
                perEma7DaysAgo[i] = perEma[i]
            }
        }
        done += dayDone
        total += dayTotal
        if (dayDone > 0) activeDays++
        if (dayTotal > 0 && dayDone * 2 >= dayTotal) majorityDays++
        weekdayDone[dow] += dayDone
        weekdayTotal[dow] += dayTotal
        if (dayTotal > 0) {
            if (dayDone == dayTotal) {
                misses = 0
            } else if (epochDay != todayEpoch) {
                misses++
            }
        }
        if (daysAgo < 30L) {
            val idx = daysAgo.toInt()
            last30Done[idx] = dayDone
            last30Total[idx] = dayTotal
        }
        if (daysAgo < 84L) {
            val idx = daysAgo.toInt()
            last84Done[idx] = dayDone
            last84Total[idx] = dayTotal
        }
        if (epochDay == todayEpoch) {
            todayDone = dayDone
            todayScheduled = dayTotal
        }
        dow = if (dow == 6) 0 else dow + 1
    }

    val weekly = List(7) { idx ->
        val ago = 6 - idx
        val t = last30Total[ago]
        if (t == 0) 0f else last30Done[ago].toFloat() / t
    }
    val monthly = List(6) { idx ->
        val base = (5 - idx) * 5
        var bucketDone = 0
        var bucketTotal = 0
        for (k in 0..4) {
            bucketDone += last30Done[base + k]
            bucketTotal += last30Total[base + k]
        }
        if (bucketTotal == 0) 0f else bucketDone.toFloat() / bucketTotal
    }
    val heatmap84 = List(84) { idx ->
        val ago = 83 - idx
        val t = last84Total[ago]
        if (t == 0) -1f else last84Done[ago].toFloat() / t
    }
    val per = HashMap<Long, Pair<Int, Int>>(activeCount * 2)
    val perStrength = HashMap<Long, Int>(activeCount * 2)
    val perStrengthDelta = HashMap<Long, Int>(activeCount * 2)
    val perRecent14 = HashMap<Long, Int>(activeCount * 2)
    var maxCurrent = 0
    var maxBest = 0
    var strengthSum = 0.0
    var strength7Sum = 0.0
    for (i in 0 until activeCount) {
        val hId = active[i].id
        val a = perDone[i]
        val b = perTotal[i]
        per[hId] = a to if (b == 0) 0 else a * 100 / b
        val curPct = (perEma[i] * 100.0).roundToInt().coerceIn(0, 100)
        val prevPct = (perEma7DaysAgo[i] * 100.0).roundToInt().coerceIn(0, 100)
        perStrength[hId] = curPct
        perStrengthDelta[hId] = curPct - prevPct
        perRecent14[hId] = if (perRecent14Total[i] == 0) 0 else perRecent14Done[i] * 100 / perRecent14Total[i]
        strengthSum += perEma[i]
        strength7Sum += perEma7DaysAgo[i]
        if (curStreak[i] > maxCurrent) maxCurrent = curStreak[i]
        if (bestStreak[i] > maxBest) maxBest = bestStreak[i]
    }
    val systemStrength = if (activeCount == 0) 0 else ((strengthSum / activeCount) * 100.0).roundToInt().coerceIn(0, 100)
    val prevSystemStrength = if (activeCount == 0) 0 else ((strength7Sum / activeCount) * 100.0).roundToInt().coerceIn(0, 100)
    val systemStrengthDelta = systemStrength - prevSystemStrength

    val peakHour = if (timedCount == 0) null else hourly.indices.maxByOrNull { hourly[it] }
    val avgMinute = if (timedCount == 0) null else {
        val avgAngle = atan2(sinSum / timedCount, cosSum / timedCount)
        val norm = if (avgAngle < 0) avgAngle + 2.0 * PI else avgAngle
        ((norm / (2.0 * PI)) * 1440.0).roundToInt() % 1440
    }
    val weekdayRates = List(7) { idx ->
        if (weekdayTotal[idx] == 0) 0f else weekdayDone[idx].toFloat() / weekdayTotal[idx]
    }
    val bestWeekday = (0..6)
        .filter { weekdayTotal[it] > 0 && weekdayDone[it] > 0 }
        .maxByOrNull { weekdayRates[it] }
    val lowestWeekday = (0..6)
        .filter { it != bestWeekday && weekdayTotal[it] >= 2 && weekdayRates[it] < 0.60f }
        .minByOrNull { weekdayRates[it] }

    var weekVotes = 0
    var prevWeekVotes = 0
    var recentBallotDone = 0
    var recentBallotTotal = 0
    for (ago in 0..13) {
        if (ago <= 6) weekVotes += last30Done[ago] else prevWeekVotes += last30Done[ago]
        recentBallotDone += last30Done[ago]
        recentBallotTotal += last30Total[ago]
    }

    class IdentityBucket(
        val key: String,
        val label: String,
        var emoji: String,
        var topHabitVotes: Int,
        var todayVotes: Int = 0,
        var weekVotes: Int = 0,
        var totalVotes: Int = 0,
        var scheduledTotal: Int = 0,
        var habitCount: Int = 0
    )
    val identityBuckets = LinkedHashMap<String, IdentityBucket>()
    var unlinkedIdentityHabitCount = 0
    for (i in 0 until activeCount) {
        val h = active[i]
        val cleanLabel = normalizeIdentityLabel(h.identity)
        if (cleanLabel.isEmpty()) {
            unlinkedIdentityHabitCount++
            continue
        }
        val key = cleanLabel.lowercase(Locale.ROOT)
        val habitVotes = perDone[i]
        val bucket = identityBuckets.getOrPut(key) {
            IdentityBucket(key = key, label = cleanLabel, emoji = h.emoji, topHabitVotes = habitVotes)
        }
        if (habitVotes > bucket.topHabitVotes) {
            bucket.topHabitVotes = habitVotes
            bucket.emoji = h.emoji
        }
        bucket.todayVotes += perTodayDone[i]
        bucket.weekVotes += perWeekDone[i]
        bucket.totalVotes += habitVotes
        bucket.scheduledTotal += perTotal[i]
        bucket.habitCount++
    }
    val identityVotes = identityBuckets.values
        .map { b ->
            IdentityVoteSummary(
                key = b.key,
                label = b.label,
                emoji = b.emoji,
                todayVotes = b.todayVotes,
                weekVotes = b.weekVotes,
                totalVotes = b.totalVotes,
                scheduledTotal = b.scheduledTotal,
                majorityPercent = if (b.scheduledTotal == 0) 0 else b.totalVotes * 100 / b.scheduledTotal,
                nextMilestone = nextVoteMilestone(b.totalVotes),
                habitCount = b.habitCount
            )
        }
        .sortedWith(
            compareByDescending<IdentityVoteSummary> { it.todayVotes }
                .thenByDescending { it.totalVotes }
                .thenBy { it.key }
        )

    return Stats(
        completed = done,
        percent = if (total == 0) 0 else done * 100 / total,
        current = maxCurrent,
        best = maxBest,
        neverMissTwice = misses < 2,
        weekly = weekly,
        monthly = monthly,
        perHabit = per,
        todayCompleted = todayDone,
        todayTotal = todayScheduled,
        hourlyCompletions = hourly.toList(),
        timeOfDayCounts = tod.toList(),
        peakHour = peakHour,
        avgCompletionMinute = avgMinute,
        weekdayRates = weekdayRates,
        bestWeekday = bestWeekday,
        lowestWeekday = lowestWeekday,
        weekVotes = weekVotes,
        prevWeekVotes = prevWeekVotes,
        recentBallotDone = recentBallotDone,
        recentBallotTotal = recentBallotTotal,
        activeDays = activeDays,
        majorityDays = majorityDays,
        bounceBacks = bounceBacks,
        resolvedMisses = resolvedMisses,
        comebackHabitIds = comebackHabitIds,
        identityVotes = identityVotes,
        unlinkedIdentityHabitCount = unlinkedIdentityHabitCount,
        systemStrength = systemStrength,
        systemStrengthDelta = systemStrengthDelta,
        perHabitStrength = perStrength,
        perHabitStrengthDelta = perStrengthDelta,
        perHabitRecent14 = perRecent14,
        heatmap84 = heatmap84
    )
}

fun calculateTaskStats(
    tasks: List<Task>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    taskLogs: List<TaskOccurrenceLog> = emptyList()
): TaskStats {
    val todayEpoch = today.toEpochDay()
    val rollingStart = todayEpoch - 29L
    val onTimeGraceMs = 15 * 60_000L

    val logsByTask = HashMap<Long, MutableList<TaskOccurrenceLog>>()
    for (log in taskLogs) {
        if (log.status == 1) {
            logsByTask.getOrPut(log.taskId) { mutableListOf() }.add(log)
        }
    }

    var todayCompleted = 0
    var todayTotal = 0
    var upcomingOpen = 0
    var totalCompleted = 0
    var totalTasks = 0
    var prevWeekCompleted = 0
    var rolling30Done = 0
    var rolling30Total = 0
    var onTimeCompleted = 0
    var dueTrackedCompleted = 0
    var carryOverOpen = 0
    val weeklyCounts = IntArray(7)
    val next7Load = IntArray(7)
    val hourly = IntArray(24)
    val tod = IntArray(4)
    var timedCount = 0
    val courses = mutableListOf<CourseProgressSummary>()

    fun recordCompletionTime(ts: Long?) {
        if (ts == null || ts <= 0L) return
        val h = Instant.ofEpochMilli(ts).atZone(zone).hour
        hourly[h]++
        val bucket = when (h) {
            in 5..11 -> 0
            in 12..16 -> 1
            in 17..20 -> 2
            else -> 3
        }
        tod[bucket]++
        timedCount++
    }

    for (task in tasks) {
        if (task.isRecurring) {
            val target = task.effectiveDailyTarget
            val start = task.repeatStartEpochDay!!
            val end = minOf(task.repeatEndEpochDay!!, start + 3650L)
            val taskDoneLogs = logsByTask[task.id].orEmpty()
            val doneLogByKey = HashMap<Pair<Long, Int>, TaskOccurrenceLog>(taskDoneLogs.size * 2)
            for (l in taskDoneLogs) {
                if (l.slotIndex in 0 until target && task.isScheduledOn(l.epochDay)) {
                    doneLogByKey[l.epochDay to l.slotIndex] = l
                }
            }

            var scheduledDays = 0
            var dueSoFarDays = 0
            var completedSoFar = 0
            var todayDoneSlots = 0
            var isActiveToday = false

            for (day in start..end) {
                if (!task.isScheduledOn(day)) continue
                scheduledDays++
                val dayDone = (0 until target).count { (day to it) in doneLogByKey }
                if (day <= todayEpoch) {
                    dueSoFarDays++
                    completedSoFar += dayDone
                }
                if (day == todayEpoch) {
                    isActiveToday = true
                    todayDoneSlots = dayDone
                    todayTotal += target
                    todayCompleted += dayDone
                } else if (day > todayEpoch) {
                    val remaining = (target - dayDone).coerceAtLeast(0)
                    upcomingOpen += remaining
                }
                val ahead = day - todayEpoch
                if (ahead in 0L..6L) {
                    next7Load[ahead.toInt()] += (target - dayDone).coerceAtLeast(0)
                }
                if (day in rollingStart..todayEpoch) {
                    rolling30Total += target
                    rolling30Done += dayDone
                }
                for (slot in 0 until target) {
                    val log = doneLogByKey[day to slot] ?: continue
                    val delta = todayEpoch - day
                    if (delta in 0L..6L) weeklyCounts[6 - delta.toInt()]++
                    else if (delta in 7L..13L) prevWeekCompleted++
                    recordCompletionTime(log.completedAt)
                    val slotDueMs = task.slotTimeMillis(day, slot, zone)
                    if (slotDueMs != null && log.completedAt != null && log.completedAt > 0L) {
                        dueTrackedCompleted++
                        if (log.completedAt <= slotDueMs + onTimeGraceMs) onTimeCompleted++
                    }
                }
            }

            val totalCourseSlots = scheduledDays * target
            val dueSoFarSlots = dueSoFarDays * target
            totalTasks += totalCourseSlots
            totalCompleted += doneLogByKey.size
            val denom = dueSoFarSlots.coerceAtLeast(if (doneLogByKey.isNotEmpty()) doneLogByKey.size else 1)
            val adherence = if (dueSoFarSlots == 0 && doneLogByKey.isEmpty()) 0 else (completedSoFar * 100 / denom).coerceIn(0, 100)
            val currentDayOrd = when {
                todayEpoch < start -> 0
                todayEpoch > end -> scheduledDays
                else -> task.dayNumberInCourse(todayEpoch) ?: dueSoFarDays
            }
            val isFinished = todayEpoch > end
            // Include active, upcoming, and recently finished courses (last 14 days).
            if (!isFinished || (todayEpoch - end) <= 14L) {
                courses.add(
                    CourseProgressSummary(
                        taskId = task.id,
                        title = task.title,
                        dailyTarget = target,
                        currentDay = currentDayOrd,
                        totalDays = scheduledDays,
                        todayDone = todayDoneSlots,
                        dueSoFarSlots = dueSoFarSlots,
                        completedSoFarSlots = completedSoFar,
                        totalCourseSlots = totalCourseSlots,
                        adherencePercent = adherence,
                        isActiveToday = isActiveToday,
                        isFinished = isFinished
                    )
                )
            }
            continue
        }

        totalTasks++
        if (task.completed) {
            totalCompleted++
            recordCompletionTime(task.completedAt)
            if (task.dueAt != null && task.completedAt != null && task.completedAt > 0L) {
                dueTrackedCompleted++
                if (task.completedAt <= task.dueAt + onTimeGraceMs) onTimeCompleted++
            }
        }
        val day = taskEffectiveDate(task, zone) ?: continue
        val epoch = day.toEpochDay()
        if (epoch == todayEpoch) {
            todayTotal++
            if (task.completed) todayCompleted++
        } else if (!task.completed && epoch > todayEpoch) {
            upcomingOpen++
        } else if (!task.completed && epoch < todayEpoch) {
            carryOverOpen++
        }
        if (!task.completed) {
            val ahead = epoch - todayEpoch
            if (ahead in 0L..6L) next7Load[ahead.toInt()]++
        }
        if (epoch in rollingStart..todayEpoch) {
            rolling30Total++
            if (task.completed) rolling30Done++
        }
        if (task.completed) {
            val delta = todayEpoch - epoch
            if (delta in 0L..6L) {
                weeklyCounts[6 - delta.toInt()]++
            } else if (delta in 7L..13L) {
                prevWeekCompleted++
            }
        }
    }

    val todayPercent = if (todayTotal == 0) 0 else todayCompleted * 100 / todayTotal
    val overallPercent = if (totalTasks == 0) 0 else totalCompleted * 100 / totalTasks
    val rolling30Percent = if (rolling30Total == 0) 0 else rolling30Done * 100 / rolling30Total
    val onTimePercent = if (dueTrackedCompleted == 0) null else onTimeCompleted * 100 / dueTrackedCompleted
    val peakTaskHour = if (timedCount == 0) null else hourly.indices.maxByOrNull { hourly[it] }
    courses.sortWith(compareByDescending<CourseProgressSummary> { it.isActiveToday }.thenBy { it.isFinished }.thenByDescending { it.adherencePercent })

    return TaskStats(
        todayCompleted = todayCompleted,
        todayTotal = todayTotal,
        todayPercent = todayPercent,
        upcomingOpen = upcomingOpen,
        totalCompleted = totalCompleted,
        totalTasks = totalTasks,
        overallPercent = overallPercent,
        weeklyCompleted = weeklyCounts.toList(),
        prevWeekCompleted = prevWeekCompleted,
        rolling30Done = rolling30Done,
        rolling30Total = rolling30Total,
        rolling30Percent = rolling30Percent,
        onTimeCompleted = onTimeCompleted,
        dueTrackedCompleted = dueTrackedCompleted,
        onTimePercent = onTimePercent,
        carryOverOpen = carryOverOpen,
        next7DaysLoad = next7Load.toList(),
        taskTimeOfDayCounts = tod.toList(),
        peakTaskHour = peakTaskHour,
        activeCourses = courses
    )
}

/** Badges are calculated from retained history and are not permanent awards. */
data class Achievement(val id: String, val title: String, val description: String, val progress: Int, val target: Int, val unit: String) {
    val unlocked: Boolean get() = progress >= target
}
fun calculateAchievements(habits: List<Habit>, entries: List<HabitEntry>, today: LocalDate = LocalDate.now()): List<Achievement> {
    val active = habits.filterNot { it.archived }
    val todayEpoch = today.toEpochDay()
    val activeById = HashMap<Long, Habit>(active.size * 2)
    for (h in active) activeById[h.id] = h
    val doneByHabit = HashMap<Long, HashSet<Long>>(active.size * 2)
    var completions = 0
    for (entry in entries) {
        if (entry.status != 1) continue
        val h = activeById[entry.habitId] ?: continue
        val added = doneByHabit.getOrPut(entry.habitId) { HashSet() }.add(entry.epochDay)
        if (added && entry.epochDay in h.createdEpochDay..todayEpoch && scheduledEpochDay(h, entry.epochDay)) {
            completions++
        }
    }
    var best = 0
    for (h in active) {
        val b = habitStreakFromDoneDays(h, doneByHabit[h.id], todayEpoch).best
        if (b > best) best = b
    }
    val weekStartEpoch = todayEpoch - 6L
    val fullHistory = active.any { it.createdEpochDay <= weekStartEpoch }
    var scheduledCount = 0
    var completedCount = 0
    var dow = dayOfWeekIndex(weekStartEpoch)
    for (epochDay in weekStartEpoch..todayEpoch) {
        val dayBit = 1 shl dow
        for (h in active) {
            if (epochDay >= h.createdEpochDay && (h.daysMask and dayBit) != 0) {
                scheduledCount++
                if (doneByHabit[h.id]?.contains(epochDay) == true) {
                    completedCount++
                }
            }
        }
        dow = if (dow == 6) 0 else dow + 1
    }
    val perfect = fullHistory && scheduledCount > 0 && completedCount == scheduledCount
    return listOf(
        Achievement("first", "First step", "Complete your first scheduled habit.", completions, 1, "completions"),
        Achievement("ten", "Finding rhythm", "Complete 10 scheduled habits.", completions, 10, "completions"),
        Achievement("hundred", "Century", "Complete 100 scheduled habits.", completions, 100, "completions"),
        Achievement("seven", "A steady rhythm", "Reach a 7-occurrence streak on one habit.", best, 7, "scheduled days"),
        Achievement("thirty", "In it for the long run", "Reach a 30-occurrence streak on one habit.", best, 30, "scheduled days"),
        Achievement("week", "Perfect week", "Complete every scheduled habit over the last 7 calendar days.", if (perfect) 1 else 0, 1, "week")
    )
}

enum class BadgeShape { HEXAGON, FLAME }

data class HabitBadge(
    val id: String,
    val habitId: Long,
    val habitName: String,
    val habitEmoji: String,
    val habitIdentity: String,
    val label: String,
    val badgeNumber: String,
    val target: Int,
    val progress: Int,
    val isStreak: Boolean,
    val shape: BadgeShape,
    val unlocked: Boolean
)

data class HabitAchievementGroup(
    val habit: Habit,
    val totalRepetitions: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val badges: List<HabitBadge>,
    val showcaseBadges: List<HabitBadge>
)

private val repBadgeTargets = listOf(1, 3, 5, 10, 25, 50, 100)
private val streakBadgeTargets = listOf(7, 21, 30, 60)

fun calculateHabitAchievements(
    habits: List<Habit>,
    entries: List<HabitEntry>,
    today: LocalDate = LocalDate.now()
): List<HabitAchievementGroup> {
    val active = habits.filterNot { it.archived }
    val todayEpoch = today.toEpochDay()
    val activeIds = HashSet<Long>(active.size * 2)
    for (h in active) activeIds.add(h.id)
    val doneByHabit = HashMap<Long, HashSet<Long>>(active.size * 2)
    for (entry in entries) {
        if (entry.status == 1 && entry.habitId in activeIds) {
            doneByHabit.getOrPut(entry.habitId) { HashSet() }.add(entry.epochDay)
        }
    }
    return active.map { h ->
        val doneDays = doneByHabit[h.id]
        var totalReps = 0
        if (doneDays != null) {
            for (epochDay in doneDays) {
                if (epochDay in h.createdEpochDay..todayEpoch && scheduledEpochDay(h, epochDay)) {
                    totalReps++
                }
            }
        }
        val streak = habitStreakFromDoneDays(h, doneDays, todayEpoch)
        val repBadges = repBadgeTargets.map { target ->
            HabitBadge(
                id = "habit_${h.id}_rep_$target",
                habitId = h.id,
                habitName = h.name,
                habitEmoji = h.emoji,
                habitIdentity = h.identity,
                label = if (target == 1) "1 Repetition" else "$target Repetitions",
                badgeNumber = "$target",
                target = target,
                progress = totalReps.coerceAtMost(target),
                isStreak = false,
                shape = BadgeShape.HEXAGON,
                unlocked = totalReps >= target
            )
        }
        val streakBadges = streakBadgeTargets.map { target ->
            HabitBadge(
                id = "habit_${h.id}_streak_$target",
                habitId = h.id,
                habitName = h.name,
                habitEmoji = h.emoji,
                habitIdentity = h.identity,
                label = "$target Day Streak",
                badgeNumber = "$target",
                target = target,
                progress = streak.best.coerceAtMost(target),
                isStreak = true,
                shape = BadgeShape.FLAME,
                unlocked = streak.best >= target
            )
        }
        val streakFocus = streakBadges.firstOrNull { !it.unlocked } ?: streakBadges.last()
        val showcase = when {
            totalReps < 3 -> repBadges.take(3)
            totalReps < 5 && streak.best < 7 -> listOf(repBadges[1], repBadges[2], streakBadges[0])
            else -> {
                val nextLockedRep = repBadges.firstOrNull { !it.unlocked }
                if (nextLockedRep == null) {
                    listOf(repBadges[repBadges.lastIndex - 1], repBadges.last(), streakFocus)
                } else {
                    val latestUnlockedRep = repBadges.lastOrNull { it.unlocked } ?: repBadges.first()
                    listOf(latestUnlockedRep, nextLockedRep, streakFocus)
                }
            }
        }
        HabitAchievementGroup(
            habit = h,
            totalRepetitions = totalReps,
            currentStreak = streak.current,
            bestStreak = streak.best,
            badges = repBadges + streakBadges,
            showcaseBadges = showcase
        )
    }
}
