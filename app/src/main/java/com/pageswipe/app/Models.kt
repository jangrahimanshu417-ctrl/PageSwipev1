package com.pageswipe.app

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.random.Random
import java.util.Locale

@Serializable
enum class BookThemeStyle(val label: String, val subject: String) {
    FICTION_MAGIC("Fantasy & Magic", "fantasy"),
    THRILLERS_TWISTS("Thrillers & Mystery", "mystery"),
    EMOTIONAL_HISTORICAL("Historical & Romance", "historical fiction"),
    LEADERSHIP_MIND("Leadership & Business", "business"),
    SCIFI_BIG_IDEAS("Sci-Fi", "science fiction"),
    FICTION("Fiction", "fiction"),
    SELF_HELP("Self-Help", "self-help"),
    PSYCHOLOGY("Psychology", "psychology"),
    MENTALISM("Performance Mentalism", "mentalism")
}

@Serializable
enum class VisualTheme(val label: String) {
    VINTAGE("Vintage Study"), CLEAN("Clean & Modern"),
    BOTANICAL("Botanical Conservatory"), MIDNIGHT("Midnight Lounge"),
    AMOLED("AMOLED Night Sky")
}

@Serializable
enum class AppPhase { STYLE_AND_THEME_SETUP, TOP_100_CALIBRATION, MAIN_STUDIO }

@Serializable
enum class ShelfVibe(val label: String, val hint: String = "") {
    UNRATED("Not rated"), LOVED("Hooked!", "One more chapter, please."),
    GOOD("Worth It!", "A solid read."), TOO_SLOW("Too Slow for Me!", "The pacing dragged; didn't enjoy it."),
    WANT_TO_READ("Want to Read"), DID_NOT_FINISH("Didn't Finish", "Started it, but put it down.");
    companion object {
        val ratings = listOf(LOVED, GOOD, TOO_SLOW, DID_NOT_FINISH)
    }
}

@Serializable
enum class DnfReason(val label: String) {
    TOO_SLOW("Too slow"), NOT_FOR_ME("Not for me"), LIFE_BUSY("Life got busy")
}

enum class ShelfSection(val label: String) {
    WANT("Want to Read"), READING("Reading"), FINISHED("Finished"), UNFINISHED("Unfinished")
}

@Serializable
data class DiscoveryFilters(val genres: Set<BookThemeStyle> = emptySet(), val pace: Pace? = null)

@Serializable
enum class Pace(val label: String) { BREAKNECK("Breakneck"), STEADY("Steady"), RELAXED("Relaxed") }

@Serializable
enum class ReadingCadence(val label: String) {
    ESCAPE("One sitting / vacation"), BREAKS("Chunks & breaks"), SHORT("Short daily chapters")
}

@Serializable
data class ReadingDna(
    val openness: Double = 50.0,
    val needForCognition: Double = 50.0,
    val narrativeTransportation: Double = 50.0,
    val socialCognition: Double = 50.0,
    val pacingMomentum: Double = 50.0
) {
    fun values() = listOf(openness, needForCognition, narrativeTransportation, socialCognition, pacingMomentum)
    companion object {
        val labels = listOf("Novelty & worlds", "Ideas & puzzles", "Story immersion", "Human empathy", "Pacing momentum")
        fun from(values: List<Double>) = ReadingDna(values[0], values[1], values[2], values[3], values[4])
    }
}

@Serializable
data class BookVolume(
    val id: String,
    val title: String,
    val author: String,
    val style: BookThemeStyle,
    val pacing: Pace? = null,
    val pages: Int? = null,
    val isbn: String = "",
    val customCoverUrl: String? = null,
    val traits: ReadingDna = ReadingDna(),
    val synopsis: String = "No spoiler-reviewed synopsis is available for this edition.",
    val publisherDescription: String = "",
    val whyMatch: String = "",
    val shortChapterFriendly: Boolean = false,
    val metadataNote: String = "Editorial reading tags; page counts vary by edition.",
    val vibe: ShelfVibe = ShelfVibe.UNRATED,
    val isDismissed: Boolean = false,
    val completed: Boolean = false,
    val isUserAdded: Boolean = false,
    val wasWanted: Boolean = false,
    val dnf: Boolean = false,
    val chapter: Int = 0,
    val totalChapters: Int = 0,
    val voiceNote: String = "",
    val premiseNote: String = "",
    val aftertasteNote: String = "",
    val workKey: String? = null,
    val relatedGenre: Boolean = false,
    val dnfReason: DnfReason? = null,
    val isReading: Boolean = false
) {
    val rated: Boolean get() = vibe in ShelfVibe.ratings || dnf
    val unswiped: Boolean get() = vibe == ShelfVibe.UNRATED && !isDismissed && !completed && !dnf && !isReading && !isUserAdded
    val coverUrl: String? get() = customCoverUrl?.replaceFirst("http://", "https://")
        ?: isbn.takeIf { it.isNotBlank() }?.let { "https://covers.openlibrary.org/b/isbn/$it-L.jpg?default=false" }
    val progress: Double get() = if (totalChapters > 0) chapter.toDouble() / totalChapters else 0.0
    val onShelf: Boolean get() = wasWanted || rated || completed || vibe == ShelfVibe.WANT_TO_READ || isUserAdded || isReading
    val shelfSection: ShelfSection get() = when {
        dnf || vibe == ShelfVibe.DID_NOT_FINISH -> ShelfSection.UNFINISHED
        completed || rated -> ShelfSection.FINISHED
        isReading || chapter > 0 -> ShelfSection.READING
        else -> ShelfSection.WANT
    }
}

@Serializable
data class MatchFilters(
    val pace: Pace = Pace.STEADY,
    val cadence: ReadingCadence = ReadingCadence.BREAKS,
    val genre: BookThemeStyle? = null
)

@Serializable
data class CompleteProfile(
    val format: String = "PageSwipeNativeProfile",
    val version: Int = 2,
    val phase: AppPhase = AppPhase.STYLE_AND_THEME_SETUP,
    val visualTheme: VisualTheme = VisualTheme.VINTAGE,
    val customBackdropUri: String? = null,
    val selectedStyles: Set<BookThemeStyle> = setOf(BookThemeStyle.FICTION_MAGIC),
    val books: List<BookVolume> = Top100Catalog.books,
    val baselineDna: ReadingDna = ReadingDna(),
    val liveReadingDna: ReadingDna = ReadingDna(),
    val tab: Int = 0,
    val matchFilters: MatchFilters = MatchFilters(),
    val matchStep: Int = 0,
    val matchedBookId: String? = null,
    val warmHighCut: Boolean = true,
    val chordGain: Float = 0.65f,
    val rainGain: Float = 0.25f,
    val bassGain: Float = 0.3f,
    val accentLocked: Boolean = true,
    val discoveryFilters: DiscoveryFilters = DiscoveryFilters(),
    val calibrationIds: List<String> = Top100Catalog.books.map { it.id },
    val activeBatchIds: List<String> = emptyList(),
    val catalogPages: Map<BookThemeStyle, Int> = emptyMap(),
    val exhaustedGenres: Set<BookThemeStyle> = emptySet()
)

data class Recommendation(val book: BookVolume, val score: Double, val match: Int, val reason: String)
data class ReadingPersonality(val primary: String, val secondary: String, val summary: String)

object ReadingDnaEngine {
    private val archetypes = listOf(
        "Novelty & World Architect", "Cognitive Puzzle & Idea Seeker", "Immersive Story Explorer",
        "Human Motive & Empathy Reader", "High-Velocity Momentum Reader"
    )

    fun signal(book: BookVolume): Double = when {
        book.dnf || book.vibe == ShelfVibe.DID_NOT_FINISH -> when (book.dnfReason) {
            DnfReason.TOO_SLOW -> -0.8
            DnfReason.NOT_FOR_ME -> -0.5
            else -> 0.0
        }
        book.vibe == ShelfVibe.LOVED -> 1.0
        book.vibe == ShelfVibe.GOOD -> 0.5
        book.vibe == ShelfVibe.TOO_SLOW -> -0.8
        book.isDismissed -> -0.15
        book.vibe == ShelfVibe.WANT_TO_READ -> 0.2
        else -> 0.0
    }

    fun genreTraits(style: BookThemeStyle, pace: Pace? = null): ReadingDna {
        val base = when (style) {
            BookThemeStyle.FICTION_MAGIC -> ReadingDna(85.0, 55.0, 85.0, 55.0)
            BookThemeStyle.THRILLERS_TWISTS -> ReadingDna(55.0, 80.0, 80.0, 55.0)
            BookThemeStyle.EMOTIONAL_HISTORICAL -> ReadingDna(60.0, 55.0, 75.0, 85.0)
            BookThemeStyle.LEADERSHIP_MIND -> ReadingDna(55.0, 85.0, 45.0, 70.0)
            BookThemeStyle.SCIFI_BIG_IDEAS -> ReadingDna(90.0, 80.0, 75.0, 50.0)
            BookThemeStyle.FICTION -> ReadingDna(65.0, 55.0, 80.0, 75.0)
            BookThemeStyle.SELF_HELP -> ReadingDna(60.0, 75.0, 45.0, 65.0)
            BookThemeStyle.PSYCHOLOGY -> ReadingDna(65.0, 85.0, 50.0, 85.0)
            BookThemeStyle.MENTALISM -> ReadingDna(80.0, 85.0, 55.0, 65.0)
        }
        return base.copy(pacingMomentum = when (pace) {
            Pace.BREAKNECK -> 85.0; Pace.STEADY -> 65.0; Pace.RELAXED -> 35.0; null -> 50.0
        })
    }

    fun calculate(books: List<BookVolume>): ReadingDna {
        val signals = books.filter { signal(it) != 0.0 }
        if (signals.isEmpty()) return ReadingDna()
        val values = (0..4).map { index ->
            val shift = signals.sumOf { book ->
                val weight = signal(book)
                if (index == 4 && (book.vibe == ShelfVibe.TOO_SLOW || book.dnfReason == DnfReason.TOO_SLOW))
                    (100 - book.traits.pacingMomentum) * 0.7
                else (book.traits.values()[index] - 50) * weight
            }
            (50 + shift / maxOf(2.0, signals.sumOf { abs(signal(it)) }) * 1.5).coerceIn(0.0, 100.0)
        }
        return ReadingDna.from(values)
    }

    fun derivePersonality(dna: ReadingDna): ReadingPersonality {
        val order = dna.values().withIndex().sortedByDescending { it.value }
        val primary = archetypes[order[0].index]
        val secondary = archetypes[order[1].index]
        return ReadingPersonality(primary, secondary,
            "Your swipes and ratings lean toward ${ReadingDna.labels[order[0].index].lowercase()}, " +
                "with ${ReadingDna.labels[order[1].index].lowercase()} as a secondary preference. " +
                "This is an evolving reading profile, not a clinical personality assessment.")
    }

    fun rankRecommendations(books: List<BookVolume>, preferred: Set<BookThemeStyle>, dna: ReadingDna,
                            filters: DiscoveryFilters = DiscoveryFilters()): List<Recommendation> {
        val dislikesSlow = books.any { (it.vibe == ShelfVibe.TOO_SLOW || it.dnfReason == DnfReason.TOO_SLOW) && it.traits.pacingMomentum < 55 }
        val learnedGenres = books.filter { signal(it) >= 0.5 }.map { it.style }.toSet()
        return books.filter { it.unswiped &&
            (if (filters.genres.isEmpty()) it.style in preferred || it.style in learnedGenres || it.relatedGenre else it.style in filters.genres) &&
            (filters.pace == null || it.pacing == null || it.pacing == filters.pace)
        }.map { book ->
            val distance = book.traits.values().zip(dna.values()).sumOf { (a, b) -> abs(a - b) } / 5
            val styleWeight = books.filter { it.style == book.style }.sumOf { signal(it) * 5 }.coerceIn(-12.0, 12.0)
            val penalty = if (dislikesSlow && book.pacing != null && book.traits.pacingMomentum < 55) 16 else 0
            val score = 88 - distance * 0.4 + styleWeight + 5 - penalty
            val trait = book.traits.values().withIndex().maxBy { it.value }.index
            Recommendation(book, score, score.toInt().coerceIn(65, 99),
                "${if (book.relatedGenre) "Related-genre discovery: " else ""}${book.style.label} for your interest in ${ReadingDna.labels[trait].lowercase()}" +
                    if (book.pacing == null) "; pace unknown." else
                    if (penalty > 0) "; note its slower pace." else ".")
        }.sortedByDescending { it.score }
    }
}

object DiscoveryDeck {
        private fun normalized(value: String) = value.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

        fun sameWork(a: BookVolume, b: BookVolume): Boolean =
            a.id == b.id || (a.workKey != null && a.workKey == b.workKey) ||
                (a.isbn.isNotBlank() && a.isbn == b.isbn) ||
                (normalized(a.title) == normalized(b.title) && normalized(a.author) == normalized(b.author))

        fun fresh(candidates: List<BookVolume>, existing: List<BookVolume>): List<BookVolume> {
            val result = mutableListOf<BookVolume>()
            candidates.forEach { candidate ->
                if (existing.none { sameWork(candidate, it) } && result.none { sameWork(candidate, it) }) result += candidate
            }
            return result
        }

        fun related(styles: Set<BookThemeStyle>): Set<BookThemeStyle> = styles.flatMap { style ->
            when (style) {
                BookThemeStyle.MENTALISM -> listOf(BookThemeStyle.PSYCHOLOGY, BookThemeStyle.FICTION_MAGIC, BookThemeStyle.THRILLERS_TWISTS)
                BookThemeStyle.PSYCHOLOGY, BookThemeStyle.SELF_HELP, BookThemeStyle.LEADERSHIP_MIND ->
                    listOf(BookThemeStyle.PSYCHOLOGY, BookThemeStyle.SELF_HELP, BookThemeStyle.LEADERSHIP_MIND)
                else -> listOf(BookThemeStyle.FICTION, BookThemeStyle.FICTION_MAGIC, BookThemeStyle.THRILLERS_TWISTS,
                    BookThemeStyle.EMOTIONAL_HISTORICAL, BookThemeStyle.SCIFI_BIG_IDEAS)
            }
        }.toSet() - styles

        fun initial(candidates: List<BookVolume>, preferred: Set<BookThemeStyle>, limit: Int = 100): List<BookVolume> {
            val unique = fresh(candidates, emptyList())
            val result = mutableListOf<BookVolume>()
            fun takeBalanced(styles: Set<BookThemeStyle>, expanded: Boolean) {
                val groups = styles.sortedBy { it.ordinal }.map { style -> unique.filter { it.style == style }.iterator() }
                while (result.size < limit && groups.any { it.hasNext() }) {
                    groups.forEach { group ->
                        if (result.size < limit && group.hasNext()) result += group.next().copy(relatedGenre = expanded)
                    }
                }
            }
            takeBalanced(preferred, false)
            takeBalanced(related(preferred), true)
            return result
        }
}

object OnePickMatchmaker {
    fun eligible(books: List<BookVolume>, filters: MatchFilters) = books.filter {
        it.unswiped && it.pacing == filters.pace &&
            (filters.genre == null || it.style == filters.genre) &&
            (filters.cadence != ReadingCadence.SHORT || it.shortChapterFriendly)
    }

    fun pick(books: List<BookVolume>, filters: MatchFilters, random: Random = Random.Default): BookVolume? {
        val eligible = eligible(books, filters)
        return eligible.takeIf { it.isNotEmpty() }?.let { it[random.nextInt(it.size)] }
    }

    fun reason(book: BookVolume, filters: MatchFilters): String {
        val rhythm = when (filters.cadence) {
            ReadingCadence.ESCAPE -> "an extended reading escape"
            ReadingCadence.BREAKS -> "reading in breaks"
            ReadingCadence.SHORT -> "short daily chapters, based on an editorial tag"
        }
        return "An unswiped ${book.style.label.lowercase()} pick with ${book.pacing?.label?.lowercase()} pacing for $rhythm."
    }
}
