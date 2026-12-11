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
            db.tasks().save(resolved)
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
