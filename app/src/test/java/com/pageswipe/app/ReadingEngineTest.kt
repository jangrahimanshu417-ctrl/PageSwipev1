package com.pageswipe.app

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ReadingEngineTest {
    private fun book(id: String, pace: Pace = Pace.STEADY, short: Boolean = false) = BookVolume(
        id, id, "Test author", BookThemeStyle.FICTION_MAGIC, pacing = pace,
        shortChapterFriendly = short, traits = ReadingDna(pacingMomentum = if (pace == Pace.RELAXED) 35.0 else 85.0)
    )

    @Test fun curatedCatalogHasOneHundredUniqueBooksAndTwentyPerStyle() {
        assertEquals(100, Top100Catalog.books.size)
        assertEquals(100, Top100Catalog.books.map { it.id }.distinct().size)
        assertTrue(Top100Catalog.books.groupingBy { it.style }.eachCount().values.all { it == 20 })
    }

    @Test fun swipeSignalsLearnButRemainWeakerThanReadRatings() {
        val slow = book("slow", Pace.RELAXED)
        val save = ReadingDnaEngine.calculate(listOf(slow.copy(vibe = ShelfVibe.WANT_TO_READ)))
        val pass = ReadingDnaEngine.calculate(listOf(slow.copy(isDismissed = true)))
        val love = ReadingDnaEngine.calculate(listOf(slow.copy(vibe = ShelfVibe.LOVED)))
        assertTrue(save.pacingMomentum < 50)
        assertTrue(pass.pacingMomentum > 50)
        assertTrue(love.pacingMomentum < save.pacingMomentum)
        assertFalse(slow.copy(vibe = ShelfVibe.WANT_TO_READ).rated)
        assertTrue(ReadingDnaEngine.calculate(listOf(slow.copy(vibe = ShelfVibe.TOO_SLOW))).pacingMomentum > 50)
    }

    @Test fun slowBurnDislikeAppliesSixteenPointPenaltyAndExcludedBooksNeverRank() {
        val candidate = book("candidate", Pace.RELAXED)
        val unrelatedRating = book("rated", Pace.RELAXED).copy(style = BookThemeStyle.THRILLERS_TWISTS, vibe = ShelfVibe.TOO_SLOW)
        val preferred = setOf(BookThemeStyle.FICTION_MAGIC)
        val before = ReadingDnaEngine.rankRecommendations(listOf(candidate), preferred, ReadingDna()).single()
        val after = ReadingDnaEngine.rankRecommendations(listOf(candidate, unrelatedRating), preferred, ReadingDna()).single()
        assertEquals(16.0, before.score - after.score, .001)
        assertTrue(after.match in 65..99)
        assertTrue(ReadingDnaEngine.rankRecommendations(listOf(candidate.copy(isDismissed = true), candidate.copy(id = "saved", vibe = ShelfVibe.WANT_TO_READ)), preferred, ReadingDna()).isEmpty())
    }

    @Test fun matchmakerHonoursAllThreePromptsAndNeverInventsMissingPacing() {
        val eligible = book("eligible", Pace.BREAKNECK, short = true)
        val unknown = eligible.copy(id = "unknown", pacing = null)
        val longChapters = eligible.copy(id = "long", shortChapterFriendly = false)
        val wrongGenre = eligible.copy(id = "genre", style = BookThemeStyle.SCIFI_BIG_IDEAS)
        val saved = eligible.copy(id = "saved", vibe = ShelfVibe.WANT_TO_READ)
        val filters = MatchFilters(Pace.BREAKNECK, ReadingCadence.SHORT, BookThemeStyle.FICTION_MAGIC)
        assertEquals(eligible, OnePickMatchmaker.pick(listOf(unknown, longChapters, wrongGenre, saved, eligible), filters, Random(7)))
        assertNull(OnePickMatchmaker.pick(listOf(eligible.copy(isDismissed = true)), filters))
    }

    @Test fun surpriseGenreRemainsRandomWithinEligibilityAndConsumedPicksAreExcluded() {
        val first = book("first")
        val second = book("second").copy(style = BookThemeStyle.SCIFI_BIG_IDEAS)
        val filters = MatchFilters()
        val picks = (0..20).mapNotNull { OnePickMatchmaker.pick(listOf(first, second), filters, Random(it))?.id }.toSet()
        assertEquals(setOf("first", "second"), picks)
        assertEquals(second, OnePickMatchmaker.pick(listOf(first.copy(vibe = ShelfVibe.LOVED), second), filters, Random(1)))
    }

    @Test fun busyAndUnspecifiedDnfAreNeutralButPacingReasonLearns() {
        val unfinished = book("dnf", Pace.RELAXED).copy(vibe = ShelfVibe.DID_NOT_FINISH, dnf = true)
        assertEquals(ReadingDna(), ReadingDnaEngine.calculate(listOf(unfinished)))
        assertEquals(ReadingDna(), ReadingDnaEngine.calculate(listOf(unfinished.copy(dnfReason = DnfReason.LIFE_BUSY))))
        assertTrue(ReadingDnaEngine.calculate(listOf(unfinished.copy(dnfReason = DnfReason.TOO_SLOW))).pacingMomentum > 50)
        assertEquals(ShelfSection.UNFINISHED, unfinished.shelfSection)
    }

    @Test fun temporaryFiltersIncludeUnknownPaceWithoutRewritingPreferences() {
        val unknown = book("unknown").copy(pacing = null, style = BookThemeStyle.PSYCHOLOGY)
        val preferred = setOf(BookThemeStyle.FICTION_MAGIC)
        val filters = DiscoveryFilters(setOf(BookThemeStyle.PSYCHOLOGY), Pace.BREAKNECK)
        val ranked = ReadingDnaEngine.rankRecommendations(listOf(unknown, book("other")), preferred, ReadingDna(), filters)
        assertEquals(listOf(unknown), ranked.map { it.book })
        assertTrue(ranked.single().reason.contains("pace unknown"))
        assertNull(OnePickMatchmaker.pick(listOf(unknown), MatchFilters(Pace.BREAKNECK)))
        assertEquals(setOf(BookThemeStyle.FICTION_MAGIC), preferred)
    }

    @Test fun initialDeckBalancesSelectedGenresBeforeLabelledExpansion() {
        val candidates = (0 until 120).map { index ->
            book("id$index").copy(style = if (index % 2 == 0) BookThemeStyle.PSYCHOLOGY else BookThemeStyle.SELF_HELP)
        }
        val deck = DiscoveryDeck.initial(candidates, setOf(BookThemeStyle.PSYCHOLOGY, BookThemeStyle.SELF_HELP))
        assertEquals(100, deck.size)
        assertEquals(50, deck.count { it.style == BookThemeStyle.PSYCHOLOGY })
        assertTrue(deck.none { it.relatedGenre })
        val small = DiscoveryDeck.initial(candidates, setOf(BookThemeStyle.LEADERSHIP_MIND))
        assertEquals(100, small.size)
        assertTrue(small.all { it.relatedGenre })
    }

    @Test fun freshBatchesDeduplicateWorksEditionsAndPreviouslyReactedBooks() {
        val seen = book("seen").copy(workKey = "/works/OL1W", vibe = ShelfVibe.LOVED)
        val alternate = seen.copy(id = "alternate", vibe = ShelfVibe.UNRATED, title = "Different edition title")
        val fresh = book("fresh").copy(isbn = "9781635575637")
        val edition = fresh.copy(id = "edition")
        assertEquals(listOf(fresh), DiscoveryDeck.fresh(listOf(alternate, fresh, edition), listOf(seen)))
    }
}
