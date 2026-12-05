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
    private val completionMutex = Mutex()
    val habits = repo.habits.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entries = repo.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val streaks = combine(repo.habits, repo.entries) { habits, entries ->
        val lookup = entries.associate { (it.habitId to it.epochDay) to it.status }
        val today = LocalDate.now()
        habits.associate { it.id to habitStreak(it, lookup, today) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val stats = combine(repo.habits, repo.entries) { h, e -> calculateStats(h, e) }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Stats())
    fun setDone(id: Long, day: Long, done: Boolean) { if (day <= LocalDate.now().toEpochDay()) viewModelScope.launch { completionMutex.withLock { repo.setDone(id, day, done) } } }
    fun saveHabit(h: Habit) { viewModelScope.launch { val id = repo.saveHabit(h); application.reminders.habit(h.copy(id = if (h.id == 0L) id else h.id)) } }
    fun deleteHabit(h: Habit) { viewModelScope.launch { repo.deleteHabit(h); application.reminders.cancel("habit", h.id) } }
    fun saveTask(t: Task) { viewModelScope.launch { val id = repo.saveTask(t); application.reminders.task(t.copy(id = if (t.id == 0L) id else t.id)) } }
    fun deleteTask(t: Task) { viewModelScope.launch { repo.deleteTask(t); application.reminders.cancel("task", t.id) } }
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
fun calculateStats(habits: List<Habit>, entries: List<HabitEntry>): Stats {
    val today = LocalDate.now(); val map = entries.associateBy { it.habitId to it.epochDay }
    val first = habits.minOfOrNull { it.createdEpochDay } ?: today.toEpochDay()
    fun counts(day: LocalDate): Pair<Int, Int> { val hs = habits.filter { !it.archived && scheduled(it, day) }; return hs.count { map[it.id to day.toEpochDay()]?.status == 1 } to hs.size }
    fun rate(start: LocalDate, end: LocalDate): Float { var done = 0; var total = 0; var d = start; while (!d.isAfter(end)) { val (a,b) = counts(d); done += a; total += b; d = d.plusDays(1) }; return if (total == 0) 0f else done.toFloat() / total }
    var d = LocalDate.ofEpochDay(first.coerceAtMost(today.toEpochDay())); var done = 0; var total = 0; var streak = 0; var best = 0; var misses = 0; var twice = false
    while (!d.isAfter(today)) { val (a,b) = counts(d); done += a; total += b; if (b > 0) { if (a == b) { streak++; best = maxOf(best, streak); misses = 0 } else if (d != today) { streak = 0; misses++; if (misses >= 2) twice = true } }; d = d.plusDays(1) }
    val weekly = (6 downTo 0).map { rate(today.minusDays(it.toLong()), today.minusDays(it.toLong())) }
    val monthly = (5 downTo 0).map { val end = today.minusDays((it * 5).toLong()); rate(end.minusDays(4), end) }
    val per = habits.associate { h -> var a = 0; var b = 0; var x = LocalDate.ofEpochDay(h.createdEpochDay.coerceAtMost(today.toEpochDay())); while (!x.isAfter(today)) { if (scheduled(h,x)) { b++; if (map[h.id to x.toEpochDay()]?.status == 1) a++ }; x = x.plusDays(1) }; h.id to (a to if (b == 0) 0 else a * 100 / b) }
    return Stats(done, if (total == 0) 0 else done * 100 / total, streak, best, !twice, weekly, monthly, per)
}
