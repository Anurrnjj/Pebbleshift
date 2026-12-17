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
    val status: Int, // 0 NONE (unchecked, preserving first completedAt), 1 DONE, 2 FAILED
    val completedAt: Long? = null
)
@Entity data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val completed: Boolean = false,
    val dueAt: Long? = null,
    val reminderAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val createdEpochDay: Long = java.time.LocalDate.now().toEpochDay(),
    val completedAt: Long? = null,
    val repeatStartEpochDay: Long? = null,
    val repeatEndEpochDay: Long? = null,
    @ColumnInfo(defaultValue = "127") val repeatDaysMask: Int = 127,
    @ColumnInfo(defaultValue = "1") val dailyTarget: Int = 1,
    @ColumnInfo(defaultValue = "") val dailyTimesMinutes: String = "",
    val repeatRemindOffsetMinutes: Int? = null
)

@Entity(
    primaryKeys = ["taskId", "epochDay", "slotIndex"],
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["taskId"], name = "index_TaskOccurrenceLog_taskId"),
        Index(value = ["epochDay"], name = "index_TaskOccurrenceLog_epochDay")
    ]
)
data class TaskOccurrenceLog(
    val taskId: Long,
    val epochDay: Long,
    val slotIndex: Int,
    val status: Int, // 0 NONE (unchecked, preserving first completedAt), 1 DONE
    val completedAt: Long? = null
)

object AnnotationKind {
    const val HIGHLIGHT = 0
    const val UNDERLINE = 1
}

object AnnotationShape {
    const val SENTENCE = 0
    const val PARAGRAPH = 1
}

@Entity data class PdfBook(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val fileName: String,
    val storagePath: String,
    val coverPath: String? = null,
    val pageCount: Int,
    val currentPage: Int = 0,
    val fileSizeBytes: Long = 0L,
    val addedAt: Long,
    val lastReadAt: Long,
    val totalReadSeconds: Long = 0L,
    val bookmarkedPages: String = ""
)

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = PdfBook::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookId"], name = "index_BookAnnotation_bookId"),
        Index(value = ["bookId", "pageIndex"], name = "index_BookAnnotation_bookId_pageIndex")
    ]
)
data class BookAnnotation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val pageIndex: Int,
    val kind: Int,
    val shape: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val colorArgb: Long,
    val note: String = "",
    val createdAt: Long
)

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = PdfBook::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["bookId"], name = "index_ReadingSession_bookId"),
        Index(value = ["epochDay"], name = "index_ReadingSession_epochDay")
    ]
)
data class ReadingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long? = null,
    val bookTitle: String,
    val epochDay: Long,
    val durationSeconds: Long,
    val targetSeconds: Long? = null,
    val completedGoal: Boolean = false,
    val pagesRead: Int = 0,
    val endedAt: Long
)

data class BookAnnotationCount(
    val bookId: Long,
    val count: Int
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
    @Query("DELETE FROM TaskOccurrenceLog") suspend fun clearAllLogs()
    @Query("SELECT * FROM Task ORDER BY COALESCE(dueAt, 9223372036854775807), id DESC") fun observe(): Flow<List<Task>>
    @Query("SELECT * FROM Task") suspend fun all(): List<Task>
    @Query("SELECT * FROM Task WHERE completed = 0") suspend fun active(): List<Task>
    @Query("SELECT * FROM Task WHERE id = :id") suspend fun get(id: Long): Task?
    @Upsert suspend fun save(task: Task): Long
    @Delete suspend fun delete(task: Task)

    @Query("SELECT * FROM TaskOccurrenceLog") fun observeLogs(): Flow<List<TaskOccurrenceLog>>
    @Query("SELECT * FROM TaskOccurrenceLog") suspend fun allLogs(): List<TaskOccurrenceLog>
    @Query("SELECT * FROM TaskOccurrenceLog WHERE taskId = :taskId AND epochDay = :epochDay")
    suspend fun logsForDay(taskId: Long, epochDay: Long): List<TaskOccurrenceLog>
    @Query("SELECT * FROM TaskOccurrenceLog WHERE taskId = :taskId AND epochDay = :epochDay AND slotIndex = :slotIndex")
    suspend fun log(taskId: Long, epochDay: Long, slotIndex: Int): TaskOccurrenceLog?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setLog(log: TaskOccurrenceLog)
    @Query("DELETE FROM TaskOccurrenceLog WHERE taskId = :taskId AND epochDay = :epochDay AND slotIndex = :slotIndex")
    suspend fun clearLog(taskId: Long, epochDay: Long, slotIndex: Int)
    @Query("DELETE FROM TaskOccurrenceLog WHERE taskId = :taskId AND slotIndex >= :dailyTarget")
    suspend fun pruneExcessSlotLogs(taskId: Long, dailyTarget: Int)
}
@Dao interface ReaderDao {
    @Query("SELECT * FROM PdfBook ORDER BY lastReadAt DESC, id DESC") fun observeBooks(): Flow<List<PdfBook>>
    @Query("SELECT * FROM PdfBook WHERE id = :id") suspend fun getBook(id: Long): PdfBook?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertBook(book: PdfBook): Long
    @Query("UPDATE PdfBook SET currentPage = :page, lastReadAt = :lastReadAt WHERE id = :id")
    suspend fun updateProgress(id: Long, page: Int, lastReadAt: Long)
    @Query("UPDATE PdfBook SET totalReadSeconds = totalReadSeconds + :deltaSeconds, lastReadAt = :lastReadAt WHERE id = :id")
    suspend fun addReadSeconds(id: Long, deltaSeconds: Long, lastReadAt: Long)
    @Query("UPDATE PdfBook SET bookmarkedPages = :bookmarks WHERE id = :id")
    suspend fun updateBookmarks(id: Long, bookmarks: String)
    @Query("UPDATE PdfBook SET title = :title WHERE id = :id")
    suspend fun renameBook(id: Long, title: String)
    @Query("DELETE FROM PdfBook WHERE id = :id")
    suspend fun deleteBook(id: Long)

    @Query("SELECT * FROM BookAnnotation WHERE bookId = :bookId ORDER BY pageIndex ASC, top ASC, createdAt ASC")
    fun observeAnnotations(bookId: Long): Flow<List<BookAnnotation>>
    @Query("SELECT bookId, COUNT(*) AS count FROM BookAnnotation GROUP BY bookId")
    fun observeAnnotationCounts(): Flow<List<BookAnnotationCount>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAnnotation(annotation: BookAnnotation): Long
    @Update suspend fun updateAnnotation(annotation: BookAnnotation)
    @Query("DELETE FROM BookAnnotation WHERE id = :id") suspend fun deleteAnnotation(id: Long)

    @Query("SELECT * FROM ReadingSession ORDER BY endedAt DESC")
    fun observeSessions(): Flow<List<ReadingSession>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSession(session: ReadingSession): Long
}
@Database(
    entities = [Habit::class, HabitEntry::class, Task::class, TaskOccurrenceLog::class, PdfBook::class, BookAnnotation::class, ReadingSession::class],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habits(): HabitDao
    abstract fun tasks(): TaskDao
    abstract fun reader(): ReaderDao
}
