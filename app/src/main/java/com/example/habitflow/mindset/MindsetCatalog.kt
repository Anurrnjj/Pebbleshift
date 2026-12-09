package com.example.habitflow.mindset

import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
sealed interface MindsetSelection {
    data class Quote(val item: MindsetQuote) : MindsetSelection
    data class Principle(val item: MindsetPrinciple) : MindsetSelection
    data class Law(val item: FourLawModule) : MindsetSelection
    data class Reminder(val item: MindsetReminder) : MindsetSelection
    data class Challenge(val item: DailyChallenge) : MindsetSelection
    data class Example(val item: RealLifeExample) : MindsetSelection
    data class Reflection(val item: ReflectionExercise) : MindsetSelection
    data class Chapter(val item: AtomicChapterSummary) : MindsetSelection
    data class Book(val item: CompanionBookSummary) : MindsetSelection
}

object MindsetCatalog {
    private val WHITESPACE_REGEX = Regex("\\s+")

    val quotes: List<MindsetQuote> get() = MindsetQuotesData.allQuotes
    val principles: List<MindsetPrinciple> get() = MindsetPrinciplesData.allPrinciples
    val laws: List<FourLawModule> get() = MindsetFourLawsData.laws
    val reminders: List<MindsetReminder> get() = MindsetRemindersData.allReminders
    val challenges: List<DailyChallenge> get() = MindsetChallengesData.allChallenges
    val examples: List<RealLifeExample> get() = MindsetExamplesData.allExamples
    val reflections: List<ReflectionExercise> get() = MindsetReflectionsData.allReflections
    val atomicChapters: List<AtomicChapterSummary> get() = MindsetBooksData.atomicChapters
    val companionBooks: List<CompanionBookSummary> get() = MindsetBooksData.companionBooks

    private val byId: Map<String, MindsetSelection> by lazy {
        buildMap {
            quotes.forEach { put(it.id, MindsetSelection.Quote(it)) }
            principles.forEach { put(it.id, MindsetSelection.Principle(it)) }
            laws.forEach { put(it.id, MindsetSelection.Law(it)) }
            reminders.forEach { put(it.id, MindsetSelection.Reminder(it)) }
            challenges.forEach { put(it.id, MindsetSelection.Challenge(it)) }
            examples.forEach { put(it.id, MindsetSelection.Example(it)) }
            reflections.forEach { put(it.id, MindsetSelection.Reflection(it)) }
            atomicChapters.forEach { put(it.id, MindsetSelection.Chapter(it)) }
            companionBooks.forEach { put(it.id, MindsetSelection.Book(it)) }
        }
    }

    val searchIndex: List<MindsetSearchEntry> by lazy {
        buildList {
            quotes.forEach { q ->
                add(
                    MindsetSearchEntry(
                        id = q.id,
                        tab = MindsetTab.QUOTES,
                        title = q.title,
                        subtitle = q.quoteText,
                        sourceLabel = q.source.shortAuthor() ?: q.categoryTag,
                        origin = q.source.origin,
                        searchableText = "${q.title} ${q.quoteText} ${q.meaning} ${q.application} ${q.categoryTag} ${q.tags.joinToString(" ")} ${q.source.book} ${q.source.author}".lowercase(Locale.ROOT)
                    )
                )
            }
            laws.forEach { law ->
                add(
                    MindsetSearchEntry(
                        id = law.id,
                        tab = MindsetTab.FOUR_LAWS,
                        title = "Law ${law.number}: ${law.title}",
                        subtitle = law.corePrinciple,
                        sourceLabel = law.stageName,
                        origin = law.source.origin,
                        searchableText = "${law.title} ${law.inversionTitle} ${law.corePrinciple} ${law.strategies.joinToString(" ") { it.title + " " + it.description }}".lowercase(Locale.ROOT)
                    )
                )
            }
            principles.forEach { p ->
                add(
                    MindsetSearchEntry(
                        id = p.id,
                        tab = MindsetTab.TIPS,
                        title = p.title,
                        subtitle = p.summary,
                        sourceLabel = "${p.category} · ${p.estimatedMinutes} min",
                        origin = p.source.origin,
                        searchableText = "${p.title} ${p.category} ${p.summary} ${p.whyItWorks} ${p.example} ${p.tags.joinToString(" ")} ${p.source.book} ${p.source.author}".lowercase(Locale.ROOT)
                    )
                )
            }
            reminders.forEach { r ->
                add(
                    MindsetSearchEntry(
                        id = r.id,
                        tab = MindsetTab.REMINDERS,
                        title = r.title,
                        subtitle = r.shortReminder,
                        sourceLabel = r.situation.label,
                        origin = r.source.origin,
                        searchableText = "${r.title} ${r.shortReminder} ${r.explanation} ${r.practicalAction} ${r.category} ${r.tags.joinToString(" ")} ${r.source.book}".lowercase(Locale.ROOT)
                    )
                )
            }
            challenges.forEach { c ->
                add(
                    MindsetSearchEntry(
                        id = c.id,
                        tab = MindsetTab.CHALLENGES,
                        title = c.title,
                        subtitle = c.objective,
                        sourceLabel = "${c.estimatedMinutes} min · ${c.difficulty.label}",
                        origin = c.source.origin,
                        searchableText = "${c.title} ${c.objective} ${c.instructions} ${c.principle} ${c.tags.joinToString(" ")} ${c.source.book}".lowercase(Locale.ROOT)
                    )
                )
            }
            examples.forEach { e ->
                add(
                    MindsetSearchEntry(
                        id = e.id,
                        tab = MindsetTab.EXAMPLES,
                        title = e.title,
                        subtitle = e.lesson,
                        sourceLabel = e.principle.substringBefore(" (PebbleShift").trimEnd('.', ' '),
                        origin = e.source.origin,
                        searchableText = "${e.title} ${e.situation} ${e.problem} ${e.principle} ${e.lesson} ${e.tags.joinToString(" ")} ${e.source.book} ${e.source.author}".lowercase(Locale.ROOT)
                    )
                )
            }
            reflections.forEach { r ->
                add(
                    MindsetSearchEntry(
                        id = r.id,
                        tab = MindsetTab.REFLECT,
                        title = r.title,
                        subtitle = r.purpose,
                        sourceLabel = "${r.category} · ${r.estimatedMinutes} min",
                        origin = r.source.origin,
                        searchableText = "${r.title} ${r.purpose} ${r.category} ${r.tags.joinToString(" ")} ${r.source.book}".lowercase(Locale.ROOT)
                    )
                )
            }
            atomicChapters.forEach { ch ->
                add(
                    MindsetSearchEntry(
                        id = ch.id,
                        tab = MindsetTab.LIBRARY,
                        title = "${ch.numberLabel}: ${ch.title}",
                        subtitle = ch.takeaway,
                        sourceLabel = ch.lawTag,
                        origin = SourceOrigin.ATOMIC_HABITS,
                        searchableText = "${ch.numberLabel} ${ch.title} ${ch.lawTag} ${ch.narrativeHook} ${ch.takeaway} ${ch.keyFrameworks.joinToString(" ")} Atomic Habits James Clear".lowercase(Locale.ROOT)
                    )
                )
            }
            companionBooks.forEach { b ->
                add(
                    MindsetSearchEntry(
                        id = b.id,
                        tab = MindsetTab.LIBRARY,
                        title = b.title,
                        subtitle = b.topTakeaway,
                        sourceLabel = "${b.author} · ${b.focusArea}",
                        origin = SourceOrigin.CLASSIC_BOOK,
                        searchableText = "${b.title} ${b.author} ${b.focusArea} ${b.coreFramework} ${b.atomicParallel} ${b.topTakeaway}".lowercase(Locale.ROOT)
                    )
                )
            }
        }
    }

    fun findById(id: String): MindsetSelection? = byId[id]

    fun search(query: String): List<MindsetSearchEntry> {
        val cleaned = query.trim().lowercase(Locale.ROOT)
        if (cleaned.isEmpty()) return emptyList()
        val tokens = cleaned.split(WHITESPACE_REGEX)
        return searchIndex.filter { entry ->
            val target = entry.searchableText
            tokens.all { token -> target.contains(token) }
        }
    }

    fun bookmarkedEntries(bookmarks: Set<String>): List<MindsetSearchEntry> {
        if (bookmarks.isEmpty()) return emptyList()
        return searchIndex.filter { it.id in bookmarks }
    }

    fun totalItemCount(): Int = searchIndex.size
}
