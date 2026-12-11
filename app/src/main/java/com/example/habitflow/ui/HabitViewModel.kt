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
    val unlinkedIdentityHabitCount: Int = 0
)

data class TaskStats(
    val todayCompleted: Int = 0,
    val todayTotal: Int = 0,
    val todayPercent: Int = 0,
    val upcomingOpen: Int = 0,
    val totalCompleted: Int = 0,
    val totalTasks: Int = 0,
    val overallPercent: Int = 0,
    val weeklyCompleted: List<Int> = emptyList()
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
    val today: StateFlow<LocalDate> = todayFlow.asStateFlow()
    val habits = habitsSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entries = entriesSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = tasksSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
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
    val taskStats = combine(tasksSource, todayFlow) { t, currentDay -> calculateTaskStats(t, currentDay) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TaskStats())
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
                withContext(Dispatchers.IO) { application.reminders.task(target) }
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
    val curStreak = IntArray(activeCount)
    val bestStreak = IntArray(activeCount)
    val consecutiveMisses = IntArray(activeCount)
    val comebackHabitIds = HashSet<Long>()
    val weekdayDone = IntArray(7)
    val weekdayTotal = IntArray(7)
    val last30Done = IntArray(30)
    val last30Total = IntArray(30)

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
    val per = HashMap<Long, Pair<Int, Int>>(activeCount * 2)
    var maxCurrent = 0
    var maxBest = 0
    for (i in 0 until activeCount) {
        val a = perDone[i]
        val b = perTotal[i]
        per[active[i].id] = a to if (b == 0) 0 else a * 100 / b
        if (curStreak[i] > maxCurrent) maxCurrent = curStreak[i]
        if (bestStreak[i] > maxBest) maxBest = bestStreak[i]
    }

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
        unlinkedIdentityHabitCount = unlinkedIdentityHabitCount
    )
}

fun calculateTaskStats(
    tasks: List<Task>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): TaskStats {
    val todayEpoch = today.toEpochDay()
    var todayCompleted = 0
    var todayTotal = 0
    var upcomingOpen = 0
    var totalCompleted = 0
    val weeklyCounts = IntArray(7)
    for (task in tasks) {
        if (task.completed) totalCompleted++
        val day = taskEffectiveDate(task, zone) ?: continue
        val epoch = day.toEpochDay()
        if (epoch == todayEpoch) {
            todayTotal++
            if (task.completed) todayCompleted++
        } else if (!task.completed && epoch > todayEpoch) {
            upcomingOpen++
        }
        if (task.completed) {
            val delta = todayEpoch - epoch
            if (delta in 0L..6L) {
                weeklyCounts[6 - delta.toInt()]++
            }
        }
    }
    val totalTasks = tasks.size
    val todayPercent = if (todayTotal == 0) 0 else todayCompleted * 100 / todayTotal
    val overallPercent = if (totalTasks == 0) 0 else totalCompleted * 100 / totalTasks
    return TaskStats(
        todayCompleted = todayCompleted,
        todayTotal = todayTotal,
        todayPercent = todayPercent,
        upcomingOpen = upcomingOpen,
        totalCompleted = totalCompleted,
        totalTasks = totalTasks,
        overallPercent = overallPercent,
        weeklyCompleted = weeklyCounts.toList()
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
