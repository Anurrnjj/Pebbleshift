package com.example.habitflow.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class Repository(private val db: AppDatabase) {
    val habits = db.habits().observeHabits()
    val entries = db.habits().observeEntries()
    val tasks = db.tasks().observe()
    val books = db.reader().observeBooks()
    val annotationCounts = db.reader().observeAnnotationCounts()
    val readingSessions = db.reader().observeSessions()

    suspend fun saveHabit(h: Habit): Long = withContext(Dispatchers.IO) { db.habits().save(h) }
    suspend fun deleteHabit(h: Habit) = withContext(Dispatchers.IO) { db.habits().delete(h) }
    suspend fun getHabit(id: Long): Habit? = withContext(Dispatchers.IO) { db.habits().get(id) }
    suspend fun setDone(id: Long, day: Long, done: Boolean) = withContext(Dispatchers.IO) { db.withTransaction {
        if (done) {
            if (db.habits().get(id) != null) db.habits().setEntry(HabitEntry(id, day, 1, System.currentTimeMillis()))
        } else db.habits().clearEntry(id, day)
    } }
    suspend fun saveTask(t: Task): Long = withContext(Dispatchers.IO) { db.tasks().save(t) }
    suspend fun deleteTask(t: Task) = withContext(Dispatchers.IO) { db.tasks().delete(t) }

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
