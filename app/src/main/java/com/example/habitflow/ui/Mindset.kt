package com.example.habitflow.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habitflow.data.Habit
import com.example.habitflow.mindset.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDateTime

private enum class OriginFilter(val label: String, val origin: SourceOrigin?) {
    ALL("All Sources", null),
    ATOMIC("Atomic Habits", SourceOrigin.ATOMIC_HABITS),
    CLASSICS("20 Classics", SourceOrigin.CLASSIC_BOOK),
    ORIGINAL("PebbleShift", SourceOrigin.PEBBLESHIFT_ORIGINAL)
}

@Composable
fun MindsetScreen(
    vm: HabitViewModel,
    onOpenProfile: () -> Unit = {},
    onCreateHabit: (Habit) -> Unit = {},
    onCreateTask: (String) -> Unit = {}
) {
    val palette = PebbleTheme.palette
    val context = LocalContext.current
    val profile = rememberProfileIdentity()
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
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

    var activeTab by rememberSaveable { mutableStateOf(MindsetTab.TODAY) }
    var originFilter by rememberSaveable { mutableStateOf(OriginFilter.ALL) }
    var situationFilter by rememberSaveable { mutableStateOf<ReminderSituation?>(null) }
    var difficultyFilter by rememberSaveable { mutableStateOf<DifficultyLevel?>(null) }
    var libraryChaptersSelected by rememberSaveable { mutableStateOf(true) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var savedOnlyOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val allQuotes = remember { MindsetCatalog.quotes }
    val dailyQuote = remember(today, allQuotes) { MindsetDailyEngine.quoteOfTheDay(today, allQuotes) }
    var shuffledQuoteId by rememberSaveable { mutableStateOf<String?>(null) }
    val displayedQuote = remember(dailyQuote, shuffledQuoteId, allQuotes) {
        shuffledQuoteId?.let { id -> allQuotes.firstOrNull { it.id == id } } ?: dailyQuote
    }

    val allChallenges = remember { MindsetCatalog.challenges }
    val dailyChallenge = remember(today, allChallenges) { MindsetDailyEngine.challengeOfTheDay(today, allChallenges) }

    val nowDateTime = remember(today) { LocalDateTime.now() }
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
            activeHabitCount == 0 -> "Start Small Today"
            !stats.neverMissTwice -> "Comeback Focus · Never Miss Twice"
            nowDateTime.dayOfWeek == DayOfWeek.SUNDAY && nowDateTime.hour >= 12 -> "Sunday Weekly Review"
            nowDateTime.hour in 5..11 -> "Morning Cue"
            nowDateTime.hour in 12..17 -> "Afternoon Focus Cue"
            else -> "Evening Reflection Cue"
        }
    }

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val activeSelection = remember(selectedId) { selectedId?.let { MindsetCatalog.findById(it) } }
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

    val searchResults = remember(searchQuery) { MindsetCatalog.search(searchQuery) }
    val savedEntries = remember(userState.bookmarks) { MindsetCatalog.bookmarkedEntries(userState.bookmarks) }

    val filteredQuotes = remember(allQuotes, originFilter) {
        originFilter.origin?.let { org -> allQuotes.filter { it.source.origin == org } } ?: allQuotes
    }
    val filteredPrinciples = remember(originFilter) {
        val base = MindsetCatalog.principles
        originFilter.origin?.let { org -> base.filter { it.source.origin == org } } ?: base
    }
    val filteredReminders = remember(originFilter, situationFilter) {
        MindsetCatalog.reminders.filter { item ->
            (originFilter.origin == null || item.source.origin == originFilter.origin) &&
                (situationFilter == null || item.situation == situationFilter)
        }
    }
    val filteredChallenges = remember(allChallenges, originFilter, difficultyFilter) {
        allChallenges.filter { item ->
            (originFilter.origin == null || item.source.origin == originFilter.origin) &&
                (difficultyFilter == null || item.difficulty == difficultyFilter)
        }
    }
    val filteredExamples = remember(originFilter) {
        val base = MindsetCatalog.examples
        originFilter.origin?.let { org -> base.filter { it.source.origin == org } } ?: base
    }
    val filteredReflections = remember(originFilter) {
        val base = MindsetCatalog.reflections
        originFilter.origin?.let { org -> base.filter { it.source.origin == org } } ?: base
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    ScreenHeading(
                        eyebrow = "Habit Science · 21 Books",
                        title = "Mindset",
                        subtitle = if (userState.completedActionsCount() > 0) {
                            "${userState.completedActionsCount()} completed actions · ${userState.bookmarks.size} saved"
                        } else {
                            "Daily quotes, practical playbooks, and tools you can implement right away."
                        }
                    )
                }
            }

            if (searchOpen) {
                item(key = "search-box", contentType = "search") {
                    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search quotes, 2-min rule, Deep Work, Grit...") },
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
                            title = "Search ${MindsetCatalog.totalItemCount()} insights",
                            description = "Try 'habit stacking', 'two-minute', 'goldilocks', 'deep work', or 'never miss twice'.",
                            symbol = "⌕"
                        )
                    }
                } else if (searchResults.isEmpty()) {
                    item(key = "search-empty", contentType = "empty") {
                        EmptyState(
                            title = "No matching insights",
                            description = "Try another keyword like 'cue', 'identity', 'grit', or 'friction'.",
                            symbol = "✦"
                        )
                    }
                } else {
                    item(key = "search-count", contentType = "heading") {
                        SectionLabel("${searchResults.size} matches", color = palette.accentAmber)
                    }
                    items(searchResults, key = { "search-${it.id}" }, contentType = { "search-hit" }) { hit ->
                        SearchEntryCard(entry = hit, onClick = { selectedId = hit.id })
                    }
                }
            } else if (savedOnlyOpen) {
                item(key = "saved-heading", contentType = "heading") {
                    SectionLabel("Saved Bookmarks (${savedEntries.size})", color = palette.accentAmber)
                }
                if (savedEntries.isEmpty()) {
                    item(key = "saved-empty", contentType = "empty") {
                        EmptyState(
                            title = "Nothing saved yet",
                            description = "Tap the bookmark icon on any quote, tip, story, or reflection exercise to keep it here.",
                            symbol = "★"
                        )
                    }
                } else {
                    items(savedEntries, key = { "saved-${it.id}" }, contentType = { "saved-hit" }) { hit ->
                        SearchEntryCard(entry = hit, onClick = { selectedId = hit.id })
                    }
                }
            } else {
                item(key = "mindset-tabs", contentType = "tabs") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(MindsetTab.entries, key = { it.name }) { tab ->
                            LiquidGlassPill(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                    color = palette.pureWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                when (activeTab) {
                    MindsetTab.TODAY -> {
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
                                        showNotice(if (wasSaved) "Removed bookmark" else "Saved quote")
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

                        item(key = "contextual-cue", contentType = "cue") {
                            Box(Modifier.animateItem()) {
                                ContextualCueCard(
                                    reminder = contextualReminder,
                                    contextReason = contextReason,
                                    onClick = { selectedId = contextualReminder.id }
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
                                        showNotice(if (!wasDone) "Daily challenge complete!" else "Challenge unchecked")
                                    },
                                    onOpenDetail = { selectedId = dailyChallenge.id }
                                )
                            }
                        }

                        item(key = "laws-heading", contentType = "heading") {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    SectionLabel("Behavior Architecture", color = palette.accentAmber)
                                    Text("The 4 Laws Playbook", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                }
                                TextButton(onClick = { activeTab = MindsetTab.FOUR_LAWS }) {
                                    Text("Cheat Sheet", color = palette.accentAmber)
                                }
                            }
                        }

                        item(key = "laws-grid", contentType = "laws") {
                            FourLawsHubGrid(
                                laws = MindsetCatalog.laws,
                                userState = userState,
                                onSelectLaw = { selectedId = it.id }
                            )
                        }

                        item(key = "tools-heading", contentType = "heading") {
                            Column(Modifier.padding(top = 4.dp)) {
                                SectionLabel("Implementable Now", color = palette.accentAmber)
                                Text("Interactive Mindset Tools", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            }
                        }

                        item(key = "tools-shelf", contentType = "tools") {
                            QuickToolsRow(onOpenTool = { selectedId = it })
                        }

                        item(key = "directory-heading", contentType = "heading") {
                            Column(Modifier.padding(top = 4.dp)) {
                                SectionLabel("Explore Everything", color = palette.accentAmber)
                                Text("Inside Mindset", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            }
                        }

                        items(directorySections(), key = { "dir-${it.tab.name}" }, contentType = { "directory" }) { entry ->
                            DirectoryCard(entry = entry, onClick = { activeTab = entry.tab })
                        }
                    }

                    MindsetTab.QUOTES -> {
                        item(key = "quotes-filter", contentType = "filter") {
                            OriginFilterRow(selected = originFilter, onSelect = { originFilter = it })
                        }
                        item(key = "quotes-count", contentType = "heading") {
                            SectionLabel("${filteredQuotes.size} quotes & original reminders", color = palette.accentAmber)
                        }
                        items(filteredQuotes, key = { it.id }, contentType = { "quote" }) { quote ->
                            QuoteListCard(
                                quote = quote,
                                bookmarked = userState.isBookmarked(quote.id),
                                onBookmark = { store.toggleBookmark(quote.id) },
                                onClick = { selectedId = quote.id }
                            )
                        }
                    }

                    MindsetTab.FOUR_LAWS -> {
                        item(key = "laws-intro", contentType = "heading") {
                            Text(
                                "Tap any Law below for step-by-step build & break instructions, checklists, and 20-book mappings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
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

                    MindsetTab.TIPS -> {
                        item(key = "tips-filter", contentType = "filter") {
                            OriginFilterRow(selected = originFilter, onSelect = { originFilter = it })
                        }
                        item(key = "tips-count", contentType = "heading") {
                            SectionLabel("${filteredPrinciples.size} practical techniques", color = palette.accentAmber)
                        }
                        items(filteredPrinciples, key = { it.id }, contentType = { "principle" }) { p ->
                            PrincipleListCard(
                                principle = p,
                                practiced = p.id in userState.practicedIds,
                                bookmarked = userState.isBookmarked(p.id),
                                onClick = { selectedId = p.id }
                            )
                        }
                    }

                    MindsetTab.REMINDERS -> {
                        item(key = "rem-filter-origin", contentType = "filter") {
                            OriginFilterRow(selected = originFilter, onSelect = { originFilter = it })
                        }
                        item(key = "rem-filter-situation", contentType = "filter") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item(key = "sit-all") {
                                    LiquidGlassPill(
                                        selected = situationFilter == null,
                                        onClick = { situationFilter = null },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("All Moments", style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
                                    }
                                }
                                items(ReminderSituation.entries, key = { it.name }) { sit ->
                                    LiquidGlassPill(
                                        selected = situationFilter == sit,
                                        onClick = { situationFilter = if (situationFilter == sit) null else sit },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(sit.label, style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
                                    }
                                }
                            }
                        }
                        item(key = "rem-count", contentType = "heading") {
                            SectionLabel("${filteredReminders.size} situational cues", color = palette.accentAmber)
                        }
                        items(filteredReminders, key = { it.id }, contentType = { "reminder" }) { rem ->
                            ReminderListCard(reminder = rem, onClick = { selectedId = rem.id })
                        }
                    }

                    MindsetTab.CHALLENGES -> {
                        item(key = "chal-filter", contentType = "filter") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OriginFilterRow(selected = originFilter, onSelect = { originFilter = it })
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LiquidGlassPill(
                                        selected = difficultyFilter == null,
                                        onClick = { difficultyFilter = null },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("All Levels", style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
                                    }
                                    listOf(DifficultyLevel.BEGINNER, DifficultyLevel.INTERMEDIATE).forEach { diff ->
                                        LiquidGlassPill(
                                            selected = difficultyFilter == diff,
                                            onClick = { difficultyFilter = if (difficultyFilter == diff) null else diff },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(diff.label, style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
                                        }
                                    }
                                }
                            }
                        }
                        item(key = "chal-count", contentType = "heading") {
                            val doneCount = filteredChallenges.count { userState.isChallengeDoneToday(it.id, today) }
                            SectionLabel("${filteredChallenges.size} challenges · $doneCount completed today", color = palette.accentAmber)
                        }
                        items(filteredChallenges, key = { it.id }, contentType = { "challenge" }) { ch ->
                            ChallengeListCard(
                                challenge = ch,
                                doneToday = userState.isChallengeDoneToday(ch.id, today),
                                everDone = userState.isChallengeEverDone(ch.id),
                                onToggleToday = {
                                    val wasDone = userState.isChallengeDoneToday(ch.id, today)
                                    store.toggleChallengeToday(ch.id, today)
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showNotice(if (!wasDone) "Challenge completed!" else "Challenge unchecked")
                                },
                                onClick = { selectedId = ch.id }
                            )
                        }
                    }

                    MindsetTab.EXAMPLES -> {
                        item(key = "ex-filter", contentType = "filter") {
                            OriginFilterRow(selected = originFilter, onSelect = { originFilter = it })
                        }
                        item(key = "ex-count", contentType = "heading") {
                            SectionLabel("${filteredExamples.size} real-life case studies", color = palette.accentAmber)
                        }
                        items(filteredExamples, key = { it.id }, contentType = { "example" }) { ex ->
                            ExampleListCard(
                                example = ex,
                                bookmarked = userState.isBookmarked(ex.id),
                                onClick = { selectedId = ex.id }
                            )
                        }
                    }

                    MindsetTab.REFLECT -> {
                        item(key = "ref-filter", contentType = "filter") {
                            OriginFilterRow(selected = originFilter, onSelect = { originFilter = it })
                        }
                        item(key = "ref-count", contentType = "heading") {
                            SectionLabel("${filteredReflections.size} interactive exercises · ${userState.completedReflections.size} completed", color = palette.accentAmber)
                        }
                        items(filteredReflections, key = { it.id }, contentType = { "reflection" }) { ex ->
                            val hasSaved = (userState.reflectionInputs[ex.id]?.values?.any { it.isNotBlank() } == true) ||
                                (ex.interactiveMode == ReflectionInteractiveMode.SCORECARD_BUILDER && userState.scorecardItems.isNotEmpty())
                            ReflectionListCard(
                                exercise = ex,
                                completed = userState.isReflectionCompleted(ex.id),
                                hasSavedEntries = hasSaved,
                                onClick = { selectedId = ex.id }
                            )
                        }
                    }

                    MindsetTab.LIBRARY -> {
                        item(key = "lib-toggle", contentType = "toggle") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassPill(
                                    selected = libraryChaptersSelected,
                                    onClick = { libraryChaptersSelected = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Atomic Habits (${MindsetCatalog.atomicChapters.size})", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
                                }
                                LiquidGlassPill(
                                    selected = !libraryChaptersSelected,
                                    onClick = { libraryChaptersSelected = false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("20 Classics (${MindsetCatalog.companionBooks.size})", style = MaterialTheme.typography.labelLarge, color = palette.pureWhite)
                                }
                            }
                        }
                        if (libraryChaptersSelected) {
                            items(MindsetCatalog.atomicChapters, key = { it.id }, contentType = { "chapter" }) { ch ->
                                ChapterListCard(chapter = ch, onClick = { selectedId = ch.id })
                            }
                        } else {
                            items(MindsetCatalog.companionBooks, key = { it.id }, contentType = { "book" }) { book ->
                                BookListCard(book = book, onClick = { selectedId = book.id })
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
            enter = fadeIn() + slideInVertically { it / 12 },
            exit = fadeOut() + slideOutVertically { it / 12 }
        ) {
            activeSelection?.let { selection ->
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    )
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
                            prefs.edit().putString("bio", motto).apply()
                        },
                        onMessage = { showNotice(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OriginFilterRow(
    selected: OriginFilter,
    onSelect: (OriginFilter) -> Unit
) {
    val palette = PebbleTheme.palette
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(OriginFilter.entries, key = { it.name }) { filter ->
            LiquidGlassPill(
                selected = selected == filter,
                onClick = { onSelect(filter) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(filter.label, style = MaterialTheme.typography.labelSmall, color = palette.pureWhite)
            }
        }
    }
}

@Composable
private fun SearchEntryCard(
    entry: MindsetSearchEntry,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(24.dp), smoked = true, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MindsetChipBadge(entry.tab.label, highlighted = true)
                MindsetOriginBadge(entry.origin)
            }
            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(entry.sourceLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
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
            QuickToolCardSpec("re_03", "Intention Builder", "I will [X] at [Time] in [Place]", Icons.Default.Schedule),
            QuickToolCardSpec("re_06", "2-Minute Timer", "Shrink habits & start now", Icons.Default.Bolt),
            QuickToolCardSpec("re_04", "Habit Stacker", "After [Current], I will [New]", Icons.Default.Checklist),
            QuickToolCardSpec("re_07", "Identity Vote", "Set your Identity Motto", Icons.Default.Person),
            QuickToolCardSpec("re_01", "Habits Scorecard", "Audit daily +, -, = loops", Icons.Default.Edit),
            QuickToolCardSpec("re_17", "Reframe Lab", "Swap 'have to' -> 'get to'", Icons.Default.AutoAwesome)
        )
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(tools, key = { it.exerciseId }) { tool ->
            LiquidGlassCard(
                modifier = Modifier.width(196.dp),
                shape = RoundedCornerShape(24.dp),
                smoked = true,
                onClick = { onOpenTool(tool.exerciseId) }
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.obsidian,
                        border = BorderStroke(1.dp, palette.accentRimBorder),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(tool.icon, null, tint = palette.accentAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(tool.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private data class MindsetDirectoryEntry(
    val tab: MindsetTab,
    val title: String,
    val subtitle: String,
    val count: Int,
    val icon: ImageVector
)

private fun directorySections(): List<MindsetDirectoryEntry> = listOf(
    MindsetDirectoryEntry(MindsetTab.QUOTES, "Famous Quotes & Reminders", "Core excerpts & original daily inspiration.", MindsetCatalog.quotes.size, Icons.Default.FormatQuote),
    MindsetDirectoryEntry(MindsetTab.TIPS, "Tips & Tricks", "Step-by-step principles from 21 habit & focus books.", MindsetCatalog.principles.size, Icons.Default.Lightbulb),
    MindsetDirectoryEntry(MindsetTab.REMINDERS, "Mindset Reminders", "Short situational nudges for morning, focus & comebacks.", MindsetCatalog.reminders.size, Icons.Default.Notifications),
    MindsetDirectoryEntry(MindsetTab.CHALLENGES, "Daily Challenges", "Actionable 2–15 minute challenges you can check off.", MindsetCatalog.challenges.size, Icons.Default.Flag),
    MindsetDirectoryEntry(MindsetTab.EXAMPLES, "Real-Life Examples", "True stories, experiments & PebbleShift case studies.", MindsetCatalog.examples.size, Icons.Default.Explore),
    MindsetDirectoryEntry(MindsetTab.REFLECT, "Reflection Exercises", "Fillable labs, scorecards, timers & habit exporters.", MindsetCatalog.reflections.size, Icons.Default.Psychology),
    MindsetDirectoryEntry(MindsetTab.LIBRARY, "Chapter & Book Library", "All 20 Atomic Habits chapters + 20 classic books.", MindsetCatalog.atomicChapters.size + MindsetCatalog.companionBooks.size, Icons.Default.MenuBook)
)

@Composable
private fun DirectoryCard(
    entry: MindsetDirectoryEntry,
    onClick: () -> Unit
) {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), smoked = true, onClick = onClick) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.obsidian,
                border = BorderStroke(1.dp, palette.accentRimBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(entry.icon, contentDescription = null, tint = palette.accentOrange, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    MindsetChipBadge("${entry.count}")
                }
                Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Icon(Icons.Default.ChevronRight, null, tint = palette.textSecondary)
        }
    }
}
