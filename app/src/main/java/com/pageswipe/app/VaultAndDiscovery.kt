package com.pageswipe.app

import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class DiscoveryResult(val books: List<BookVolume>, val warnings: List<String>,
                           val pages: Map<BookThemeStyle, Int> = emptyMap(),
                           val exhausted: Set<BookThemeStyle> = emptySet())

object LiveBookDiscovery {
    private val requestLock = Mutex()
    private var nextRequestAt = 0L
    private const val fields = "key,title,author_name,isbn,number_of_pages_median,subject,cover_i"

    private suspend fun fetch(url: String): JSONObject = requestLock.withLock {
        delay((nextRequestAt - System.currentTimeMillis()).coerceAtLeast(0))
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.connectTimeout = 7000
        connection.readTimeout = 10000
        connection.setRequestProperty("User-Agent", "PageSwipe/1.0 (Android book discovery)")
        try {
            if (connection.responseCode !in 200..299) throw IOException("Open Library HTTP ${connection.responseCode}")
            val text = connection.inputStream.bufferedReader().use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(8192)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (result.length + count > 2_000_000) throw IOException("Open Library response exceeds the safe size limit.")
                    result.append(buffer, 0, count)
                }
                result.toString()
            }
            JSONObject(text)
        } finally {
            nextRequestAt = System.currentTimeMillis() + 1100
            connection.disconnect()
        }
    }

    private fun inferStyle(categories: String): BookThemeStyle {
        val text = categories.lowercase(Locale.ROOT)
        return when {
            "mentalism" in text -> BookThemeStyle.MENTALISM
            "self-help" in text || "self help" in text -> BookThemeStyle.SELF_HELP
            "psychology" in text -> BookThemeStyle.PSYCHOLOGY
            "science fiction" in text -> BookThemeStyle.SCIFI_BIG_IDEAS
            "thriller" in text || "mystery" in text || "detective" in text -> BookThemeStyle.THRILLERS_TWISTS
            "business" in text || "leadership" in text -> BookThemeStyle.LEADERSHIP_MIND
            "historical" in text || "romance" in text -> BookThemeStyle.EMOTIONAL_HISTORICAL
            "fantasy" in text || "magic" in text -> BookThemeStyle.FICTION_MAGIC
            else -> BookThemeStyle.FICTION
        }
    }

    private fun books(data: JSONObject, requestedStyle: BookThemeStyle? = null): List<BookVolume> {
        val docs = data.getJSONArray("docs")
        return (0 until docs.length()).mapNotNull { index ->
            val item = docs.getJSONObject(index)
            val title = item.optString("title").trim().take(1000)
            val key = item.optString("key")
            if (title.isBlank() || !key.startsWith("/works/")) return@mapNotNull null
            val isbns = item.optJSONArray("isbn")
            val isbn = (0 until (isbns?.length() ?: 0)).mapNotNull { i -> isbns?.optString(i) }
                .firstOrNull { it.matches(Regex("\\d{13}")) }.orEmpty()
            val style = requestedStyle ?: inferStyle(item.optJSONArray("subject")?.toString().orEmpty())
            val cover = item.optInt("cover_i").takeIf { it > 0 }
            BookVolume(
                id = "openlibrary-$key", workKey = key, title = title,
                author = item.optJSONArray("author_name")?.optString(0)?.takeIf { it.isNotBlank() }?.take(1000) ?: "Author unavailable",
                style = style, traits = ReadingDnaEngine.genreTraits(style),
                pages = item.optInt("number_of_pages_median").takeIf { it in 1..100000 }, isbn = isbn,
                customCoverUrl = cover?.let { "https://covers.openlibrary.org/b/id/$it-L.jpg?default=false" },
                metadataNote = "Open Library catalog discovery, not a verified bestseller. Genre/traits are heuristics; pace unknown. Page count is an edition median."
            )
        }
    }

    suspend fun search(query: String): DiscoveryResult = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Enter a title, author or subject." }
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            DiscoveryResult(DiscoveryDeck.fresh(books(fetch("https://openlibrary.org/search.json?q=$encoded&limit=20&fields=$fields")),
                emptyList()), emptyList())
        } catch (error: IOException) {
            DiscoveryResult(emptyList(), listOf("Open Library unavailable: ${error.message}. Local results are still available."))
        } catch (error: org.json.JSONException) {
            DiscoveryResult(emptyList(), listOf("Open Library returned unreadable data: ${error.message}."))
        } catch (error: SecurityException) {
            DiscoveryResult(emptyList(), listOf("Network access denied: ${error.message}."))
        }
    }

    suspend fun browse(styles: Set<BookThemeStyle>, pages: Map<BookThemeStyle, Int>,
                       exhausted: Set<BookThemeStyle>): DiscoveryResult = withContext(Dispatchers.IO) {
        val result = mutableListOf<BookVolume>()
        val warnings = mutableListOf<String>()
        val nextPages = pages.toMutableMap()
        val ended = exhausted.toMutableSet()
        for (style in styles.sortedBy { it.ordinal }.filter { it !in exhausted }) {
            val page = pages[style] ?: 1
            try {
                val query = URLEncoder.encode("subject:\"${style.subject}\"", "UTF-8")
                val data = fetch("https://openlibrary.org/search.json?q=$query&sort=readinglog&page=$page&limit=40&fields=$fields")
                result += books(data, style)
                nextPages[style] = page + 1
                if (data.getJSONArray("docs").length() < 40) ended += style
            } catch (error: IOException) {
                warnings += "${style.label}: ${error.message}. Retry when online."
            } catch (error: org.json.JSONException) {
                warnings += "${style.label}: unreadable catalog response (${error.message})."
            } catch (error: SecurityException) {
                warnings += "${style.label}: network access denied (${error.message})."
            }
        }
        DiscoveryResult(DiscoveryDeck.fresh(result, emptyList()), warnings, nextPages, ended)
    }
}
