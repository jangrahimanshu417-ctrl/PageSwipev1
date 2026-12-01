@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi::class)

package com.pageswipe.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val model: PageSwipeViewModel by viewModels()
    private val audio by lazy { NativeLofiEngine(this) { message, error -> model.report(message, error) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val profile by model.profile.collectAsStateWithLifecycle()
            val ready by model.ready.collectAsStateWithLifecycle()
            val windowInfo = remember { WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this) }
            val layout by windowInfo.collectAsStateWithLifecycle<androidx.window.layout.WindowLayoutInfo?>(initialValue = null)
            val fold = layout?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull {
                it.isSeparating || it.occlusionType == FoldingFeature.OcclusionType.FULL
            }
            val sizeClass = calculateWindowSizeClass(this)
            SideEffect {
                val controls = WindowCompat.getInsetsController(window, window.decorView)
                controls.isAppearanceLightStatusBars = !palette(profile.visualTheme).dark
                controls.isAppearanceLightNavigationBars = !palette(profile.visualTheme).dark
                audio.warmHighCut = profile.warmHighCut
                audio.chordGain = profile.chordGain
                audio.rainGain = profile.rainGain
                audio.bassGain = profile.bassGain
            }
            PageSwipeTheme(profile.visualTheme) {
                if (ready) PageSwipeApp(model, profile, fold, sizeClass.widthSizeClass.toString(), audio)
                else Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(40.dp)) {
                    CircularProgressIndicator()
                }
            }
        }
    }

    override fun onStop() {
        audio.stop()
        model.flushLocalProfile()
        super.onStop()
    }
}

private fun readLocalText(context: Context, uri: Uri): String {
    val input = context.contentResolver.openInputStream(uri) ?: throw IOException("The selected document could not be opened.")
    return input.use { stream ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            if (output.size() + count > ProfileCodec.MAX_BYTES) throw IOException("Document exceeds 5 MB.")
            output.write(buffer, 0, count)
        }
        output.toString("UTF-8")
    }
}

@Composable
private fun PageSwipeApp(model: PageSwipeViewModel, profile: CompleteProfile, fold: FoldingFeature?, sizeClass: String, audio: NativeLofiEngine) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by rememberSaveable { mutableStateOf(false) }
    var mixer by rememberSaveable { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<CompleteProfile?>(null) }
    val notice by model.notice.collectAsStateWithLifecycle()
    val playing by audio.playing.collectAsStateWithLifecycle()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            try {
                val snapshot = model.profile.value
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot write to that document.")
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(ProfileCodec.encode(snapshot)) }
                }
                model.report("Complete native JSON profile saved. Keep the file somewhere safe.")
            } catch (error: IOException) { model.report("Backup failed: ${error.message}", error) }
            catch (error: SecurityException) { model.report("Backup permission denied: ${error.message}", error) }
            catch (error: IllegalArgumentException) { model.report("Backup validation failed: ${error.message}", error) }
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                pendingRestore = withContext(Dispatchers.IO) { ProfileCodec.decode(readLocalText(context, uri)) }
            } catch (error: IOException) { model.report("Restore could not read the document: ${error.message}", error) }
            catch (error: SecurityException) { model.report("Restore permission denied: ${error.message}", error) }
            catch (error: IllegalArgumentException) { model.report("Invalid backup: ${error.message}. Your library is unchanged.", error) }
        }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val books = withContext(Dispatchers.IO) { CsvLibraryImport.decode(readLocalText(context, uri)) }
                model.addBooks(books)
            } catch (error: IOException) { model.report("CSV could not be read: ${error.message}", error) }
            catch (error: SecurityException) { model.report("CSV permission denied: ${error.message}", error) }
            catch (error: IllegalArgumentException) { model.report("CSV import rejected: ${error.message}", error) }
        }
    }
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                model.setBackdrop(uri.toString())
            } catch (error: SecurityException) { model.report("Photo permission could not be retained: ${error.message}", error) }
        }
    }
    val backupAction = { export.launch("PageSwipe-native-profile.json") }
    val restoreAction = { restore.launch(arrayOf("application/json", "text/plain")) }

    Box(Modifier.fillMaxSize()) {
        if (profile.visualTheme == VisualTheme.AMOLED && profile.customBackdropUri == null) {
            NightSkyBackdrop(Modifier.fillMaxSize())
        }
        profile.customBackdropUri?.let { uri ->
            coil.compose.AsyncImage(
                model = uri, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(), onError = { model.report("The backdrop is unavailable. Re-select the photo on this device.") }
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))
        }
        Scaffold(
            containerColor = when {
                profile.customBackdropUri != null -> MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                profile.visualTheme == VisualTheme.AMOLED -> Color.Transparent
                else -> MaterialTheme.colorScheme.background
            },
            topBar = {
                TopAppBar(
                    colors = if (profile.visualTheme == VisualTheme.AMOLED) TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent
                    )
                        else TopAppBarDefaults.topAppBarColors(),
                    title = { Text("PageSwipe", style = MaterialTheme.typography.headlineMedium) }, actions = {
                    if (profile.phase == AppPhase.MAIN_STUDIO) IconButton(onClick = { mixer = true }) {
                        Icon(Icons.Outlined.MusicNote, if (playing) "Lofi playing: open mixer" else "Open lofi mixer")
                    }
                    IconButton(onClick = { settings = true }) { Icon(Icons.Outlined.Palette, "Themes and local backup") }
                })
            },
            bottomBar = {
                if (profile.phase == AppPhase.MAIN_STUDIO) NavigationBar(
                    containerColor = if (profile.visualTheme == VisualTheme.AMOLED) Color.Transparent else NavigationBarDefaults.containerColor,
                    tonalElevation = if (profile.visualTheme == VisualTheme.AMOLED) 0.dp else NavigationBarDefaults.Elevation
                ) {
                    val labels = listOf("For You", "DNA", "Matchmaker", "Add", "Bookshelf")
                    val icons = listOf(Icons.Outlined.Home, Icons.Outlined.Fingerprint, Icons.Outlined.AutoAwesome, Icons.Outlined.Add, Icons.Outlined.BookmarkBorder)
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(selected = profile.tab == index, onClick = { model.setTab(index) },
                            icon = { Icon(icons[index], label) }, label = { Text(label) })
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.fillMaxSize()) {
                    notice?.let { message ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                            Row(Modifier.fillMaxWidth().padding(start = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(message, Modifier.weight(1f).padding(vertical = 10.dp), style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = model::clearNotice) { Icon(Icons.Outlined.Close, "Dismiss status") }
                            }
                        }
                    }
                    when (profile.phase) {
                        AppPhase.STYLE_AND_THEME_SETUP -> SetupScreen(profile, model, restoreAction) { photo.launch(arrayOf("image/*")) }
                        AppPhase.TOP_100_CALIBRATION -> CalibrationScreen(profile, model, fold)
                        AppPhase.MAIN_STUDIO -> when (profile.tab) {
                            0 -> RecommendationsScreen(profile, model, fold)
                            1 -> ReadingDnaScreen(profile, model, fold, backupAction)
                            2 -> MatchmakerScreen(profile, model, fold)
                            3 -> SearchAndAddScreen(profile, model)
                            4 -> LibraryScreen(profile, model, fold)
                        }
                    }
                }
            }
        }
    }
    if (pendingRestore != null) AlertDialog(
        onDismissRequest = { pendingRestore = null }, title = { Text("Restore complete profile?") },
        text = { Text("Replace this device's library, ratings, Reading DNA, themes and preferences with ${pendingRestore?.books?.size} books from the validated backup? Back up current changes first.") },
        confirmButton = { TextButton(onClick = { pendingRestore?.let(model::restore); pendingRestore = null }) { Text("Restore") } },
        dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } }
    )
    if (settings) AlertDialog(
        onDismissRequest = { settings = false }, title = { Text("Your reading room") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VisualTheme.entries.forEach { theme ->
                    FilterChip(selected = profile.visualTheme == theme, onClick = { model.setTheme(theme) }, label = { Text(theme.label) })
                }
                Text("Everything auto-saves locally. No account is needed.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = backupAction) { Text("Save local JSON backup") }
                OutlinedButton(onClick = restoreAction) { Text("Restore local JSON") }
                OutlinedButton(onClick = { csv.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) }) { Text("Import CSV library") }
                OutlinedButton(onClick = { photo.launch(arrayOf("image/*")) }) { Text("Choose personal backdrop") }
                if (profile.customBackdropUri != null) TextButton(onClick = model::clearBackdrop) { Text("Remove backdrop") }
                Text("$sizeClass window. Layout follows available space; a separating hinge is kept clear.", style = MaterialTheme.typography.bodySmall)
                Text("Photo permissions do not travel inside JSON. Re-select your photo on a new device.", style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = { settings = false }) { Text("Done") } }
    )
    if (mixer) AlertDialog(
        onDismissRequest = { mixer = false }, title = { Text("The quiet reading room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VinylStage(playing)
                Button(onClick = { if (playing) audio.stop() else audio.start() }) { Text(if (playing) "Focus mute" else "Play native lofi") }
                Row { Checkbox(checked = profile.warmHighCut, onCheckedChange = model::warmHighCut); Text("Warm high-cut", Modifier.padding(top = 12.dp)) }
                Text("Rhodes"); Slider(profile.chordGain, model::chordGain)
                Text("Rain / vinyl warmth"); Slider(profile.rainGain, model::rainGain)
                Text("Sub-bass"); Slider(profile.bassGain, model::bassGain)
                Text("Stops when PageSwipe leaves the foreground. No streaming audio or background service.", style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = { mixer = false }) { Text("Done") } }
    )
}

@Composable
private fun SetupScreen(profile: CompleteProfile, model: PageSwipeViewModel, restore: () -> Unit, photo: () -> Unit) {
    val refreshing by model.refreshing.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("A reading room, all yours.", style = MaterialTheme.typography.headlineLarge)
        Text("Choose your genres. We'll aim for 100 curated/catalog picks, expanding into labelled related genres if needed. Every swipe helps your Reading DNA.")
        BookThemeStyle.entries.forEach { style ->
            FilterChip(selected = style in profile.selectedStyles, onClick = { model.toggleStyle(style) },
                enabled = !refreshing, label = { Text(style.label) })
        }
        Text("Make yourself at home.", style = MaterialTheme.typography.titleLarge)
        VisualTheme.entries.forEach { theme ->
            FilterChip(selected = profile.visualTheme == theme, onClick = { model.setTheme(theme) }, label = { Text(theme.label) })
        }
        OutlinedButton(onClick = photo) { Text("Use a personal photo") }
        Button(onClick = model::startCalibration, enabled = !refreshing) { Text(if (refreshing) "Finding your books..." else "Build my first 100") }
        if (refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton(onClick = restore) { Text("Restore a local backup") }
        Text("Reading DNA is a preference model, not a psychological diagnosis. Reviews and edition data can be unavailable.", style = MaterialTheme.typography.bodySmall)
    }
}
