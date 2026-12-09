package com.example.habitflow.mindset

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

/** Navigation tabs inside the Mindset experience. */
enum class MindsetTab(val label: String) {
    TODAY("Today"),
    QUOTES("Quotes"),
    FOUR_LAWS("4 Laws"),
    TIPS("Tips & Tricks"),
    REMINDERS("Reminders"),
    CHALLENGES("Challenges"),
    EXAMPLES("Examples"),
    REFLECT("Reflect"),
    LIBRARY("Library")
}

/** Distinguishes book-derived paraphrased concepts from PebbleShift-created original material. */
enum class SourceOrigin(val badgeLabel: String) {
    ATOMIC_HABITS("Atomic Habits"),
    CLASSIC_BOOK("20 Classics"),
    PEBBLESHIFT_ORIGINAL("PebbleShift Original")
}

enum class DifficultyLevel(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ALL("All Levels")
}

/** Optional template used to prefill HabitCreatorScreen from a Mindset item. */
@Immutable
data class HabitPrefill(
    val name: String,
    val cue: String = "",
    val identity: String = "",
    val note: String = "",
    val emoji: String = "🌱"
)

/** Attribution metadata keeping source citations accurate and transparent. */
@Immutable
data class MindsetSource(
    val origin: SourceOrigin,
    val book: String,
    val author: String,
    val chapter: String,
    val pageRef: String = ""
) {
    /** Returns only the author for real quotes/books, or null for original reminders. */
    fun shortAuthor(): String? =
        if (origin == SourceOrigin.PEBBLESHIFT_ORIGINAL) null else author.takeIf { it.isNotBlank() }

    /** Minimal credit ("Author, Book") for detail views where attribution is genuinely needed. */
    fun quietCredit(): String? {
        if (origin == SourceOrigin.PEBBLESHIFT_ORIGINAL) return null
        val cleanAuthor = author.trim()
        val cleanBook = book.trim()
        return when {
            cleanAuthor.isNotEmpty() && cleanBook.isNotEmpty() -> "$cleanAuthor · $cleanBook"
            cleanAuthor.isNotEmpty() -> cleanAuthor
            cleanBook.isNotEmpty() -> cleanBook
            else -> null
        }
    }

    fun displayLabel(): String = quietCredit().orEmpty()
}

internal object MindsetSources {
    fun atomicHabits(chapter: String, pageRef: String = "") = MindsetSource(
        origin = SourceOrigin.ATOMIC_HABITS,
        book = "Atomic Habits",
        author = "James Clear",
        chapter = chapter,
        pageRef = pageRef
    )

    fun classic(book: String, author: String, chapter: String) = MindsetSource(
        origin = SourceOrigin.CLASSIC_BOOK,
        book = book,
        author = author,
        chapter = chapter
    )

    fun original(inspiration: String) = MindsetSource(
        origin = SourceOrigin.PEBBLESHIFT_ORIGINAL,
        book = "PebbleShift Original",
        author = "PebbleShift",
        chapter = inspiration
    )
}

@Immutable
data class MindsetQuote(
    val id: String,
    val title: String,
    val quoteText: String,
    val meaning: String,
    val authorIntent: String,
    val application: String,
    val categoryTag: String,
    val tags: List<String>,
    val source: MindsetSource,
    val isOriginalReminder: Boolean = false,
    val habitPrefill: HabitPrefill? = null,
    val taskSuggestion: String? = null
)

@Immutable
data class MindsetPrinciple(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val whyItWorks: String,
    val actionSteps: List<String>,
    val example: String,
    val commonMistakes: String,
    val quickExercise: String,
    val estimatedMinutes: Int,
    val difficulty: DifficultyLevel,
    val tags: List<String>,
    val source: MindsetSource,
    val habitPrefill: HabitPrefill? = null,
    val taskSuggestion: String? = null
)

@Immutable
data class LawStrategy(
    val title: String,
    val description: String,
    val sourceRef: String
)

@Immutable
data class LawCrossBookRow(
    val book: String,
    val author: String,
    val insight: String
)

@Immutable
data class FourLawModule(
    val id: String,
    val number: Int,
    val title: String,
    val stageName: String,
    val inversionTitle: String,
    val corePrinciple: String,
    val strategies: List<LawStrategy>,
    val buildGoodSteps: List<String>,
    val breakBadSteps: List<String>,
    val goodExample: String,
    val badExample: String,
    val commonMistakes: List<String>,
    val checklist: List<String>,
    val bookCrossReferences: List<LawCrossBookRow>,
    val source: MindsetSource,
    val habitPrefill: HabitPrefill
)

enum class ReminderSituation(val label: String) {
    MORNING("Morning"),
    DECISIVE_MOMENT("Decision Point"),
    PROCRASTINATION("Procrastination"),
    COMEBACK("Comeback / Missed"),
    EVENING("Evening"),
    WEEKLY("Weekly Review"),
    FOCUS("Deep Focus"),
    ANYTIME("Anytime")
}

@Immutable
data class MindsetReminder(
    val id: String,
    val title: String,
    val shortReminder: String,
    val explanation: String,
    val practicalAction: String,
    val situationLabel: String,
    val situation: ReminderSituation,
    val category: String,
    val tags: List<String>,
    val source: MindsetSource,
    val habitPrefill: HabitPrefill? = null,
    val taskSuggestion: String? = null
)

@Immutable
data class DailyChallenge(
    val id: String,
    val title: String,
    val objective: String,
    val instructions: String,
    val completionCondition: String,
    val principle: String,
    val difficulty: DifficultyLevel,
    val estimatedMinutes: Int,
    val tags: List<String>,
    val source: MindsetSource,
    val hasTwoMinTimer: Boolean = false,
    val habitPrefill: HabitPrefill? = null
)

@Immutable
data class RealLifeExample(
    val id: String,
    val title: String,
    val situation: String,
    val problem: String,
    val principle: String,
    val whatChanged: String,
    val lesson: String,
    val practicalApplication: String,
    val tags: List<String>,
    val source: MindsetSource,
    val habitPrefill: HabitPrefill? = null
)

enum class ReflectionInteractiveMode {
    STANDARD_FORM,
    INTENTION_BUILDER,
    HABIT_STACK_BUILDER,
    TWO_MIN_SHRINKER,
    IDENTITY_BUILDER,
    REFRAME_LAB,
    SCORECARD_BUILDER,
    FRICTION_AUDIT,
    RATING_SLIDERS
}

@Immutable
data class ReflectionFieldSpec(
    val key: String,
    val label: String,
    val placeholder: String = "",
    val isMultiline: Boolean = false,
    val isSlider: Boolean = false,
    val sliderMinLabel: String = "1",
    val sliderMaxLabel: String = "5"
)

@Immutable
data class ReflectionExercise(
    val id: String,
    val title: String,
    val purpose: String,
    val instructions: List<String>,
    val completionCondition: String,
    val category: String,
    val estimatedMinutes: Int,
    val tags: List<String>,
    val source: MindsetSource,
    val interactiveMode: ReflectionInteractiveMode = ReflectionInteractiveMode.STANDARD_FORM,
    val fields: List<ReflectionFieldSpec> = emptyList(),
    val supportsHabitExport: Boolean = false,
    val supportsIdentityMottoExport: Boolean = false,
    val supportsTaskExport: Boolean = false
)

@Immutable
data class AtomicChapterSummary(
    val id: String,
    val numberLabel: String,
    val title: String,
    val lawTag: String,
    val pageRange: String,
    val narrativeHook: String,
    val keyFrameworks: List<String>,
    val takeaway: String
)

@Immutable
data class CompanionBookSummary(
    val id: String,
    val rank: Int,
    val title: String,
    val author: String,
    val year: String,
    val focusArea: String,
    val coreFramework: String,
    val keyChapters: List<String>,
    val atomicParallel: String,
    val topTakeaway: String
)

/** Unified search hit for global search and saved bookmarks across all Mindset content. */
@Immutable
data class MindsetSearchEntry(
    val id: String,
    val tab: MindsetTab,
    val title: String,
    val subtitle: String,
    val sourceLabel: String,
    val origin: SourceOrigin,
    val searchableText: String
)

/** Deterministic daily pickers so each day surfaces a fresh item without consecutive repeats. */
object MindsetDailyEngine {
    private const val QUOTE_SALT = 0x517CC1B727220A95L
    private const val CHALLENGE_SALT = 0x49D049BB133111EBL
    private const val REMINDER_SALT = 0x6C62272E07BB0142L

    private fun shuffledIndices(size: Int, cycleIndex: Long, salt: Long): MutableList<Int> {
        val list = MutableList(size) { it }
        val seed = cycleIndex * -0x61C8864680B583EBL xor salt
        list.shuffle(Random(seed))
        return list
    }

    private fun cycleOrder(size: Int, cycleIndex: Long, salt: Long): List<Int> {
        val order = shuffledIndices(size, cycleIndex, salt)
        if (size >= 3) {
            val prevLast = shuffledIndices(size, cycleIndex - 1, salt).last()
            if (order[0] == prevLast) {
                val first = order[0]
                order[0] = order[1]
                order[1] = first
            }
        }
        return order
    }

    /**
     * Picks an item for [date] using a per-cycle deterministic Fisher-Yates shuffle.
     * Ensures the same date always gives the same pick while avoiding back-to-back repeats
     * within cycles and across cycle boundaries.
     */
    fun <T> pickForDate(date: LocalDate, items: List<T>, salt: Long = QUOTE_SALT): T {
        require(items.isNotEmpty()) { "Cannot pick daily item from empty list" }
        if (items.size == 1) return items.first()
        val epochDay = date.toEpochDay()
        val sizeLong = items.size.toLong()
        val pos = Math.floorMod(epochDay, sizeLong).toInt()
        if (items.size == 2) return items[pos]
        val cycle = Math.floorDiv(epochDay, sizeLong)
        val order = cycleOrder(items.size, cycle, salt)
        return items[order[pos]]
    }

    fun quoteOfTheDay(date: LocalDate, quotes: List<MindsetQuote>): MindsetQuote =
        pickForDate(date, quotes, QUOTE_SALT)

    fun challengeOfTheDay(date: LocalDate, challenges: List<DailyChallenge>): DailyChallenge =
        pickForDate(date, challenges, CHALLENGE_SALT)

    /** Picks a relevant mindset cue based on streak state, day of week, and time of day. */
    fun contextualReminder(
        now: LocalDateTime,
        activeHabitCount: Int,
        neverMissTwice: Boolean,
        reminders: List<MindsetReminder>
    ): MindsetReminder {
        require(reminders.isNotEmpty()) { "Reminders list must not be empty" }
        val targetSituation = when {
            activeHabitCount == 0 -> ReminderSituation.PROCRASTINATION
            !neverMissTwice -> ReminderSituation.COMEBACK
            now.dayOfWeek == DayOfWeek.SUNDAY && now.hour >= 12 -> ReminderSituation.WEEKLY
            now.hour in 5..11 -> ReminderSituation.MORNING
            now.hour in 12..17 -> ReminderSituation.FOCUS
            else -> ReminderSituation.EVENING
        }
        val matching = reminders.filter { it.situation == targetSituation }
        val pool = matching.ifEmpty { reminders }
        return pickForDate(now.toLocalDate(), pool, REMINDER_SALT + targetSituation.ordinal)
    }

    /** Picks a random quote different from [currentId] when the user taps Shuffle. */
    fun randomOtherQuote(
        currentId: String,
        quotes: List<MindsetQuote>,
        random: Random = Random.Default
    ): MindsetQuote {
        require(quotes.isNotEmpty()) { "Quotes list must not be empty" }
        val candidates = quotes.filter { it.id != currentId }
        return (if (candidates.isNotEmpty()) candidates else quotes).random(random)
    }
}
