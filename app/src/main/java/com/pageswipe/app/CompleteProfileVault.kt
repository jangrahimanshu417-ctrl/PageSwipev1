package com.pageswipe.app

import android.content.Context
import java.io.IOException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

object ProfileCodec {
    private val json = Json { prettyPrint = true; encodeDefaults = true }
    const val MAX_BYTES = 5 * 1024 * 1024

    fun encode(profile: CompleteProfile): String {
        validate(profile)
        val text = json.encodeToString(profile.copy(liveReadingDna = ReadingDnaEngine.calculate(profile.books)))
        require(text.toByteArray().size <= MAX_BYTES) { "Profile exceeds the 5 MB backup limit." }
        return text
    }

    fun decode(text: String): CompleteProfile {
        require(text.toByteArray().size <= MAX_BYTES) { "Backup exceeds 5 MB." }
        val root = json.parseToJsonElement(text) as? JsonObject ?: throw IllegalArgumentException("Backup must be a JSON object.")
        val version = (root["version"] as? JsonPrimitive)?.intOrNull
        require((root["format"] as? JsonPrimitive)?.content == "PageSwipeNativeProfile" &&
            version in setOf(1, 2)) { "Not a supported native PageSwipe backup." }
        require(listOf("books", "selectedStyles", "phase", "visualTheme", "baselineDna").all { it in root }) { "Backup is missing required profile fields." }
        if (version == 2) require(listOf("discoveryFilters", "calibrationIds", "activeBatchIds", "catalogPages", "exhaustedGenres").all { it in root }) {
            "Backup is missing version 2 discovery history."
        }
        val decoded = json.decodeFromString<CompleteProfile>(text)
        val profile = if (version == 1) decoded.copy(version = 2,
            calibrationIds = decoded.books.filter { it.id.startsWith("top100-") }.map { it.id }) else decoded
        validate(profile)
        return profile.copy(liveReadingDna = ReadingDnaEngine.calculate(profile.books))
    }

    fun validate(profile: CompleteProfile) {
        require(profile.format == "PageSwipeNativeProfile" && profile.version == 2) {
            "Unsupported backup format/version. Browser design backups are not native profiles."
        }
        require(profile.selectedStyles.isNotEmpty()) { "Select at least one reading style." }
        require(profile.tab in 0..4 && profile.matchStep in 0..3) { "Invalid navigation state." }
        require(listOf(profile.chordGain, profile.rainGain, profile.bassGain).all { it.isFinite() && it in 0f..1f }) { "Invalid mixer settings." }
        require(profile.books.isNotEmpty() && profile.books.size <= 10000) { "Invalid library size." }
        require(profile.books.map { it.id }.distinct().size == profile.books.size) { "Duplicate book IDs." }
        val ids = profile.books.map { it.id }.toSet()
        require(listOf(profile.calibrationIds, profile.activeBatchIds).all { batch ->
            batch.size <= 100 && batch.distinct().size == batch.size && batch.all { it in ids }
        }) { "Invalid discovery deck." }
        require(profile.catalogPages.values.all { it in 1..10000 }) { "Invalid catalog page." }
        require(profile.baselineDna.values().all { it.isFinite() && it in 0.0..100.0 }) { "Invalid baseline DNA." }
        require(profile.customBackdropUri == null || profile.customBackdropUri.startsWith("content://")) {
            "A custom photo must be a device document URI."
        }
        profile.books.forEach { book ->
            require(book.id.isNotBlank() && book.id.length <= 512 && book.title.isNotBlank() && book.title.length <= 1000) {
                "Invalid book identity."
            }
            require(book.author.length <= 1000 && book.synopsis.length <= 20000 && book.publisherDescription.length <= 20000) { "Book text is too long." }
            require(book.pages == null || book.pages in 1..100000) { "Invalid page count." }
            require(book.isbn.isEmpty() || book.isbn.matches(Regex("(\\d{13}|\\d{9}[\\dXx])"))) { "Invalid ISBN." }
            require(book.chapter >= 0 && book.totalChapters >= 0 && book.chapter <= book.totalChapters && book.totalChapters <= 10000) {
                "Invalid chapter progress."
            }
            require(book.traits.values().all { it.isFinite() && it in 0.0..100.0 }) { "Invalid reading traits." }
            require(book.workKey == null || (book.workKey.startsWith("/works/") && book.workKey.length <= 200)) { "Invalid work identity." }
            require(book.dnfReason == null || book.dnf || book.vibe == ShelfVibe.DID_NOT_FINISH) { "An unfinished reason needs unfinished status." }
            require(listOf(book.voiceNote, book.premiseNote, book.aftertasteNote).all { it.length <= 4000 }) { "Notes exceed 4,000 characters." }
            require(book.customCoverUrl == null || book.customCoverUrl.startsWith("https://") || book.customCoverUrl.startsWith("http://")) {
                "Unsupported cover URL."
            }
        }
        require(profile.matchedBookId == null || profile.books.any { it.id == profile.matchedBookId }) { "Missing matched book." }
    }
}

class CompleteProfileVault(context: Context) {
    private val preferences = context.getSharedPreferences("pageswipe_complete_profile", Context.MODE_PRIVATE)
    fun load(): CompleteProfile? = preferences.getString("profile", null)?.let(ProfileCodec::decode)
    fun save(profile: CompleteProfile) {
        if (!preferences.edit().putString("profile", ProfileCodec.encode(profile)).commit()) {
            throw IOException("The device could not save the local profile.")
        }
    }
}

object CsvLibraryImport {
    fun decode(text: String): List<BookVolume> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        val input = text.removePrefix("\uFEFF")
        while (index < input.length) {
            val char = input[index]
            when {
                char == '"' && quoted && index + 1 < input.length && input[index + 1] == '"' -> { field.append('"'); index++ }
                char == '"' && (quoted || field.isEmpty()) -> quoted = !quoted
                char == ',' && !quoted -> { row.add(field.toString()); field.setLength(0) }
                char == '\n' && !quoted -> {
                    row.add(field.toString().removeSuffix("\r")); field.setLength(0)
                    rows.add(row.toList()); row.clear()
                }
                else -> field.append(char)
            }
            index++
        }
        require(!quoted) { "CSV has an unclosed quoted field." }
        if (field.isNotEmpty() || row.isNotEmpty()) { row.add(field.toString().removeSuffix("\r")); rows.add(row.toList()) }
        require(rows.isNotEmpty()) { "CSV is empty." }
        val headers = rows.first().map { it.trim().lowercase() }
        require("title" in headers && "author" in headers) { "CSV needs title and author columns." }
        return rows.drop(1).filter { cells -> cells.any { it.isNotBlank() } }.mapIndexed { number, cells ->
            fun cell(name: String): String = headers.indexOf(name).takeIf { it >= 0 }?.let { cells.getOrNull(it)?.trim() }.orEmpty()
            require(cell("title").isNotBlank()) { "CSV row ${number + 2} has no title." }
            val style = cell("style").takeIf { it.isNotBlank() }?.let { raw ->
                BookThemeStyle.entries.find { it.name.equals(raw, true) || it.label.equals(raw, true) }
                    ?: mapOf("Fiction & Magic" to BookThemeStyle.FICTION_MAGIC, "Thrillers & Twists" to BookThemeStyle.THRILLERS_TWISTS,
                        "Emotional & Historical" to BookThemeStyle.EMOTIONAL_HISTORICAL, "Leadership & Mind" to BookThemeStyle.LEADERSHIP_MIND,
                        "Sci-Fi & Big Ideas" to BookThemeStyle.SCIFI_BIG_IDEAS).entries.find { it.key.equals(raw, true) }?.value
                    ?: throw IllegalArgumentException("Unknown style in CSV row ${number + 2}.")
            } ?: BookThemeStyle.FICTION_MAGIC
            val pace = cell("pacing").takeIf { it.isNotBlank() }?.let { raw ->
                Pace.entries.find { it.name.equals(raw, true) }
                    ?: throw IllegalArgumentException("Unknown pacing in CSV row ${number + 2}.")
            }
            val pages = cell("pages").takeIf { it.isNotBlank() }?.let {
                it.toIntOrNull()?.takeIf { count -> count > 0 }
                    ?: throw IllegalArgumentException("Invalid pages in CSV row ${number + 2}.")
            }
            BookVolume(
                id = "csv-${java.util.UUID.randomUUID()}", title = cell("title"), author = cell("author"),
                style = style, pacing = pace, pages = pages, isbn = cell("isbn").replace("-", ""),
                isUserAdded = true, metadataNote = "Imported CSV metadata; unspecified fields remain unknown."
            )
        }.also { books -> require(books.isNotEmpty()) { "CSV contains no books." } }
    }
}
