package com.example.habitflow.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Weekday mask uses ISO day numbers: Monday = bit 0, Sunday = bit 6.
@Entity data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "🌱",
    val note: String = "",
    val daysMask: Int = 127,
    val reminderMinutes: Int? = null,
    val createdEpochDay: Long = java.time.LocalDate.now().toEpochDay(),
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false,
    @ColumnInfo(defaultValue = "") val cue: String = "",
    @ColumnInfo(defaultValue = "") val identity: String = ""
)
@Entity(primaryKeys = ["habitId", "epochDay"], foreignKeys = [ForeignKey(entity = Habit::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE)], indices = [Index("habitId")])
data class HabitEntry(
    val habitId: Long,
    val epochDay: Long,
    val status: Int, // 1 DONE, 2 FAILED; absence is NONE
    val completedAt: Long? = null
)
@Entity data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val completed: Boolean = false,
    val dueAt: Long? = null,
    val reminderAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val createdEpochDay: Long = java.time.LocalDate.now().toEpochDay()
)
@Dao interface HabitDao {
    @Query("DELETE FROM Habit") suspend fun clearAll()
    @Query("SELECT * FROM Habit ORDER BY id DESC") fun observeHabits(): Flow<List<Habit>>
    @Query("SELECT * FROM HabitEntry") suspend fun allEntries(): List<HabitEntry>
    @Query("SELECT * FROM HabitEntry") fun observeEntries(): Flow<List<HabitEntry>>
    @Query("SELECT * FROM Habit") suspend fun all(): List<Habit>
    @Query("SELECT * FROM Habit WHERE id = :id") suspend fun get(id: Long): Habit?
    @Upsert suspend fun save(habit: Habit): Long
    @Delete suspend fun delete(habit: Habit)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setEntry(entry: HabitEntry)
    @Query("DELETE FROM HabitEntry WHERE habitId = :id AND epochDay = :day") suspend fun clearEntry(id: Long, day: Long)
    @Query("SELECT * FROM HabitEntry WHERE habitId = :id AND epochDay = :day") suspend fun entry(id: Long, day: Long): HabitEntry?
}
@Dao interface TaskDao {
    @Query("DELETE FROM Task") suspend fun clearAll()
    @Query("SELECT * FROM Task ORDER BY COALESCE(dueAt, 9223372036854775807), id DESC") fun observe(): Flow<List<Task>>
    @Query("SELECT * FROM Task") suspend fun all(): List<Task>
    @Query("SELECT * FROM Task WHERE completed = 0") suspend fun active(): List<Task>
    @Query("SELECT * FROM Task WHERE id = :id") suspend fun get(id: Long): Task?
    @Upsert suspend fun save(task: Task): Long
    @Delete suspend fun delete(task: Task)
}
@Database(entities = [Habit::class, HabitEntry::class, Task::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() { abstract fun habits(): HabitDao; abstract fun tasks(): TaskDao }
