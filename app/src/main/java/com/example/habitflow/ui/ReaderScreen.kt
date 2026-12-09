package com.example.habitflow.ui

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habitflow.R
import com.example.habitflow.data.AnnotationKind
import com.example.habitflow.data.AnnotationShape
import com.example.habitflow.data.BookAnnotation
import com.example.habitflow.data.Habit
import com.example.habitflow.data.PdfBook
import com.example.habitflow.reader.MAX_TIMER_MINUTES
import com.example.habitflow.reader.MIN_TIMER_MINUTES
import com.example.habitflow.reader.PdfStorage
import com.example.habitflow.reader.ReadingStats
import com.example.habitflow.reader.TimerMode
import com.example.habitflow.reader.clampPageIndex
import com.example.habitflow.reader.formatAnnotationsExport
import com.example.habitflow.reader.formatFileSize
import com.example.habitflow.reader.formatReadingDuration
import com.example.habitflow.reader.formatTimerClock
import com.example.habitflow.reader.readerHighlightSwatches
import com.example.habitflow.reader.readerTimerPresetsMinutes
import com.example.habitflow.reader.readingProgressFraction
import com.example.habitflow.reader.readingProgressPercent
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val shortDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

private fun formatLastReadLabel(epochMillis: Long, today: LocalDate): String {
    if (epochMillis <= 0L) return "Not opened yet"
    val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, today)
    return when {
        days <= 0L -> "Read today"
        days == 1L -> "Yesterday"
        days < 7L -> "${days}d ago"
        else -> date.format(shortDateFmt)
    }
}

@Composable
private fun readerFieldColors(): TextFieldColors {
    val palette = PebbleTheme.palette
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.pureWhite,
        unfocusedTextColor = palette.pureWhite,
        focusedContainerColor = Color.White.copy(alpha = 0.07f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
        focusedBorderColor = palette.accentOrange,
        unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
        focusedLabelColor = palette.accentAmber,
        unfocusedLabelColor = palette.textSecondary,
        focusedPlaceholderColor = palette.textMuted,
        unfocusedPlaceholderColor = palette.textMuted,
        cursorColor = palette.accentOrange
    )
}

@Composable
fun ReaderOverlayScreen(
    habitVm: HabitViewModel,
    readerVm: ReaderViewModel,
    backHandlerEnabled: Boolean,
    onCreateReadingHabit: (Habit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val haptic = LocalHapticFeedback.current
    val settingsPrefs = remember(appContext) { appContext.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    val books by readerVm.books.collectAsStateWithLifecycle()
    val booksLoaded by readerVm.booksLoaded.collectAsStateWithLifecycle()
    val annotationCounts by readerVm.annotationCounts.collectAsStateWithLifecycle()
    val readingStats by readerVm.readingStats.collectAsStateWithLifecycle()
    val completion by remember(readerVm) {
        readerVm.timerState.map { it.lastCompletion }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val preferences by readerVm.preferences.collectAsStateWithLifecycle()
    val importing by readerVm.importing.collectAsStateWithLifecycle()
    val habits by habitVm.habits.collectAsStateWithLifecycle()
    val today by habitVm.today.collectAsStateWithLifecycle()
    val activeHabits = remember(habits) { habits.filterNot { it.archived } }

    var openBookId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(openBookId, books, booksLoaded) {
        if (booksLoaded && openBookId != null && books.none { it.id == openBookId }) {
            openBookId = null
        }
    }

    // Play the existing gentle completion chime when a reading timer goal finishes.
    var soundPool by remember { mutableStateOf<SoundPool?>(null) }
    var soundId by remember { mutableIntStateOf(0) }
    var soundReady by remember { mutableStateOf(false) }
    DisposableEffect(appContext) {
        val pool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            val expected = soundId
            if (status == 0 && sampleId != 0 && (expected == 0 || sampleId == expected)) {
                soundReady = true
            }
        }
        val loadedId = pool.load(appContext, R.raw.task_complete, 1)
        soundId = loadedId
        soundPool = pool
        onDispose {
            soundReady = false
            soundId = 0
            soundPool = null
            pool.setOnLoadCompleteListener(null)
            pool.release()
        }
    }

    var lastHapticEventId by rememberSaveable { mutableLongStateOf(0L) }
    var lastSoundEventId by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(completion?.eventId) {
        val ev = completion ?: return@LaunchedEffect
        if (ev.eventId != lastHapticEventId) {
            lastHapticEventId = ev.eventId
            if (settingsPrefs.getBoolean("haptics", true)) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
    LaunchedEffect(completion?.eventId, soundReady) {
        val ev = completion ?: return@LaunchedEffect
        val pool = soundPool
        if (pool != null && soundReady && soundId != 0 && ev.eventId != lastSoundEventId) {
            lastSoundEventId = ev.eventId
            if (settingsPrefs.getBoolean("sound", true)) {
                runCatching { pool.play(soundId, 0.7f, 0.7f, 1, 0, 1f) }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = openBookId,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally { it / 5 } + fadeIn()).togetherWith(fadeOut())
                } else {
                    fadeIn().togetherWith(slideOutHorizontally { it / 5 } + fadeOut())
                }
            },
            label = "library-reader-switch"
        ) { targetBookId ->
            val currentBook = remember(targetBookId, books) {
                if (targetBookId == null) null else books.firstOrNull { it.id == targetBookId }
            }
            if (currentBook != null) {
                PdfBookReaderView(
                    book = currentBook,
                    readerVm = readerVm,
                    activeHabits = activeHabits,
                    preferences = preferences,
                    readingStats = readingStats,
                    backHandlerEnabled = backHandlerEnabled && openBookId == targetBookId,
                    onCreateReadingHabit = onCreateReadingHabit,
                    onBack = { openBookId = null }
                )
            } else {
                ReaderLibraryScreen(
                    books = books,
                    annotationCounts = annotationCounts,
                    readingStats = readingStats,
                    timerStateFlow = readerVm.timerState,
                    preferences = preferences,
                    activeHabits = activeHabits,
                    today = today,
                    importing = importing,
                    backHandlerEnabled = backHandlerEnabled && (openBookId == null || books.none { it.id == openBookId }),
                    onImportPdf = { uri, onResult -> readerVm.importPdf(uri, onResult) },
                    onOpenBook = { book -> openBookId = book.id },
                    onRenameBook = { book, title -> readerVm.renameBook(book.id, title) },
                    onDeleteBook = { book -> readerVm.deleteBook(book) },
                    onPauseTimer = { readerVm.pauseTimer() },
                    onResumeTimer = { readerVm.resumeTimer() },
                    onSelectLinkedHabit = { readerVm.setLinkedHabit(it) },
                    onCreateReadingHabit = onCreateReadingHabit,
                    onBack = onBack
                )
            }
        }

        // Session completed celebration dialog
        val activeCompletion = completion
        if (activeCompletion != null) {
            val linkedHabit = remember(activeHabits, preferences.linkedHabitId) {
                activeHabits.firstOrNull { it.id == preferences.linkedHabitId }
            }
            TimerCompletionDialog(
                event = activeCompletion,
                readingStats = readingStats,
                linkedHabit = linkedHabit,
                onMarkHabitDone = { h ->
                    habitVm.setDone(h.id, today.toEpochDay(), true)
                    readerVm.clearCompletionEvent()
                },
                onBackToLibrary = {
                    readerVm.clearCompletionEvent()
                    openBookId = null
                },
                onDismiss = { readerVm.clearCompletionEvent() }
            )
        }
    }
}

@Composable
private fun ReaderLibraryScreen(
    books: List<PdfBook>,
    annotationCounts: Map<Long, Int>,
    readingStats: ReadingStats,
    timerStateFlow: StateFlow<ReadingTimerState>,
    preferences: ReaderPreferences,
    activeHabits: List<Habit>,
    today: LocalDate,
    importing: Boolean,
    backHandlerEnabled: Boolean,
    onImportPdf: (android.net.Uri, (Result<PdfBook>) -> Unit) -> Unit,
    onOpenBook: (PdfBook) -> Unit,
    onRenameBook: (PdfBook, String) -> Unit,
    onDeleteBook: (PdfBook) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onSelectLinkedHabit: (Long?) -> Unit,
    onCreateReadingHabit: (Habit) -> Unit,
    onBack: () -> Unit
) {
    val palette = PebbleTheme.palette
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val isTimerActive by remember(timerStateFlow) {
        timerStateFlow.map { it.isActive }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<PdfBook?>(null) }
    var deleteTarget by remember { mutableStateOf<PdfBook?>(null) }
    var showHabitLinkDialog by remember { mutableStateOf(false) }

    fun showNotice(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportPdf(uri) { result ->
                result.onSuccess { imported ->
                    showNotice("Imported \"${imported.title}\" (${imported.pageCount} pages)")
                }.onFailure { err ->
                    val msg = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Couldn't import PDF."
                    showNotice(msg)
                }
            }
        }
    }

    fun launchPicker() {
        if (!importing) {
            try {
                pdfPicker.launch(arrayOf("application/pdf"))
            } catch (_: Exception) {
                showNotice("Couldn't open file picker.")
            }
        }
    }

    BackHandler(enabled = backHandlerEnabled) {
        when {
            renameTarget != null -> renameTarget = null
            deleteTarget != null -> deleteTarget = null
            showHabitLinkDialog -> showHabitLinkDialog = false
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val filteredBooks = remember(books, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) books
        else books.filter {
            it.title.contains(q, ignoreCase = true) || it.fileName.contains(q, ignoreCase = true)
        }
    }
    val continueBook = remember(books, searchQuery) {
        if (searchQuery.isBlank()) books.firstOrNull() else null
    }
    val shelfBooks = remember(filteredBooks, continueBook) {
        if (continueBook != null) filteredBooks.filterNot { it.id == continueBook.id } else filteredBooks
    }
    val totalMarks = remember(annotationCounts) { annotationCounts.values.sum() }
    val linkedHabit = remember(activeHabits, preferences.linkedHabitId) {
        activeHabits.firstOrNull { it.id == preferences.linkedHabitId }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.screenGradient)
            .drawWithCache {
                val glowBrush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlow, Color.Transparent),
                    center = Offset(size.width * 0.80f, size.height * 0.08f),
                    radius = (size.width * 0.88f).coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawCircle(brush = glowBrush)
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "reader-top-bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconCircle(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (books.size >= 2) {
                            LiquidGlassIconCircle(
                                icon = if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (searchOpen) "Close search" else "Search books",
                                solidBlack = searchOpen,
                                onClick = {
                                    searchOpen = !searchOpen
                                    if (!searchOpen) searchQuery = ""
                                }
                            )
                        }
                        BlackActionPill(
                            onClick = ::launchPicker,
                            enabled = !importing
                        ) {
                            if (importing) {
                                CircularProgressIndicator(
                                    color = palette.pureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Importing…",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            } else {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Import PDF",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item(key = "reader-heading") {
                val summary = if (books.isEmpty()) {
                    "Import PDF books offline, resume where you left off, and highlight key passages."
                } else {
                    buildList {
                        add("${books.size} ${if (books.size == 1) "book" else "books"}")
                        if (totalMarks > 0) add("$totalMarks ${if (totalMarks == 1) "mark" else "marks"}")
                        if (readingStats.totalSeconds > 0L) add("${formatReadingDuration(readingStats.totalSeconds)} read")
                    }.joinToString(" · ")
                }
                ScreenHeading(
                    eyebrow = "Reading Room",
                    title = "Library",
                    subtitle = summary
                )
            }

            if (searchOpen) {
                item(key = "reader-search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Search imported books…") },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = palette.accentAmber) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, "Clear search", tint = palette.textSecondary)
                                }
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = readerFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (isTimerActive) {
                item(key = "active-timer-banner") {
                    ActiveTimerBannerCard(
                        timerStateFlow = timerStateFlow,
                        books = books,
                        onOpenBook = onOpenBook,
                        onPauseTimer = onPauseTimer,
                        onResumeTimer = onResumeTimer
                    )
                }
            }

            // Habit reading overview strip
            item(key = "reading-habit-stats") {
                ReadingHabitOverviewCard(
                    stats = readingStats,
                    today = today,
                    linkedHabit = linkedHabit,
                    defaultMinutes = preferences.defaultTimerMinutes,
                    onClickLinkHabit = { showHabitLinkDialog = true }
                )
            }

            if (books.isEmpty()) {
                item(key = "library-empty") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EmptyState(
                            title = "Your bookshelf is empty",
                            description = "Import any PDF book from your device. PebbleShift saves a private offline copy, remembers your last page, keeps highlights & underlines, and pairs with a habit timer.",
                            symbol = "📖"
                        )
                        BlackActionPill(
                            onClick = ::launchPicker,
                            enabled = !importing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (importing) "Importing PDF…" else "Import your first PDF book",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                if (continueBook != null) {
                    item(key = "continue-reading") {
                        ContinueReadingCard(
                            book = continueBook,
                            markCount = annotationCounts[continueBook.id] ?: 0,
                            today = today,
                            onResume = { onOpenBook(continueBook) },
                            onRename = { renameTarget = continueBook },
                            onDelete = { deleteTarget = continueBook }
                        )
                    }
                }

                if (shelfBooks.isNotEmpty()) {
                    item(key = "shelf-label") {
                        SectionLabel(
                            text = if (searchQuery.isBlank()) "All books (${books.size})" else "Matches (${shelfBooks.size})",
                            color = palette.textSecondary
                        )
                    }
                    items(shelfBooks, key = { it.id }, contentType = { "pdf-book" }) { book ->
                        LibraryBookRowCard(
                            book = book,
                            markCount = annotationCounts[book.id] ?: 0,
                            today = today,
                            onOpen = { onOpenBook(book) },
                            onRename = { renameTarget = book },
                            onDelete = { deleteTarget = book }
                        )
                    }
                } else if (searchQuery.isNotBlank()) {
                    item(key = "no-search-match") {
                        EmptyState(
                            title = "No matching books",
                            description = "Try a different title or clear the search filter.",
                            symbol = "🔍"
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        )
    }

    renameTarget?.let { target ->
        RenameBookDialog(
            initialTitle = target.title,
            onSave = { newTitle ->
                onRenameBook(target, newTitle)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Remove book?") },
            text = {
                Text("\"${target.title}\" and all its highlights, underlines, and bookmarks will be removed from PebbleShift. Your reading time history is kept.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBook(target)
                        deleteTarget = null
                        showNotice("Removed \"${target.title}\"")
                    }
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showHabitLinkDialog) {
        LinkReadingHabitDialog(
            activeHabits = activeHabits,
            selectedHabitId = preferences.linkedHabitId,
            defaultMinutes = preferences.defaultTimerMinutes,
            onSelect = { id ->
                onSelectLinkedHabit(id)
                showHabitLinkDialog = false
            },
            onCreateNewHabit = {
                showHabitLinkDialog = false
                onCreateReadingHabit(
                    Habit(
                        name = "Read for ${preferences.defaultTimerMinutes} min",
                        emoji = "📖",
                        note = "Read 1 page to build momentum",
                        identity = "a daily reader"
                    )
                )
            },
            onDismiss = { showHabitLinkDialog = false }
        )
    }
}

@Composable
private fun ActiveTimerBannerCard(
    timerStateFlow: StateFlow<ReadingTimerState>,
    books: List<PdfBook>,
    onOpenBook: (PdfBook) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit
) {
    val palette = PebbleTheme.palette
    val timerState by timerStateFlow.collectAsStateWithLifecycle()
    val activeBook = remember(books, timerState.activeBookId) {
        books.firstOrNull { it.id == timerState.activeBookId }
    }
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        smoked = true,
        borderBrush = palette.accentRimBorder,
        onClick = if (activeBook != null) {
            { onOpenBook(activeBook) }
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.accentOrange.copy(alpha = 0.22f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = null,
                        tint = palette.accentOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (timerState.isRunning) "Timer running · ${timerState.displayClock}" else "Timer paused · ${timerState.displayClock}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.pureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timerState.activeBookTitle.ifBlank { "Tap to return to book" },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LiquidGlassIconCircle(
                icon = if (timerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (timerState.isRunning) "Pause timer" else "Resume timer",
                size = 38.dp,
                iconSize = 18.dp,
                solidBlack = true,
                onClick = { if (timerState.isRunning) onPauseTimer() else onResumeTimer() }
            )
        }
    }
}

@Composable
private fun ReadingHabitOverviewCard(
    stats: ReadingStats,
    today: LocalDate,
    linkedHabit: Habit?,
    defaultMinutes: Int,
    onClickLinkHabit: () -> Unit
) {
    val palette = PebbleTheme.palette
    val maxDaySec = remember(stats.weeklySeconds, defaultMinutes) {
        (stats.weeklySeconds.maxOrNull() ?: 0L).coerceAtLeast((defaultMinutes * 60L).coerceAtLeast(60L))
    }
    val dayLetters = remember(today) {
        (6L downTo 0L).map { offset ->
            today.minusDays(offset).dayOfWeek.name.take(1)
        }
    }

    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("Reading habit", color = palette.accentAmber)
                Surface(
                    onClick = onClickLinkHabit,
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, palette.glassSubtleBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 170.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (linkedHabit != null) {
                            GlassHabitGlyph(iconValue = linkedHabit.emoji, size = 13.dp, tint = palette.pureWhite)
                        }
                        Text(
                            text = linkedHabit?.name?.capitalizeFirst() ?: "Link a habit",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.pureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatBlock(
                    value = formatReadingDuration(stats.todaySeconds),
                    label = "Today",
                    modifier = Modifier.weight(1f)
                )
                MiniStatBlock(
                    value = "${stats.currentStreakDays}d",
                    label = "Streak",
                    modifier = Modifier.weight(1f)
                )
                MiniStatBlock(
                    value = "${stats.completedGoals}",
                    label = "Goals hit",
                    modifier = Modifier.weight(1f)
                )
            }

            // 7-day reading bar row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                stats.weeklySeconds.forEachIndexed { idx, secs ->
                    val frac = if (secs <= 0L) 0.12f else (secs.toFloat() / maxDaySec.toFloat()).coerceIn(0.22f, 1f)
                    val isToday = idx == 6
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height((22f * frac).dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (secs > 0L) {
                                        if (isToday) palette.accentOrange else palette.accentOrange.copy(alpha = 0.65f)
                                    } else {
                                        Color.White.copy(alpha = 0.12f)
                                    }
                                )
                        )
                        Text(
                            text = dayLetters.getOrElse(idx) { "" },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isToday) palette.pureWhite else palette.textMuted,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatBlock(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = PebbleTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.pureWhite,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun BookCoverThumbnail(
    coverPath: String?,
    width: Dp,
    height: Dp,
    cornerRadius: Dp = 14.dp
) {
    val context = LocalContext.current
    val palette = PebbleTheme.palette
    val cachedBitmap = remember(coverPath) { PdfStorage.peekCoverBitmap(coverPath) }
    val rawBitmap by produceState(initialValue = cachedBitmap, coverPath) {
        if (value == null && !coverPath.isNullOrBlank()) {
            value = PdfStorage.loadCoverBitmap(context, coverPath)
        }
    }
    val imageBitmap: ImageBitmap? = remember(rawBitmap) { rawBitmap?.asImageBitmap() }
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(palette.obsidian)
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = imageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = palette.accentAmber,
                    modifier = Modifier.size(width * 0.42f)
                )
                Text(
                    "PDF",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    book: PdfBook,
    markCount: Int,
    today: LocalDate,
    onResume: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PebbleTheme.palette
    val safePage = clampPageIndex(book.currentPage, book.pageCount)
    val progress = readingProgressFraction(safePage, book.pageCount)
    val percent = readingProgressPercent(safePage, book.pageCount)
    var menuOpen by remember { mutableStateOf(false) }

    StackedGlassDeck(cornerRadius = 30.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(
                text = if (safePage > 0) "Continue reading" else "Ready to read",
                color = palette.accentAmber
            )
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.MoreVert, "Book options", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove book") },
                        leadingIcon = { Icon(Icons.Default.Delete, null) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onResume),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverThumbnail(coverPath = book.coverPath, width = 76.dp, height = 106.dp, cornerRadius = 14.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.pureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Page ${safePage + 1} of ${book.pageCount.coerceAtLeast(1)} · $percent%",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(50))
                            .background(palette.doneGradient)
                    )
                }
                val metaText = buildList {
                    add(formatLastReadLabel(book.lastReadAt, today))
                    if (markCount > 0) add("$markCount ${if (markCount == 1) "mark" else "marks"}")
                    if (book.totalReadSeconds > 0L) add(formatReadingDuration(book.totalReadSeconds))
                }.joinToString(" · ")
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        BlackActionPill(onClick = onResume, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (safePage > 0) "Resume at page ${safePage + 1}" else "Start reading",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LibraryBookRowCard(
    book: PdfBook,
    markCount: Int,
    today: LocalDate,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PebbleTheme.palette
    val safePage = clampPageIndex(book.currentPage, book.pageCount)
    val progress = readingProgressFraction(safePage, book.pageCount)
    val percent = readingProgressPercent(safePage, book.pageCount)
    var menuOpen by remember { mutableStateOf(false) }

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        smoked = true,
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BookCoverThumbnail(coverPath = book.coverPath, width = 54.dp, height = 74.dp, cornerRadius = 11.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.pureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "p. ${safePage + 1} / ${book.pageCount.coerceAtLeast(1)} ($percent%) · ${formatLastReadLabel(book.lastReadAt, today)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(50))
                            .background(palette.accentOrange)
                    )
                }
                val details = buildList {
                    add(formatFileSize(book.fileSizeBytes))
                    if (markCount > 0) add("$markCount ${if (markCount == 1) "mark" else "marks"}")
                    if (book.totalReadSeconds > 0L) add(formatReadingDuration(book.totalReadSeconds))
                }.joinToString(" · ")
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.MoreVert, "Book options", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Resume") },
                        leadingIcon = { Icon(Icons.Default.MenuBook, null) },
                        onClick = { menuOpen = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove book") },
                        leadingIcon = { Icon(Icons.Default.Delete, null) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReadingTimerSheet(
    book: PdfBook,
    currentPage: Int,
    timerState: ReadingTimerState,
    preferences: ReaderPreferences,
    readingStats: ReadingStats,
    activeHabits: List<Habit>,
    onStart: (TimerMode, Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onStopAndSave: () -> Unit,
    onSelectLinkedHabit: (Long?) -> Unit,
    onToggleAutoComplete: (Boolean) -> Unit,
    onToggleKeepAwake: (Boolean) -> Unit,
    onUpdateDefaults: (TimerMode, Int) -> Unit,
    onCreateReadingHabit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

    var selectedMode by remember(timerState.isActive, preferences.defaultTimerMode) {
        mutableStateOf(if (timerState.isActive) timerState.mode else preferences.defaultTimerMode)
    }
    var selectedMinutes by remember(timerState.isActive, preferences.defaultTimerMinutes) {
        mutableIntStateOf(if (timerState.isActive) timerState.targetMinutes else preferences.defaultTimerMinutes)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.modalGradient, sheetShape)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.28f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SectionLabel("Habit reading timer", color = palette.accentAmber)
                        Text(
                            text = "${formatReadingDuration(readingStats.todaySeconds)} today · ${readingStats.currentStreakDays}d streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    LiquidGlassIconCircle(
                        icon = Icons.Default.Close,
                        contentDescription = "Close timer",
                        size = 36.dp,
                        iconSize = 18.dp,
                        onClick = onDismiss
                    )
                }

                // Mode toggle (only switchable when idle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimerMode.entries.forEach { mode ->
                        LiquidGlassPill(
                            selected = selectedMode == mode,
                            enabled = !timerState.isActive,
                            onClick = {
                                selectedMode = mode
                                onUpdateDefaults(mode, selectedMinutes)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.pureWhite.copy(alpha = if (!timerState.isActive || selectedMode == mode) 1f else 0.45f)
                            )
                        }
                    }
                }

                // Live circular clock display
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(168.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val ringProgress = if (timerState.isActive) {
                        timerState.progress
                    } else if (selectedMode == TimerMode.COUNTDOWN) {
                        1f
                    } else {
                        0f
                    }
                    CircularProgressIndicator(
                        progress = { ringProgress },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 7.dp,
                        strokeCap = StrokeCap.Round,
                        color = if (timerState.isActive) palette.accentOrange else palette.accentOrange.copy(alpha = 0.45f),
                        trackColor = Color.White.copy(alpha = 0.12f)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (timerState.isActive) {
                                timerState.displayClock
                            } else if (selectedMode == TimerMode.COUNTDOWN) {
                                formatTimerClock(selectedMinutes * 60L)
                            } else {
                                "00:00"
                            },
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.pureWhite
                        )
                        Text(
                            text = when {
                                timerState.isRunning -> "Reading · p. ${currentPage + 1}"
                                timerState.isPaused -> "Paused"
                                selectedMode == TimerMode.COUNTDOWN -> "Optional goal"
                                else -> "Open session"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }

                // Duration presets & fine controls when idle in countdown mode
                if (!timerState.isActive && selectedMode == TimerMode.COUNTDOWN) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(readerTimerPresetsMinutes, key = { it }) { preset ->
                            LiquidGlassPill(
                                selected = selectedMinutes == preset,
                                onClick = {
                                    selectedMinutes = preset
                                    onUpdateDefaults(selectedMode, preset)
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${preset}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.pureWhite
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Remove,
                            contentDescription = "Decrease minutes",
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = {
                                val next = (selectedMinutes - 1).coerceAtLeast(MIN_TIMER_MINUTES)
                                selectedMinutes = next
                                onUpdateDefaults(selectedMode, next)
                            }
                        )
                        Text(
                            text = "$selectedMinutes min",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.pureWhite,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Add,
                            contentDescription = "Increase minutes",
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = {
                                val next = (selectedMinutes + 1).coerceAtMost(MAX_TIMER_MINUTES)
                                selectedMinutes = next
                                onUpdateDefaults(selectedMode, next)
                            }
                        )
                    }
                }

                // Primary timer controls
                if (!timerState.isActive) {
                    BlackActionPill(
                        onClick = { onStart(selectedMode, selectedMinutes) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (selectedMode == TimerMode.COUNTDOWN) {
                                "Start $selectedMinutes min session"
                            } else {
                                "Start stopwatch"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BlackActionPill(
                            onClick = if (timerState.isRunning) onPause else onResume,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (timerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerState.isRunning) "Pause" else "Resume", fontWeight = FontWeight.SemiBold)
                        }
                        LiquidGlassPill(
                            selected = false,
                            onClick = onStopAndSave,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Stop, null, tint = palette.pureWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save & stop", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
                        }
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Replay,
                            contentDescription = "Discard timer",
                            size = 44.dp,
                            iconSize = 18.dp,
                            onClick = onReset
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                // Habit link & reader preferences
                val resolvedLinkedHabitId = remember(activeHabits, preferences.linkedHabitId) {
                    preferences.linkedHabitId?.takeIf { id -> activeHabits.any { it.id == id } }
                }
                SectionLabel("Connect with your habits", color = palette.textSecondary)
                if (activeHabits.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "none") {
                            LiquidGlassPill(
                                selected = resolvedLinkedHabitId == null,
                                onClick = { onSelectLinkedHabit(null) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text("None", style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
                            }
                        }
                        items(activeHabits, key = { it.id }) { habit ->
                            LiquidGlassPill(
                                selected = resolvedLinkedHabitId == habit.id,
                                onClick = { onSelectLinkedHabit(habit.id) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                GlassHabitGlyph(iconValue = habit.emoji, size = 14.dp, tint = palette.pureWhite)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = habit.name.capitalizeFirst(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.pureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = resolvedLinkedHabitId != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                "Auto-complete on goal finish",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = palette.pureWhite
                            )
                            Text(
                                "Marks the linked habit done for today automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                        Switch(
                            checked = preferences.autoCompleteLinkedHabit,
                            onCheckedChange = onToggleAutoComplete,
                            colors = pebbleSwitchColors()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            "Keep screen awake",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = palette.pureWhite
                        )
                        Text(
                            "Prevent dimming while reading ${book.title.take(28)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = preferences.keepScreenAwake,
                        onCheckedChange = onToggleKeepAwake,
                        colors = pebbleSwitchColors()
                    )
                }

                Surface(
                    onClick = { onCreateReadingHabit(selectedMinutes) },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, palette.glassSubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Add, null, tint = palette.accentAmber, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Create a \"Read for $selectedMinutes min\" habit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.pureWhite
                        )
                    }
                }
            }
        }
    }
}

private enum class NotesFilter(val label: String) {
    ALL("All"),
    HIGHLIGHTS("Highlights"),
    UNDERLINES("Underlines"),
    BOOKMARKS("Bookmarks")
}

@Composable
internal fun BookAnnotationsSheet(
    bookTitle: String,
    annotations: List<BookAnnotation>,
    bookmarkedPages: List<Int>,
    currentPage: Int,
    onJumpToPage: (Int) -> Unit,
    onEditAnnotation: (BookAnnotation) -> Unit,
    onDeleteAnnotation: (BookAnnotation) -> Unit,
    onRemoveBookmark: (Int) -> Unit,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    var filter by remember { mutableStateOf(NotesFilter.ALL) }

    val filteredAnnotations = remember(annotations, filter) {
        when (filter) {
            NotesFilter.ALL -> annotations
            NotesFilter.HIGHLIGHTS -> annotations.filter { it.kind == AnnotationKind.HIGHLIGHT }
            NotesFilter.UNDERLINES -> annotations.filter { it.kind == AnnotationKind.UNDERLINE }
            NotesFilter.BOOKMARKS -> emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, palette.glassBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.modalGradient, sheetShape)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.28f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Notes & marks", color = palette.accentAmber)
                        Text(
                            text = "${annotations.size} marks · ${bookmarkedPages.size} bookmarks",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (annotations.isNotEmpty()) {
                            LiquidGlassIconCircle(
                                icon = Icons.Default.ContentCopy,
                                contentDescription = "Copy notes",
                                size = 36.dp,
                                iconSize = 17.dp,
                                onClick = {
                                    clipboard.setText(AnnotatedString(formatAnnotationsExport(bookTitle, annotations)))
                                    onMessage("Copied marks to clipboard")
                                }
                            )
                            LiquidGlassIconCircle(
                                icon = Icons.Default.Share,
                                contentDescription = "Share notes",
                                size = 36.dp,
                                iconSize = 17.dp,
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "$bookTitle — Reading Notes")
                                        putExtra(Intent.EXTRA_TEXT, formatAnnotationsExport(bookTitle, annotations))
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(share, "Share reading notes"))
                                    } catch (_: Throwable) {
                                        onMessage("No share app available")
                                    }
                                }
                            )
                        }
                        LiquidGlassIconCircle(
                            icon = Icons.Default.Close,
                            contentDescription = "Close",
                            size = 36.dp,
                            iconSize = 18.dp,
                            onClick = onDismiss
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(NotesFilter.entries, key = { it.name }) { tab ->
                        LiquidGlassPill(
                            selected = filter == tab,
                            onClick = { filter = tab },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.pureWhite
                            )
                        }
                    }
                }

                if (filter == NotesFilter.BOOKMARKS) {
                    if (bookmarkedPages.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "No bookmarked pages yet.\nTap the bookmark icon while reading.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(bookmarkedPages, key = { it }) { pageIdx ->
                                Surface(
                                    onClick = { onJumpToPage(pageIdx) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White.copy(alpha = if (pageIdx == currentPage) 0.14f else 0.07f),
                                    border = BorderStroke(1.dp, palette.glassSubtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.Bookmark, null, tint = palette.accentAmber, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = if (pageIdx == currentPage) "Page ${pageIdx + 1} (current)" else "Page ${pageIdx + 1}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.pureWhite,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onRemoveBookmark(pageIdx) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, "Remove bookmark", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (filteredAnnotations.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "No highlights or underlines yet.\nSelect Highlight or Underline in the bottom bar and drag over any sentence or paragraph.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredAnnotations, key = { it.id }) { ann ->
                                val kindText = if (ann.kind == AnnotationKind.UNDERLINE) "Underline" else "Highlight"
                                val scopeText = if (ann.shape == AnnotationShape.PARAGRAPH) "Paragraph" else "Sentence"
                                Surface(
                                    onClick = { onJumpToPage(ann.pageIndex) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White.copy(alpha = 0.07f),
                                    border = BorderStroke(1.dp, palette.glassSubtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(ann.colorArgb))
                                        )
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "Page ${ann.pageIndex + 1}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.pureWhite
                                                )
                                                Text(
                                                    text = "· $kindText · $scopeText",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                            if (ann.note.isNotBlank()) {
                                                Text(
                                                    text = ann.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.pureWhite.copy(alpha = 0.90f),
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = "Tap to jump · Edit to attach a quote or note",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onEditAnnotation(ann) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, "Edit mark", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteAnnotation(ann) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, "Delete mark", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnnotationEditorDialog(
    annotation: BookAnnotation,
    onSave: (BookAnnotation) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var kind by remember(annotation.id) { mutableIntStateOf(annotation.kind) }
    var colorArgb by remember(annotation.id) { mutableLongStateOf(annotation.colorArgb) }
    var note by remember(annotation.id) { mutableStateOf(annotation.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit mark · Page ${annotation.pageIndex + 1}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == AnnotationKind.HIGHLIGHT,
                        onClick = { kind = AnnotationKind.HIGHLIGHT },
                        label = { Text("Highlight") },
                        leadingIcon = { Icon(Icons.Default.BorderColor, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = kind == AnnotationKind.UNDERLINE,
                        onClick = { kind = AnnotationKind.UNDERLINE },
                        label = { Text("Underline") },
                        leadingIcon = { Icon(Icons.Default.FormatUnderlined, null, modifier = Modifier.size(16.dp)) }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    readerHighlightSwatches.forEach { swatch ->
                        val selected = colorArgb == swatch.argb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch.argb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Black.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { colorArgb = swatch.argb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, null, tint = Color(0xFF141418), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(500) },
                    label = { Text("Note or quote (optional)") },
                    placeholder = { Text("Save a takeaway from this passage…") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        annotation.copy(
                            kind = kind,
                            colorArgb = colorArgb,
                            note = note.trim()
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
private fun RenameBookDialog(
    initialTitle: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename book") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                singleLine = true,
                label = { Text("Book title") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().isNotEmpty(),
                onClick = { onSave(title.trim()) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LinkReadingHabitDialog(
    activeHabits: List<Habit>,
    selectedHabitId: Long?,
    defaultMinutes: Int,
    onSelect: (Long?) -> Unit,
    onCreateNewHabit: () -> Unit,
    onDismiss: () -> Unit
) {
    val resolvedSelectedId = remember(activeHabits, selectedHabitId) {
        selectedHabitId?.takeIf { id -> activeHabits.any { it.id == id } }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link a reading habit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "When your reading goal timer finishes, PebbleShift can automatically mark your linked habit done for today.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(null) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = resolvedSelectedId == null, onClick = { onSelect(null) })
                    Spacer(Modifier.width(8.dp))
                    Text("None (track reading only)", style = MaterialTheme.typography.bodyMedium)
                }
                activeHabits.forEach { h ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(h.id) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = resolvedSelectedId == h.id, onClick = { onSelect(h.id) })
                        Spacer(Modifier.width(8.dp))
                        GlassHabitGlyph(
                            iconValue = h.emoji,
                            size = 18.dp,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = h.name.capitalizeFirst(),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onCreateNewHabit) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Create \"Read for $defaultMinutes min\" habit")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun TimerCompletionDialog(
    event: TimerCompletionEvent,
    readingStats: ReadingStats,
    linkedHabit: Habit?,
    onMarkHabitDone: (Habit) -> Unit,
    onBackToLibrary: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF52D17A),
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = if (event.completedGoal) "Reading goal complete!" else "Session saved",
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${formatReadingDuration(event.durationSeconds)} reading \"${event.bookTitle}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${event.pagesRead} ${if (event.pagesRead == 1) "page" else "pages"} visited · ${formatReadingDuration(readingStats.todaySeconds)} today · ${readingStats.currentStreakDays}d streak",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                if (!event.autoCompletedHabitName.isNullOrBlank()) {
                    Text(
                        text = "✓ Marked \"${event.autoCompletedHabitName.capitalizeFirst()}\" done for today",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF52D17A),
                        textAlign = TextAlign.Center
                    )
                } else if (linkedHabit != null) {
                    TextButton(onClick = { onMarkHabitDone(linkedHabit) }) {
                        GlassHabitGlyph(
                            iconValue = linkedHabit.emoji,
                            size = 16.dp,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Mark ${linkedHabit.name.capitalizeFirst()} done")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Keep reading") }
        },
        dismissButton = {
            TextButton(onClick = onBackToLibrary) { Text("Library") }
        }
    )
}
