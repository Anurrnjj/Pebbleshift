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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
    val bestWeekday: Int? = null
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
    val today: StateFlow<LocalDate> = todayFlow.asStateFlow()
    val habits = repo.habits.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entries = repo.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val streaks = combine(repo.habits, repo.entries, todayFlow) { habits, entries, currentDay ->
        val lookup = entries.associate { (it.habitId to it.epochDay) to it.status }
        habits.associate { it.id to habitStreak(it, lookup, currentDay) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val achievements = combine(repo.habits, repo.entries, todayFlow) { h, e, currentDay -> calculateAchievements(h, e, currentDay) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val habitAchievements = combine(repo.habits, repo.entries, todayFlow) { h, e, currentDay -> calculateHabitAchievements(h, e, currentDay) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dataLoaded: StateFlow<Boolean> = combine(repo.habits, repo.entries) { _, _ -> true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val stats = combine(repo.habits, repo.entries, todayFlow) { h, e, currentDay -> calculateStats(h, e, currentDay) }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Stats())
    val taskStats = combine(repo.tasks, todayFlow) { t, currentDay -> calculateTaskStats(t, currentDay) }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TaskStats())
    fun refreshDate() { val now = LocalDate.now(); if (todayFlow.value != now) todayFlow.value = now }
    fun setDone(id: Long, day: Long, done: Boolean) { refreshDate(); if (day <= LocalDate.now().toEpochDay()) viewModelScope.launch { habitMutex.withLock { repo.setDone(id, day, done); if (done && day == LocalDate.now().toEpochDay()) application.reminders.dismiss("habit", id) } } }
    fun saveHabit(h: Habit) { viewModelScope.launch { habitMutex.withLock { val id = repo.saveHabit(h); application.reminders.habit(h.copy(id = if (h.id == 0L) id else h.id)) } } }
    fun deleteHabit(h: Habit) { viewModelScope.launch { habitMutex.withLock { repo.deleteHabit(h); application.reminders.cancel("habit", h.id) } } }
    fun saveTask(t: Task) { viewModelScope.launch { taskMutex.withLock { val id = repo.saveTask(t); application.reminders.task(t.copy(id = if (t.id == 0L) id else t.id)) } } }
    fun deleteTask(t: Task) { viewModelScope.launch { taskMutex.withLock { repo.deleteTask(t); application.reminders.cancel("task", t.id) } } }
}
data class HabitStreak(val current: Int, val best: Int)
fun habitStreak(h: Habit, entries: Map<Pair<Long, Long>, Int>, today: LocalDate): HabitStreak {
    var day = LocalDate.ofEpochDay(h.createdEpochDay.coerceAtMost(today.toEpochDay()))
    var current = 0; var best = 0
    while (!day.isAfter(today)) {
        if (scheduled(h, day)) {
            if (entries[h.id to day.toEpochDay()] == 1) { current++; best = maxOf(best, current) }
            else if (day != today) current = 0
        }
        day = day.plusDays(1)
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
    val activeIds = active.mapTo(mutableSetOf()) { it.id }
    val map = entries.associateBy { it.habitId to it.epochDay }
    val first = active.minOfOrNull { it.createdEpochDay } ?: today.toEpochDay()
    fun counts(day: LocalDate): Pair<Int, Int> { val hs = active.filter { scheduled(it, day) }; return hs.count { map[it.id to day.toEpochDay()]?.status == 1 } to hs.size }
    fun rate(start: LocalDate, end: LocalDate): Float { var done = 0; var total = 0; var d = start; while (!d.isAfter(end)) { val (a,b) = counts(d); done += a; total += b; d = d.plusDays(1) }; return if (total == 0) 0f else done.toFloat() / total }
    var d = LocalDate.ofEpochDay(first.coerceAtMost(today.toEpochDay())); var done = 0; var total = 0; var misses = 0
    val weekdayDone = IntArray(7)
    val weekdayTotal = IntArray(7)
    while (!d.isAfter(today)) {
        val (a, b) = counts(d)
        done += a; total += b
        val dowIdx = d.dayOfWeek.value - 1
        weekdayDone[dowIdx] += a
        weekdayTotal[dowIdx] += b
        if (b > 0) {
            if (a == b) { misses = 0 } else if (d != today) { misses++ }
        }
        d = d.plusDays(1)
    }
    val weekly = (6 downTo 0).map { rate(today.minusDays(it.toLong()), today.minusDays(it.toLong())) }
    val monthly = (5 downTo 0).map { val end = today.minusDays((it * 5).toLong()); rate(end.minusDays(4), end) }
    val per = active.associate { h -> var a = 0; var b = 0; var x = LocalDate.ofEpochDay(h.createdEpochDay.coerceAtMost(today.toEpochDay())); while (!x.isAfter(today)) { if (scheduled(h,x)) { b++; if (map[h.id to x.toEpochDay()]?.status == 1) a++ }; x = x.plusDays(1) }; h.id to (a to if (b == 0) 0 else a * 100 / b) }
    val statusMap = map.mapValues { it.value.status }
    val habitStreaks = active.map { h -> habitStreak(h, statusMap, today) }
    val (todayDone, todayScheduled) = counts(today)

    val hourly = IntArray(24)
    val tod = IntArray(4) // 0: Morning (5-11), 1: Afternoon (12-16), 2: Evening (17-20), 3: Night (21-4)
    var sinSum = 0.0
    var cosSum = 0.0
    var timedCount = 0
    entries.forEach { entry ->
        val ts = entry.completedAt
        if (entry.status == 1 && entry.habitId in activeIds && ts != null && ts > 0L) {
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
    val peakHour = if (timedCount == 0) null else hourly.indices.maxByOrNull { hourly[it] }
    val avgMinute = if (timedCount == 0) null else {
        val avgAngle = atan2(sinSum / timedCount, cosSum / timedCount)
        val norm = if (avgAngle < 0) avgAngle + 2.0 * PI else avgAngle
        ((norm / (2.0 * PI)) * 1440.0).roundToInt() % 1440
    }
    val weekdayRates = (0..6).map { idx ->
        if (weekdayTotal[idx] == 0) 0f else weekdayDone[idx].toFloat() / weekdayTotal[idx]
    }
    val bestWeekday = (0..6)
        .filter { weekdayTotal[it] > 0 && weekdayDone[it] > 0 }
        .maxByOrNull { weekdayRates[it] }

    return Stats(
        completed = done,
        percent = if (total == 0) 0 else done * 100 / total,
        current = habitStreaks.maxOfOrNull { it.current } ?: 0,
        best = habitStreaks.maxOfOrNull { it.best } ?: 0,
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
        bestWeekday = bestWeekday
    )
}

fun calculateTaskStats(
    tasks: List<Task>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): TaskStats {
    val withDate = tasks.map { it to taskEffectiveDate(it, zone) }
    val todayTasks = withDate.filter { it.second == today }.map { it.first }
    val todayCompleted = todayTasks.count { it.completed }
    val todayTotal = todayTasks.size
    val todayPercent = if (todayTotal == 0) 0 else todayCompleted * 100 / todayTotal
    val upcomingOpen = withDate.count { (task, day) -> !task.completed && day != null && day.isAfter(today) }
    val totalCompleted = tasks.count { it.completed }
    val totalTasks = tasks.size
    val overallPercent = if (totalTasks == 0) 0 else totalCompleted * 100 / totalTasks
    val weeklyCompleted = (6 downTo 0).map { offset ->
        val day = today.minusDays(offset.toLong())
        withDate.count { (task, effectiveDay) -> task.completed && effectiveDay == day }
    }
    return TaskStats(
        todayCompleted = todayCompleted,
        todayTotal = todayTotal,
        todayPercent = todayPercent,
        upcomingOpen = upcomingOpen,
        totalCompleted = totalCompleted,
        totalTasks = totalTasks,
        overallPercent = overallPercent,
        weeklyCompleted = weeklyCompleted
    )
}

/** Badges are calculated from retained history and are not permanent awards. */
data class Achievement(val id: String, val title: String, val description: String, val progress: Int, val target: Int, val unit: String) {
    val unlocked: Boolean get() = progress >= target
}
fun calculateAchievements(habits: List<Habit>, entries: List<HabitEntry>, today: LocalDate = LocalDate.now()): List<Achievement> {
    val active = habits.filterNot { it.archived }
    val lookup = entries.associate { (it.habitId to it.epochDay) to it.status }
    val activeById = active.associateBy { it.id }
    val completions = entries.count { entry ->
        val h = activeById[entry.habitId]
        h != null && entry.status == 1 && entry.epochDay in h.createdEpochDay..today.toEpochDay() && scheduled(h, LocalDate.ofEpochDay(entry.epochDay))
    }
    val best = active.maxOfOrNull { habitStreak(it, lookup, today).best } ?: 0
    val weekStart = today.minusDays(6)
    val fullHistory = active.any { it.createdEpochDay <= weekStart.toEpochDay() }
    val weekDays = (0L..6L).map { weekStart.plusDays(it) }
    val scheduledCount = weekDays.sumOf { day -> active.count { scheduled(it, day) } }
    val completedCount = weekDays.sumOf { day -> active.count { scheduled(it, day) && lookup[it.id to day.toEpochDay()] == 1 } }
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
    val lookup = entries.associate { (it.habitId to it.epochDay) to it.status }
    return active.map { h ->
        val totalReps = entries.count { entry ->
            entry.habitId == h.id &&
                entry.status == 1 &&
                entry.epochDay in h.createdEpochDay..today.toEpochDay() &&
                scheduled(h, LocalDate.ofEpochDay(entry.epochDay))
        }
        val streak = habitStreak(h, lookup, today)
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
