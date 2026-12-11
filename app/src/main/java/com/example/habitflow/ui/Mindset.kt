package com.example.habitflow.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habitflow.data.Habit
import com.example.habitflow.mindset.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDateTime

private enum class MindsetSection(val label: String) {
    TODAY("Today"),
    PRACTICE("Practice"),
    GUIDES("Guides"),
    LIBRARY("Library")
}

private enum class PracticeSubTab(val label: String) {
    CHALLENGES("Challenges"),
    TOOLS("Tools")
}

private enum class GuidesSubTab(val label: String) {
    LAWS("4 Laws"),
    TIPS("Tips"),
    CUES("Cues"),
    STORIES("Stories")
}

private enum class LibrarySubTab(val label: String) {
    QUOTES("Quotes"),
    BOOKS("Books"),
    CHAPTERS("Chapters")
}

@Composable
fun MindsetScreen(
    vm: HabitViewModel,
    onOpenProfile: () -> Unit = {},
    pendingQuoteId: String? = null,
    onConsumePendingQuote: () -> Unit = {},
    onCreateHabit: (Habit) -> Unit = {},
    onCreateTask: (String) -> Unit = {}
) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val profile = rememberProfileIdentity()
    val prefs = remember(context.applicationContext) {
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    var hapticsEnabled by remember { mutableStateOf(prefs.getBoolean("haptics", true)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "haptics") hapticsEnabled = prefs.getBoolean("haptics", true)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val habits by vm.habits.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val activeHabitCount = remember(habits) { habits.count { !it.archived } }

    val store = rememberMindsetStore(context)
    val userState = store.state
    val haptic = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showNotice(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    var activeSection by rememberSaveable { mutableStateOf(MindsetSection.TODAY) }
    var practiceSubTab by rememberSaveable { mutableStateOf(PracticeSubTab.CHALLENGES) }
    var guidesSubTab by rememberSaveable { mutableStateOf(GuidesSubTab.LAWS) }
    var librarySubTab by rememberSaveable { mutableStateOf(LibrarySubTab.QUOTES) }
    var situationFilter by rememberSaveable { mutableStateOf<ReminderSituation?>(null) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var savedOnlyOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val allQuotes = remember { MindsetCatalog.quotes }
    val dailyQuote = remember(today, allQuotes) { MindsetDailyEngine.quoteOfTheDay(today, allQuotes) }
    var shuffledQuoteId by rememberSaveable(today.toEpochDay()) { mutableStateOf<String?>(null) }
    val displayedQuote = remember(dailyQuote, shuffledQuoteId, allQuotes) {
        shuffledQuoteId?.let { id -> allQuotes.firstOrNull { it.id == id } } ?: dailyQuote
    }

    val allChallenges = remember { MindsetCatalog.challenges }
    val dailyChallenge = remember(today, allChallenges) { MindsetDailyEngine.challengeOfTheDay(today, allChallenges) }
    val doneTodayCount = remember(userState.completedChallengeDays, today, allChallenges) {
        allChallenges.count { userState.isChallengeDoneToday(it.id, today) }
    }

    var nowDateTime by remember(today) { mutableStateOf(LocalDateTime.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, today) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = LocalDateTime.now()
                if (now.toLocalDate() != nowDateTime.toLocalDate() || now.hour != nowDateTime.hour) {
                    nowDateTime = now
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val contextualReminder = remember(nowDateTime, activeHabitCount, stats.neverMissTwice) {
        MindsetDailyEngine.contextualReminder(
            now = nowDateTime,
            activeHabitCount = activeHabitCount,
            neverMissTwice = stats.neverMissTwice,
            reminders = MindsetCatalog.reminders
        )
    }
    val contextReason = remember(nowDateTime, activeHabitCount, stats.neverMissTwice) {
        when {
            activeHabitCount == 0 -> "Start Small"
            !stats.neverMissTwice -> "Comeback Focus"
            nowDateTime.dayOfWeek == DayOfWeek.SUNDAY && nowDateTime.hour >= 12 -> "Weekly Review"
            nowDateTime.hour in 5..11 -> "Morning Cue"
            nowDateTime.hour in 12..17 -> "Afternoon Focus"
            else -> "Evening Reflection"
        }
    }

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingQuoteId) {
        val quoteId = pendingQuoteId ?: return@LaunchedEffect
        if (MindsetCatalog.findById(quoteId) != null) {
            shuffledQuoteId = quoteId
            activeSection = MindsetSection.TODAY
            searchOpen = false
            savedOnlyOpen = false
            selectedId = quoteId
        }
        onConsumePendingQuote()
    }
    val activeSelection = remember(selectedId) { selectedId?.let { MindsetCatalog.findById(it) } }
    var renderedSelection by remember { mutableStateOf<MindsetSelection?>(null) }
    if (activeSelection != null) {
        renderedSelection = activeSelection
    }
    val listState = rememberLazyListState()

    BackHandler(enabled = activeSelection != null || searchOpen || savedOnlyOpen) {
        when {
            activeSelection != null -> selectedId = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            savedOnlyOpen -> savedOnlyOpen = false
        }
    }

    val searchResults = remember(searchOpen, searchQuery) {
        if (searchOpen) MindsetCatalog.search(searchQuery) else emptyList()
    }
    val savedEntries = remember(savedOnlyOpen, userState.bookmarks) {
        if (savedOnlyOpen) MindsetCatalog.bookmarkedEntries(userState.bookmarks) else emptyList()
    }
    val filteredReminders = remember(situationFilter) {
        situationFilter?.let { sit -> MindsetCatalog.reminders.filter { it.situation == sit } }
            ?: MindsetCatalog.reminders
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "mindset-topbar", contentType = "top-bar") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    TabTopBar(profile = profile, onOpenProfile = onOpenProfile) {
                        LiquidGlassIconCircle(
                            icon = if (savedOnlyOpen) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Saved items",
                            solidBlack = savedOnlyOpen,
                            badgeDot = !savedOnlyOpen && userState.bookmarks.isNotEmpty(),
                            onClick = {
                                savedOnlyOpen = !savedOnlyOpen
                                if (savedOnlyOpen) searchOpen = false
                            }
                        )
                        LiquidGlassIconCircle(
                            icon = if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (searchOpen) "Close search" else "Search mindset",
                            solidBlack = searchOpen,
                            onClick = {
                                searchOpen = !searchOpen
                                if (searchOpen) {
                                    savedOnlyOpen = false
                                } else {
                                    searchQuery = ""
                                }
                            }
                        )
                    }
                    val completedCount = userState.completedActionsCount()
                    val bookmarkCount = userState.bookmarks.size
                    val headingSubtitle = remember(completedCount, bookmarkCount) {
                        when {
                            completedCount > 0 && bookmarkCount > 0 -> "$completedCount practiced · $bookmarkCount saved"
                            completedCount > 0 -> "$completedCount practiced"
                            bookmarkCount > 0 -> "$bookmarkCount saved"
                            else -> "Small shifts, steady habits."
                        }
                    }
                    ScreenHeading(
                        eyebrow = "Daily Clarity",
                        title = "Mindset",
                        subtitle = headingSubtitle
                    )
                }
            }

            if (searchOpen) {
                item(key = "search-box", contentType = "search") {
                    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search quotes, tips, exercises...") },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = palette.accentAmber) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, "Clear search", tint = palette.textSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.pureWhite,
                                unfocusedTextColor = palette.pureWhite,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedPlaceholderColor = palette.textMuted,
                                unfocusedPlaceholderColor = palette.textMuted,
                                cursorColor = palette.accentOrange
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (searchQuery.isBlank()) {
                    item(key = "search-hints", contentType = "empty") {
                        EmptyState(
                            title = "Search Mindset",
                            description = "Try 'focus', 'stacking', 'identity', or 'friction'.",
                            symbol = "⌕"
                        )
                    }
                } else if (searchResults.isEmpty()) {
                    item(key = "search-empty", contentType = "empty") {
                        EmptyState(
                            title = "No matches",
                            description = "Try another keyword like 'cue', 'consistency', or 'morning'.",
                            symbol = "✦"
                        )
                    }
                } else {
                    item(key = "search-count", contentType = "heading") {
                        val countLabel = if (searchResults.size == 1) "1 match" else "${searchResults.size} matches"
                        SectionLabel(countLabel, color = palette.textMuted)
                    }
                    items(searchResults, key = { "search-${it.id}" }, contentType = { "search-hit" }) { hit ->
                        SearchEntryCard(entry = hit, onClick = { selectedId = hit.id })
                    }
                }
            } else if (savedOnlyOpen) {
                item(key = "saved-heading", contentType = "heading") {
                    SectionLabel("Saved · ${savedEntries.size}", color = palette.textMuted)
                }
                if (savedEntries.isEmpty()) {
                    item(key = "saved-empty", contentType = "empty") {
                        EmptyState(
                            title = "Nothing saved yet",
                            description = "Bookmark any quote, tip, or exercise to keep it close.",
                            symbol = "★"
                        )
                    }
                } else {
                    items(savedEntries, key = { "saved-${it.id}" }, contentType = { "saved-hit" }) { hit ->
                        SearchEntryCard(entry = hit, onClick = { selectedId = hit.id })
                    }
                }
            } else {
                item(key = "mindset-sections", contentType = "tabs") {
                    MindsetSegmentedBar(
                        options = MindsetSection.entries,
                        selected = activeSection,
                        labelOf = { it.label },
                        onSelect = { activeSection = it }
                    )
                }

                when (activeSection) {
                    MindsetSection.TODAY -> {
                        item(key = "quote-of-day", contentType = "hero") {
                            Box(Modifier.animateItem()) {
                                QuoteOfTheDayDeck(
                                    quote = displayedQuote,
                                    today = today,
                                    isShuffled = shuffledQuoteId != null && shuffledQuoteId != dailyQuote.id,
                                    isBookmarked = userState.isBookmarked(displayedQuote.id),
                                    onToggleBookmark = {
                                        val wasSaved = userState.isBookmarked(displayedQuote.id)
                                        store.toggleBookmark(displayedQuote.id)
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showNotice(if (wasSaved) "Removed from saved" else "Saved")
                                    },
                                    onShuffle = {
                                        shuffledQuoteId = MindsetDailyEngine.randomOtherQuote(
                                            currentId = displayedQuote.id,
                                            quotes = allQuotes
                                        ).id
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onResetToToday = { shuffledQuoteId = null },
                                    onOpenDetail = { selectedId = displayedQuote.id }
                                )
                            }
                        }

                        item(key = "daily-challenge", contentType = "challenge") {
                            Box(Modifier.animateItem()) {
                                DailyChallengeHeroCard(
                                    challenge = dailyChallenge,
                                    doneToday = userState.isChallengeDoneToday(dailyChallenge.id, today),
                                    onToggleDone = {
                                        val wasDone = userState.isChallengeDoneToday(dailyChallenge.id, today)
                                        store.toggleChallengeToday(dailyChallenge.id, today)
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showNotice(if (!wasDone) "Challenge complete" else "Challenge unchecked")
                                    },
                                    onOpenDetail = { selectedId = dailyChallenge.id }
                                )
                            }
                        }

                        item(key = "contextual-cue", contentType = "cue") {
                            Box(Modifier.animateItem()) {
                                ContextualCueCard(
                                    reminder = contextualReminder,
                                    contextReason = contextReason,
                                    onClick = { selectedId = contextualReminder.id }
                                )
                            }
                        }

                        item(key = "tools-heading", contentType = "heading") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SectionLabel("Quick Tools", color = palette.textSecondary)
                                Text(
                                    text = "See all",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accentAmber,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            activeSection = MindsetSection.PRACTICE
                                            practiceSubTab = PracticeSubTab.TOOLS
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        item(key = "tools-shelf", contentType = "tools") {
                            QuickToolsRow(onOpenTool = { selectedId = it })
                        }
                    }

                    MindsetSection.PRACTICE -> {
                        item(key = "practice-subtabs", contentType = "subtabs") {
                            SubFilterRow(
                                options = PracticeSubTab.entries,
                                selected = practiceSubTab,
                                labelOf = { it.label },
                                onSelect = { practiceSubTab = it }
                            )
                        }

                        when (practiceSubTab) {
                            PracticeSubTab.CHALLENGES -> {
                                if (doneTodayCount > 0) {
                                    item(key = "chal-progress", contentType = "heading") {
                                        SectionLabel("$doneTodayCount completed today", color = palette.accentAmber)
                                    }
                                }
                                items(allChallenges, key = { it.id }, contentType = { "challenge" }) { ch ->
                                    ChallengeListCard(
                                        challenge = ch,
                                        doneToday = userState.isChallengeDoneToday(ch.id, today),
                                        everDone = userState.isChallengeEverDone(ch.id),
                                        onToggleToday = {
                                            val wasDone = userState.isChallengeDoneToday(ch.id, today)
                                            store.toggleChallengeToday(ch.id, today)
                                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showNotice(if (!wasDone) "Challenge completed" else "Challenge unchecked")
                                        },
                                        onClick = { selectedId = ch.id }
                                    )
                                }
                            }

                            PracticeSubTab.TOOLS -> {
                                items(MindsetCatalog.reflections, key = { it.id }, contentType = { "reflection" }) { ex ->
                                    val exerciseInputs = userState.reflectionInputs[ex.id]
                                    val hasScorecard = ex.interactiveMode == ReflectionInteractiveMode.SCORECARD_BUILDER &&
                                        userState.scorecardItems.isNotEmpty()
                                    val hasSaved = remember(exerciseInputs, hasScorecard) {
                                        hasScorecard || (exerciseInputs?.values?.any { it.isNotBlank() } == true)
                                    }
                                    ReflectionListCard(
                                        exercise = ex,
                                        completed = userState.isReflectionCompleted(ex.id),
                                        hasSavedEntries = hasSaved,
                                        onClick = { selectedId = ex.id }
                                    )
                                }
                            }
                        }
                    }

                    MindsetSection.GUIDES -> {
                        item(key = "guides-subtabs", contentType = "subtabs") {
                            SubFilterRow(
                                options = GuidesSubTab.entries,
                                selected = guidesSubTab,
                                labelOf = { it.label },
                                onSelect = { guidesSubTab = it }
                            )
                        }

                        when (guidesSubTab) {
                            GuidesSubTab.LAWS -> {
                                item(key = "laws-hub-full", contentType = "laws") {
                                    FourLawsHubGrid(
                                        laws = MindsetCatalog.laws,
                                        userState = userState,
                                        onSelectLaw = { selectedId = it.id }
                                    )
                                }
                                item(key = "laws-cheatsheet", contentType = "cheatsheet") {
                                    FourLawsCheatSheetCard()
                                }
                            }

                            GuidesSubTab.TIPS -> {
                                items(MindsetCatalog.principles, key = { it.id }, contentType = { "principle" }) { p ->
                                    PrincipleListCard(
                                        principle = p,
                                        practiced = p.id in userState.practicedIds,
                                        bookmarked = userState.isBookmarked(p.id),
                                        onClick = { selectedId = p.id }
                                    )
                                }
                            }

                            GuidesSubTab.CUES -> {
                                item(key = "cues-situation-filter", contentType = "filter") {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item(key = "sit-all") {
                                            MinimalFilterChip(
                                                label = "All",
                                                selected = situationFilter == null,
                                                onClick = { situationFilter = null }
                                            )
                                        }
                                        items(ReminderSituation.entries, key = { it.name }) { sit ->
                                            MinimalFilterChip(
                                                label = sit.label,
                                                selected = situationFilter == sit,
                                                onClick = { situationFilter = if (situationFilter == sit) null else sit }
                                            )
                                        }
                                    }
                                }
                                items(filteredReminders, key = { it.id }, contentType = { "reminder" }) { rem ->
                                    ReminderListCard(reminder = rem, onClick = { selectedId = rem.id })
                                }
                            }

                            GuidesSubTab.STORIES -> {
                                items(MindsetCatalog.examples, key = { it.id }, contentType = { "example" }) { ex ->
                                    ExampleListCard(
                                        example = ex,
                                        bookmarked = userState.isBookmarked(ex.id),
                                        onClick = { selectedId = ex.id }
                                    )
                                }
                            }
                        }
                    }

                    MindsetSection.LIBRARY -> {
                        item(key = "library-subtabs", contentType = "subtabs") {
                            SubFilterRow(
                                options = LibrarySubTab.entries,
                                selected = librarySubTab,
                                labelOf = { it.label },
                                onSelect = { librarySubTab = it }
                            )
                        }

                        when (librarySubTab) {
                            LibrarySubTab.QUOTES -> {
                                items(allQuotes, key = { it.id }, contentType = { "quote" }) { quote ->
                                    QuoteListCard(
                                        quote = quote,
                                        bookmarked = userState.isBookmarked(quote.id),
                                        onBookmark = { store.toggleBookmark(quote.id) },
                                        onClick = { selectedId = quote.id }
                                    )
                                }
                            }

                            LibrarySubTab.BOOKS -> {
                                items(MindsetCatalog.companionBooks, key = { it.id }, contentType = { "book" }) { book ->
                                    BookListCard(book = book, onClick = { selectedId = book.id })
                                }
                            }

                            LibrarySubTab.CHAPTERS -> {
                                item(key = "chapters-caption", contentType = "heading") {
                                    Text(
                                        text = "Chapter notes · Atomic Habits",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textMuted,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                                items(MindsetCatalog.atomicChapters, key = { it.id }, contentType = { "chapter" }) { ch ->
                                    ChapterListCard(chapter = ch, onClick = { selectedId = ch.id })
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(50),
                containerColor = palette.obsidian,
                contentColor = palette.pureWhite,
                actionColor = palette.accentOrange
            )
        }

        AnimatedVisibility(
            visible = activeSelection != null,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(170)) + scaleOut(targetScale = 0.95f)
        ) {
            renderedSelection?.let { selection ->
                Box(Modifier.fillMaxSize()) {
                    MindsetDetailSheet(
                        selection = selection,
                        store = store,
                        userState = userState,
                        today = today,
                        hapticsEnabled = hapticsEnabled,
                        onDismiss = { selectedId = null },
                        onCreateHabit = { draft ->
                            selectedId = null
                            onCreateHabit(draft)
                        },
                        onCreateTask = { title ->
                            selectedId = null
                            onCreateTask(title)
                        },
                        onUpdateIdentityMotto = { motto ->
                            val cleanMotto = motto.replace(Regex("\\s+"), " ").trim().take(100)
                            prefs.edit().putString("bio", cleanMotto).apply()
                        },
                        onMessage = { showNotice(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> MindsetSegmentedBar(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    val palette = PebbleTheme.palette
    val trackShape = RoundedCornerShape(50)
    Surface(
        shape = trackShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.glassSubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.glassSmokedFill, trackShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) palette.obsidian else Color.Transparent,
                    animationSpec = tween(180),
                    label = "segment bg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) palette.pureWhite else palette.textSecondary,
                    animationSpec = tween(180),
                    label = "segment text"
                )
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(50),
                    color = bgColor,
                    border = if (isSelected) BorderStroke(1.dp, palette.accentRimBorder) else null,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> SubFilterRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(options, key = { labelOf(it) }) { option ->
            MinimalFilterChip(
                label = labelOf(option),
                selected = option == selected,
                onClick = { onSelect(option) }
            )
        }
    }
}

@Composable
private fun MinimalFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    val bg by animateColorAsState(
        targetValue = if (selected) palette.pureWhite else Color.White.copy(alpha = 0.09f),
        animationSpec = tween(160),
        label = "chip bg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.obsidian else palette.textSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SearchEntryCard(
    entry: MindsetSearchEntry,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), smoked = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = remember(entry.tab, entry.sourceLabel) {
                    if (entry.sourceLabel.isNotBlank()) "${entry.tab.label} · ${entry.sourceLabel}" else entry.tab.label
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

private data class QuickToolCardSpec(
    val exerciseId: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
private fun QuickToolsRow(onOpenTool: (String) -> Unit) {
    val palette = PebbleTheme.palette
    val tools = remember {
        listOf(
            QuickToolCardSpec("re_06", "2-Min Timer", "Start tiny right now", Icons.Default.Bolt),
            QuickToolCardSpec("re_04", "Habit Stack", "Anchor a new habit", Icons.Default.Checklist),
            QuickToolCardSpec("re_03", "Intention", "Set time & place", Icons.Default.Schedule),
            QuickToolCardSpec("re_01", "Scorecard", "Audit daily loops", Icons.Default.Edit),
            QuickToolCardSpec("re_07", "Identity", "Define who you are", Icons.Default.Person),
            QuickToolCardSpec("re_17", "Reframe", "Shift resistance", Icons.Default.AutoAwesome)
        )
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(tools, key = { it.exerciseId }) { tool ->
            LiquidGlassCard(
                modifier = Modifier.width(152.dp),
                shape = RoundedCornerShape(22.dp),
                smoked = true,
                onClick = { onOpenTool(tool.exerciseId) }
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = null,
                        tint = palette.accentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tool.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tool.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
