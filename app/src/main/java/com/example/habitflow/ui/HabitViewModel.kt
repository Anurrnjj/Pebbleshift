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
import java.time.LocalDate

data class Stats(val completed: Int = 0, val percent: Int = 0, val current: Int = 0, val best: Int = 0, val neverMissTwice: Boolean = true, val weekly: List<Float> = emptyList(), val monthly: List<Float> = emptyList(), val perHabit: Map<Long, Pair<Int, Int>> = emptyMap())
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
    val stats = combine(repo.habits, repo.entries, todayFlow) { h, e, currentDay -> calculateStats(h, e, currentDay) }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Stats())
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
fun calculateStats(habits: List<Habit>, entries: List<HabitEntry>, today: LocalDate = LocalDate.now()): Stats {
    val active = habits.filterNot { it.archived }
    val map = entries.associateBy { it.habitId to it.epochDay }
    val first = active.minOfOrNull { it.createdEpochDay } ?: today.toEpochDay()
    fun counts(day: LocalDate): Pair<Int, Int> { val hs = active.filter { scheduled(it, day) }; return hs.count { map[it.id to day.toEpochDay()]?.status == 1 } to hs.size }
    fun rate(start: LocalDate, end: LocalDate): Float { var done = 0; var total = 0; var d = start; while (!d.isAfter(end)) { val (a,b) = counts(d); done += a; total += b; d = d.plusDays(1) }; return if (total == 0) 0f else done.toFloat() / total }
    var d = LocalDate.ofEpochDay(first.coerceAtMost(today.toEpochDay())); var done = 0; var total = 0; var misses = 0
    while (!d.isAfter(today)) { val (a,b) = counts(d); done += a; total += b; if (b > 0) { if (a == b) { misses = 0 } else if (d != today) { misses++ } }; d = d.plusDays(1) }
    val weekly = (6 downTo 0).map { rate(today.minusDays(it.toLong()), today.minusDays(it.toLong())) }
    val monthly = (5 downTo 0).map { val end = today.minusDays((it * 5).toLong()); rate(end.minusDays(4), end) }
    val per = active.associate { h -> var a = 0; var b = 0; var x = LocalDate.ofEpochDay(h.createdEpochDay.coerceAtMost(today.toEpochDay())); while (!x.isAfter(today)) { if (scheduled(h,x)) { b++; if (map[h.id to x.toEpochDay()]?.status == 1) a++ }; x = x.plusDays(1) }; h.id to (a to if (b == 0) 0 else a * 100 / b) }
    val statusMap = map.mapValues { it.value.status }
    val habitStreaks = active.map { h -> habitStreak(h, statusMap, today) }
    return Stats(done, if (total == 0) 0 else done * 100 / total,
        habitStreaks.maxOfOrNull { it.current } ?: 0, habitStreaks.maxOfOrNull { it.best } ?: 0,
        misses < 2, weekly, monthly, per)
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
