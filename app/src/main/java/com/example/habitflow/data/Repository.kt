package com.example.habitflow.data

import android.content.Context
import androidx.room.withTransaction
import com.example.habitflow.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class Repository(
    private val db: AppDatabase,
    private val appContext: Context? = null
) {
    val habits = db.habits().observeHabits()
    val entries = db.habits().observeEntries()
    val tasks = db.tasks().observe()
    val taskLogs = db.tasks().observeLogs()
    val books = db.reader().observeBooks()
    val annotationCounts = db.reader().observeAnnotationCounts()
    val readingSessions = db.reader().observeSessions()

    suspend fun saveHabit(h: Habit): Long = withContext(Dispatchers.IO) {
        val id = db.habits().save(h)
        appContext?.let(WidgetUpdater::refreshHabits)
        id
    }
    suspend fun deleteHabit(h: Habit) = withContext(Dispatchers.IO) {
        db.habits().delete(h)
        appContext?.let(WidgetUpdater::refreshHabits)
    }
    suspend fun getHabit(id: Long): Habit? = withContext(Dispatchers.IO) { db.habits().get(id) }
    suspend fun setDone(
        id: Long,
        day: Long,
        done: Boolean,
        refreshWidgets: Boolean = true
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            if (done && db.habits().get(id) == null) return@withTransaction
            val existing = db.habits().entry(id, day)
            val next = nextHabitEntryOnToggle(
                existing = existing,
                habitId = id,
                epochDay = day,
                done = done,
                nowMillis = System.currentTimeMillis()
            )
            if (next != null) {
                db.habits().setEntry(next)
            } else {
                db.habits().clearEntry(id, day)
            }
        }
        if (refreshWidgets) {
            appContext?.let(WidgetUpdater::refreshHabits)
        }
    }
    suspend fun saveTask(t: Task, refreshWidgets: Boolean = true): Long = withContext(Dispatchers.IO) {
        val id = db.withTransaction {
            val existing = if (t.id != 0L) db.tasks().get(t.id) else null
            val resolved = reconcileTaskCompletion(
                incoming = t,
                existing = existing,
                nowMillis = System.currentTimeMillis()
            )
            val savedId = db.tasks().save(resolved)
            val targetId = if (resolved.id != 0L) resolved.id else savedId
            if (resolved.isRecurring) {
                db.tasks().pruneExcessSlotLogs(targetId, resolved.effectiveDailyTarget)
            }
            targetId
        }
        if (refreshWidgets) {
            appContext?.let(WidgetUpdater::refreshTasks)
        }
        id
    }
    suspend fun deleteTask(t: Task) = withContext(Dispatchers.IO) {
        db.tasks().delete(t)
        appContext?.let(WidgetUpdater::refreshTasks)
    }
    suspend fun setTaskSlotDone(
        taskId: Long,
        epochDay: Long,
        slotIndex: Int,
        done: Boolean,
        refreshWidgets: Boolean = true
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val task = db.tasks().get(taskId) ?: return@withTransaction
            if (slotIndex !in 0 until task.effectiveDailyTarget) return@withTransaction
            val existing = db.tasks().log(taskId, epochDay, slotIndex)
            val next = nextTaskOccurrenceLogOnToggle(
                existing = existing,
                taskId = taskId,
                epochDay = epochDay,
                slotIndex = slotIndex,
                done = done,
                nowMillis = System.currentTimeMillis()
            )
            if (next != null) {
                db.tasks().setLog(next)
            } else {
                db.tasks().clearLog(taskId, epochDay, slotIndex)
            }
        }
        if (refreshWidgets) {
            appContext?.let(WidgetUpdater::refreshTasks)
        }
    }
    /**
     * Quick single-tap progression for a recurring task on [epochDay]:
     * checks off the next pending slot, or clears all slots if all are already done.
     * Returns true if a slot was marked done, false if the day was reset.
     */
    suspend fun toggleNextTaskSlot(
        task: Task,
        epochDay: Long,
        refreshWidgets: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        val markedDone = db.withTransaction {
            val current = db.tasks().get(task.id) ?: return@withTransaction false
            val target = current.effectiveDailyTarget
            val existingBySlot = db.tasks().logsForDay(current.id, epochDay).associateBy { it.slotIndex }
            val nextPending = (0 until target).firstOrNull { existingBySlot[it]?.status != 1 }
            val now = System.currentTimeMillis()
            if (nextPending != null) {
                val next = nextTaskOccurrenceLogOnToggle(
                    existing = existingBySlot[nextPending],
                    taskId = current.id,
                    epochDay = epochDay,
                    slotIndex = nextPending,
                    done = true,
                    nowMillis = now
                )
                if (next != null) db.tasks().setLog(next)
                true
            } else {
                for (slot in 0 until target) {
                    val next = nextTaskOccurrenceLogOnToggle(
                        existing = existingBySlot[slot],
                        taskId = current.id,
                        epochDay = epochDay,
                        slotIndex = slot,
                        done = false,
                        nowMillis = now
                    )
                    if (next != null) db.tasks().setLog(next) else db.tasks().clearLog(current.id, epochDay, slot)
                }
                false
            }
        }
        if (refreshWidgets) {
            appContext?.let(WidgetUpdater::refreshTasks)
        }
        markedDone
    }

    fun observeAnnotations(bookId: Long): Flow<List<BookAnnotation>> = db.reader().observeAnnotations(bookId)
    suspend fun insertBook(book: PdfBook): Long = withContext(Dispatchers.IO) { db.reader().insertBook(book) }
    suspend fun getBook(id: Long): PdfBook? = withContext(Dispatchers.IO) { db.reader().getBook(id) }
    suspend fun updateBookProgress(id: Long, page: Int, lastReadAt: Long = System.currentTimeMillis()) =
        withContext(Dispatchers.IO) { db.reader().updateProgress(id, page, lastReadAt) }
    suspend fun updateBookBookmarks(id: Long, bookmarks: String) =
        withContext(Dispatchers.IO) { db.reader().updateBookmarks(id, bookmarks) }
    suspend fun renameBook(id: Long, title: String) =
        withContext(Dispatchers.IO) { db.reader().renameBook(id, title) }
    suspend fun deleteBook(id: Long) =
        withContext(Dispatchers.IO) { db.reader().deleteBook(id) }
    suspend fun insertAnnotation(annotation: BookAnnotation): Long =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                if (db.reader().getBook(annotation.bookId) != null) {
                    db.reader().insertAnnotation(annotation)
                } else {
                    -1L
                }
            }
        }
    suspend fun updateAnnotation(annotation: BookAnnotation) =
        withContext(Dispatchers.IO) { db.reader().updateAnnotation(annotation) }
    suspend fun deleteAnnotation(id: Long) =
        withContext(Dispatchers.IO) { db.reader().deleteAnnotation(id) }
    suspend fun logReadingSession(session: ReadingSession) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val validBookId = session.bookId?.takeIf { db.reader().getBook(it) != null }
            db.reader().insertSession(
                if (validBookId == session.bookId) session else session.copy(bookId = null)
            )
            if (validBookId != null && session.durationSeconds > 0L) {
                db.reader().addReadSeconds(validBookId, session.durationSeconds, session.endedAt)
            }
        }
    }
}
