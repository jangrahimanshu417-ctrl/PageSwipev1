package com.pageswipe.app

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.*
import org.junit.Test

class ProfileVaultTest {
    @Test fun completeProfileRoundTripsNotesProgressThemesFiltersAndMixer() {
        val books = Top100Catalog.books.mapIndexed { index, book ->
            if (index == 0) book.copy(vibe = ShelfVibe.LOVED, chapter = 9, totalChapters = 12,
                voiceNote = "My own note", premiseNote = "A premise", aftertasteNote = "Stayed with me", completed = true, wasWanted = true)
            else book
        }
        val profile = CompleteProfile(
            books = books, phase = AppPhase.MAIN_STUDIO, visualTheme = VisualTheme.BOTANICAL,
            tab = 2, matchFilters = MatchFilters(Pace.RELAXED, ReadingCadence.SHORT, BookThemeStyle.FICTION_MAGIC),
            rainGain = .17f, chordGain = .8f, liveReadingDna = ReadingDnaEngine.calculate(books),
            discoveryFilters = DiscoveryFilters(setOf(BookThemeStyle.PSYCHOLOGY), Pace.BREAKNECK),
            catalogPages = mapOf(BookThemeStyle.PSYCHOLOGY to 3), activeBatchIds = listOf(books[1].id),
            exhaustedGenres = setOf(BookThemeStyle.MENTALISM)
        )
        for (theme in listOf(VisualTheme.BOTANICAL, VisualTheme.AMOLED)) {
            val themed = profile.copy(visualTheme = theme)
            assertEquals(themed, ProfileCodec.decode(ProfileCodec.encode(themed)))
        }
    }

    @Test fun importedDerivedDnaIsRecomputedRatherThanTrusted() {
        val profile = CompleteProfile(books = Top100Catalog.books.mapIndexed { index, book ->
            if (index == 0) book.copy(vibe = ShelfVibe.LOVED) else book
        })
        val encoded = Json.parseToJsonElement(ProfileCodec.encode(profile)) as JsonObject
        val tampered = JsonObject(encoded + ("liveReadingDna" to Json.parseToJsonElement("""{"openness":0,"needForCognition":0,"narrativeTransportation":0,"socialCognition":0,"pacingMomentum":0}""")))
        assertEquals(ReadingDnaEngine.calculate(profile.books), ProfileCodec.decode(tampered.toString()).liveReadingDna)
    }

    @Test fun emptyJsonAndBrowserDesignBackupsCannotResetTheNativeLibrary() {
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.decode("{}") }
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.decode("""{"format":"PageSwipeDesignPreview","version":1}""") }
    }

    @Test fun invalidLibraryProgressAndDuplicateIdsAreRejectedBeforeImport() {
        val valid = CompleteProfile()
        assertThrows(IllegalArgumentException::class.java) {
            ProfileCodec.encode(valid.copy(books = listOf(valid.books[0], valid.books[0]), calibrationIds = listOf(valid.books[0].id)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProfileCodec.encode(valid.copy(books = listOf(valid.books[0].copy(chapter = 5, totalChapters = 2)),
                calibrationIds = listOf(valid.books[0].id)))
        }
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.encode(valid.copy(selectedStyles = emptySet())) }
        assertThrows(IllegalArgumentException::class.java) { ProfileCodec.encode(valid.copy(rainGain = Float.NaN)) }
    }

    @Test fun csvSupportsQuotedTitlesAndRejectsMalformedFieldsWithoutPartialImports() {
        val csv = "title,author,style,pacing,pages\r\n\"A book, with commas\",Writer,FICTION_MAGIC,STEADY,200\r\n"
        val imported = CsvLibraryImport.decode(csv).single()
        assertEquals("A book, with commas", imported.title)
        assertEquals(200, imported.pages)
        assertThrows(IllegalArgumentException::class.java) { CsvLibraryImport.decode("title,author,pages\nFirst,Writer,200\nSecond,Writer,nope") }
        assertThrows(IllegalArgumentException::class.java) { CsvLibraryImport.decode("title,author\n\"Unclosed,Writer") }
    }

    @Test fun oldVersionMigratesAndNewDnfHistorySurvivesBackup() {
        val profile = CompleteProfile(books = Top100Catalog.books.mapIndexed { index, book ->
            if (index == 0) book.copy(vibe = ShelfVibe.DID_NOT_FINISH, dnf = true, dnfReason = DnfReason.LIFE_BUSY) else book
        })
        val saved = ProfileCodec.decode(ProfileCodec.encode(profile))
        assertEquals(DnfReason.LIFE_BUSY, saved.books[0].dnfReason)
        val encoded = Json.parseToJsonElement(ProfileCodec.encode(CompleteProfile())) as JsonObject
        val old = JsonObject(encoded.filterKeys { it !in setOf("calibrationIds", "activeBatchIds", "discoveryFilters", "catalogPages", "exhaustedGenres") } +
            ("version" to JsonPrimitive(1)))
        val migrated = ProfileCodec.decode(old.toString())
        assertEquals(2, migrated.version)
        assertEquals(100, migrated.calibrationIds.size)
        assertEquals(CompleteProfile().books, migrated.books)
        assertThrows(IllegalArgumentException::class.java) {
            ProfileCodec.decode(JsonObject(old + ("version" to JsonPrimitive(2))).toString())
        }
    }
}
