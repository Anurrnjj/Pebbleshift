package com.example.habitflow.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.habitflow.HabitApp
import com.example.habitflow.data.BookAnnotation
import com.example.habitflow.data.PdfBook
import com.example.habitflow.data.ReadingSession
import com.example.habitflow.reader.ImportedPdfMeta
import com.example.habitflow.reader.MAX_TIMER_MINUTES
import com.example.habitflow.reader.MIN_LOGGABLE_SESSION_SECONDS
import com.example.habitflow.reader.MIN_TIMER_MINUTES
import com.example.habitflow.reader.PdfStorage
import com.example.habitflow.reader.ReaderPaperTheme
import com.example.habitflow.reader.ReadingStats
import com.example.habitflow.reader.TimerMode
import com.example.habitflow.reader.calculateReadingStats
import com.example.habitflow.reader.clampPageIndex
import com.example.habitflow.reader.computeTimerElapsedSeconds
import com.example.habitflow.reader.computeTimerProgress
import com.example.habitflow.reader.computeTimerRemainingSeconds
import com.example.habitflow.reader.formatTimerClock
import com.example.habitflow.reader.toggleBookmarkedPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

private const val READER_PREFS_NAME = "reader_prefs"
private const val KEY_PAPER_THEME = "paper_theme"
private const val KEY_TIMER_MODE = "timer_mode"
private const val KEY_TIMER_MINUTES = "timer_minutes"
private const val KEY_LINKED_HABIT_ID = "linked_habit_id"
private const val KEY_AUTO_COMPLETE_HABIT = "auto_complete_habit"
private const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"

data class ReaderPreferences(
    val paperTheme: ReaderPaperTheme = ReaderPaperTheme.LIGHT,
    val defaultTimerMode: TimerMode = TimerMode.COUNTDOWN,
    val defaultTimerMinutes: Int = 15,
    val linkedHabitId: Long? = null,
    val autoCompleteLinkedHabit: Boolean = true,
    val keepScreenAwake: Boolean = true
)

data class TimerCompletionEvent(
    val eventId: Long,
    val bookId: Long?,
    val bookTitle: String,
    val durationSeconds: Long,
    val targetSeconds: Long?,
    val completedGoal: Boolean,
    val pagesRead: Int,
    val autoCompletedHabitName: String?
)

data class ReadingTimerState(
    val activeBookId: Long? = null,
    val activeBookTitle: String = "",
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val targetMinutes: Int = 15,
    val targetSeconds: Long = 15 * 60L,
    val baseElapsedMs: Long = 0L,
    val startedAtRealtimeMs: Long? = null,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val remainingSeconds: Long = 15 * 60L,
    val pagesVisited: Set<Int> = emptySet(),
    val lastCompletion: TimerCompletionEvent? = null
) {
    val isActive: Boolean get() = isRunning || isPaused
    val displayClock: String
        get() = formatTimerClock(if (mode == TimerMode.COUNTDOWN) remainingSeconds else elapsedSeconds)
    val progress: Float
        get() = computeTimerProgress(mode, targetSeconds, elapsedSeconds)
}

class ReaderViewModel(app: Application) : AndroidViewModel(app) {
    private val application = app as HabitApp
    private val repo = application.repository
    private val prefs = app.getSharedPreferences(READER_PREFS_NAME, Context.MODE_PRIVATE)
    private val todayFlow = MutableStateFlow(LocalDate.now())

    private val booksSource =
        repo.books.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val books: StateFlow<List<PdfBook>> =
        booksSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val booksLoaded: StateFlow<Boolean> =
        booksSource.map { true }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val annotationCounts: StateFlow<Map<Long, Int>> =
        repo.annotationCounts
            .map { rows -> rows.associate { it.bookId to it.count } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val sessionsSource =
        repo.readingSessions.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val readingSessions: StateFlow<List<ReadingSession>> =
        sessionsSource.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingStats: StateFlow<ReadingStats> =
        combine(sessionsSource, todayFlow) { sessions, day ->
            calculateReadingStats(sessions, day)
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReadingStats())

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    private val initialPrefs = loadPreferences()
    private val _preferences = MutableStateFlow(initialPrefs)
    val preferences: StateFlow<ReaderPreferences> = _preferences.asStateFlow()

    private val _timerState = MutableStateFlow(
        ReadingTimerState(
            mode = initialPrefs.defaultTimerMode,
            targetMinutes = initialPrefs.defaultTimerMinutes,
            targetSeconds = initialPrefs.defaultTimerMinutes * 60L,
            remainingSeconds = initialPrefs.defaultTimerMinutes * 60L
        )
    )
    val timerState: StateFlow<ReadingTimerState> = _timerState.asStateFlow()

    private var tickJob: Job? = null
    private var completionCounter = 0L
    private val progressMutex = Mutex()
    private val pendingProgress = ConcurrentHashMap<Long, Pair<Int, Long>>()
    private val bookmarkMutex = Mutex()

    private fun loadPreferences(): ReaderPreferences {
        val rawHabitId = prefs.getLong(KEY_LINKED_HABIT_ID, -1L)
        val minutes = prefs.getInt(KEY_TIMER_MINUTES, 15).coerceIn(MIN_TIMER_MINUTES, MAX_TIMER_MINUTES)
        return ReaderPreferences(
            paperTheme = ReaderPaperTheme.fromId(prefs.getString(KEY_PAPER_THEME, null)),
            defaultTimerMode = TimerMode.fromId(prefs.getString(KEY_TIMER_MODE, null)),
            defaultTimerMinutes = minutes,
            linkedHabitId = if (rawHabitId > 0L) rawHabitId else null,
            autoCompleteLinkedHabit = prefs.getBoolean(KEY_AUTO_COMPLETE_HABIT, true),
            keepScreenAwake = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, true)
        )
    }

    fun refreshDate() {
        val now = LocalDate.now()
        if (todayFlow.value != now) todayFlow.value = now
        syncRunningTimerClock()
    }

    fun observeAnnotations(bookId: Long): Flow<List<BookAnnotation>> =
        repo.observeAnnotations(bookId)

    fun setPaperTheme(theme: ReaderPaperTheme) {
        _preferences.update { it.copy(paperTheme = theme) }
        prefs.edit().putString(KEY_PAPER_THEME, theme.id).apply()
    }

    fun setDefaultTimerConfig(mode: TimerMode, minutes: Int) {
        val safeMinutes = minutes.coerceIn(MIN_TIMER_MINUTES, MAX_TIMER_MINUTES)
        _preferences.update {
            it.copy(
                defaultTimerMode = mode,
                defaultTimerMinutes = safeMinutes
            )
        }
        prefs.edit()
            .putString(KEY_TIMER_MODE, mode.id)
            .putInt(KEY_TIMER_MINUTES, safeMinutes)
            .apply()
        val secs = safeMinutes * 60L
        _timerState.update { current ->
            if (!current.isActive) {
                current.copy(
                    mode = mode,
                    targetMinutes = safeMinutes,
                    targetSeconds = secs,
                    elapsedSeconds = 0L,
                    remainingSeconds = secs
                )
            } else {
                current
            }
        }
    }

    fun setLinkedHabit(habitId: Long?) {
        _preferences.update { it.copy(linkedHabitId = habitId) }
        prefs.edit().putLong(KEY_LINKED_HABIT_ID, habitId ?: -1L).apply()
    }

    fun setAutoCompleteLinkedHabit(enabled: Boolean) {
        _preferences.update { it.copy(autoCompleteLinkedHabit = enabled) }
        prefs.edit().putBoolean(KEY_AUTO_COMPLETE_HABIT, enabled).apply()
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        _preferences.update { it.copy(keepScreenAwake = enabled) }
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_AWAKE, enabled).apply()
    }

    fun importPdf(uri: Uri, onResult: (Result<PdfBook>) -> Unit) {
        if (!_importing.compareAndSet(false, true)) return
        viewModelScope.launch {
            var importedMeta: ImportedPdfMeta? = null
            try {
                val meta = PdfStorage.importFromUri(application, uri)
                importedMeta = meta
                val now = System.currentTimeMillis()
                val book = PdfBook(
                    title = meta.title,
                    fileName = meta.fileName,
                    storagePath = meta.storagePath,
                    coverPath = meta.coverPath,
                    pageCount = meta.pageCount,
                    currentPage = 0,
                    fileSizeBytes = meta.fileSizeBytes,
                    addedAt = now,
                    lastReadAt = now
                )
                val newId = repo.insertBook(book)
                importedMeta = null
                onResult(Result.success(book.copy(id = newId)))
            } catch (e: CancellationException) {
                importedMeta?.let { meta ->
                    withContext(NonCancellable + Dispatchers.IO) {
                        PdfStorage.deleteBookFiles(application, meta.storagePath, meta.coverPath)
                    }
                }
                throw e
            } catch (t: Throwable) {
                importedMeta?.let { meta ->
                    withContext(NonCancellable + Dispatchers.IO) {
                        PdfStorage.deleteBookFiles(application, meta.storagePath, meta.coverPath)
                    }
                }
                onResult(Result.failure(t))
            } finally {
                _importing.value = false
            }
        }
    }

    private fun persistBookProgress(bookId: Long, clampedPage: Int) {
        pendingProgress[bookId] = clampedPage to System.currentTimeMillis()
        viewModelScope.launch {
            progressMutex.withLock {
                val pending = pendingProgress.remove(bookId) ?: return@withLock
                repo.updateBookProgress(bookId, pending.first, pending.second)
            }
        }
    }

    fun updateCurrentPage(bookId: Long, pageIndex: Int, pageCount: Int) {
        val clamped = clampPageIndex(pageIndex, pageCount)
        recordPageVisit(bookId, clamped)
        persistBookProgress(bookId, clamped)
    }

    fun touchLastRead(bookId: Long, pageIndex: Int, pageCount: Int) {
        val clamped = clampPageIndex(pageIndex, pageCount)
        persistBookProgress(bookId, clamped)
    }

    fun toggleBookmark(book: PdfBook, pageIndex: Int) {
        viewModelScope.launch {
            bookmarkMutex.withLock {
                val latest = repo.getBook(book.id) ?: return@withLock
                val next = toggleBookmarkedPage(latest.bookmarkedPages, pageIndex, latest.pageCount)
                repo.updateBookBookmarks(latest.id, next)
            }
        }
    }

    fun renameBook(bookId: Long, newTitle: String) {
        val cleaned = newTitle.trim().take(120)
        if (cleaned.isEmpty()) return
        _timerState.update { timer ->
            if (timer.activeBookId == bookId) timer.copy(activeBookTitle = cleaned) else timer
        }
        viewModelScope.launch {
            repo.renameBook(bookId, cleaned)
        }
    }

    fun deleteBook(book: PdfBook) {
        if (_timerState.value.activeBookId == book.id) {
            resetTimer()
        }
        pendingProgress.remove(book.id)
        viewModelScope.launch {
            repo.deleteBook(book.id)
            withContext(Dispatchers.IO) {
                PdfStorage.deleteBookFiles(application, book.storagePath, book.coverPath)
            }
        }
    }

    fun addAnnotation(
        bookId: Long,
        pageIndex: Int,
        kind: Int,
        shape: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        colorArgb: Long,
        note: String = "",
        onInserted: (Long) -> Unit = {}
    ) {
        if (!left.isFinite() || !top.isFinite() || !right.isFinite() || !bottom.isFinite()) return
        val clampedL = left.coerceIn(0f, 1f)
        val clampedR = right.coerceIn(0f, 1f)
        val clampedT = top.coerceIn(0f, 1f)
        val clampedB = bottom.coerceIn(0f, 1f)
        viewModelScope.launch {
            try {
                val id = repo.insertAnnotation(
                    BookAnnotation(
                        bookId = bookId,
                        pageIndex = pageIndex,
                        kind = kind,
                        shape = shape,
                        left = minOf(clampedL, clampedR),
                        top = minOf(clampedT, clampedB),
                        right = maxOf(clampedL, clampedR),
                        bottom = maxOf(clampedT, clampedB),
                        colorArgb = colorArgb,
                        note = note.trim(),
                        createdAt = System.currentTimeMillis()
                    )
                )
                if (id > 0L) onInserted(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    fun updateAnnotation(annotation: BookAnnotation) {
        viewModelScope.launch {
            repo.updateAnnotation(annotation.copy(note = annotation.note.trim()))
        }
    }

    fun deleteAnnotation(annotationId: Long) {
        viewModelScope.launch {
            repo.deleteAnnotation(annotationId)
        }
    }

    fun startTimer(
        book: PdfBook,
        currentPage: Int,
        mode: TimerMode,
        targetMinutes: Int
    ) {
        val safeMinutes = targetMinutes.coerceIn(MIN_TIMER_MINUTES, MAX_TIMER_MINUTES)
        val targetSecs = safeMinutes * 60L
        _preferences.update {
            it.copy(
                defaultTimerMode = mode,
                defaultTimerMinutes = safeMinutes
            )
        }
        prefs.edit()
            .putString(KEY_TIMER_MODE, mode.id)
            .putInt(KEY_TIMER_MINUTES, safeMinutes)
            .apply()

        val nowRt = SystemClock.elapsedRealtime()
        tickJob?.cancel()
        _timerState.value = ReadingTimerState(
            activeBookId = book.id,
            activeBookTitle = book.title,
            mode = mode,
            targetMinutes = safeMinutes,
            targetSeconds = targetSecs,
            baseElapsedMs = 0L,
            startedAtRealtimeMs = nowRt,
            isRunning = true,
            isPaused = false,
            elapsedSeconds = 0L,
            remainingSeconds = targetSecs,
            pagesVisited = setOf(clampPageIndex(currentPage, book.pageCount)),
            lastCompletion = null
        )
        launchTicker()
    }

    fun pauseTimer() {
        val state = _timerState.value
        if (!state.isRunning) return
        val nowRt = SystemClock.elapsedRealtime()
        val delta = state.startedAtRealtimeMs?.let { (nowRt - it).coerceAtLeast(0L) } ?: 0L
        val totalMs = state.baseElapsedMs + delta
        val elapsedSecs = (totalMs / 1000L).coerceAtLeast(0L)
        if (state.mode == TimerMode.COUNTDOWN && elapsedSecs >= state.targetSeconds && state.targetSeconds > 0L) {
            syncRunningTimerClock()
            return
        }
        tickJob?.cancel()
        tickJob = null
        _timerState.update { cur ->
            if (!cur.isRunning) cur
            else cur.copy(
                baseElapsedMs = totalMs,
                startedAtRealtimeMs = null,
                isRunning = false,
                isPaused = true,
                elapsedSeconds = elapsedSecs,
                remainingSeconds = computeTimerRemainingSeconds(cur.targetSeconds, elapsedSecs)
            )
        }
    }

    fun resumeTimer() {
        val state = _timerState.value
        if (!state.isPaused) return
        val nowRt = SystemClock.elapsedRealtime()
        _timerState.update { cur ->
            if (!cur.isPaused) cur
            else cur.copy(
                startedAtRealtimeMs = nowRt,
                isRunning = true,
                isPaused = false
            )
        }
        launchTicker()
    }

    fun resetTimer() {
        tickJob?.cancel()
        tickJob = null
        val pref = _preferences.value
        val secs = pref.defaultTimerMinutes * 60L
        _timerState.value = ReadingTimerState(
            mode = pref.defaultTimerMode,
            targetMinutes = pref.defaultTimerMinutes,
            targetSeconds = secs,
            remainingSeconds = secs,
            lastCompletion = null
        )
    }

    fun stopAndSaveSession(onResult: (savedSeconds: Long) -> Unit = {}) {
        val state = _timerState.value
        if (!state.isActive) {
            onResult(0L)
            return
        }
        tickJob?.cancel()
        tickJob = null
        val nowRt = SystemClock.elapsedRealtime()
        val elapsed = computeTimerElapsedSeconds(state.baseElapsedMs, state.startedAtRealtimeMs, nowRt)
        val completedGoal = state.mode == TimerMode.COUNTDOWN && elapsed >= state.targetSeconds && state.targetSeconds > 0L
        val finalDuration = if (state.mode == TimerMode.COUNTDOWN && completedGoal) state.targetSeconds else elapsed
        val pagesCount = state.pagesVisited.size.coerceAtLeast(1)

        val pref = _preferences.value
        val idleSecs = pref.defaultTimerMinutes * 60L
        _timerState.value = ReadingTimerState(
            mode = pref.defaultTimerMode,
            targetMinutes = pref.defaultTimerMinutes,
            targetSeconds = idleSecs,
            remainingSeconds = idleSecs,
            lastCompletion = null
        )

        if (finalDuration < MIN_LOGGABLE_SESSION_SECONDS) {
            onResult(0L)
            return
        }

        finalizeSessionPersistence(
            bookId = state.activeBookId,
            bookTitle = state.activeBookTitle.ifBlank { "Reading session" },
            durationSeconds = finalDuration,
            targetSeconds = if (state.mode == TimerMode.COUNTDOWN) state.targetSeconds else null,
            completedGoal = completedGoal,
            pagesRead = pagesCount,
            showCompletionDialog = completedGoal || state.mode == TimerMode.STOPWATCH
        )
        onResult(finalDuration)
    }

    fun recordPageVisit(bookId: Long, pageIndex: Int) {
        _timerState.update { state ->
            if (state.isActive && state.activeBookId == bookId && pageIndex !in state.pagesVisited) {
                state.copy(pagesVisited = state.pagesVisited + pageIndex)
            } else {
                state
            }
        }
    }

    fun clearCompletionEvent() {
        _timerState.update { state ->
            if (state.lastCompletion != null) state.copy(lastCompletion = null) else state
        }
    }

    private fun launchTicker() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                val state = _timerState.value
                if (!state.isRunning) break
                val nowRt = SystemClock.elapsedRealtime()
                val runningDelta = state.startedAtRealtimeMs?.let { (nowRt - it).coerceAtLeast(0L) } ?: 0L
                val totalMs = state.baseElapsedMs.coerceAtLeast(0L) + runningDelta
                val waitMs = (1000L - (totalMs % 1000L)).coerceIn(50L, 1000L) + 15L
                delay(waitMs)
                if (!syncRunningTimerClock()) break
            }
        }
    }

    /** Returns true while the timer continues running, false if stopped or completed. */
    private fun syncRunningTimerClock(): Boolean {
        val state = _timerState.value
        if (!state.isRunning) return false
        val nowRt = SystemClock.elapsedRealtime()
        val elapsed = computeTimerElapsedSeconds(state.baseElapsedMs, state.startedAtRealtimeMs, nowRt)
        if (state.mode == TimerMode.COUNTDOWN && elapsed >= state.targetSeconds && state.targetSeconds > 0L) {
            tickJob?.cancel()
            tickJob = null
            val pref = _preferences.value
            val idleSecs = pref.defaultTimerMinutes * 60L
            val completedTitle = state.activeBookTitle.ifBlank { "Reading session" }
            val completedBookId = state.activeBookId
            val completedTarget = state.targetSeconds
            val pagesCount = state.pagesVisited.size.coerceAtLeast(1)

            _timerState.value = ReadingTimerState(
                mode = pref.defaultTimerMode,
                targetMinutes = pref.defaultTimerMinutes,
                targetSeconds = idleSecs,
                remainingSeconds = idleSecs,
                lastCompletion = null
            )

            finalizeSessionPersistence(
                bookId = completedBookId,
                bookTitle = completedTitle,
                durationSeconds = completedTarget,
                targetSeconds = completedTarget,
                completedGoal = true,
                pagesRead = pagesCount,
                showCompletionDialog = true
            )
            return false
        }

        val remaining = computeTimerRemainingSeconds(state.targetSeconds, elapsed)
        if (elapsed != state.elapsedSeconds || remaining != state.remainingSeconds) {
            _timerState.update { cur ->
                if (!cur.isRunning) cur
                else cur.copy(
                    elapsedSeconds = elapsed,
                    remainingSeconds = remaining
                )
            }
        }
        return true
    }

    private fun finalizeSessionPersistence(
        bookId: Long?,
        bookTitle: String,
        durationSeconds: Long,
        targetSeconds: Long?,
        completedGoal: Boolean,
        pagesRead: Int,
        showCompletionDialog: Boolean
    ) {
        viewModelScope.launch {
            try {
                val today = LocalDate.now()
                todayFlow.value = today
                val todayEpoch = today.toEpochDay()
                val nowMs = System.currentTimeMillis()
                val resolvedBookId = bookId?.takeIf { repo.getBook(it) != null }
                repo.logReadingSession(
                    ReadingSession(
                        bookId = resolvedBookId,
                        bookTitle = bookTitle,
                        epochDay = todayEpoch,
                        durationSeconds = durationSeconds,
                        targetSeconds = targetSeconds,
                        completedGoal = completedGoal,
                        pagesRead = pagesRead,
                        endedAt = nowMs
                    )
                )

                var autoCompletedName: String? = null
                val pref = _preferences.value
                val linkedId = pref.linkedHabitId
                if (completedGoal && pref.autoCompleteLinkedHabit && linkedId != null) {
                    val habit = repo.getHabit(linkedId)
                    if (habit != null && !habit.archived) {
                        repo.setDone(habit.id, todayEpoch, true)
                        withContext(Dispatchers.IO) {
                            application.reminders.dismissHabitForDay(habit.id, todayEpoch)
                        }
                        autoCompletedName = habit.name
                    }
                }

                if (showCompletionDialog) {
                    completionCounter++
                    val event = TimerCompletionEvent(
                        eventId = completionCounter,
                        bookId = resolvedBookId,
                        bookTitle = bookTitle,
                        durationSeconds = durationSeconds,
                        targetSeconds = targetSeconds,
                        completedGoal = completedGoal,
                        pagesRead = pagesRead,
                        autoCompletedHabitName = autoCompletedName
                    )
                    _timerState.update { cur -> cur.copy(lastCompletion = event) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    override fun onCleared() {
        tickJob?.cancel()
        super.onCleared()
    }
}
