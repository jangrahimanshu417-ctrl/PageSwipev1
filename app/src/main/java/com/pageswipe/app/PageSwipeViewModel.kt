package com.pageswipe.app

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@OptIn(FlowPreview::class)
class PageSwipeViewModel(application: Application) : AndroidViewModel(application) {
    private val vault = CompleteProfileVault(application)
    private val vaultLock = Mutex()
    private val _profile = MutableStateFlow(CompleteProfile())
    val profile = _profile.asStateFlow()
    private val _ready = MutableStateFlow(false)
    val ready = _ready.asStateFlow()
    private val _notice = MutableStateFlow<String?>(null)
    val notice = _notice.asStateFlow()
    private val _searchResults = MutableStateFlow<List<BookVolume>>(emptyList())
    val searchResults = _searchResults.asStateFlow()
    private val _searching = MutableStateFlow(false)
    val searching = _searching.asStateFlow()
    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()
    private var persistenceEnabled = true
    private var searchGeneration = 0
    private var catalogGeneration = 0
    private var catalogJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val saved = withContext(Dispatchers.IO) { vault.load() }
                if (saved != null) _profile.value = saved
            } catch (error: IllegalArgumentException) {
                persistenceEnabled = false
                report("Local profile is unreadable. It was not overwritten. Restore a valid native JSON backup.", error)
            } catch (error: SecurityException) {
                persistenceEnabled = false
                report("Local storage could not be accessed. Export JSON to keep this session's changes.", error)
            }
            _ready.value = true
            _profile.debounce(250).collect {
                if (persistenceEnabled) saveCurrent("Auto-save failed")
            }
        }
    }

    private suspend fun saveCurrent(context: String) {
        try { withContext(Dispatchers.IO) { vaultLock.withLock { vault.save(_profile.value) } } }
        catch (error: IOException) { report("$context: ${error.message}. Export a backup now.", error) }
        catch (error: IllegalArgumentException) { report("$context: ${error.message}", error) }
        catch (error: SecurityException) { report("$context: local storage permission denied.", error) }
    }

    fun report(message: String, error: Throwable? = null) {
        if (error != null) Log.e("PageSwipe", message, error)
        _notice.value = message
    }
    fun clearNotice() { _notice.value = null }

    private fun change(transform: (CompleteProfile) -> CompleteProfile): Boolean {
        val next = transform(_profile.value)
        val calibrated = next.copy(liveReadingDna = ReadingDnaEngine.calculate(next.books))
        return try {
            ProfileCodec.validate(calibrated)
            _profile.value = calibrated
            if (!persistenceEnabled) report("Auto-save is paused. Export your profile or restore a valid backup.")
            true
        } catch (error: IllegalArgumentException) {
            report("Change rejected: ${error.message}", error)
            false
        }
    }

    fun setTheme(theme: VisualTheme) { change { it.copy(visualTheme = theme) } }
    fun setBackdrop(uri: String) { change { it.copy(customBackdropUri = uri) } }
    fun clearBackdrop() { change { it.copy(customBackdropUri = null) } }
    fun setTab(tab: Int) { change { it.copy(tab = tab) } }
    fun toggleStyle(style: BookThemeStyle) {
        if (style in _profile.value.selectedStyles && _profile.value.selectedStyles.size == 1) {
            report("Keep at least one genre selected.")
            return
        }
        change { state -> state.copy(selectedStyles =
            if (style in state.selectedStyles) state.selectedStyles - style else state.selectedStyles + style) }
    }
    fun setDiscoveryFilters(filters: DiscoveryFilters) {
        catalogGeneration++
        catalogJob?.cancel()
        _refreshing.value = false
        change { it.copy(discoveryFilters = filters, activeBatchIds = emptyList()) }
    }
    fun enterStudio() { change { it.copy(phase = AppPhase.MAIN_STUDIO, tab = 1) } }
    fun resumeCalibration() { change { it.copy(phase = AppPhase.TOP_100_CALIBRATION) } }
    fun warmHighCut(value: Boolean) { change { it.copy(warmHighCut = value) } }
    fun chordGain(value: Float) { change { it.copy(chordGain = value) } }
    fun rainGain(value: Float) { change { it.copy(rainGain = value) } }
    fun bassGain(value: Float) { change { it.copy(bassGain = value) } }

    fun startCalibration() {
        if (_refreshing.value) return
        val generation = ++catalogGeneration
        val snapshot = _profile.value
        catalogJob = viewModelScope.launch {
            _refreshing.value = true
            try {
                var remote = LiveBookDiscovery.browse(snapshot.selectedStyles, snapshot.catalogPages, snapshot.exhaustedGenres)
                val local = snapshot.books.filter { it.unswiped }
                var deck = DiscoveryDeck.initial(local + remote.books, snapshot.selectedStyles)
                if (deck.size < 100) {
                    val extra = LiveBookDiscovery.browse(DiscoveryDeck.related(snapshot.selectedStyles), remote.pages, remote.exhausted)
                    remote = extra.copy(books = remote.books + extra.books, warnings = remote.warnings + extra.warnings)
                    deck = DiscoveryDeck.initial(local + remote.books, snapshot.selectedStyles)
                }
                if (generation != catalogGeneration) return@launch
                if (deck.isEmpty()) {
                    report((remote.warnings + "No suitable books available. Retry online or select another genre.").joinToString("\n"))
                    return@launch
                }
                val finalDeck = deck
                val updated = change { current ->
                    val merged = current.books + DiscoveryDeck.fresh(finalDeck, current.books)
                    current.copy(books = merged.map { book -> finalDeck.find { it.id == book.id } ?: book },
                        phase = AppPhase.TOP_100_CALIBRATION, calibrationIds = finalDeck.map { it.id },
                        activeBatchIds = finalDeck.map { it.id }, catalogPages = remote.pages, exhaustedGenres = remote.exhausted)
                }
                if (updated) report((remote.warnings + "${deck.size} curated/catalog picks ready; ${deck.count { it.relatedGenre }} are labelled related-genre picks. Not a verified bestseller ranking." +
                    if (deck.size < 100) listOf("Fewer than 100 suitable books are currently available.") else emptyList()).joinToString("\n"))
            } finally {
                if (generation == catalogGeneration) _refreshing.value = false
            }
        }
    }

    fun refreshRecommendations() {
        if (_refreshing.value) { report("A fresh batch is still loading."); return }
        val generation = ++catalogGeneration
        val snapshot = _profile.value
        val styles = snapshot.discoveryFilters.genres.ifEmpty {
            snapshot.selectedStyles + snapshot.books.filter { ReadingDnaEngine.signal(it) >= 0.5 }.map { it.style }
        }
        catalogJob = viewModelScope.launch {
            _refreshing.value = true
            try {
                var remote = LiveBookDiscovery.browse(styles, snapshot.catalogPages, snapshot.exhaustedGenres)
                var fresh = DiscoveryDeck.fresh(remote.books, snapshot.books)
                var attempts = 1
                while (fresh.size < 12 && attempts < 3 && remote.warnings.isEmpty() && styles.any { it !in remote.exhausted }) {
                    val extra = LiveBookDiscovery.browse(styles, remote.pages, remote.exhausted)
                    remote = extra.copy(books = remote.books + extra.books, warnings = remote.warnings + extra.warnings)
                    fresh = DiscoveryDeck.fresh(remote.books, snapshot.books)
                    attempts++
                }
                if (generation != catalogGeneration) return@launch
                val newBooks = DiscoveryDeck.fresh(fresh, _profile.value.books).take(100)
                if (newBooks.isEmpty()) {
                    change { it.copy(catalogPages = remote.pages, exhaustedGenres = remote.exhausted) }
                    report((remote.warnings + "No fresh books found for these genres. No reacted titles were repeated. Change filters or retry later.").joinToString("\n"))
                } else if (change { it.copy(books = it.books + newBooks, activeBatchIds = newBooks.map { book -> book.id },
                        catalogPages = remote.pages, exhaustedGenres = remote.exhausted) }) {
                    report((remote.warnings + "${newBooks.size} fresh books from Open Library. Pace unknown unless you supply a tag.").joinToString("\n"))
                }
            } finally {
                if (generation == catalogGeneration) _refreshing.value = false
            }
        }
    }

    fun updateBook(book: BookVolume) {
        change { state ->
            val books = state.books.map { if (it.id == book.id) book else it }
            val current = books.find { it.id == state.matchedBookId }
            state.copy(books = books, matchedBookId = if (state.matchStep == 3 && current?.unswiped != true)
                OnePickMatchmaker.pick(books, state.matchFilters)?.id else state.matchedBookId)
        }
    }
    fun rate(book: BookVolume, vibe: ShelfVibe, finished: Boolean = true, reason: DnfReason? = null) {
        val unfinished = vibe == ShelfVibe.DID_NOT_FINISH
        updateBook(book.copy(vibe = vibe, completed = !unfinished && (finished || book.completed), dnf = unfinished,
            dnfReason = if (unfinished) reason else null, isDismissed = false, isReading = false))
    }
    fun save(book: BookVolume) { updateBook(book.copy(vibe = ShelfVibe.WANT_TO_READ, wasWanted = true, isDismissed = false)) }
    fun pass(book: BookVolume) { updateBook(book.copy(isDismissed = true)) }

    fun addBooks(books: List<BookVolume>) {
        val fresh = DiscoveryDeck.fresh(books, _profile.value.books)
        if (fresh.isEmpty()) { report("Those books are already in your library."); return }
        if (change { it.copy(books = it.books + fresh) })
            report("${fresh.size} book(s) added; ${books.size - fresh.size} duplicates left unchanged.")
    }
    fun addAndRate(book: BookVolume, vibe: ShelfVibe, reason: DnfReason? = null) {
        val existing = _profile.value.books.find { DiscoveryDeck.sameWork(it, book) }
        val unfinished = vibe == ShelfVibe.DID_NOT_FINISH
        val edited = (existing ?: book).copy(title = book.title, author = book.author, style = book.style,
            pacing = book.pacing, shortChapterFriendly = book.shortChapterFriendly,
            traits = ReadingDnaEngine.genreTraits(book.style, book.pacing), vibe = vibe, isUserAdded = true,
            completed = vibe in ShelfVibe.ratings && !unfinished, dnf = unfinished,
            dnfReason = if (unfinished) reason else null, isDismissed = false, isReading = false,
            wasWanted = (existing?.wasWanted == true) || vibe == ShelfVibe.WANT_TO_READ)
        if (existing != null) updateBook(edited)
        else change { it.copy(books = it.books + edited) }
    }
    fun setMatchFilters(filters: MatchFilters, nextStep: Int) {
        change { it.copy(matchFilters = filters, matchStep = nextStep,
            matchedBookId = if (nextStep == 3) OnePickMatchmaker.pick(it.books, filters)?.id else null) }
    }
    fun restartMatch() { change { it.copy(matchStep = 0, matchedBookId = null) } }

    fun restore(profile: CompleteProfile) {
        try {
            ProfileCodec.validate(profile)
            catalogGeneration++
            catalogJob?.cancel()
            searchGeneration++
            _refreshing.value = false
            _searching.value = false
            _searchResults.value = emptyList()
            persistenceEnabled = true
            _profile.value = profile.copy(liveReadingDna = ReadingDnaEngine.calculate(profile.books))
            viewModelScope.launch { saveCurrent("Saving restored profile failed") }
            report("Native profile restored. Local saving requested.")
        } catch (error: IllegalArgumentException) {
            report("Restore rejected: ${error.message}. Current library unchanged.", error)
        }
    }
    fun flushLocalProfile() {
        if (persistenceEnabled && _ready.value) viewModelScope.launch { saveCurrent("Saving before backgrounding failed") }
    }
    fun search(query: String) {
        if (query.isBlank()) { report("Enter a title, author or subject."); return }
        val generation = ++searchGeneration
        viewModelScope.launch {
            _searching.value = true
            val local = _profile.value.books.filter { it.title.contains(query, true) || it.author.contains(query, true) }
            _searchResults.value = local
            try {
                val remote = LiveBookDiscovery.search(query.trim())
                if (generation == searchGeneration) {
                    _searchResults.value = local + DiscoveryDeck.fresh(remote.books, local)
                    if (remote.warnings.isNotEmpty()) report(remote.warnings.joinToString("\n"))
                    else if (_searchResults.value.isEmpty()) report("No books found. Try another title or add it manually.")
                }
            } finally {
                if (generation == searchGeneration) _searching.value = false
            }
        }
    }
}
