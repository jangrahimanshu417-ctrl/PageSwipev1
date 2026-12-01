@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.pageswipe.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import java.net.URLEncoder
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun RatingDialog(book: BookVolume, model: PageSwipeViewModel, finished: Boolean = true, close: () -> Unit) {
    var unfinished by remember(book.id) { mutableStateOf(false) }
    AlertDialog(onDismissRequest = close, title = { Text("How did ${book.title} feel?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (unfinished) {
                    Text("Why didn't you finish? Optional; being busy won't count as dislike.")
                    DnfReason.entries.forEach { reason ->
                        Button(onClick = { model.rate(book, ShelfVibe.DID_NOT_FINISH, reason = reason); close() },
                            modifier = Modifier.fillMaxWidth()) { Text(reason.label) }
                    }
                    TextButton(onClick = { model.rate(book, ShelfVibe.DID_NOT_FINISH); close() }) { Text("Skip reason") }
                } else ShelfVibe.ratings.forEach { vibe ->
                    Button(onClick = {
                        if (vibe == ShelfVibe.DID_NOT_FINISH) unfinished = true
                        else { model.rate(book, vibe, finished); close() }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(vibe.label)
                            Text(vibe.hint, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = close) { Text("Cancel") } })
}

@Composable
fun BookActions(book: BookVolume, model: PageSwipeViewModel) {
    var rate by remember(book.id) { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { model.pass(book) }, Modifier.weight(1f).heightIn(min = 60.dp),
            contentPadding = PaddingValues(4.dp)) { Text("Not interested", style = MaterialTheme.typography.labelLarge) }
        OutlinedButton(onClick = { rate = true }, Modifier.weight(1f).heightIn(min = 60.dp),
            contentPadding = PaddingValues(4.dp)) { Text("Already Read", style = MaterialTheme.typography.labelLarge) }
        Button(onClick = { model.save(book) }, Modifier.weight(1f).heightIn(min = 60.dp),
            contentPadding = PaddingValues(4.dp)) { Text("Want to Read", style = MaterialTheme.typography.labelLarge) }
    }
    if (rate) RatingDialog(book, model, close = { rate = false })
}

@Composable
fun BookDossier(book: BookVolume, profile: CompleteProfile, model: PageSwipeViewModel) {
    val context = LocalContext.current
    var reviewSite by remember { mutableStateOf<String?>(null) }
    var publisherVisible by remember(book.id) { mutableStateOf(false) }
    var chapterText by rememberSaveable(book.id, book.chapter) { mutableStateOf(book.chapter.toString()) }
    var totalText by rememberSaveable(book.id, book.totalChapters) { mutableStateOf(book.totalChapters.toString()) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Inside this book", style = MaterialTheme.typography.headlineMedium)
        BoxWithConstraints {
            val synopsis: @Composable () -> Unit = {
                StudioPanel("The story / spoiler-free", paper = true) {
                    Text(book.synopsis)
                    Text(book.style.label, style = MaterialTheme.typography.labelLarge)
                }
            }
            val fit: @Composable () -> Unit = {
                StudioPanel("Your reading fit") {
                    Text(book.whyMatch.ifBlank { "Genre is inferred; rate this book to help refine your recommendations." })
                    Text(book.pacing?.let { "Pacing: ${it.label}" } ?: "Pace unknown")
                    if (book.relatedGenre) Text("Related-genre pick: outside your original selected genres.")
                    Text("Pages: ${book.pages?.toString() ?: "not supplied"}")
                    Text(book.metadataNote, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (maxWidth >= 540.dp) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1.2f)) { synopsis() }; Box(Modifier.weight(1f)) { fit() }
            } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { synopsis(); fit() }
        }
        if (book.publisherDescription.isNotBlank()) StudioPanel("Publisher description / may contain spoilers") {
            if (publisherVisible) Text(book.publisherDescription)
            else TextButton(onClick = { publisherVisible = true }) { Text("Show unscreened publisher description") }
        }
        StudioPanel("Your three quotes & vibe notes") {
            Text("Your own words or short quotes you supply. PageSwipe does not invent quotations.", style = MaterialTheme.typography.bodySmall)
            val fields: @Composable () -> Unit = {
                OutlinedTextField(book.voiceNote, { model.updateBook(book.copy(voiceNote = it.take(4000))) }, label = { Text("Voice & tone") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(book.premiseNote, { model.updateBook(book.copy(premiseNote = it.take(4000))) }, label = { Text("Core premise") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(book.aftertasteNote, { model.updateBook(book.copy(aftertasteNote = it.take(4000))) }, label = { Text("Aftertaste") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
            BoxWithConstraints {
                if (maxWidth >= 550.dp) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(book.voiceNote, { model.updateBook(book.copy(voiceNote = it.take(4000))) }, label = { Text("Voice & tone") }, modifier = Modifier.weight(1f), minLines = 3)
                    OutlinedTextField(book.premiseNote, { model.updateBook(book.copy(premiseNote = it.take(4000))) }, label = { Text("Core premise") }, modifier = Modifier.weight(1f), minLines = 3)
                    OutlinedTextField(book.aftertasteNote, { model.updateBook(book.copy(aftertasteNote = it.take(4000))) }, label = { Text("Aftertaste") }, modifier = Modifier.weight(1f), minLines = 3)
                } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { fields() }
            }
        }
        StudioPanel("The critics' desk") {
            Text("Review text and scores are not integrated in this test version. Find verified coverage at the source; no endorsement is implied.", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("The Guardian" to "theguardian.com/books", "Kirkus Reviews" to "kirkusreviews.com", "Publishers Weekly" to "publishersweekly.com").forEach { (label, domain) ->
                    OutlinedButton(onClick = { reviewSite = domain }) { Text("Find: $label") }
                }
            }
        }
        StudioPanel("Your reading bookmark") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(chapterText, { chapterText = it }, label = { Text("Chapter") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(totalText, { totalText = it }, label = { Text("Total") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
            }
            Button(onClick = {
                val chapter = chapterText.toIntOrNull()
                val total = totalText.toIntOrNull()
                if (chapter == null || total == null || total !in 1..10000 || chapter !in 0..total) model.report("Use a positive total and a chapter between 0 and that total.")
                else model.updateBook(book.copy(chapter = chapter, totalChapters = total))
            }) { Text("Save progress") }
            LinearProgressIndicator(progress = { book.progress.toFloat() }, modifier = Modifier.fillMaxWidth())
            Text("${(book.progress * 100).roundToInt()}% / tracking only, not an ebook reader", style = MaterialTheme.typography.bodySmall)
            Text(if (book.progress < .75) "Late-act twist notes stay locked until 75%. No spoiler notes have been supplied." else "Spoiler shield unlocked. No late-act notes have been supplied.", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (reviewSite != null) AlertDialog(onDismissRequest = { reviewSite = null }, title = { Text("External review search") },
        text = { Text("Search results and reviews may contain spoilers. Coverage has not been verified by PageSwipe.") },
        confirmButton = { TextButton(onClick = {
            val query = URLEncoder.encode("site:$reviewSite ${book.title} ${book.author}", "UTF-8")
            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query"))) }
            catch (error: ActivityNotFoundException) { model.report("No browser is available to open reviews.", error) }
            catch (error: SecurityException) { model.report("Opening the review search was blocked.", error) }
            reviewSite = null
        }) { Text("Open search") } }, dismissButton = { TextButton(onClick = { reviewSite = null }) { Text("Cancel") } })
}

@Composable
fun CalibrationScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    val top100 = profile.books.filter { it.id in profile.calibrationIds }
    val rated = top100.count { it.rated }
    val reacted = top100.count { !it.unswiped }
    val current = top100.firstOrNull { it.unswiped }
    Column {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$reacted / ${top100.size} explored; $rated read ratings", style = MaterialTheme.typography.titleLarge)
            Text("Curated/catalog picks for your genres, not a verified bestseller ranking.", style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(progress = { if (top100.isEmpty()) 0f else reacted.toFloat() / top100.size }, modifier = Modifier.fillMaxWidth())
            if (reacted > 0) Button(onClick = model::enterStudio) { Text("See my Reading DNA") }
        }
        if (current != null) Box(Modifier.weight(1f)) {
            AdaptiveStudio(fold, left = {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    BookSwipe3DDeckCard(current, null, null, { model.save(current) }, { model.pass(current) })
                    BookActions(current, model)
                }
            }, right = { BookDossier(current, profile, model) })
        } else Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text("You've explored the deck.", style = MaterialTheme.typography.headlineMedium)
            if (reacted > 0) Button(onClick = model::enterStudio) { Text("Enter your studio") }
            else Text("Rate one book below to unlock your Reading DNA.")
            top100.take(20).forEach { book ->
                var show by remember(book.id) { mutableStateOf(false) }
                TextButton(onClick = { show = true }) { Text("Rate ${book.title}") }
                if (show) RatingDialog(book, model, close = { show = false })
            }
        }
    }
}

@Composable
fun RecommendationsScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    val refreshing by model.refreshing.collectAsStateWithLifecycle()
    val filters = profile.discoveryFilters
    val recommendations = remember(profile.books, profile.selectedStyles, profile.liveReadingDna, filters, profile.activeBatchIds) {
        ReadingDnaEngine.rankRecommendations(profile.books, profile.selectedStyles, profile.liveReadingDna, filters)
            .filter { profile.activeBatchIds.isEmpty() || it.book.id in profile.activeBatchIds }
    }
    val next = recommendations.firstOrNull()
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = model::refreshRecommendations, modifier = Modifier.fillMaxSize()) {
      Column {
        Column(Modifier.padding(horizontal = 16.dp).heightIn(max = 190.dp).verticalScroll(rememberScrollState())) {
            Text("Today's mood; filters don't change your permanent preferences.", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(filters.genres.isEmpty(), { model.setDiscoveryFilters(filters.copy(genres = emptySet())) },
                    label = { Text("My genres") })
                BookThemeStyle.entries.forEach { style ->
                    FilterChip(style in filters.genres, {
                        model.setDiscoveryFilters(filters.copy(genres =
                            if (style in filters.genres) filters.genres - style else filters.genres + style))
                    }, label = { Text(style.label) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(filters.pace == null, { model.setDiscoveryFilters(filters.copy(pace = null)) }, label = { Text("Any pace") })
                Pace.entries.forEach { pace ->
                    FilterChip(filters.pace == pace, { model.setDiscoveryFilters(filters.copy(pace = pace)) }, label = { Text(pace.label) })
                }
            }
            Text("Pace unknown books remain included and are labelled.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = model::refreshRecommendations, enabled = !refreshing) { Text(if (refreshing) "Finding fresh books..." else "Fresh books / pull down to refresh") }
        }
        if (next != null) Box(Modifier.weight(1f)) {
            AdaptiveStudio(fold, left = {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text("Your next great escape.", style = MaterialTheme.typography.headlineMedium)
                    BookSwipe3DDeckCard(next.book, next.match, next.reason, { model.save(next.book) }, { model.pass(next.book) })
                    BookActions(next.book, model)
                }
            }, right = { BookDossier(next.book, profile, model) })
        } else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("No unswiped books in this batch match today's filters.", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = model::refreshRecommendations, enabled = !refreshing) { Text("Find fresh books") }
            OutlinedButton(onClick = { model.setTab(3) }) { Text("Discover or add more books") }
        }
      }
    }
}

@Composable
fun ReadingDnaScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?, backup: () -> Unit) {
    val dna = profile.liveReadingDna
    val personality = ReadingDnaEngine.derivePersonality(dna)
    AdaptiveStudio(fold, left = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StudioPanel("Your Reading DNA") {
                RadarChart(profile.baselineDna, dna)
                Text("Gray: neutral baseline / Accent: current preferences", style = MaterialTheme.typography.bodySmall)
                Text("Axes clockwise from top: Novelty, Ideas, Immersion, Empathy, Momentum.", style = MaterialTheme.typography.bodySmall)
            }
            StudioPanel("Reading personality") {
                val signals = profile.books.count { ReadingDnaEngine.signal(it) != 0.0 }
                Text("$signals taste signals / ${profile.books.count { it.rated }} read ratings. Swipes are weak signals; ratings are stronger.",
                    style = MaterialTheme.typography.bodySmall)
                if (signals == 0) Text("Your profile is still neutral. Swipe or rate books to begin.")
                else {
                    Text(personality.primary, style = MaterialTheme.typography.titleLarge)
                    Text("Blended with ${personality.secondary}")
                    Text(personality.summary)
                }
            }
            Button(onClick = { model.setTab(0) }) { Text("Find my next read") }
            OutlinedButton(onClick = backup) { Text("Save local backup") }
            TextButton(onClick = model::resumeCalibration) { Text("Return to Top 100 calibration") }
        }
    }, right = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StudioPanel("Before / after") {
                ReadingDna.labels.forEachIndexed { index, label ->
                    val before = profile.baselineDna.values()[index].roundToInt()
                    val after = dna.values()[index].roundToInt()
                    val delta = after - before
                    Text("$label: $before% -> $after% (${if (delta >= 0) "+" else ""}$delta%)")
                    LinearProgressIndicator(progress = { dna.values()[index].toFloat() / 100 }, modifier = Modifier.fillMaxWidth())
                }
            }
            StudioPanel("Books shaping your profile") {
                profile.books.filter { it.rated || it.vibe == ShelfVibe.WANT_TO_READ || it.isDismissed }.forEach {
                    Text("${it.title} / ${if (it.isDismissed) "Not interested" else it.vibe.label}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    })
}

@Composable
fun MatchmakerScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    val filters = profile.matchFilters
    val matched = profile.books.find { it.id == profile.matchedBookId && it.unswiped }
    val prompts: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Your next chapter.", style = MaterialTheme.typography.headlineLarge)
            Text("Three choices. One random unswiped pick.", style = MaterialTheme.typography.bodyMedium)
            if (profile.matchStep < 3) {
                Text("${profile.matchStep + 1} / 3", color = MaterialTheme.colorScheme.primary)
                when (profile.matchStep) {
                    0 -> {
                        Text("What pace feels right?", style = MaterialTheme.typography.titleLarge)
                        Pace.entries.forEach { pace ->
                            Button(onClick = { model.setMatchFilters(filters.copy(pace = pace), 1) }, Modifier.fillMaxWidth()) { Text(pace.label) }
                        }
                    }
                    1 -> {
                        Text("How will you read?", style = MaterialTheme.typography.titleLarge)
                        ReadingCadence.entries.forEach { cadence ->
                            Button(onClick = { model.setMatchFilters(filters.copy(cadence = cadence), 2) }, Modifier.fillMaxWidth()) { Text(cadence.label) }
                        }
                    }
                    2 -> {
                        Text("Which world calls to you?", style = MaterialTheme.typography.titleLarge)
                        BookThemeStyle.entries.forEach { genre ->
                            Button(onClick = { model.setMatchFilters(filters.copy(genre = genre), 3) }, Modifier.fillMaxWidth()) { Text(genre.label) }
                        }
                        OutlinedButton(onClick = { model.setMatchFilters(filters.copy(genre = null), 3) }) { Text("Surprise me") }
                    }
                }
                if (profile.matchStep > 0) TextButton(onClick = { model.setMatchFilters(filters, profile.matchStep - 1) }) { Text("Back") }
            } else {
                StudioPanel("Your choices") {
                    Text("${filters.pace.label} / ${filters.cadence.label} / ${filters.genre?.label ?: "Any genre"}")
                    Text("Random within eligible books, not random outside your choices.", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = model::restartMatch) { Text("Change my three choices") }
                if (matched == null) {
                    Text("No unswiped books have these tags. Change a choice or add a book with known pacing.")
                    OutlinedButton(onClick = { model.setTab(3) }) { Text("Search Open Library / add pacing tags") }
                }
            }
            Text("Live APIs usually omit pace and chapter length. Unknown metadata is not invented; those books need your pacing tags before matching.", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (matched != null && profile.matchStep == 3) AdaptiveStudio(fold, left = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("One little surprise.", style = MaterialTheme.typography.headlineMedium)
            BookSwipe3DDeckCard(matched, null, OnePickMatchmaker.reason(matched, filters), { model.save(matched) }, { model.pass(matched) })
            BookActions(matched, model)
        }
    }, right = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { prompts(); BookDossier(matched, profile, model) }
    })
    else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) { prompts() }
}

@Composable
fun SearchAndAddScreen(profile: CompleteProfile, model: PageSwipeViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var add by remember { mutableStateOf<BookVolume?>(null) }
    val results by model.searchResults.collectAsStateWithLifecycle()
    val searching by model.searching.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Find a new world.", style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(query, { query = it }, label = { Text("Title, author or subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { model.search(query) }, enabled = !searching) { Text("Search Open Library") }
            OutlinedButton(onClick = { add = BookVolume("manual-${UUID.randomUUID()}", "", "", BookThemeStyle.FICTION_MAGIC, isUserAdded = true) }) { Text("Manual add") }
        }
        val context = LocalContext.current
        OutlinedButton(onClick = {
            if (query.isBlank()) model.report("Enter a title or author before opening Play Books.")
            else {
                val encoded = URLEncoder.encode(query, "UTF-8")
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded&c=books"))) }
                catch (error: ActivityNotFoundException) { model.report("No app can open Play Books.", error) }
                catch (error: SecurityException) { model.report("Opening Play Books was blocked.", error) }
            }
        }) { Text("Look on Google Play Books") }
        Text("Public search link only; this does not import your purchased Play Books library.", style = MaterialTheme.typography.bodySmall)
        if (searching) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text("Live categories are inferred. Verify the style and choose pacing when adding.", style = MaterialTheme.typography.bodySmall)
        results.forEach { book ->
            StudioPanel(book.title) {
                Text("${book.author} / ${book.style.label}")
                Text(book.metadataNote, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { add = profile.books.find { DiscoveryDeck.sameWork(it, book) } ?: book }) {
                    Text(if (profile.books.any { DiscoveryDeck.sameWork(it, book) }) "Update / Rate" else "+ Add / Rate read")
                }
            }
        }
        if (!searching && results.isEmpty()) Text("Search online, or add a book manually.")
    }
    add?.let { book -> AddBookDialog(book, model, close = { add = null }) }
}

@Composable
private fun AddBookDialog(book: BookVolume, model: PageSwipeViewModel, close: () -> Unit) {
    var title by remember(book.id) { mutableStateOf(book.title) }
    var author by remember(book.id) { mutableStateOf(book.author) }
    var style by remember(book.id) { mutableStateOf(book.style) }
    var pace by remember(book.id) { mutableStateOf(book.pacing) }
    var short by remember(book.id) { mutableStateOf(book.shortChapterFriendly) }
    var vibe by remember(book.id) { mutableStateOf(ShelfVibe.GOOD) }
    var reason by remember(book.id) { mutableStateOf<DnfReason?>(null) }
    AlertDialog(onDismissRequest = close, title = { Text("Add or rate a book") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("Title") })
            OutlinedTextField(author, { author = it }, label = { Text("Author") })
            BookThemeStyle.entries.forEach { genre -> FilterChip(style == genre, { style = genre }, label = { Text(genre.label) }) }
            Text("Pacing (optional, from your reading experience)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(pace == null, { pace = null }, label = { Text("Pace unknown") })
                Pace.entries.forEach { option -> FilterChip(pace == option, { pace = option }, label = { Text(option.label) }) }
            }
            Row { Checkbox(short, { short = it }); Text("Short chapters work well", Modifier.padding(top = 12.dp)) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (ShelfVibe.ratings + ShelfVibe.WANT_TO_READ).forEach { option ->
                    FilterChip(vibe == option, { vibe = option }, label = { Text(option.label) })
                }
            }
            if (vibe in ShelfVibe.ratings) Text(vibe.hint)
            if (vibe == ShelfVibe.DID_NOT_FINISH) {
                Text("Optional reason")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(reason == null, { reason = null }, label = { Text("Skip") })
                    DnfReason.entries.forEach { option -> FilterChip(reason == option, { reason = option }, label = { Text(option.label) }) }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = {
        if (title.isBlank() || author.isBlank()) model.report("A title and author are required.")
        else {
            model.addAndRate(book.copy(title = title.trim(), author = author.trim(), style = style, pacing = pace, shortChapterFriendly = short), vibe, reason)
            close()
        }
    }) { Text("Save book") } }, dismissButton = { TextButton(onClick = close) { Text("Cancel") } })
}

@Composable
fun LibraryScreen(profile: CompleteProfile, model: PageSwipeViewModel, fold: FoldingFeature?) {
    var query by rememberSaveable { mutableStateOf("") }
    var spines by rememberSaveable { mutableStateOf(true) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var ratingId by remember { mutableStateOf<String?>(null) }
    var section by remember { mutableStateOf<ShelfSection?>(null) }
    val context = LocalContext.current
    val shelf = profile.books.filter { it.onShelf && (section == null || it.shelfSection == section) }
        .filter { it.title.contains(query, true) || it.author.contains(query, true) }
    val selected = shelf.find { it.id == selectedId } ?: shelf.firstOrNull()
    AdaptiveStudio(fold, left = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Bookshelf", style = MaterialTheme.typography.headlineLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(section == null, { section = null }, label = { Text("All") })
                ShelfSection.entries.forEach { category ->
                    FilterChip(section == category, { section = category }, label = { Text(category.label) })
                }
            }
            OutlinedTextField(query, { query = it }, label = { Text("Search your shelf") }, modifier = Modifier.fillMaxWidth())
            Row { Checkbox(spines, { spines = it }); Text("Spine shelf", Modifier.padding(top = 12.dp)) }
            if (spines) FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                shelf.forEach { book ->
                    val width = ((book.pages ?: 300) / 15f).coerceIn(38f, 65f).dp
                    Box(Modifier.width(width).height(170.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .2f), RoundedCornerShape(3.dp))
                        .clickable { selectedId = book.id }.padding(6.dp)) {
                        Text(book.title, fontFamily = FontFamily.Serif, fontSize = 12.sp, maxLines = 10)
                    }
                }
            } else shelf.forEach { book ->
                TextButton(onClick = { selectedId = book.id }) {
                    Text(book.title, textDecoration = if (book.completed) TextDecoration.LineThrough else TextDecoration.None)
                }
            }
            if (shelf.isEmpty()) Text("Save a book from For You or Matchmaker, or add your own.")
        }
    }, right = {
        if (selected != null) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StudioPanel(selected.title) {
                BookCover(selected)
                Text(selected.author)
                Text("${selected.shelfSection.label} / ${selected.vibe.label}")
                if (selected.dnfReason != null) Text(selected.dnfReason.label)
                if (selected.shelfSection == ShelfSection.WANT) Button(onClick = {
                    model.updateBook(selected.copy(isReading = true, wasWanted = true))
                }) { Text("Start reading") }
                Button(onClick = { ratingId = selected.id }) { Text("Finished & rate") }
                OutlinedButton(onClick = {
                    val queryText = URLEncoder.encode("${selected.title} ${selected.author}", "UTF-8")
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$queryText&c=books"))) }
                    catch (error: ActivityNotFoundException) { model.report("No app can open the book search.", error) }
                    catch (error: SecurityException) { model.report("Opening book search was blocked.", error) }
                }) { Text("Find book") }
                TextButton(onClick = { ratingId = selected.id }) { Text("Change rating / Didn't Finish") }
                TextButton(onClick = { model.updateBook(selected.copy(vibe = ShelfVibe.UNRATED, wasWanted = false,
                    completed = false, dnf = false, dnfReason = null, isReading = false, isUserAdded = false,
                    chapter = 0, isDismissed = true)); selectedId = null }) { Text("Remove from Bookshelf") }
            }
            BookDossier(selected, profile, model)
        }
    })
    profile.books.find { it.id == ratingId }?.let { book ->
        RatingDialog(book, model, finished = true, close = { ratingId = null })
    }
}
