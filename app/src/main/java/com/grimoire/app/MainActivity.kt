package com.grimoire.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.view.View
import android.view.WindowInsetsController
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.MenuOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import coil3.compose.AsyncImage
import com.grimoire.app.data.BookEntity
import com.grimoire.app.data.AnnotationEntity
import com.grimoire.app.data.ReadingSessionEntity
import com.grimoire.app.data.CollectionEntity
import com.grimoire.app.data.CatalogBook
import com.grimoire.app.data.GrimoireDatabase
import com.grimoire.app.data.LibraryBackupRepository
import com.grimoire.app.data.getFloatCompatible
import com.grimoire.app.data.OpenLibraryRepository
import com.grimoire.app.data.SeriesMetadata
import com.grimoire.app.data.SeriesMatchInput
import com.grimoire.app.data.SeriesMatchCache
import com.grimoire.app.data.SeriesMetadataResolver
import com.grimoire.app.data.SubjectMetadataResolver
import com.grimoire.app.update.AppUpdateRepository
import com.grimoire.app.update.GrimoireRelease
import com.grimoire.app.update.isNewerGrimoireVersion
import com.grimoire.app.core.theme.GrimoireTheme
import com.grimoire.app.core.theme.AppThemeMode
import com.grimoire.app.core.theme.AppPalette
import com.grimoire.app.core.theme.motionDurationMillis
import com.grimoire.app.library.LibraryUiState
import com.grimoire.app.library.LibraryViewModel
import com.grimoire.app.reader.ReaderActivity
import com.grimoire.app.reader.ReaderSpeechOptions
import com.grimoire.app.codex.CodexActivity
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

private enum class ShelfDestination(val title: String) {
    HOME("Home"), SHELF("My Shelf"), SERIES("Series"), RECENT("Recent list"), BOOKMARKS("Bookmarks"), GLOSSARY("Glossary"), STATISTICS("Reading stats"), OPTIONS("Options")
}

private enum class BookFilter(val label: String) {
    ALL("All books"), READING("Continue reading"), UNAVAILABLE("Unavailable")
}

private enum class BookSort(val label: String) {
    RECENT("Recently opened"), TITLE("Title"), AUTHOR("Author"), SERIES("Series order")
}

private data class SeriesShelfGroup(
    val key: String,
    val name: String,
    val books: List<BookEntity>,
    val genre: String?,
    val tags: List<String>,
    val customGroup: String?,
    val universe: String?
)

private enum class SeriesBrowseMode(val title: String) { NAME("Name"), GENRE("Genre"), TAG("Tag"), UNIVERSE("Universe"), CUSTOM("Custom group") }

private data class SeriesGroupInput(
    val id: String,
    val title: String,
    val authors: String,
    val genre: String?,
    val tags: String?,
    val seriesGroup: String?,
    val universe: String?
)

private fun BookEntity.displaySeries(): SeriesMetadata? =
    SeriesMatchInput(id, title, sourceDisplayName, authors, series, seriesIndex).displaySeries()

private fun buildSeriesGroups(
    books: List<BookEntity>,
    detectedSeriesByBookId: Map<String, SeriesMetadata>
): List<SeriesShelfGroup> =
    books.asSequence()
        .mapNotNull { book -> detectedSeriesByBookId[book.id]?.let { book to it } }
        .groupBy { (book, detected) -> SeriesMetadataResolver.shelfGroupKey(detected.name, book.authors).orEmpty() }
        .mapNotNull { (key, matches) -> matches.firstOrNull()?.let { (_, firstSeries) ->
                val entries = matches.map { it.first }
                val name = firstSeries.name
                val classified = entries.map { book ->
                    val stored = SubjectMetadataResolver.canonicalGenre(book.genre)
                    val seriesName = detectedSeriesByBookId[book.id]?.name ?: book.series
                    val confirmedLitRpg = SubjectMetadataResolver.isKnownLitRpgTitleOrSeries(book.title, seriesName)
                    val tags = book.tags.orEmpty().split(',').map(String::trim)
                        .filterNot { !confirmedLitRpg && SubjectMetadataResolver.canonicalGenre(it) == "LitRPG" }
                    val inferred = SubjectMetadataResolver.inferGenre(
                        tags + listOf(book.title) + listOfNotNull(seriesName)
                    )
                    val genre = when {
                        stored == "LitRPG" && !confirmedLitRpg && inferred != null && inferred != "LitRPG" -> inferred
                        stored == null -> inferred
                        stored in setOf("Fantasy", "Sci-fi") && SubjectMetadataResolver.isSpecificFantasyGenre(inferred) -> inferred
                        else -> stored
                    }
                    book to genre
                }
                val selectedGenreKey = classified.mapNotNull { it.second }
                    .groupingBy { it.lowercase(java.util.Locale.ROOT) }
                    .eachCount().maxByOrNull { it.value }?.key
                SeriesShelfGroup(
                    key = key,
                    name = name,
                    books = entries.sortedWith(compareBy<BookEntity> {
                        it.seriesIndex?.toDoubleOrNull() ?: detectedSeriesByBookId[it.id]?.index?.toDoubleOrNull() ?: Double.MAX_VALUE
                    }.thenBy { it.title.lowercase() }),
                    genre = selectedGenreKey?.let { selected -> classified.firstNotNullOfOrNull { (_, genre) -> genre?.takeIf { it.equals(selected, true) } } },
                    tags = entries.flatMap { book ->
                        SubjectMetadataResolver.withBuiltInLitRpgTag(
                            book.tags.orEmpty().split(',').map(String::trim).filter(String::isNotBlank),
                            book.title,
                            detectedSeriesByBookId[book.id]?.name ?: book.series
                        )
                    }.distinctBy { it.lowercase(java.util.Locale.ROOT) },
                    customGroup = entries.firstNotNullOfOrNull { it.seriesGroup?.takeIf(String::isNotBlank) },
                    universe = entries.firstNotNullOfOrNull { it.universe?.trim()?.takeIf(String::isNotBlank) }
                )
        } }
        .sortedBy { it.name.lowercase() }

class MainActivity : androidx.activity.ComponentActivity() {
    private val libraryViewModel: LibraryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uiPreferences = getSharedPreferences("library-ui", MODE_PRIVATE)
        val readerSettings = getSharedPreferences("reader-settings", MODE_PRIVATE)
        setContent {
            val state by libraryViewModel.state.collectAsStateWithLifecycle()
            var appThemeMode by rememberSaveable {
                mutableStateOf(
                    uiPreferences.getString("theme_mode", null)?.let(AppThemeMode::fromId)
                        ?: if (uiPreferences.getBoolean("dark_theme", true)) AppThemeMode.DUSK else AppThemeMode.LIGHT
                )
            }
            var appPalette by rememberSaveable { mutableStateOf(AppPalette.fromId(uiPreferences.getString("theme_palette", null))) }
            var favoriteSeriesKeys by rememberSaveable { mutableStateOf(readFavoriteSeriesKeys(uiPreferences.getString("favorite_series_keys", null))) }
            var useDynamicColors by rememberSaveable { mutableStateOf(uiPreferences.getBoolean("dynamic_colors", false)) }
            var uiFontScale by rememberSaveable { mutableStateOf(uiPreferences.getFloatCompatible("ui_font_scale", 1f).coerceIn(0.85f, 1.3f)) }
            var reduceMotion by rememberSaveable { mutableStateOf(uiPreferences.getBoolean("reduce_motion", false)) }
            var showProgress by rememberSaveable { mutableStateOf(uiPreferences.getBoolean("show_progress", true)) }
            var coverScale by rememberSaveable { mutableStateOf(uiPreferences.getFloatCompatible("cover_scale", 1f)) }
            var keepScreenOn by rememberSaveable { mutableStateOf(readerSettings.getBoolean("keep_screen_on", false)) }
            var autoUpdateCheck by rememberSaveable { mutableStateOf(uiPreferences.getBoolean("auto_update_check", true)) }
            var updateCheckBusy by remember { mutableStateOf(false) }
            var updateCheckMessage by remember { mutableStateOf("Updates are checked when Grimoire opens.") }
            var latestGrimoireRelease by remember { mutableStateOf<GrimoireRelease?>(null) }
            var showUpdateNotice by remember { mutableStateOf(false) }
            suspend fun checkGrimoireUpdates() {
                if (updateCheckBusy) return
                updateCheckBusy = true
                updateCheckMessage = "Checking GitHub Releases…"
                try {
                    val release = withContext(Dispatchers.IO) { AppUpdateRepository.latestRelease() }
                    latestGrimoireRelease = release
                    val available = isNewerGrimoireVersion(release.version, BuildConfig.VERSION_NAME)
                    updateCheckMessage = when {
                        available && release.apkUrl == null -> "Version ${release.version} is out, but its APK has not been attached yet."
                        available -> "Version ${release.version} is available."
                        else -> "Grimoire is up to date (${BuildConfig.VERSION_NAME})."
                    }
                    val lastNotified = uiPreferences.getString("update_notified_version", null)
                    if (autoUpdateCheck && available && lastNotified != release.version) {
                        uiPreferences.edit().putString("update_notified_version", release.version).apply()
                        showUpdateNotice = true
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    updateCheckMessage = "Could not check for updates. Check your connection and try again."
                } finally {
                    updateCheckBusy = false
                }
            }
            fun openGithubRelease(url: String) {
                val uri = Uri.parse(url)
                if (uri.scheme != "https" || uri.host != "github.com") {
                    android.widget.Toast.makeText(this@MainActivity, "The release link is not a GitHub HTTPS address", android.widget.Toast.LENGTH_LONG).show()
                    return
                }
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    .onFailure { android.widget.Toast.makeText(this@MainActivity, "Could not open the GitHub release", android.widget.Toast.LENGTH_LONG).show() }
            }
            LaunchedEffect(autoUpdateCheck) {
                if (autoUpdateCheck) checkGrimoireUpdates()
            }
            val epubPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                if (uris.isNotEmpty()) libraryViewModel.importDocuments(uris)
            }
            val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                if (uri != null) libraryViewModel.importTree(uri)
            }
            var relinkBookId by remember { mutableStateOf<String?>(null) }
            val relinkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                val bookId = relinkBookId
                relinkBookId = null
                if (uri != null && bookId != null) libraryViewModel.relink(bookId, uri)
            }
            val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                if (uri != null) lifecycleScope.launch {
                    runCatching {
                        val json = withContext(Dispatchers.IO) { JSONObject(LibraryBackupRepository.export(GrimoireDatabase.get(this@MainActivity))) }
                        json.put("uiPreferences", preferenceJson(uiPreferences.all))
                        json.put("seriesFavorites", org.json.JSONArray(readFavoriteSeriesKeys(uiPreferences.getString("favorite_series_keys", null)).sorted()))
                        json.put("readerSettings", preferenceJson(getSharedPreferences("reader-settings", MODE_PRIVATE).all))
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json.toString(2)) }
                                ?: error("Could not write the backup file")
                        }
                    }.onSuccess { android.widget.Toast.makeText(this@MainActivity, "Library backup saved", android.widget.Toast.LENGTH_SHORT).show() }
                        .onFailure { android.widget.Toast.makeText(this@MainActivity, it.message ?: "Backup failed", android.widget.Toast.LENGTH_LONG).show() }
                }
            }
            val metadataExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
                if (uri != null) libraryViewModel.exportMetadataList(uri)
            }
            val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) lifecycleScope.launch {
                    runCatching {
                        val json = LibraryBackupRepository.readLimited(contentResolver.openInputStream(uri) ?: error("Could not read backup file"))
                        val root = JSONObject(json)
                        val restored = withContext(Dispatchers.IO) { LibraryBackupRepository.restore(GrimoireDatabase.get(this@MainActivity), json) }
                        restorePreferences(uiPreferences, root.optJSONObject("uiPreferences"))
                        root.optJSONArray("seriesFavorites")?.let { favorites ->
                            uiPreferences.edit().putString("favorite_series_keys", favorites.toString()).apply()
                        }
                        restorePreferences(getSharedPreferences("reader-settings", MODE_PRIVATE), root.optJSONObject("readerSettings"))
                        restored
                    }.onSuccess { count ->
                        appThemeMode = uiPreferences.getString("theme_mode", null)?.let(AppThemeMode::fromId)
                            ?: if (uiPreferences.getBoolean("dark_theme", true)) AppThemeMode.DUSK else AppThemeMode.LIGHT
                        appPalette = AppPalette.fromId(uiPreferences.getString("theme_palette", null))
                        favoriteSeriesKeys = readFavoriteSeriesKeys(uiPreferences.getString("favorite_series_keys", null))
                        useDynamicColors = uiPreferences.getBoolean("dynamic_colors", false)
                        uiFontScale = uiPreferences.getFloatCompatible("ui_font_scale", 1f).coerceIn(0.85f, 1.3f)
                        reduceMotion = uiPreferences.getBoolean("reduce_motion", false)
                        showProgress = uiPreferences.getBoolean("show_progress", true)
                        coverScale = uiPreferences.getFloatCompatible("cover_scale", 1f)
                        keepScreenOn = readerSettings.getBoolean("keep_screen_on", false)
                        autoUpdateCheck = uiPreferences.getBoolean("auto_update_check", true)
                        android.widget.Toast.makeText(this@MainActivity, "Restored $count books and library data", android.widget.Toast.LENGTH_LONG).show()
                        recreate()
                    }
                        .onFailure { android.widget.Toast.makeText(this@MainActivity, it.message ?: "Restore failed", android.widget.Toast.LENGTH_LONG).show() }
                }
            }
            GrimoireTheme(mode = appThemeMode, palette = appPalette, useDynamicColors = useDynamicColors, uiFontScale = uiFontScale) {
                SystemBarAppearance(appThemeMode.dark ?: isSystemInDarkTheme())
                ShelfApp(
                    state = state,
                    appThemeMode = appThemeMode,
                    appPalette = appPalette,
                    useDynamicColors = useDynamicColors,
                    uiFontScale = uiFontScale,
                    reduceMotion = reduceMotion,
                    showProgress = showProgress,
                    coverScale = coverScale,
                    favoriteSeriesKeys = favoriteSeriesKeys,
                    onToggleFavoriteSeries = { key ->
                        favoriteSeriesKeys = if (key in favoriteSeriesKeys) favoriteSeriesKeys - key else favoriteSeriesKeys + key
                        uiPreferences.edit().putString("favorite_series_keys", org.json.JSONArray(favoriteSeriesKeys.toList()).toString()).apply()
                    },
                    onThemeModeChange = {
                        appThemeMode = it
                        uiPreferences.edit().putString("theme_mode", it.id).putBoolean("dark_theme", it.dark ?: uiPreferences.getBoolean("dark_theme", true)).apply()
                    },
                    onPaletteChange = {
                        appPalette = it
                        uiPreferences.edit().putString("theme_palette", it.id).apply()
                    },
                    onDynamicColorsChange = {
                        useDynamicColors = it
                        uiPreferences.edit().putBoolean("dynamic_colors", it).apply()
                    },
                    onUiFontScaleChange = {
                        uiFontScale = it
                        uiPreferences.edit().putFloat("ui_font_scale", it).apply()
                    },
                    onReduceMotionChange = {
                        reduceMotion = it
                        uiPreferences.edit().putBoolean("reduce_motion", it).apply()
                    },
                    onShowProgressChange = {
                        showProgress = it
                        uiPreferences.edit().putBoolean("show_progress", it).apply()
                    },
                    onCoverScaleChange = {
                        coverScale = it
                        uiPreferences.edit().putFloat("cover_scale", it).apply()
                    },
                    keepScreenOn = keepScreenOn,
                    onKeepScreenOnChange = {
                        keepScreenOn = it
                        readerSettings.edit().putBoolean("keep_screen_on", it).apply()
                    },
                    autoUpdateCheck = autoUpdateCheck,
                    onAutoUpdateCheckChange = {
                        autoUpdateCheck = it
                        uiPreferences.edit().putBoolean("auto_update_check", it).apply()
                    },
                    updateCheckBusy = updateCheckBusy,
                    updateCheckMessage = updateCheckMessage,
                    updateAvailable = latestGrimoireRelease?.let { isNewerGrimoireVersion(it.version, BuildConfig.VERSION_NAME) } == true,
                    latestRelease = latestGrimoireRelease,
                    onCheckForUpdates = { lifecycleScope.launch { checkGrimoireUpdates() } },
                    onOpenRelease = ::openGithubRelease,
                    onImportFiles = { epubPicker.launch(arrayOf("*/*")) },
                    onImportFolder = { folderPicker.launch(null) },
                    onBackup = { backupPicker.launch("grimoire-backup.json") },
                    onRestore = { restorePicker.launch(arrayOf("application/json", "text/json", "*/*")) },
                    onExportMetadataList = { metadataExportPicker.launch("grimoire-book-metadata.csv") },
                    onRelink = { book ->
                        relinkBookId = book.id
                        relinkPicker.launch(arrayOf("*/*"))
                    },
                    onOpenBook = { book ->
                        startActivity(Intent(this, ReaderActivity::class.java).putExtra(ReaderActivity.EXTRA_BOOK_ID, book.id))
                    },
                    onOpenCodex = { book ->
                        startActivity(Intent(this, CodexActivity::class.java).putExtra(CodexActivity.EXTRA_BOOK_ID, book.id))
                    },
                    onOpenAnnotation = { book, annotation ->
                        startActivity(Intent(this, ReaderActivity::class.java).putExtra(ReaderActivity.EXTRA_BOOK_ID, book.id).putExtra(ReaderActivity.EXTRA_LOCATOR_JSON, annotation.locatorJson))
                    },
                    onCreateCollection = libraryViewModel::createCollection,
                    onSetBookCollection = libraryViewModel::setBookCollection,
                    onSaveAnnotationNote = libraryViewModel::saveAnnotationNote,
                    onDeleteAnnotation = libraryViewModel::deleteAnnotation,
                    onScanSeries = libraryViewModel::scanSeries,
                    onOrganizeSeries = libraryViewModel::organizeSeries,
                    onBatchEditBooks = libraryViewModel::batchEditBooks,
                    onPreviewMetadataRepairs = libraryViewModel::previewMetadataRepairs,
                    onApplyMetadataRepairs = libraryViewModel::applyMetadataRepairs,
                    onDismissMetadataRepairPreview = libraryViewModel::dismissMetadataRepairPreview
                )
                if (showUpdateNotice) {
                    val release = latestGrimoireRelease
                    AlertDialog(
                        onDismissRequest = { showUpdateNotice = false },
                        title = { Text("Grimoire update available") },
                        text = { Text("Version ${release?.version} is available on GitHub Releases.") },
                        confirmButton = {
                            TextButton(onClick = {
                                showUpdateNotice = false
                                release?.pageUrl?.let(::openGithubRelease)
                            }) { Text("View release") }
                        },
                        dismissButton = { TextButton(onClick = { showUpdateNotice = false }) { Text("Later") } }
                    )
                }
            }
        }
    }
}

private fun preferenceJson(values: Map<String, *>): JSONObject = JSONObject().apply {
    values.forEach { (key, value) -> when (value) {
        is String, is Boolean, is Number -> put(key, value)
    } }
}

private fun readFavoriteSeriesKeys(json: String?): Set<String> = runCatching {
    val array = org.json.JSONArray(json ?: "[]")
    buildSet {
        for (index in 0 until array.length()) {
            val key = array.optString(index).takeIf(String::isNotBlank) ?: continue
            val separator = key.lastIndexOf('|')
            add(if (separator < 0) key else key.substring(0, separator + 1) + SeriesMetadataResolver.canonicalAuthorIdentity(key.substring(separator + 1)))
        }
    }
}.getOrDefault(emptySet())

private fun restorePreferences(preferences: android.content.SharedPreferences, values: JSONObject?) {
    if (values == null) return
    val floatKeys = setOf("ui_font_scale", "cover_scale", "speech_rate", "speech_pitch")
    val editor = preferences.edit()
    values.keys().forEach { key ->
        when (val value = values.opt(key)) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Number -> when {
                key in floatKeys -> editor.putFloat(key, value.toFloat())
                value is Int -> editor.putInt(key, value)
                value is Long -> editor.putLong(key, value)
                else -> editor.putFloat(key, value.toFloat())
            }
        }
    }
    editor.apply()
}

@Composable
private fun SystemBarAppearance(darkTheme: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val lightAppearance = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(if (darkTheme) 0 else lightAppearance, lightAppearance)
        } else {
            @Suppress("DEPRECATION")
            run {
                window.decorView.systemUiVisibility = if (darkTheme) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
    }
}

@Composable
private fun ShelfApp(
    state: LibraryUiState,
    appThemeMode: AppThemeMode,
    appPalette: AppPalette,
    useDynamicColors: Boolean,
    uiFontScale: Float,
    reduceMotion: Boolean,
    showProgress: Boolean,
    coverScale: Float,
    favoriteSeriesKeys: Set<String>,
    onToggleFavoriteSeries: (String) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onPaletteChange: (AppPalette) -> Unit,
    onDynamicColorsChange: (Boolean) -> Unit,
    onUiFontScaleChange: (Float) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onShowProgressChange: (Boolean) -> Unit,
    onCoverScaleChange: (Float) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    autoUpdateCheck: Boolean,
    onAutoUpdateCheckChange: (Boolean) -> Unit,
    updateCheckBusy: Boolean,
    updateCheckMessage: String,
    updateAvailable: Boolean,
    latestRelease: GrimoireRelease?,
    onCheckForUpdates: () -> Unit,
    onOpenRelease: (String) -> Unit,
    onImportFiles: () -> Unit,
    onImportFolder: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onExportMetadataList: () -> Unit,
    onRelink: (BookEntity) -> Unit,
    onOpenBook: (BookEntity) -> Unit,
    onOpenCodex: (BookEntity) -> Unit,
    onOpenAnnotation: (BookEntity, AnnotationEntity) -> Unit,
    onCreateCollection: (String) -> Unit,
    onSetBookCollection: (String, String, Boolean) -> Unit,
    onSaveAnnotationNote: (String, String) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onScanSeries: () -> Unit,
    onOrganizeSeries: (List<BookEntity>, String, String, String, String, String) -> Unit,
    onBatchEditBooks: (List<BookEntity>, String, String, String, String) -> Unit,
    onPreviewMetadataRepairs: () -> Unit,
    onApplyMetadataRepairs: () -> Unit,
    onDismissMetadataRepairPreview: () -> Unit
) {
    val drawerState = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val activity = androidx.activity.compose.LocalActivity.current
    val applicationContext = LocalContext.current.applicationContext
    val seriesIndexPreferences = remember(applicationContext) {
        applicationContext.getSharedPreferences("series-index", android.content.Context.MODE_PRIVATE)
    }
    var destination by rememberSaveable { mutableStateOf(ShelfDestination.HOME) }
    var seriesGroups by remember { mutableStateOf(emptyList<SeriesShelfGroup>()) }
    var detectedSeriesByBookId by remember { mutableStateOf(emptyMap<String, SeriesMetadata>()) }
    var homeLibraryFacts by remember { mutableStateOf(HomeLibraryFacts()) }
    var homeUniverseLinks by remember { mutableStateOf(emptyList<Pair<String, Int>>()) }
    var seriesMatchIndexLoading by remember { mutableStateOf(true) }
    var seriesGroupsLoading by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(BookSort.RECENT) }
    var filter by rememberSaveable { mutableStateOf(BookFilter.ALL) }
    var selectedCollectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSeriesKey by rememberSaveable { mutableStateOf<String?>(null) }
    var seriesBrowseModeName by rememberSaveable { mutableStateOf(SeriesBrowseMode.GENRE.name) }
    var expandedSeriesSections by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var createCollectionDialog by remember { mutableStateOf(false) }
    var selectedBookForActions by remember { mutableStateOf<BookEntity?>(null) }
    var seriesToOrganize by remember { mutableStateOf<SeriesShelfGroup?>(null) }
    var batchEditBooks by remember { mutableStateOf<List<BookEntity>?>(null) }
    var seriesSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedSeriesBookIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var navigationStack by rememberSaveable { mutableStateOf(listOf(ShelfDestination.HOME.name)) }
    var showExitConfirm by remember { mutableStateOf(false) }

    fun navigateTo(next: ShelfDestination) {
        if (next == destination) return
        navigationStack = (navigationStack + next.name).takeLast(24)
        destination = next
        selectedSeriesKey = null
        seriesSelectionMode = false
        selectedSeriesBookIds = emptySet()
    }

    BackHandler {
        when {
            showExitConfirm -> showExitConfirm = false
            drawerState.isOpen -> scope.launch { drawerState.close() }
            selectedBookForActions != null -> selectedBookForActions = null
            seriesToOrganize != null -> seriesToOrganize = null
            batchEditBooks != null -> batchEditBooks = null
            createCollectionDialog -> createCollectionDialog = false
            state.metadataRepairReport != null -> onDismissMetadataRepairPreview()
            searchVisible -> { searchVisible = false; searchText = "" }
            overflowExpanded -> overflowExpanded = false
            filterMenuExpanded -> filterMenuExpanded = false
            sortMenuExpanded -> sortMenuExpanded = false
            selectedSeriesKey != null -> selectedSeriesKey = null
            navigationStack.size > 1 -> {
                navigationStack = navigationStack.dropLast(1)
                destination = ShelfDestination.valueOf(navigationStack.last())
                selectedSeriesKey = null
            }
            destination != ShelfDestination.HOME -> {
                navigationStack = listOf(ShelfDestination.HOME.name)
                destination = ShelfDestination.HOME
                selectedSeriesKey = null
            }
            else -> showExitConfirm = true
        }
    }

    val seriesMatchInputs = remember(state.books) {
        state.books.map { book -> SeriesMatchInput(book.id, book.title, book.sourceDisplayName, book.authors, book.series, book.seriesIndex) }
    }
    val seriesGroupInputs = remember(state.books) {
        state.books.map { book -> SeriesGroupInput(book.id, book.title, book.authors, book.genre, book.tags, book.seriesGroup, book.universe) }
    }
    val homeFactBooks = remember(state.books) {
        state.books.map { book -> HomeFactBook(book.id, book.title, book.authors, book.sourceDisplayName, book.series, book.seriesIndex, book.genre) }
    }
    val dashboardAnnotations = remember(state.annotations) { state.annotations.filter { it.kind == "BOOKMARK" || it.kind == "HIGHLIGHT" } }
    val dashboardAnnotationCounts = remember(dashboardAnnotations) { dashboardAnnotations.groupingBy { it.bookId }.eachCount() }
    LaunchedEffect(homeFactBooks, dashboardAnnotationCounts, detectedSeriesByBookId, seriesGroups) {
        homeLibraryFacts = withContext(Dispatchers.Default) {
            buildHomeLibraryFacts(homeFactBooks, dashboardAnnotationCounts, detectedSeriesByBookId, seriesGroups.size)
        }
    }
    LaunchedEffect(seriesGroupInputs, detectedSeriesByBookId) {
        homeUniverseLinks = withContext(Dispatchers.Default) {
            buildUniverseQuickLinks(state.books, detectedSeriesByBookId)
        }
    }
    LaunchedEffect(seriesMatchInputs) {
        seriesMatchIndexLoading = true
        val fingerprint = SeriesMatchCache.fingerprint(seriesMatchInputs)
        val cached = withContext(Dispatchers.IO) {
            SeriesMatchCache.decode(seriesIndexPreferences.getString("match-index", null), fingerprint)
        }
        val resolved = cached ?: withContext(Dispatchers.Default) {
            seriesMatchInputs.mapNotNull { input -> input.displaySeries()?.let { input.id to it } }.toMap()
        }
        if (cached == null) withContext(Dispatchers.IO) {
            seriesIndexPreferences.edit().putString("match-index", SeriesMatchCache.encode(fingerprint, resolved)).apply()
        }
        detectedSeriesByBookId = resolved
        seriesMatchIndexLoading = false
    }
    LaunchedEffect(seriesGroupInputs, detectedSeriesByBookId, seriesMatchIndexLoading) {
        // Keep this index when the reader switches to another shelf destination; reopening
        // Series should display the last result immediately instead of rebuilding it.
        if (seriesMatchIndexLoading) {
            seriesGroupsLoading = true
            return@LaunchedEffect
        }
        seriesGroupsLoading = true
        seriesGroups = withContext(Dispatchers.Default) {
            buildSeriesGroups(state.books, detectedSeriesByBookId)
        }
        seriesGroupsLoading = false
    }
    LaunchedEffect(seriesGroups, selectedSeriesKey, seriesGroupsLoading, seriesMatchIndexLoading) {
        if (!seriesGroupsLoading && !seriesMatchIndexLoading && selectedSeriesKey != null &&
            seriesGroups.none { it.key == selectedSeriesKey }
        ) selectedSeriesKey = null
    }
    val visibleSeriesGroups = remember(seriesGroups, searchText) {
        if (searchText.isBlank()) seriesGroups else seriesGroups.filter { group ->
            group.name.contains(searchText, true) || group.books.any { it.title.contains(searchText, true) }
        }
    }
    val books = remember(state.books, state.memberships, detectedSeriesByBookId, destination, searchText, sort, filter, selectedCollectionId, selectedSeriesKey) {
        val selectedBookIds = selectedCollectionId?.let { id -> state.memberships.filter { it.collectionId == id }.map { it.bookId }.toSet() }
        val base = when (destination) {
            ShelfDestination.RECENT -> state.books.filter { it.lastOpenedAt != null }
            ShelfDestination.SERIES -> state.books.filter { book ->
                val detected = detectedSeriesByBookId[book.id]
                detected != null && (selectedSeriesKey == null || SeriesMetadataResolver.shelfGroupKey(detected.name, book.authors) == selectedSeriesKey)
            }
            else -> state.books
        }.filter { book ->
            when (filter) {
                BookFilter.ALL -> true
                BookFilter.READING -> book.locatorJson != null
                BookFilter.UNAVAILABLE -> book.sourceAvailable == false
            }
        }.filter { book ->
            (selectedBookIds == null || book.id in selectedBookIds) &&
                (searchText.isBlank() || book.title.contains(searchText, true) || book.authors.contains(searchText, true) || book.series?.contains(searchText, true) == true)
        }
        when (sort) {
            BookSort.RECENT -> base.sortedByDescending { it.lastOpenedAt ?: it.importedAt }
            BookSort.TITLE -> base.sortedBy { it.title.lowercase() }
            BookSort.AUTHOR -> base.sortedBy { it.authors.lowercase() }
            BookSort.SERIES -> base.sortedWith(
                compareBy<BookEntity> { detectedSeriesByBookId[it.id] == null }
                    .thenBy { detectedSeriesByBookId[it.id]?.name?.lowercase().orEmpty() }
                    .thenBy { it.seriesIndex?.toDoubleOrNull() ?: detectedSeriesByBookId[it.id]?.index?.toDoubleOrNull() ?: Double.MAX_VALUE }
                    .thenBy { it.title.lowercase() }
            )
        }
    }
    val continueBook = remember(state.books) { state.books.filter { it.locatorJson != null && it.sourceAvailable != false }.maxByOrNull { it.lastOpenedAt ?: 0L } }
    val contentFadeMillis = motionDurationMillis(120)
    val contentFadeExitMillis = motionDurationMillis(80)
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                DrawerHeader()
                Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                    DrawerItem("Home", Icons.Outlined.Home, destination == ShelfDestination.HOME) {
                        navigateTo(ShelfDestination.HOME)
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("Recent list", Icons.Outlined.History, destination == ShelfDestination.RECENT) {
                        navigateTo(ShelfDestination.RECENT)
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("My Shelf", Icons.Outlined.AutoStories, destination == ShelfDestination.SHELF) {
                        navigateTo(ShelfDestination.SHELF)
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("Series", Icons.Outlined.AutoStories, destination == ShelfDestination.SERIES) {
                        navigateTo(ShelfDestination.SERIES)
                        sort = BookSort.SERIES
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("Bookmarks", Icons.Outlined.BookmarkBorder, destination == ShelfDestination.BOOKMARKS) {
                        navigateTo(ShelfDestination.BOOKMARKS)
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("Glossary", Icons.Outlined.BookmarkBorder, destination == ShelfDestination.GLOSSARY) {
                        navigateTo(ShelfDestination.GLOSSARY)
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem("Reading stats", Icons.Outlined.History, destination == ShelfDestination.STATISTICS) {
                        navigateTo(ShelfDestination.STATISTICS)
                        scope.launch { drawerState.close() }
                    }
                }
                Divider(modifier = Modifier.padding(horizontal = 18.dp))
                DrawerItem("Options", Icons.Outlined.Settings, destination == ShelfDestination.OPTIONS) {
                    navigateTo(ShelfDestination.OPTIONS)
                    scope.launch { drawerState.close() }
                }
                Text("Grimoire  •  offline by default", modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ShelfToolbar(
                        destination = destination,
                        bookCount = when {
                            destination == ShelfDestination.BOOKMARKS -> state.annotations.count { it.kind == "BOOKMARK" || it.kind == "HIGHLIGHT" }
                            destination == ShelfDestination.GLOSSARY -> state.annotations.count { it.kind == "GLOSSARY" }
                            destination == ShelfDestination.STATISTICS -> state.readingSessions.size
                            destination == ShelfDestination.SERIES && selectedSeriesKey == null -> visibleSeriesGroups.size
                            else -> books.size
                        },
                        seriesName = visibleSeriesGroups.firstOrNull { it.key == selectedSeriesKey }?.name,
                        searchVisible = searchVisible,
                        searchText = searchText,
                        sortMenuExpanded = sortMenuExpanded,
                        filterMenuExpanded = filterMenuExpanded,
                        overflowExpanded = overflowExpanded,
                        sort = sort,
                        filter = filter,
                        collections = state.collections,
                        selectedCollectionId = selectedCollectionId,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onSortMenu = { sortMenuExpanded = it },
                        onFilterMenu = { filterMenuExpanded = it },
                        onOverflowMenu = { overflowExpanded = it },
                        onSearchToggle = { searchVisible = it; if (!it) searchText = "" },
                        onSearchText = { searchText = it },
                        onBackToSeriesList = { selectedSeriesKey = null; seriesSelectionMode = false; selectedSeriesBookIds = emptySet() },
                        onSortChange = { sort = it; sortMenuExpanded = false },
                        onFilterChange = { filter = it; filterMenuExpanded = false },
                        onCollectionChange = { selectedCollectionId = it; filterMenuExpanded = false },
                        onCreateCollection = { createCollectionDialog = true },
                        onStartBookSelection = { seriesSelectionMode = true; selectedSeriesBookIds = emptySet() },
                        onImportFiles = onImportFiles,
                        onImportFolder = onImportFolder,
                    )
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = {
                            fadeIn(tween(contentFadeMillis)) togetherWith fadeOut(tween(contentFadeExitMillis))
                        },
                        label = "shelf destination"
                    ) { screen ->
                    when (screen) {
                        ShelfDestination.HOME -> HomeDashboard(
                            books = state.books,
                            collections = state.collections,
                            libraryFacts = homeLibraryFacts,
                            favoriteSeries = seriesGroups.filter { it.key in favoriteSeriesKeys },
                            onOpenFavoriteSeries = { group -> navigateTo(ShelfDestination.SERIES); sort = BookSort.SERIES; selectedSeriesKey = group.key },
                            onBrowseSeries = { sort = BookSort.SERIES; navigateTo(ShelfDestination.SERIES) },
                            onContinue = continueBook?.let { book -> { onOpenBook(book) } },
                            onOpenShelf = { navigateTo(ShelfDestination.SHELF) },
                            onOpenCollection = { id -> selectedCollectionId = id; navigateTo(ShelfDestination.SHELF) },
                            universes = homeUniverseLinks,
                            onBrowseUniverses = {
                                seriesBrowseModeName = SeriesBrowseMode.UNIVERSE.name
                                expandedSeriesSections = emptyList()
                                sort = BookSort.SERIES
                                searchVisible = false
                                searchText = ""
                                navigateTo(ShelfDestination.SERIES)
                            },
                            onOpenUniverse = { universe ->
                                seriesBrowseModeName = SeriesBrowseMode.UNIVERSE.name
                                expandedSeriesSections = listOf(universe)
                                sort = BookSort.SERIES
                                searchVisible = false
                                searchText = ""
                                navigateTo(ShelfDestination.SERIES)
                            },
                            onOpenCodex = (continueBook ?: state.books.firstOrNull())?.let { book -> { onOpenCodex(book) } }
                        )
                        ShelfDestination.SHELF, ShelfDestination.RECENT, ShelfDestination.SERIES -> {
                            when {
                                state.isImporting -> ImportStatus(state.message.orEmpty(), state.importProgress)
                                books.isEmpty() && state.books.isEmpty() -> EmptyShelf(onImportFiles, onImportFolder)
                                screen == ShelfDestination.SERIES && selectedSeriesKey == null && (seriesGroupsLoading || seriesMatchIndexLoading) -> ImportStatus("Matching series titles…", null)
                                screen == ShelfDestination.SERIES && selectedSeriesKey == null && visibleSeriesGroups.isEmpty() -> EmptySeriesState(
                                    state = state,
                                    onScanSeries = onScanSeries
                                )
                                screen == ShelfDestination.SERIES && selectedSeriesKey == null -> SeriesGroupList(
                                    groups = visibleSeriesGroups,
                                    favoriteSeriesKeys = favoriteSeriesKeys,
                                    onToggleFavorite = onToggleFavoriteSeries,
                                    onOpen = { selectedSeriesKey = it.key; sort = BookSort.SERIES; seriesSelectionMode = false; selectedSeriesBookIds = emptySet() },
                                    onOrganize = { seriesToOrganize = it },
                                    modeName = seriesBrowseModeName,
                                    onModeChange = { seriesBrowseModeName = it.name; expandedSeriesSections = emptyList() },
                                    expandedSections = expandedSeriesSections,
                                    onExpandedSectionsChange = { expandedSeriesSections = it }
                                )
                                books.isEmpty() -> EmptyFilterState(filter.label)
                                else -> Column(modifier = Modifier.fillMaxSize()) {
                                    val canSelectBooks = screen == ShelfDestination.SHELF || screen == ShelfDestination.RECENT ||
                                        (screen == ShelfDestination.SERIES && selectedSeriesKey != null)
                                    if (canSelectBooks && seriesSelectionMode) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (seriesSelectionMode) {
                                                Text("${selectedSeriesBookIds.size} selected", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                                TextButton(onClick = { selectedSeriesBookIds = books.map(BookEntity::id).toSet() }) { Text("Select all") }
                                                TextButton(onClick = { seriesSelectionMode = false; selectedSeriesBookIds = emptySet() }) { Text("Cancel") }
                                                Button(enabled = selectedSeriesBookIds.isNotEmpty(), onClick = {
                                                    batchEditBooks = books.filter { it.id in selectedSeriesBookIds }
                                                }) { Text("Edit selected") }
                                            }
                                        }
                                    }
                                    BookGrid(
                                        books = books,
                                        showProgress = showProgress,
                                        coverScale = coverScale,
                                        onOpenBook = { book ->
                                            if (seriesSelectionMode && canSelectBooks) {
                                                selectedSeriesBookIds = if (book.id in selectedSeriesBookIds) selectedSeriesBookIds - book.id else selectedSeriesBookIds + book.id
                                            } else onOpenBook(book)
                                        },
                                        onRelink = onRelink,
                                        onBookLongPress = { if (!seriesSelectionMode) selectedBookForActions = it },
                                        selectable = seriesSelectionMode && canSelectBooks,
                                        selectedBookIds = selectedSeriesBookIds
                                    )
                                }
                            }
                        }
                        ShelfDestination.OPTIONS -> OptionsScreen(
                            appThemeMode = appThemeMode,
                            appPalette = appPalette,
                            useDynamicColors = useDynamicColors,
                            uiFontScale = uiFontScale,
                            reduceMotion = reduceMotion,
                            showProgress = showProgress,
                            coverScale = coverScale,
                            state = state,
                            autoUpdateCheck = autoUpdateCheck,
                            onAutoUpdateCheckChange = onAutoUpdateCheckChange,
                            updateCheckBusy = updateCheckBusy,
                            updateCheckMessage = updateCheckMessage,
                            updateAvailable = updateAvailable,
                            latestRelease = latestRelease,
                            onCheckForUpdates = onCheckForUpdates,
                            onOpenRelease = onOpenRelease,
                            onThemeModeChange = onThemeModeChange,
                            onPaletteChange = onPaletteChange,
                            onDynamicColorsChange = onDynamicColorsChange,
                            onUiFontScaleChange = onUiFontScaleChange,
                            onReduceMotionChange = onReduceMotionChange,
                            onShowProgressChange = onShowProgressChange,
                            onCoverScaleChange = onCoverScaleChange,
                            keepScreenOn = keepScreenOn,
                            onKeepScreenOnChange = onKeepScreenOnChange,
                            onImportFiles = onImportFiles,
                            onImportFolder = onImportFolder,
                            onBackup = onBackup,
                            onRestore = onRestore,
                            onExportMetadataList = onExportMetadataList,
                            onPreviewMetadataRepairs = onPreviewMetadataRepairs,
                            onApplyMetadataRepairs = onApplyMetadataRepairs,
                            onDismissMetadataRepairPreview = onDismissMetadataRepairPreview
                        )
                        ShelfDestination.BOOKMARKS -> AnnotationsScreen(
                            annotations = state.annotations.filter { it.kind == "BOOKMARK" || it.kind == "HIGHLIGHT" },
                            books = state.books,
                            onOpen = onOpenAnnotation,
                            onSaveNote = onSaveAnnotationNote,
                            onDelete = onDeleteAnnotation
                        )
                        ShelfDestination.GLOSSARY -> AnnotationsScreen(
                            annotations = state.annotations.filter { it.kind == "GLOSSARY" },
                            books = state.books,
                            onOpen = onOpenAnnotation,
                            onSaveNote = onSaveAnnotationNote,
                            onDelete = onDeleteAnnotation,
                            glossaryMode = true
                        )
                        ShelfDestination.STATISTICS -> ReadingStatisticsScreen(state.readingSessions, state.books)
                    }
                    }
                }
                continueBook?.takeIf { destination == ShelfDestination.SHELF || destination == ShelfDestination.RECENT }?.let { book ->
                    FloatingActionButton(
                        onClick = { onOpenBook(book) },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 18.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = CircleShape
                    ) {
                        Icon(Icons.Outlined.AutoStories, contentDescription = "Continue reading ${book.title}")
                    }
                }
            }
            selectedBookForActions?.let { book ->
                BookActionsDialog(
                    book = book,
                    collections = state.collections,
                    selectedCollectionIds = state.memberships.filter { it.bookId == book.id }.map { it.collectionId }.toSet(),
                    onToggleCollection = { id, selected -> onSetBookCollection(book.id, id, selected) },
                    onDismiss = { selectedBookForActions = null }
                )
            }
        }
    }
    seriesToOrganize?.let { group ->
        SeriesOrganizationDialog(group = group, onDismiss = { seriesToOrganize = null }) { name, genre, tags, customGroup, universe ->
            onOrganizeSeries(group.books, name, genre, tags, customGroup, universe)
            seriesToOrganize = null
        }
    }
    batchEditBooks?.let { selected ->
        BatchSeriesMetadataDialog(
            selectedCount = selected.size,
            initialAuthors = selected.map { it.authors }.distinct().singleOrNull().orEmpty(),
            initialGenre = selected.map { it.genre.orEmpty() }.distinct().singleOrNull().orEmpty(),
            initialSeries = selected.map { it.series.orEmpty() }.distinct().singleOrNull().orEmpty(),
            initialUniverse = selected.map { it.universe.orEmpty() }.distinct().singleOrNull().orEmpty(),
            onDismiss = { batchEditBooks = null },
            onSave = { authors, genre, series, universe ->
                onBatchEditBooks(selected, authors, genre, series, universe)
                batchEditBooks = null
                seriesSelectionMode = false
                selectedSeriesBookIds = emptySet()
            }
        )
    }
    if (createCollectionDialog) CreateCollectionDialog(onDismiss = { createCollectionDialog = false }, onCreate = { onCreateCollection(it); createCollectionDialog = false })
    if (showExitConfirm) AlertDialog(
        onDismissRequest = { showExitConfirm = false },
        title = { Text("Exit Grimoire?") },
        text = { Text("Are you sure you want to close the app?") },
        confirmButton = { TextButton(onClick = { showExitConfirm = false; activity?.finish() }) { Text("Exit") } },
        dismissButton = { TextButton(onClick = { showExitConfirm = false }) { Text("Stay") } }
    )
}

@Composable
private fun HomeDashboard(
    books: List<BookEntity>,
    collections: List<CollectionEntity>,
    libraryFacts: HomeLibraryFacts,
    favoriteSeries: List<SeriesShelfGroup>,
    onOpenFavoriteSeries: (SeriesShelfGroup) -> Unit,
    onBrowseSeries: () -> Unit,
    onContinue: (() -> Unit)?,
    onOpenShelf: () -> Unit,
    onOpenCollection: (String) -> Unit,
    universes: List<Pair<String, Int>>,
    onBrowseUniverses: () -> Unit,
    onOpenUniverse: (String) -> Unit,
    onOpenCodex: (() -> Unit)?
) {
    val recent = remember(books) { books.filter { it.locatorJson != null && it.sourceAvailable != false }.maxByOrNull { it.lastOpenedAt ?: 0L } }
    val recentProgress = recent?.progression()?.coerceIn(0f, 1f)
    var showLibraryDetails by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp))
                .clip(RoundedCornerShape(5.dp)).clickable { if (onContinue != null) onContinue() else onOpenShelf() },
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (recent != null) {
                    Box(Modifier.width(64.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(3.dp))) {
                        if (recent.coverPath != null) AsyncImage(recent.coverPath, contentDescription = "Cover of ${recent.title}", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else FallbackBookCover(recent, Modifier.fillMaxSize())
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (recent != null) "CONTINUE READING" else "YOUR LIBRARY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.sp)
                    Text(recent?.title ?: "Your reading space starts here", style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(recent?.authors ?: "Add an EPUB to begin", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (recent != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        LinearProgressIndicator(progress = { recentProgress ?: 0f }, modifier = Modifier.weight(1f).padding(top = 3.dp), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.outline)
                        Text(recentProgress?.let { "${(it * 100).toInt()}%" } ?: "Reading", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = { if (onContinue != null) onContinue() else onOpenShelf() }) { Text(if (recent != null) "Resume" else "Shelf") }
            }
        }
        Surface(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)), color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                CompactHomeStat("Books", books.size.toString(), Modifier.weight(1f), onOpenShelf)
                Box(Modifier.width(1.dp).height(28.dp).background(MaterialTheme.colorScheme.outline))
                CompactHomeStat("Series", libraryFacts.seriesCount.toString(), Modifier.weight(1f), onBrowseSeries)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.fillMaxWidth().animateContentSize(tween(motionDurationMillis(160)))) {
                Row(modifier = Modifier.fillMaxWidth().clickable { showLibraryDetails = !showLibraryDetails }.padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Library details", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text("${books.size} books · ${libraryFacts.seriesCount} series · ${libraryFacts.genreCount} genres", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (showLibraryDetails) "−" else "+", modifier = Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.primary)
                }
                if (showLibraryDetails) {
                    Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                    Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        libraryFacts.highlights.forEach { (label, detail) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(label, modifier = Modifier.width(100.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(detail, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        if (universes.isNotEmpty()) {
            Surface(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Your universes", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onBrowseUniverses) { Text("View all", style = MaterialTheme.typography.labelMedium) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        universes.forEach { (name, count) ->
                            Surface(
                                modifier = Modifier.clickable { onOpenUniverse(name) },
                                shape = RoundedCornerShape(5.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Column(modifier = Modifier.widthIn(min = 130.dp, max = 200.dp).padding(horizontal = 12.dp, vertical = 9.dp)) {
                                    Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("$count series", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (collections.isNotEmpty()) {
            Text("Your collections", style = MaterialTheme.typography.titleLarge)
            collections.take(4).forEach { collection ->
                Surface(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)).clickable { onOpenCollection(collection.id) }, color = MaterialTheme.colorScheme.surface) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(collection.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text("Open →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Surface(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)).clickable { onOpenCodex?.invoke() }, color = MaterialTheme.colorScheme.surface) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Character Codex", style = MaterialTheme.typography.titleMedium)
                    Text("Keep track of people in your stories.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Open →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Series favorites", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onBrowseSeries) { Text("Browse", style = MaterialTheme.typography.labelMedium) }
                }
                if (favoriteSeries.isEmpty()) {
                    Text("No favorite series yet", modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        favoriteSeries.forEach { group ->
                            SeriesFavoriteTile(group, onClick = { onOpenFavoriteSeries(group) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesFavoriteTile(group: SeriesShelfGroup, onClick: () -> Unit) {
    val cover = group.books.firstOrNull()
    Surface(
        modifier = Modifier.width(208.dp).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (cover != null) {
                Box(Modifier.width(48.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.surface)) {
                    if (cover.coverPath != null) AsyncImage(model = cover.coverPath, contentDescription = "Cover of ${cover.title}", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else FallbackBookCover(cover, Modifier.fillMaxSize())
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(group.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${group.books.size} ${if (group.books.size == 1) "book" else "books"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private data class HomeLibraryFacts(
    val authorCount: Int = 0,
    val genreCount: Int = 0,
    val seriesCount: Int = 0,
    val highlights: List<Pair<String, String>> = emptyList()
)

private data class HomeFactBook(
    val id: String,
    val title: String,
    val authors: String,
    val sourceName: String?,
    val series: String?,
    val seriesIndex: String?,
    val genre: String?
)

private fun buildHomeLibraryFacts(
    books: List<HomeFactBook>,
    annotationCounts: Map<String, Int>,
    detectedSeriesByBookId: Map<String, SeriesMetadata>,
    seriesCount: Int
): HomeLibraryFacts {
    val authorCount = books.flatMap { it.authors.split(",") }
        .map(String::trim).filter(String::isNotBlank)
        .distinctBy { SeriesMetadataResolver.normalizeIdentity(it) }.size
    val genreGroups = books.mapNotNull { book -> SubjectMetadataResolver.canonicalGenre(book.genre)?.let { it to book } }
        .groupBy({ it.first }, { it.second })
    val seriesGroups = books.mapNotNull { book ->
        detectedSeriesByBookId[book.id]?.let { it.name to book }
    }.groupBy { (name, book) -> SeriesMetadataResolver.shelfGroupKey(name, book.authors).orEmpty() }
    val largestSeries = seriesGroups.values.mapNotNull { entries ->
        val uniqueBooks = entries.distinctBy { it.second.id }
        uniqueBooks.firstOrNull()?.first?.let { it to uniqueBooks.size }
    }.maxByOrNull { it.second }
    val topGenre = genreGroups.entries.maxByOrNull { it.value.size }?.let { it.key to it.value.size }
    val booksById = books.associateBy { it.id }
    val mostAnnotatedBook = annotationCounts.entries.mapNotNull { (bookId, count) -> booksById[bookId]?.let { it to count } }
        .maxByOrNull { it.second }
    val noGenreCount = books.count { SubjectMetadataResolver.canonicalGenre(it.genre) == null }
    val highlights = buildList {
        largestSeries?.takeIf { it.second > 1 }?.let { (name, count) -> add("Biggest series" to "$name · $count books") }
        topGenre?.let { (name, count) -> add("Top genre" to "$name · $count books") }
        mostAnnotatedBook?.let { (book, count) -> add("Most annotated" to "${book.title} · $count marks") }
        if (noGenreCount > 0) add("Still to classify" to "$noGenreCount ${if (noGenreCount == 1) "book" else "books"} without a genre")
        if (isEmpty() && books.isNotEmpty()) add("Authors" to "$authorCount represented")
        if (books.isEmpty()) add("Your library" to "Add an EPUB to start collecting stories")
    }
    return HomeLibraryFacts(authorCount, genreGroups.size, seriesCount, highlights)
}

@Composable
private fun CompactHomeStat(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier = modifier.clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

private fun buildUniverseQuickLinks(books: List<BookEntity>, detectedSeriesByBookId: Map<String, SeriesMetadata>): List<Pair<String, Int>> =
    books.asSequence()
        .filter { !it.universe.isNullOrBlank() }
        .groupBy { SeriesMetadataResolver.normalizeIdentity(it.universe.orEmpty()) }
        .mapNotNull { (_, entries) ->
            val name = entries.firstNotNullOfOrNull { it.universe?.trim()?.takeIf(String::isNotBlank) } ?: return@mapNotNull null
            val seriesCount = entries.mapNotNull { book ->
                (detectedSeriesByBookId[book.id]?.name ?: book.series?.takeIf(String::isNotBlank))
                    ?.let(SeriesMetadataResolver::normalizeIdentity)
            }.distinct().size
            name to seriesCount
        }
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase(java.util.Locale.ROOT) })

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShelfToolbar(
    destination: ShelfDestination,
    bookCount: Int,
    seriesName: String?,
    searchVisible: Boolean,
    searchText: String,
    sortMenuExpanded: Boolean,
    filterMenuExpanded: Boolean,
    overflowExpanded: Boolean,
    sort: BookSort,
    filter: BookFilter,
    collections: List<CollectionEntity>,
    selectedCollectionId: String?,
    onOpenDrawer: () -> Unit,
    onSortMenu: (Boolean) -> Unit,
    onFilterMenu: (Boolean) -> Unit,
    onOverflowMenu: (Boolean) -> Unit,
    onSearchToggle: (Boolean) -> Unit,
    onSearchText: (String) -> Unit,
    onBackToSeriesList: () -> Unit,
    onSortChange: (BookSort) -> Unit,
    onFilterChange: (BookFilter) -> Unit,
    onCollectionChange: (String?) -> Unit,
    onCreateCollection: () -> Unit,
    onStartBookSelection: () -> Unit,
    onImportFiles: () -> Unit,
    onImportFolder: () -> Unit,
) {
    val activeCollection = collections.firstOrNull { it.id == selectedCollectionId }
    val hasLibrarySearch = destination in setOf(ShelfDestination.SHELF, ShelfDestination.RECENT, ShelfDestination.SERIES)
    val canSortAndFilterBooks = destination == ShelfDestination.SHELF || destination == ShelfDestination.RECENT ||
        (destination == ShelfDestination.SERIES && seriesName != null)
    Column(modifier = Modifier.fillMaxWidth().padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()).background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Outlined.MenuOpen, contentDescription = "Open navigation")
            }
            if (searchVisible && hasLibrarySearch) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = onSearchText,
                    modifier = Modifier.weight(1f).padding(start = 6.dp),
                    placeholder = { Text("Search shelf") },
                    singleLine = true
                )
                if (canSortAndFilterBooks) {
                    TextButton(onClick = onStartBookSelection) { Text("Select") }
                }
                IconButton(onClick = { onSearchToggle(false) }) { Icon(Icons.Outlined.Close, contentDescription = "Close search") }
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (destination == ShelfDestination.SERIES && seriesName != null) {
                            IconButton(onClick = onBackToSeriesList, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back to all series")
                            }
                        }
                        Column {
                            Text(
                                seriesName ?: destination.title,
                                style = if (destination == ShelfDestination.HOME) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            Text(
                                activeCollection?.let { "${it.name} · $bookCount books" } ?: if (destination == ShelfDestination.SERIES) if (seriesName != null) "$bookCount books" else "$bookCount series" else "$bookCount books",
                                style = if (destination == ShelfDestination.HOME) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (hasLibrarySearch) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSearchToggle(true) }, modifier = Modifier.size(46.dp)) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search books")
                        }
                        if (canSortAndFilterBooks) {
                            Box {
                                IconButton(onClick = { onSortMenu(true) }, modifier = Modifier.size(46.dp)) {
                                    Icon(Icons.Outlined.Sort, contentDescription = "Sort books")
                                }
                                DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { onSortMenu(false) }) {
                                    BookSort.entries.forEach { item ->
                                        DropdownMenuItem(text = { Text(if (item == sort) "✓ ${item.label}" else item.label) }, onClick = { onSortChange(item) })
                                    }
                                }
                            }
                        }
                        Box {
                            IconButton(onClick = { onOverflowMenu(true) }, modifier = Modifier.size(46.dp)) {
                                Icon(Icons.Outlined.MoreHoriz, contentDescription = "More options")
                            }
                            DropdownMenu(expanded = overflowExpanded, onDismissRequest = { onOverflowMenu(false) }) {
                                DropdownMenuItem(text = { Text("Add EPUBs") }, onClick = { onOverflowMenu(false); onImportFiles() })
                                DropdownMenuItem(text = { Text("Scan folder") }, onClick = { onOverflowMenu(false); onImportFolder() })
                                DropdownMenuItem(text = { Text("New collection") }, onClick = { onOverflowMenu(false); onCreateCollection() })
                                if (canSortAndFilterBooks) {
                                    DropdownMenuItem(text = { Text("Select books") }, onClick = { onOverflowMenu(false); onStartBookSelection() })
                                    Divider()
                                    DropdownMenuItem(text = { Text("Filter books and collections") }, leadingIcon = { Icon(Icons.Outlined.Tune, null) }, onClick = { onFilterMenu(true); onOverflowMenu(false) })
                                }
                            }
                            DropdownMenu(expanded = filterMenuExpanded, onDismissRequest = { onFilterMenu(false) }) {
                                BookFilter.entries.forEach { item -> DropdownMenuItem(text = { Text(if (item == filter) "✓ ${item.label}" else item.label) }, onClick = { onFilterChange(item) }) }
                                if (collections.isNotEmpty()) Divider()
                                DropdownMenuItem(text = { Text(if (selectedCollectionId == null) "✓ All collections" else "All collections") }, onClick = { onCollectionChange(null) })
                                collections.forEach { collection ->
                                    DropdownMenuItem(text = { Text(if (selectedCollectionId == collection.id) "✓ ${collection.name}" else collection.name) }, onClick = { onCollectionChange(collection.id) })
                                }
                            }
                        }
                    }
                }
            }
        }
        Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
    }
}

@Composable
private fun SeriesGroupList(
    groups: List<SeriesShelfGroup>,
    favoriteSeriesKeys: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpen: (SeriesShelfGroup) -> Unit,
    onOrganize: (SeriesShelfGroup) -> Unit,
    modeName: String,
    onModeChange: (SeriesBrowseMode) -> Unit,
    expandedSections: List<String>,
    onExpandedSectionsChange: (List<String>) -> Unit
) {
    val mode = SeriesBrowseMode.entries.firstOrNull { it.name == modeName } ?: SeriesBrowseMode.GENRE
    val sections = remember(groups, mode) {
        when (mode) {
            SeriesBrowseMode.NAME -> listOf("All series" to groups.sortedBy { it.name.lowercase() })
            SeriesBrowseMode.GENRE -> groups.groupBy { it.genre?.trim()?.lowercase(java.util.Locale.ROOT) ?: "no genre" }
                .values.map { matching -> (matching.first().genre?.trim()?.takeIf(String::isNotBlank) ?: "No genre") to matching }
                .sortedBy { it.first.lowercase(java.util.Locale.ROOT) }
            SeriesBrowseMode.CUSTOM -> groups.groupBy { it.customGroup ?: "Ungrouped" }.toList().sortedBy { it.first.lowercase() }
            SeriesBrowseMode.UNIVERSE -> groups.groupBy { it.universe ?: "No universe" }
                .toList().sortedBy { it.first.lowercase(java.util.Locale.ROOT) }
            SeriesBrowseMode.TAG -> {
                val tagged = linkedMapOf<String, MutableList<SeriesShelfGroup>>()
                val tagNames = linkedMapOf<String, String>()
                groups.forEach { group ->
                    val labels = group.tags.ifEmpty { listOf("No tags") }
                    labels.forEach { label ->
                        val key = label.lowercase(java.util.Locale.ROOT)
                        tagNames.putIfAbsent(key, label)
                        tagged.getOrPut(key) { mutableListOf() }.add(group)
                    }
                }
                tagged.map { (key, matching) -> (tagNames[key] ?: key) to matching }
                    .sortedBy { it.first.lowercase(java.util.Locale.ROOT) }
            }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "series-group-mode") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Browse series by", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeriesBrowseMode.entries.forEach { option ->
                        val selected = option == mode
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(5.dp)).border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)).clickable { onModeChange(option) },
                            shape = RoundedCornerShape(5.dp),
                            color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                option.title,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        sections.forEach { (section, sectionGroups) ->
            if (mode == SeriesBrowseMode.GENRE || mode == SeriesBrowseMode.UNIVERSE) {
                item(key = "genre-category-$section") {
                    val isExpanded = section in expandedSections
                    Surface(
                        modifier = Modifier.fillMaxWidth().animateContentSize(tween(motionDurationMillis(180))).clickable {
                            onExpandedSectionsChange(if (isExpanded) expandedSections - section else expandedSections + section)
                        },
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(section, style = MaterialTheme.typography.titleSmall)
                                Text("${sectionGroups.size} series", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(if (isExpanded) "−" else "+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (section in expandedSections) {
                    items(sectionGroups, key = { "genre-$section-${it.key}" }) { group ->
                        SeriesGroupCard(group, showGenre = false, showUniverse = false, isFavorite = group.key in favoriteSeriesKeys, onToggleFavorite = onToggleFavorite, onOpen = onOpen, onOrganize = onOrganize, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            } else {
                item(key = "section-$section") {
                    Text(section, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 1.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                items(sectionGroups, key = { "$section-${it.key}" }) { group ->
                    SeriesGroupCard(group, showGenre = true, showUniverse = true, isFavorite = group.key in favoriteSeriesKeys, onToggleFavorite = onToggleFavorite, onOpen = onOpen, onOrganize = onOrganize)
                }
            }
        }
    }
}

@Composable
private fun SeriesGroupCard(
    group: SeriesShelfGroup,
    showGenre: Boolean,
    showUniverse: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpen: (SeriesShelfGroup) -> Unit,
    onOrganize: (SeriesShelfGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp))
            .clip(RoundedCornerShape(5.dp)).animateContentSize(tween(motionDurationMillis(140)))
            .combinedClickable(onClick = { onOpen(group) }, onLongClick = { onOrganize(group) }),
        shape = RoundedCornerShape(5.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.width(128.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                group.books.take(3).forEach { book ->
                    Box(Modifier.width(40.dp).height(60.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        if (book.coverPath != null) AsyncImage(model = book.coverPath, contentDescription = "Cover of ${book.title}", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else FallbackBookCover(book, Modifier.fillMaxSize())
                    }
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 9.dp, end = 3.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(group.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(group.books.firstOrNull()?.authors.orEmpty().ifBlank { "Unknown author" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${group.books.size} ${if (group.books.size == 1) "book" else "books"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                val visibleTags = group.tags.filterNot { tag -> !showGenre && group.genre?.equals(tag, ignoreCase = true) == true }
                listOfNotNull(
                    group.genre?.takeIf { showGenre },
                    visibleTags.firstOrNull(),
                    group.customGroup,
                    group.universe?.takeIf { showUniverse }
                ).takeIf { it.isNotEmpty() }?.let { values ->
                    Text(values.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = { onToggleFavorite(group.key) }, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Remove ${group.name} from favorites" else "Add ${group.name} to favorites",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { onOrganize(group) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${group.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SeriesOrganizationDialog(
    group: SeriesShelfGroup,
    onDismiss: () -> Unit,
    onSave: (name: String, genre: String, tags: String, customGroup: String, universe: String) -> Unit
) {
    var name by remember(group.key) { mutableStateOf(group.name) }
    var genre by remember(group.key) { mutableStateOf(group.genre.orEmpty()) }
    var tags by remember(group.key) { mutableStateOf(group.tags.joinToString(", ")) }
    var customGroup by remember(group.key) { mutableStateOf(group.customGroup.orEmpty()) }
    var universe by remember(group.key) { mutableStateOf(group.universe.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Organize series") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Changes apply to all ${group.books.size} books in this series. Rename it to an existing series name to merge the groups.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = name, onValueChange = { name = it.take(120) }, modifier = Modifier.fillMaxWidth(), label = { Text("Series name") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it.take(80) }, modifier = Modifier.fillMaxWidth(), label = { Text("Genre") }, placeholder = { Text("Fantasy, sci-fi, LitRPG…") }, singleLine = true)
                OutlinedTextField(value = tags, onValueChange = { tags = it.take(500) }, modifier = Modifier.fillMaxWidth(), label = { Text("Tags") }, placeholder = { Text("cozy, progression, finished") }, supportingText = { Text("Separate tags with commas") })
                OutlinedTextField(value = customGroup, onValueChange = { customGroup = it.take(100) }, modifier = Modifier.fillMaxWidth(), label = { Text("Custom group") }, placeholder = { Text("Weekend reads") }, singleLine = true)
                OutlinedTextField(value = universe, onValueChange = { universe = it.take(120) }, modifier = Modifier.fillMaxWidth(), label = { Text("Universe") }, placeholder = { Text("Forgotten Realms, Dragonlance…") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), genre, tags, customGroup, universe) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun BatchSeriesMetadataDialog(
    selectedCount: Int,
    initialAuthors: String,
    initialGenre: String,
    initialSeries: String,
    initialUniverse: String,
    onDismiss: () -> Unit,
    onSave: (authors: String, genre: String, series: String, universe: String) -> Unit
) {
    var authors by remember(selectedCount, initialAuthors) { mutableStateOf(initialAuthors) }
    var genre by remember(selectedCount, initialGenre) { mutableStateOf(initialGenre) }
    var series by remember(selectedCount, initialSeries) { mutableStateOf(initialSeries) }
    var universe by remember(selectedCount, initialUniverse) { mutableStateOf(initialUniverse) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit $selectedCount books") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Blank fields stay unchanged.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = authors, onValueChange = { authors = it.take(300) }, modifier = Modifier.fillMaxWidth(), label = { Text("Author") }, placeholder = { Text("Mixed or empty") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it.take(80) }, modifier = Modifier.fillMaxWidth(), label = { Text("Genre") }, placeholder = { Text("Mixed or empty") }, singleLine = true)
                OutlinedTextField(value = series, onValueChange = { series = it.take(120) }, modifier = Modifier.fillMaxWidth(), label = { Text("Series") }, placeholder = { Text("Mixed or empty") }, singleLine = true)
                OutlinedTextField(value = universe, onValueChange = { universe = it.take(120) }, modifier = Modifier.fillMaxWidth(), label = { Text("Universe") }, placeholder = { Text("Mixed or empty") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(authors, genre, series, universe) }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FallbackBookCover(book: BookEntity, modifier: Modifier = Modifier) {
    val palette = fallbackCoverPalettes[Math.floorMod(book.id.hashCode(), fallbackCoverPalettes.size)]
    Column(
        modifier = modifier.background(palette.paper).padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        GrimoireSigil(modifier = Modifier.size(26.dp), tint = palette.accent)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                book.title,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = FontWeight.Medium),
                color = palette.ink,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            if (book.authors.isNotBlank()) {
                Text(book.authors, style = MaterialTheme.typography.labelSmall, color = palette.ink.copy(alpha = 0.78f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.fillMaxWidth(0.36f).height(2.dp).clip(RoundedCornerShape(1.dp)).background(palette.accent.copy(alpha = 0.72f)))
    }
}

private data class FallbackCoverPalette(val paper: Color, val ink: Color, val accent: Color)

private val fallbackCoverPalettes = listOf(
    FallbackCoverPalette(Color(0xFFE8E2D5), Color(0xFF302C26), Color(0xFF80613A)),
    FallbackCoverPalette(Color(0xFFDDDAD2), Color(0xFF292A28), Color(0xFF6F5E43)),
    FallbackCoverPalette(Color(0xFFE4DED3), Color(0xFF393229), Color(0xFF9A7849)),
    FallbackCoverPalette(Color(0xFF333238), Color(0xFFECE8DE), Color(0xFFC29B61)),
    FallbackCoverPalette(Color(0xFFD6D3CA), Color(0xFF292824), Color(0xFF755D3B)),
    FallbackCoverPalette(Color(0xFF29292B), Color(0xFFE8E4DA), Color(0xFFA98752))
)

@Composable
private fun BookGrid(
    books: List<BookEntity>,
    showProgress: Boolean,
    coverScale: Float,
    onOpenBook: (BookEntity) -> Unit,
    onRelink: (BookEntity) -> Unit,
    onBookLongPress: (BookEntity) -> Unit,
    selectable: Boolean = false,
    selectedBookIds: Set<String> = emptySet()
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = (106 * coverScale).dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        items(books, key = BookEntity::id) { book ->
            Column(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { onOpenBook(book) }, onLongClick = { onBookLongPress(book) }).padding(horizontal = 3.dp)) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(3.dp))) {
                    if (book.coverPath != null) {
                        AsyncImage(
                            model = book.coverPath,
                            contentDescription = "Cover of ${book.title}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        FallbackBookCover(book, Modifier.fillMaxSize())
                    }
                    if (book.sourceAvailable == false) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = RoundedCornerShape(3.dp)
                        ) { Text("Missing", modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall) }
                    }
                    if (selectable) {
                        Surface(modifier = Modifier.align(Alignment.TopEnd).padding(5.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                            Checkbox(checked = book.id in selectedBookIds, onCheckedChange = { onOpenBook(book) })
                        }
                    }
                }
                Text(
                    book.title,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (book.authors.isNotBlank()) {
                    Text(
                        book.authors,
                        modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                book.series?.takeIf(String::isNotBlank)?.let { series ->
                    Text(
                        "${book.seriesIndex?.let { "$it · " }.orEmpty()}$series",
                        modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val progress = book.progression()
                if (showProgress) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (book.sourceAvailable == false) {
                            TextButton(onClick = { onRelink(book) }, contentPadding = PaddingValues(0.dp)) { Text("Locate", style = MaterialTheme.typography.labelSmall) }
                        } else {
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { progress ?: 0f },
                                modifier = Modifier.weight(1f).height(2.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                        Text(
                            progress?.let { "${(it * 100).toInt()}%" } ?: "—",
                            modifier = Modifier.padding(start = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (book.sourceAvailable == false) {
                    TextButton(onClick = { onRelink(book) }, contentPadding = PaddingValues(0.dp)) { Text("Locate EPUB", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}

@Composable
private fun CreateCollectionDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New collection") },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Collection name") }, singleLine = true) },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onCreate(name) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AnnotationsScreen(
    annotations: List<AnnotationEntity>,
    books: List<BookEntity>,
    onOpen: (BookEntity, AnnotationEntity) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    glossaryMode: Boolean = false
) {
    var noteTarget by remember { mutableStateOf<AnnotationEntity?>(null) }
    val bookById = remember(books) { books.associateBy { it.id } }
    if (annotations.isEmpty()) {
        InfoScreen(if (glossaryMode) "Your glossary" else "Bookmarks and notes", if (glossaryMode) "Select a word while reading and add it to your glossary from Reader options." else "Use Mark in the reader menu to save your place or highlight selected text.")
    } else {
        androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(annotations, key = AnnotationEntity::id) { annotation ->
                val book = bookById[annotation.bookId]
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(book?.title ?: "Unavailable book", style = MaterialTheme.typography.titleSmall)
                        Text(when (annotation.kind) { "HIGHLIGHT" -> "Highlight"; "GLOSSARY" -> "Glossary term"; else -> "Bookmark" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        annotation.selectedText?.takeIf(String::isNotBlank)?.let {
                            Text(it, modifier = Modifier.padding(top = 5.dp), maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        annotation.note?.takeIf(String::isNotBlank)?.let {
                            Text(it, modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { noteTarget = annotation }) { Text(if (annotation.note.isNullOrBlank()) "Add note" else "Edit note") }
                            TextButton(enabled = book != null, onClick = { if (book != null) onOpen(book, annotation) }) { Text("Open") }
                            TextButton(onClick = { onDelete(annotation.id) }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
    noteTarget?.let { annotation ->
        var note by remember(annotation.id) { mutableStateOf(annotation.note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text("Annotation note") },
            text = { OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("Note") }) },
            confirmButton = { TextButton(onClick = { onSaveNote(annotation.id, note); noteTarget = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { noteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ReadingStatisticsScreen(sessions: List<ReadingSessionEntity>, books: List<BookEntity>) {
    val bookById = remember(books) { books.associateBy(BookEntity::id) }
    val totalSeconds = remember(sessions) { sessions.sumOf { it.durationSeconds } }
    val readingDays = remember(sessions) {
        sessions.map { session ->
            val calendar = java.util.Calendar.getInstance().apply { timeInMillis = session.startedAt }
            "${calendar.get(java.util.Calendar.YEAR)}-${calendar.get(java.util.Calendar.DAY_OF_YEAR)}"
        }.toSet().size
    }
    val booksOpened = remember(sessions) { sessions.map(ReadingSessionEntity::bookId).toSet().size }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Your reading time is stored on this device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReadingStatCard("Reading time", formatReadingTime(totalSeconds), Modifier.weight(1f))
                ReadingStatCard("Sessions", sessions.size.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReadingStatCard("Days read", readingDays.toString(), Modifier.weight(1f))
                ReadingStatCard("Books opened", booksOpened.toString(), Modifier.weight(1f))
            }
        }
        if (sessions.isEmpty()) {
            item { Text("Reading time will appear here as you read.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            item { Text("Recent sessions", style = MaterialTheme.typography.titleMedium) }
            items(sessions.take(25), key = ReadingSessionEntity::id) { session ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bookById[session.bookId]?.title ?: "Removed book", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(session.startedAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatReadingTime(session.durationSeconds), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

private fun formatReadingTime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

@Composable
private fun BookActionsDialog(
    book: BookEntity,
    collections: List<CollectionEntity>,
    selectedCollectionIds: Set<String>,
    onToggleCollection: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { OpenLibraryRepository(context) }
    val dao = remember(context) { GrimoireDatabase.get(context).bookDao() }
    var results by remember(book.id) { mutableStateOf<List<CatalogBook>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var applying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    if (showEditor) {
        BookDetailsEditorDialog(book, onDismiss = { showEditor = false })
        return
    }
    AlertDialog(
        onDismissRequest = { if (!loading && !applying) onDismiss() },
        title = { Text(if (results == null) book.title else "Find metadata and cover") },
        text = {
            Column {
                if (results == null) {
                    Text(book.authors.ifBlank { "Author unknown" }, style = MaterialTheme.typography.bodyMedium)
                    listOfNotNull(book.series?.let { "Series · $it${book.seriesIndex?.let { index -> " #$index" }.orEmpty()}" }, book.publisher, book.published, book.language, book.identifier).forEach { value ->
                        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    book.description?.takeIf(String::isNotBlank)?.let { Text(it, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, maxLines = 5, overflow = TextOverflow.Ellipsis) }
                    Row {
                        TextButton(onClick = { showEditor = true }) { Text("Edit details") }
                    }
                    if (collections.isNotEmpty()) {
                        Text("Collections", modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall)
                        collections.forEach { collection ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Checkbox(checked = collection.id in selectedCollectionIds, onCheckedChange = { onToggleCollection(collection.id, it) })
                                Text(collection.name)
                            }
                        }
                    }
                } else if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text("Searching Open Library…", modifier = Modifier.padding(start = 10.dp))
                    }
                } else if (results?.isEmpty() == true) {
                    Text("No matches found. Try checking the title or author in the EPUB.")
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(360.dp)) {
                        items(results.orEmpty()) { result ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = !applying) {
                                    applying = true
                                    scope.launch {
                                        var coverError: String? = null
                                        val cover = runCatching { repository.cacheCover(book.id, result.coverUrl) }
                                            .onFailure { coverError = it.message ?: "Could not download cover" }
                                            .getOrNull()
                                        runCatching {
                                            dao.updateMetadata(book.id, result.title, result.authors.ifBlank { book.authors }, result.publisher, result.year, result.language, result.description, result.identifier, cover)
                                        }.onFailure { error = it.message ?: "Could not apply catalog result" }
                                        applying = false
                                        if (error == null && coverError == null) onDismiss()
                                        if (error == null) error = coverError
                                    }
                                }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (result.coverUrl != null) AsyncImage(
                                    model = result.coverUrl,
                                    contentDescription = "Cover candidate for ${result.title}",
                                    modifier = Modifier.size(width = 48.dp, height = 66.dp).clip(RoundedCornerShape(5.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text(result.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(result.subtitle.ifBlank { "Metadata only" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (result.coverUrl != null) Text("Tap to use and download cover", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Divider()
                        }
                    }
                    if (applying) Text("Saving selection…", modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall)
                }
                error?.let { Text(it, modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            if (results == null) TextButton(enabled = !loading, onClick = {
                loading = true
                error = null
                scope.launch {
                    runCatching { repository.search(book.title, book.authors, book.identifier) }
                        .onSuccess { results = it }
                        .onFailure { error = it.message ?: "Lookup failed" }
                    loading = false
                }
            }) { Text(if (loading) "Searching…" else "Find metadata online") }
            else TextButton(onClick = { results = null; error = null }) { Text("Book details") }
        },
        dismissButton = { TextButton(enabled = !loading && !applying, onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun BookDetailsEditorDialog(book: BookEntity, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember(context) { GrimoireDatabase.get(context).bookDao() }
    var title by remember(book.id) { mutableStateOf(book.title) }
    var authors by remember(book.id) { mutableStateOf(book.authors) }
    var publisher by remember(book.id) { mutableStateOf(book.publisher.orEmpty()) }
    var published by remember(book.id) { mutableStateOf(book.published.orEmpty()) }
    var language by remember(book.id) { mutableStateOf(book.language.orEmpty()) }
    var description by remember(book.id) { mutableStateOf(book.description.orEmpty()) }
    var identifier by remember(book.id) { mutableStateOf(book.identifier.orEmpty()) }
    var series by remember(book.id) { mutableStateOf(book.series.orEmpty()) }
    var seriesIndex by remember(book.id) { mutableStateOf(book.seriesIndex.orEmpty()) }
    var genre by remember(book.id) { mutableStateOf(book.genre.orEmpty()) }
    var tags by remember(book.id) { mutableStateOf(book.tags.orEmpty()) }
    var saveError by remember(book.id) { mutableStateOf<String?>(null) }
    val suggestedSeries = remember(book.id) {
        if (book.series.isNullOrBlank()) book.displaySeries() else null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit book details") },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxWidth().height(440.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item { OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Title") }, singleLine = true) }
                item { OutlinedTextField(authors, { authors = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Authors") }, singleLine = true) }
                item { OutlinedTextField(series, { series = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Series") }, singleLine = true) }
                item { OutlinedTextField(seriesIndex, { seriesIndex = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Series number") }, singleLine = true) }
                suggestedSeries?.let { suggestion ->
                    item {
                        TextButton(onClick = {
                            series = suggestion.name
                            seriesIndex = suggestion.index.orEmpty()
                        }) { Text("Use title suggestion: ${suggestion.name}${suggestion.index?.let { " #$it" }.orEmpty()}") }
                    }
                }
                item { OutlinedTextField(genre, { genre = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Genre") }, placeholder = { Text("Fantasy, science fiction, LitRPG…") }, singleLine = true) }
                item { OutlinedTextField(tags, { tags = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tags") }, placeholder = { Text("progression, cozy, finished") }, supportingText = { Text("Separate tags with commas") }) }
                item { OutlinedTextField(publisher, { publisher = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Publisher") }, singleLine = true) }
                item { OutlinedTextField(published, { published = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Publication date") }, singleLine = true) }
                item { OutlinedTextField(language, { language = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Language") }, singleLine = true) }
                item { OutlinedTextField(identifier, { identifier = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Identifier") }, singleLine = true) }
                item { OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 3) }
                saveError?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                val cleanedSeries = SeriesMetadataResolver.canonicalSeriesName(series, authors)
                val cleanedIndex = seriesIndex.trim().ifBlank { SeriesMetadataResolver.infer(series)?.index.orEmpty() }.ifBlank { null }
                if (cleanedIndex != null && cleanedSeries == null) {
                    saveError = "Add a series name before its number"
                    return@TextButton
                }
                if (cleanedIndex != null && !cleanedIndex.matches(Regex("\\d{1,3}(?:\\.\\d{1,2})?"))) {
                    saveError = "Use a number such as 1 or 1.5 for series order"
                    return@TextButton
                }
                scope.launch {
                    runCatching {
                        dao.updateBookDetails(book.id, title.trim(), authors.trim(), publisher.trim().ifBlank { null }, published.trim().ifBlank { null }, language.trim().ifBlank { null }, description.trim().ifBlank { null }, identifier.trim().ifBlank { null }, cleanedSeries, cleanedIndex, genre.trim().ifBlank { null }, tags.trim().ifBlank { null })
                    }.onSuccess { onDismiss() }.onFailure { saveError = it.message ?: "Could not save book details" }
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun OptionsScreen(
    appThemeMode: AppThemeMode,
    appPalette: AppPalette,
    useDynamicColors: Boolean,
    uiFontScale: Float,
    reduceMotion: Boolean,
    showProgress: Boolean,
    coverScale: Float,
    state: LibraryUiState,
    autoUpdateCheck: Boolean,
    onAutoUpdateCheckChange: (Boolean) -> Unit,
    updateCheckBusy: Boolean,
    updateCheckMessage: String,
    updateAvailable: Boolean,
    latestRelease: GrimoireRelease?,
    onCheckForUpdates: () -> Unit,
    onOpenRelease: (String) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onPaletteChange: (AppPalette) -> Unit,
    onDynamicColorsChange: (Boolean) -> Unit,
    onUiFontScaleChange: (Float) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onShowProgressChange: (Boolean) -> Unit,
    onCoverScaleChange: (Float) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onImportFiles: () -> Unit,
    onImportFolder: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onExportMetadataList: () -> Unit,
    onPreviewMetadataRepairs: () -> Unit,
    onApplyMetadataRepairs: () -> Unit,
    onDismissMetadataRepairPreview: () -> Unit
) {
    // Starting the Android speech service while the destination animates can
    // stall the first Options frame on devices with slow TTS engines.
    val optionsEnterDuration = motionDurationMillis(220)
    var speechOptionsReady by remember { mutableStateOf(false) }
    LaunchedEffect(optionsEnterDuration) {
        delay(optionsEnterDuration.toLong())
        speechOptionsReady = true
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("Look & feel", modifier = Modifier.padding(start = 4.dp, top = 8.dp), style = MaterialTheme.typography.headlineSmall)
        Text("Theme, color, type and reading comfort", modifier = Modifier.padding(start = 4.dp, bottom = 10.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        SettingsSectionLabel("Theme")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { option ->
                    ThemePreviewTile(option, appPalette, selected = option == appThemeMode) { onThemeModeChange(option) }
                }
            }
        }

        SettingsSectionLabel("Accent")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                AppPalette.entries.forEach { option ->
                    PalettePreviewTile(option, appThemeMode.dark ?: isSystemInDarkTheme(), option == appPalette) { onPaletteChange(option) }
                }
            }
        }

        SettingsSectionLabel("Color & type")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Interface text size", style = MaterialTheme.typography.bodyLarge)
                        Text("${(uiFontScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onUiFontScaleChange(1f) }) { Text("Reset") }
                }
                Slider(value = uiFontScale, onValueChange = onUiFontScaleChange, valueRange = 0.9f..1.2f, steps = 2)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Compact", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Default", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Large", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SettingsSectionLabel("Motion")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            OptionSwitch("Reduce motion", reduceMotion, onReduceMotionChange, description = "Shorten app transitions and animations")
        }

        SettingsSectionLabel("Shelf")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            OptionSwitch("Show reading progress on covers", showProgress, onShowProgressChange, description = "Display a small progress line on book covers")
            Divider(modifier = Modifier.padding(horizontal = 16.dp))
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Book cover size", style = MaterialTheme.typography.bodyLarge)
                Slider(value = coverScale, onValueChange = onCoverScaleChange, valueRange = 0.85f..1.3f, steps = 2)
                Text("Adjust how many covers fit across the shelf.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SettingsSectionLabel("Reading")
        if (speechOptionsReady) ReaderSpeechOptions()
        else Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Text("Loading read aloud settings…", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().padding(top = 5.dp)) {
            OptionSwitch("Keep screen awake while reading", keepScreenOn, onKeepScreenOnChange, description = "Prevent the display from sleeping in a book")
        }

        SettingsSectionLabel("Library")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onImportFiles, enabled = !state.isImporting) { Text("Add EPUBs") }
                TextButton(onClick = onImportFolder, enabled = !state.isImporting) { Text("Scan folder") }
            }
            Divider(modifier = Modifier.padding(horizontal = 16.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Metadata and series", style = MaterialTheme.typography.bodyLarge)
                    Text("Review matches, genres and universe suggestions from EPUB data.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onPreviewMetadataRepairs, enabled = !state.isImporting) { Text(if (state.isImporting) "Working…" else "Review") }
            }
            state.importProgress?.let { progress ->
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    if (progress.total != null && progress.total > 0) {
                        LinearProgressIndicator(progress = { progress.completed.toFloat() / progress.total }, modifier = Modifier.fillMaxWidth())
                        Text("Checking ${progress.completed} of ${progress.total} books", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else Text(progress.stage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    progress.currentFile?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
            state.message?.takeIf { it.startsWith("Metadata") || it.startsWith("Fixed metadata") || it.startsWith("Exported metadata") }?.let {
                Text(it, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SettingsSectionLabel("Updates")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            OptionSwitch(
                "Check for updates at startup",
                autoUpdateCheck,
                onAutoUpdateCheckChange,
                description = "Check GitHub Releases when Grimoire opens"
            )
            Divider(modifier = Modifier.padding(horizontal = 16.dp))
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(updateCheckMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCheckForUpdates, enabled = !updateCheckBusy) {
                        Text(if (updateCheckBusy) "Checking…" else "Check now")
                    }
                    if (updateAvailable) {
                        TextButton(onClick = { latestRelease?.let { onOpenRelease(it.pageUrl) } }) { Text("View update") }
                    }
                }
            }
        }

        SettingsSectionLabel("Your data")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = onBackup) { Text("Back up library") }
                    TextButton(onClick = onRestore) { Text("Restore backup") }
                }
                Text("Backups include metadata, reading positions, appearance, collections, characters, bookmarks and notes. EPUB files stay where you stored them.", modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Divider(modifier = Modifier.padding(vertical = 5.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp, bottom = 8.dp)) {
                        Text("Export book metadata", style = MaterialTheme.typography.bodyLarge)
                        Text("Save classifications and book details as CSV. File paths and reading activity are excluded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onExportMetadataList, enabled = !state.isImporting) { Text("Export CSV") }
                }
            }
        }
        Text("EPUBs stay at their current location. Covers and reading data stay on this device.", modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    state.metadataRepairReport?.let { report ->
        MetadataRepairDialog(
            report = report,
            applying = state.isImporting,
            onApply = onApplyMetadataRepairs,
            onDismiss = onDismissMetadataRepairPreview
        )
    }
}

@Composable
private fun SettingsSectionLabel(label: String) {
    Text(label, modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 3.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun ThemePreviewTile(mode: AppThemeMode, palette: AppPalette, selected: Boolean, onClick: () -> Unit) {
    val isDark = mode.dark ?: isSystemInDarkTheme()
    val previewBackground = when (mode) {
        AppThemeMode.SYSTEM -> if (isDark) Color(0xFF0D0D0F) else Color(0xFFE9E6DE)
        AppThemeMode.LIGHT -> Color(0xFFE9E6DE)
        AppThemeMode.DUSK -> Color(0xFF0D0D0F)
        AppThemeMode.DARK -> Color(0xFF0D0D0F)
        AppThemeMode.OLED -> Color.Black
    }
    val primary = if (isDark) palette.darkPrimary else palette.lightPrimary
    val secondary = if (isDark) palette.darkSecondary else palette.lightSecondary
    Column(modifier = Modifier.width(82.dp).clip(RoundedCornerShape(5.dp)).clickable(onClick = onClick).padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(5.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent)
                .padding(4.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(5.dp)).background(previewBackground).padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.fillMaxWidth(0.76f).height(6.dp).clip(RoundedCornerShape(2.dp)).background(if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(primary))
                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(secondary))
                }
                Box(Modifier.fillMaxWidth(0.68f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.2f)))
                Box(Modifier.fillMaxWidth(0.48f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(if (isDark) Color.White.copy(alpha = 0.17f) else Color.Black.copy(alpha = 0.12f)))
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth(0.8f).height(2.dp).clip(RoundedCornerShape(1.dp)).background(primary))
                }
            }
        }
        Text(mode.title, modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        if (selected) Text("Selected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PalettePreviewTile(palette: AppPalette, dark: Boolean, selected: Boolean, onClick: () -> Unit) {
    val accent = if (dark) palette.darkPrimary else palette.lightPrimary
    Column(
        modifier = Modifier.width(78.dp).clip(RoundedCornerShape(4.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(2.dp))
                .background(if (dark) Color(0xFF111113) else Color(0xFFE9E6DE)).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.fillMaxWidth(0.58f).height(4.dp).background(accent))
        }
        Text(
            palette.title,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetadataRepairDialog(
    report: com.grimoire.app.data.MetadataRepairReport,
    applying: Boolean,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!applying) onDismiss() },
        title = { Text("Review metadata fixes") },
        text = {
            Column {
                Text(
                    if (report.items.isEmpty()) "No safe fixes were found in the EPUB metadata. You can still look up an individual book online from its long-press menu."
                    else "Found ${report.items.size} books with details that can be safely filled from their EPUBs.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (report.items.isNotEmpty()) {
                    Text("Existing details will be kept. Title replacements are shown below before applying. This scan stays on this device.", modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp).padding(top = 8.dp)) {
                        items(report.items.take(40), key = { it.bookId }) { item ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                item.changes.forEach { change ->
                                    Text(
                                        if (change.before.isNullOrBlank()) "${change.field}: ${change.after}"
                                        else "${change.field}: ${change.before} → ${change.after}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (change.field == "Series" || change.field == "Author") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Divider(modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                        if (report.items.size > 40) item {
                            Text("And ${report.items.size - 40} more books…", modifier = Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text("${report.checked} checked · ${report.unchanged} needed no safe changes${if (report.failed > 0) " · ${report.failed} unavailable or unreadable" else ""}", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (report.questionable > 0) Text("${report.questionable} books had placeholder or unclear author/series data. Those values were skipped for manual review.", modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                if (report.noSeriesData > 0) Text("No reliable series name was found inside ${report.noSeriesData} EPUBs. Series without a clear number or series marker stay unchanged to avoid grouping unrelated books.", modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (report.noGenreData > 0) Text("${report.noGenreData} books have no recognizable genre in their EPUB subjects, tags or titles. Set those in Edit book details or Organize series.", modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            if (report.items.isNotEmpty()) TextButton(enabled = !applying, onClick = onApply) { Text(if (applying) "Applying…" else "Apply ${report.items.size} fixes") }
            else TextButton(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            if (report.items.isNotEmpty()) TextButton(enabled = !applying, onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun OptionSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { onCheckedChange(!checked) }.padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            description?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun GrimoireSigil(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.07f)
        val leftPage = Path().apply {
            moveTo(size.width * 0.13f, size.height * 0.25f)
            quadraticTo(size.width * 0.34f, size.height * 0.16f, size.width * 0.48f, size.height * 0.32f)
            lineTo(size.width * 0.48f, size.height * 0.78f)
            quadraticTo(size.width * 0.31f, size.height * 0.63f, size.width * 0.13f, size.height * 0.72f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(size.width * 0.52f, size.height * 0.32f)
            quadraticTo(size.width * 0.68f, size.height * 0.16f, size.width * 0.87f, size.height * 0.25f)
            lineTo(size.width * 0.87f, size.height * 0.72f)
            quadraticTo(size.width * 0.68f, size.height * 0.63f, size.width * 0.52f, size.height * 0.78f)
            close()
        }
        drawPath(leftPage, tint, style = stroke)
        drawPath(rightPage, tint, style = stroke)
        drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.3f), androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.82f), strokeWidth = stroke.width)
        val cx = size.width * 0.5f
        val cy = size.height * 0.19f
        val radius = size.minDimension * 0.11f
        val star = Path().apply {
            moveTo(cx, cy - radius)
            lineTo(cx + radius * 0.26f, cy - radius * 0.26f)
            lineTo(cx + radius, cy)
            lineTo(cx + radius * 0.26f, cy + radius * 0.26f)
            lineTo(cx, cy + radius)
            lineTo(cx - radius * 0.26f, cy + radius * 0.26f)
            lineTo(cx - radius, cy)
            lineTo(cx - radius * 0.26f, cy - radius * 0.26f)
            close()
        }
        drawPath(star, tint)
    }
}

@Composable
private fun DrawerHeader() {
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().height(88.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GrimoireSigil(modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("GRIMOIRE", style = MaterialTheme.typography.titleMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif), color = MaterialTheme.colorScheme.onSurface, letterSpacing = 1.8.sp)
                Text("PERSONAL ARCHIVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.8.sp)
            }
        }
        Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
    }
}

@Composable
private fun DrawerItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
    val foreground = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp).clip(RoundedCornerShape(5.dp)).background(background).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = foreground)
        Text(label, modifier = Modifier.padding(start = 14.dp), style = MaterialTheme.typography.bodyMedium, color = foreground)
    }
}

@Composable
private fun EmptyShelf(onImportFiles: () -> Unit, onImportFolder: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GrimoireSigil(modifier = Modifier.size(58.dp), tint = MaterialTheme.colorScheme.primary)
        Text("Your shelf is waiting", modifier = Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleLarge)
        Text("Add EPUBs or scan a folder. Books stay where they are.", modifier = Modifier.padding(top = 7.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onImportFiles, modifier = Modifier.padding(top = 18.dp)) { Text("Add EPUBs") }
        TextButton(onClick = onImportFolder) { Text("Scan a folder") }
    }
}

@Composable
private fun ImportStatus(message: String, progress: com.grimoire.app.data.ImportProgress?) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator()
        Text(message, modifier = Modifier.padding(top = 14.dp), style = MaterialTheme.typography.bodyMedium)
        progress?.let { current ->
            if (current.total != null && current.total > 0) {
                LinearProgressIndicator(progress = { current.completed.toFloat() / current.total }, modifier = Modifier.fillMaxWidth(0.72f).padding(top = 12.dp))
                Text("${current.completed} of ${current.total} · ${current.currentFile.orEmpty()}", modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else current.currentFile?.let { Text(it, modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun EmptySeriesState(state: LibraryUiState, onScanSeries: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("No series found yet", style = MaterialTheme.typography.titleMedium)
        Text("Scan your ${state.books.size} books to read series information from EPUB metadata and numbered book titles.", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        OutlinedButton(onClick = onScanSeries, enabled = !state.isImporting, modifier = Modifier.padding(top = 16.dp)) { Text("Scan library for series") }
        state.message?.let { Text(it, modifier = Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun EmptyFilterState(filter: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No books in $filter", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InfoScreen(title: String, description: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(description, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onClick = onAction, modifier = Modifier.padding(top = 10.dp)) { Text(action) }
    }
}

private fun BookEntity.progression(): Float? = locatorJson?.let { json ->
    runCatching {
        JSONObject(json).optJSONObject("locations")?.optDouble("totalProgression")
            ?.takeIf { it.isFinite() }?.toFloat()?.coerceIn(0f, 1f)
    }.getOrNull()
}
