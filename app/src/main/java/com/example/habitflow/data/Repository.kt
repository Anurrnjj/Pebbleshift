package com.example.habitflow.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Repository(private val db: AppDatabase) {
    val habits = db.habits().observeHabits()
    val entries = db.habits().observeEntries()
    val tasks = db.tasks().observe()
    suspend fun saveHabit(h: Habit): Long = withContext(Dispatchers.IO) { db.habits().save(h) }
    suspend fun deleteHabit(h: Habit) = withContext(Dispatchers.IO) { db.habits().delete(h) }
    suspend fun cycle(id: Long, day: Long) = withContext(Dispatchers.IO) { db.withTransaction {
        when (db.habits().entry(id, day)?.status ?: 0) {
            0 -> db.habits().setEntry(HabitEntry(id, day, 1))
            1 -> db.habits().setEntry(HabitEntry(id, day, 2))
            else -> db.habits().clearEntry(id, day)
        }
    } }
    suspend fun saveTask(t: Task): Long = withContext(Dispatchers.IO) { db.tasks().save(t) }
    suspend fun deleteTask(t: Task) = withContext(Dispatchers.IO) { db.tasks().delete(t) }
}
