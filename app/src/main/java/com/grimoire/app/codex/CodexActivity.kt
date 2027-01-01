package com.grimoire.app.codex

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grimoire.app.core.theme.GrimoireTheme
import com.grimoire.app.core.theme.AppThemeMode
import com.grimoire.app.core.theme.AppPalette
import com.grimoire.app.data.CharacterEntity
import com.grimoire.app.data.BookEntity
import com.grimoire.app.data.GrimoireDatabase
import com.grimoire.app.data.SeriesMetadataResolver
import com.grimoire.app.data.SeriesMetadata
import com.grimoire.app.data.CharacterScopeResolver
import com.grimoire.app.data.getFloatCompatible
import kotlinx.coroutines.launch
import java.util.Locale

class CodexActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bookId = intent.getStringExtra(EXTRA_BOOK_ID) ?: run { finish(); return }
        val database = GrimoireDatabase.get(this)
        val repository = CharacterPackRepository(database.characterDao())
        val uiPreferences = getSharedPreferences("library-ui", MODE_PRIVATE)
        setContent {
            val appThemeMode = uiPreferences.getString("theme_mode", null)?.let(AppThemeMode::fromId)
                ?: if (uiPreferences.getBoolean("dark_theme", true)) AppThemeMode.DUSK else AppThemeMode.LIGHT
            val palette = AppPalette.fromId(uiPreferences.getString("theme_palette", null))
            val dynamic = uiPreferences.getBoolean("dynamic_colors", false)
            val fontScale = uiPreferences.getFloatCompatible("ui_font_scale", 1f)
            GrimoireTheme(mode = appThemeMode, palette = palette, useDynamicColors = dynamic, uiFontScale = fontScale) {
                CharacterCodexScreen(
                    bookId = bookId,
                    bookDao = database.bookDao(),
                    characterDao = database.characterDao(),
                    repository = repository,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_BOOK_ID = "com.grimoire.app.codex.BOOK_ID"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CharacterCodexScreen(
    bookId: String,
    bookDao: com.grimoire.app.data.BookDao,
    characterDao: com.grimoire.app.data.CharacterDao,
    repository: CharacterPackRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val packAssignmentPreferences = remember(context) {
        context.getSharedPreferences("codex-series-pack-assignments", Context.MODE_PRIVATE)
    }
    var currentBook by remember { mutableStateOf<BookEntity?>(null) }
    val bookCharacters by characterDao.observeForBook(bookId).collectAsStateWithLifecycle(initialValue = emptyList())
    val seriesCharacters by characterDao.observeForSeries(CharacterScopeResolver.key(currentBook?.series, currentBook?.authors, currentBook?.universe).orEmpty()).collectAsStateWithLifecycle(initialValue = emptyList())
    val characters = (bookCharacters + seriesCharacters).distinctBy(CharacterEntity::id).sortedBy { it.name.lowercase(Locale.ROOT) }
    var bookTitle by remember { mutableStateOf("Character Codex") }
    var editTarget by remember { mutableStateOf<CharacterEntity?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var downloadVisible by remember { mutableStateOf(false) }
    var catalogVisible by remember { mutableStateOf(false) }
    var pendingPack by remember { mutableStateOf<CharacterPack?>(null) }
    var pendingLibrary by remember { mutableStateOf<CharacterPackLibrary?>(null) }
    var libraryBooks by remember { mutableStateOf<List<BookEntity>>(emptyList()) }
    var libraryAssignments by remember { mutableStateOf<Map<String, PackSeriesAssignment>>(emptyMap()) }
    var expandedAssignment by remember { mutableStateOf<String?>(null) }
    var address by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var editorError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bookId) { currentBook = bookDao.findById(bookId); bookTitle = currentBook?.title ?: "Character Codex" }
    val packPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = null
            runCatching { repository.readAnyFromUri(context.contentResolver, uri) }
                .onSuccess { file ->
                    when (file) {
                        is CharacterPackFile.Single -> pendingPack = file.pack
                        is CharacterPackFile.Library -> openLibraryAssignment(file.library, bookDao.allForBackup(), bookId, packAssignmentPreferences) { library, books, assignments ->
                            pendingLibrary = library
                            libraryBooks = books
                            libraryAssignments = assignments
                        }
                    }
                }
                .onFailure { status = it.message ?: "Could not import this pack." }
            busy = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Column {
                    Text("Character Codex", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(bookTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to book") } },
                actions = {
                    TextButton(onClick = { catalogVisible = true }, enabled = !busy) { Text("Packs") }
                    IconButton(onClick = { packPicker.launch(arrayOf("*/*")) }, enabled = !busy) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = "Import character pack")
                    }
                    IconButton(onClick = { address = ""; downloadVisible = true }, enabled = !busy) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = "Download character pack")
                    }
                }
            )
        },
        floatingActionButton = {
            androidx.compose.material3.FloatingActionButton(onClick = { editTarget = null; editorError = null; editorVisible = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add character")
            }
        }
    ) { insets ->
        Column(modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 16.dp)) {
            Text(
                "Character notes and packs stay on this device. Imported packs can be updated without replacing your edits.",
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            status?.let {
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(it, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (characters.isEmpty()) {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("No characters added yet", modifier = Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
                    Text("Add a character yourself, import a pack, or download one from a direct HTTPS link.", modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { catalogVisible = true }) { Text("Starter packs") }
                        TextButton(onClick = { packPicker.launch(arrayOf("*/*")) }) { Text("Import pack") }
                        TextButton(onClick = { downloadVisible = true }) { Text("Download pack") }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(characters, key = CharacterEntity::id) { character ->
                        CharacterCard(character = character, onEdit = { editTarget = character; editorError = null; editorVisible = true })
                    }
                }
            }
        }
    }

    if (editorVisible) CharacterEditorDialog(
        initial = editTarget,
        onDismiss = { editorVisible = false },
        onSave = { draft ->
            scope.launch {
                runCatching { repository.saveManual(bookId, draft, CharacterScopeResolver.key(currentBook?.series, currentBook?.authors, currentBook?.universe)) }
                    .onSuccess { status = if (editTarget == null) "Character added." else "Character updated."; editorVisible = false }
                    .onFailure { editorError = it.message ?: "Could not save character." }
            }
        },
        error = editorError,
        onDelete = editTarget?.let { target -> { scope.launch { repository.delete(bookId, target.id); editorVisible = false; status = "Character removed." } } }
    )

    if (catalogVisible) AlertDialog(
        onDismissRequest = { catalogVisible = false },
        title = { Text("Character packs") },
        text = {
            Column {
                Text("Import an optional cast pack and match it to your library. Universe packs become available across every series assigned to that universe.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                val library = repository.readBundledLibrary(context, "codex/packs/grimoire-litrpg-library.json")
                                openLibraryAssignment(library, bookDao.allForBackup(), bookId, packAssignmentPreferences) { nextLibrary, books, assignments ->
                                    pendingLibrary = nextLibrary
                                    libraryBooks = books
                                    libraryAssignments = assignments
                                }
                            }.onFailure { status = it.message ?: "Could not open the combined LitRPG pack." }
                            catalogVisible = false
                            busy = false
                        }
                    }
                ) { Text("Import combined LitRPG pack") }
                Text("Match series to shelf books before adding their cast. Existing edits are kept.", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                val library = repository.readBundledLibrary(context, "codex/packs/grimoire-fantasy-universes.json")
                                openLibraryAssignment(library, bookDao.allForBackup(), bookId, packAssignmentPreferences) { nextLibrary, books, assignments ->
                                    pendingLibrary = nextLibrary
                                    libraryBooks = books
                                    libraryAssignments = assignments
                                }
                            }.onFailure { status = it.message ?: "Could not open the universe cast packs." }
                            catalogVisible = false
                            busy = false
                        }
                    }
                ) { Text("Import Dragonlance and Forgotten Realms") }
                LazyColumn(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(340.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(builtInLitRpgPacks) { pack ->
                        TextButton(enabled = !busy, onClick = {
                            busy = true
                            scope.launch {
                                runCatching { repository.readBundled(context, pack.assetPath) }
                                    .onSuccess { pendingPack = it; catalogVisible = false }
                                    .onFailure { status = it.message ?: "Could not open this starter pack." }
                                busy = false
                            }
                        }) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                Text(pack.title, style = MaterialTheme.typography.titleSmall)
                                Text(pack.author, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { catalogVisible = false }) { Text("Close") } }
    )

    val librarySeriesTargets = remember(libraryBooks) { buildPackSeriesTargets(libraryBooks) }
    pendingLibrary?.let { library ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingLibrary = null },
            title = { Text("Match cast packs to your library") },
            text = {
                Column {
                    Text("Choose a matching series for each pack. Characters are shared across every matched volume, and books without series metadata are classified into the selected series. Universe packs apply across all series in that universe.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyColumn(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(440.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(library.packs, key = CharacterPack::packId) { pack ->
                            val selectedTarget = libraryAssignments[pack.packId]
                            var assignmentQuery by remember(pack.packId) { mutableStateOf(pack.title) }
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(pack.title, style = MaterialTheme.typography.titleSmall)
                                Text("${pack.characters.size} characters · ${pack.authors}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { expandedAssignment = pack.packId }) {
                                    Text(selectedTarget?.let { "${it.seriesName} · ${it.members.size} books" } ?: "Choose matching series", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (expandedAssignment == pack.packId) {
                                    AlertDialog(
                                        onDismissRequest = { expandedAssignment = null },
                                        title = { Text("Find the ${pack.title} series", maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                        text = {
                                            Column {
                                                OutlinedTextField(
                                                    value = assignmentQuery,
                                                    onValueChange = { assignmentQuery = it },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    label = { Text("Search series, author, or universe") },
                                                    singleLine = true
                                                )
                                                val query = normalizePackMatch(assignmentQuery)
                                                val targets = if (pack.universe == null) librarySeriesTargets else librarySeriesTargets.filter { it.universe.equals(pack.universe, ignoreCase = true) }
                                                val matches = targets.filter { target ->
                                                    query.isBlank() || listOf(target.seriesName, target.authors, target.universe.orEmpty()).any { normalizePackMatch(it).contains(query) }
                                                }.sortedBy { it.seriesName.lowercase(Locale.ROOT) }
                                                LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                                                    items(matches, key = PackSeriesTarget::key) { target ->
                                                        TextButton(modifier = Modifier.fillMaxWidth(), onClick = {
                                                            val assignment = PackSeriesAssignment(
                                                                anchorBookId = target.anchorBookId,
                                                                seriesName = target.seriesName,
                                                                seriesKey = CharacterScopeResolver.key(target.seriesName, target.authors, pack.universe ?: target.universe),
                                                                members = target.members
                                                            )
                                                            libraryAssignments = libraryAssignments + (pack.packId to assignment)
                                                            packAssignmentPreferences.edit()
                                                                .putString(packAssignmentPreferenceKey(library, pack.packId), target.key)
                                                                .apply()
                                                            expandedAssignment = null
                                                        }) {
                                                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                                                Text(target.seriesName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                Text("${target.members.size} books · ${target.authors}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        confirmButton = { TextButton(onClick = {
                                            libraryAssignments = libraryAssignments - pack.packId
                                            packAssignmentPreferences.edit()
                                                .putString(packAssignmentPreferenceKey(library, pack.packId), SKIPPED_PACK_SERIES)
                                                .apply()
                                            expandedAssignment = null
                                        }) { Text("Skip series") } },
                                        dismissButton = { TextButton(onClick = { expandedAssignment = null }) { Text("Cancel") } }
                                    )
                                }
                            }
                            Divider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy && libraryAssignments.isNotEmpty(), onClick = {
                    busy = true
                    scope.launch {
                        runCatching { repository.importLibrary(library, libraryAssignments, bookDao) }
                            .onSuccess {
                                status = "Imported ${it.added} characters from ${it.books} selected packs. Kept ${it.preservedEdits} edits and skipped ${it.duplicates} duplicates."
                                pendingLibrary = null
                            }
                            .onFailure { status = it.message ?: "Could not apply the LitRPG library." }
                        busy = false
                    }
                }) { Text(if (busy) "Adding…" else "Apply ${libraryAssignments.size} selected") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { pendingLibrary = null }) { Text("Cancel") } }
        )
    }

    if (downloadVisible) AlertDialog(
        onDismissRequest = { if (!busy) downloadVisible = false },
        title = { Text("Download character pack") },
        text = {
            Column {
                Text("Paste a direct HTTPS link to a Grimoire character-pack JSON file. The pack is downloaded only when you tap Download and is saved to this book’s local Codex.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(value = address, onValueChange = { address = it }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), label = { Text("Pack link") }, singleLine = true)
                if (busy) Text("Downloading and importing…", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && address.isNotBlank(), onClick = {
                busy = true
                status = null
                scope.launch {
                    runCatching { repository.downloadPack(address) }
                        .onSuccess { pendingPack = it; downloadVisible = false }
                        .onFailure { status = it.message ?: "Could not download this pack." }
                    busy = false
                }
            }) { Text(if (busy) "Working…" else "Download") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = { downloadVisible = false }) { Text("Cancel") } }
    )

    pendingPack?.let { pack ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingPack = null },
            title = { Text("Add character pack?") },
            text = {
                Column {
                    Text("Pack for ${pack.title}${pack.authors.takeIf(String::isNotBlank)?.let { " by $it" } ?: ""}", style = MaterialTheme.typography.titleSmall)
                    Text("This will add ${pack.characters.size} characters to $bookTitle.", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
                    if (!pack.title.equals(bookTitle, ignoreCase = true)) {
                        Text("The pack title differs from the open book. Check that this is the right match before continuing.", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        runCatching { repository.importPack(bookId, pack, CharacterScopeResolver.key(currentBook?.series, currentBook?.authors, pack.universe ?: currentBook?.universe)) }
                            .onSuccess { status = importMessage(pack.title, it); pendingPack = null }
                            .onFailure { status = it.message ?: "Could not add this pack." }
                        busy = false
                    }
                }) { Text(if (busy) "Adding…" else "Add to this book") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { pendingPack = null }) { Text("Cancel") } }
        )
    }
}

private data class BuiltInLitRpgPack(val title: String, val author: String, val assetPath: String)

private data class PackSeriesTarget(
    val key: String,
    val seriesName: String,
    val authors: String,
    val universe: String?,
    val anchorBookId: String,
    val members: List<PackSeriesMember>
)

private fun buildPackSeriesTargets(books: List<BookEntity>, universeFilter: String? = null): List<PackSeriesTarget> {
    val detectedBooks = books.mapNotNull { book ->
        val detected = book.series?.takeIf(String::isNotBlank)?.let { value ->
            val canonical = SeriesMetadataResolver.canonicalSeriesName(value, book.authors) ?: value.trim()
            SeriesMetadata(canonical, book.seriesIndex ?: SeriesMetadataResolver.infer(value, authors = book.authors)?.index)
        } ?: SeriesMetadataResolver.infer(book.title, book.sourceDisplayName, book.authors)
        detected?.let { Triple(book, it, SeriesMetadataResolver.seriesKey(it.name, book.authors) ?: SeriesMetadataResolver.normalizeIdentity(it.name)) }
    }
    return detectedBooks.groupBy { it.third }.mapNotNull { (key, entries) ->
        val members = entries.map { (book, series, _) -> PackSeriesMember(book.id, book.seriesIndex ?: series.index) }
            .distinctBy(PackSeriesMember::bookId)
        val first = entries.firstOrNull() ?: return@mapNotNull null
        val universe = entries.firstNotNullOfOrNull { it.first.universe?.takeIf(String::isNotBlank) }
        if (universeFilter != null && !universe.equals(universeFilter, ignoreCase = true)) return@mapNotNull null
        val name = first.second.name
        PackSeriesTarget(
            key = key,
            seriesName = name,
            authors = entries.firstNotNullOfOrNull { it.first.authors.takeIf(String::isNotBlank) }.orEmpty(),
            universe = universe,
            anchorBookId = members.firstOrNull()?.bookId ?: return@mapNotNull null,
            members = members
        )
    }.sortedBy { it.seriesName.lowercase(Locale.ROOT) }
}

private fun buildPackSeriesAssignment(target: PackSeriesTarget, universe: String? = null) = PackSeriesAssignment(
    anchorBookId = target.anchorBookId,
    seriesName = target.seriesName,
    seriesKey = CharacterScopeResolver.key(target.seriesName, target.authors, universe ?: target.universe),
    members = target.members
)

private const val SKIPPED_PACK_SERIES = "__skipped__"

private fun packAssignmentPreferenceKey(library: CharacterPackLibrary, packId: String) = "${library.packId}:$packId"

private fun openLibraryAssignment(
    library: CharacterPackLibrary,
    books: List<BookEntity>,
    currentBookId: String,
    preferences: android.content.SharedPreferences,
    onReady: (CharacterPackLibrary, List<BookEntity>, Map<String, PackSeriesAssignment>) -> Unit
) {
    val targets = buildPackSeriesTargets(books)
    val assignments = library.packs.mapNotNull { pack ->
        val preferenceKey = packAssignmentPreferenceKey(library, pack.packId)
        val rememberedKey = preferences.getString(preferenceKey, null)
        if (rememberedKey == SKIPPED_PACK_SERIES) return@mapNotNull null
        val expectedSeries = SeriesMetadataResolver.infer(pack.title)?.name ?: pack.title
        val normalizedExpected = normalizePackMatch(expectedSeries)
        val matches = targets.filter { target ->
            val targetName = normalizePackMatch(target.seriesName)
            if (pack.universe != null) target.universe.equals(pack.universe, ignoreCase = true)
            else targetName == normalizedExpected || (normalizedExpected.length >= 6 && targetName.contains(normalizedExpected))
        }
        val selected = targets.firstOrNull { it.key == rememberedKey }
            ?: if (pack.universe != null) matches.firstOrNull()
            else matches.firstOrNull { target -> target.members.any { it.bookId == currentBookId } } ?: matches.singleOrNull()
        selected?.let {
            preferences.edit().putString(preferenceKey, it.key).apply()
            pack.packId to buildPackSeriesAssignment(it, pack.universe)
        }
    }.toMap()
    onReady(library, books.sortedBy { it.title.lowercase(Locale.ROOT) }, assignments)
}

private fun normalizePackMatch(value: String): String = value.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)

private val builtInLitRpgPacks = listOf(
    BuiltInLitRpgPack("Sylver Seeker", "Kennit Kenway · Book 1", "codex/packs/sylver-seeker-book-1.json"),
    BuiltInLitRpgPack("Dungeon Crawler Carl", "Matt Dinniman · Book 1", "codex/packs/dungeon-crawler-carl-book-1.json"),
    BuiltInLitRpgPack("He Who Fights with Monsters", "Shirtaloon · Book 1", "codex/packs/he-who-fights-with-monsters-book-1.json"),
    BuiltInLitRpgPack("Hell Difficulty Tutorial", "Cerim · Book 1", "codex/packs/hell-difficulty-tutorial-book-1.json"),
    BuiltInLitRpgPack("The Way of the Shaman", "Vasily Mahanenko · Survival Quest", "codex/packs/way-of-the-shaman-book-1.json"),
    BuiltInLitRpgPack("Necrotic Apocalypse", "David Petrie · Ravenous", "codex/packs/necrotic-apocalypse-book-1.json"),
    BuiltInLitRpgPack("Book of the Dead", "RinoZ · Awakening", "codex/packs/book-of-the-dead-book-1.json"),
    BuiltInLitRpgPack("Defiance of the Fall", "J.F. Brink · Book 1", "codex/packs/defiance-of-the-fall-book-1.json"),
    BuiltInLitRpgPack("The Wandering Inn", "pirateaba · Book 1, Part 1", "codex/packs/the-wandering-inn-book-1.json"),
    BuiltInLitRpgPack("The Primal Hunter", "Zogarth · Book 1", "codex/packs/the-primal-hunter-book-1.json")
)

@Composable
private fun CharacterCard(character: CharacterEntity, onEdit: () -> Unit) {
    var spoilerRevealed by remember(character.id, character.updatedAt) { mutableStateOf(false) }
    Card(shape = RoundedCornerShape(5.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.64f))) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(character.name, style = MaterialTheme.typography.titleLarge)
                    if (character.role.isNotBlank()) Text(character.role, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit ${character.name}") }
            }
            if (character.aliases.isNotBlank()) Text("Also known as ${character.aliases}", modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val mayReveal = character.spoilerWarning.isNullOrBlank() || spoilerRevealed
            if (mayReveal) {
                if (character.description.isNotBlank()) Text(character.description, modifier = Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyMedium)
                if (character.details.isNotBlank()) Text(character.details, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                character.spoilerWarning?.takeIf(String::isNotBlank)?.let {
                    Text("Spoiler details", modifier = Modifier.padding(top = 10.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                    Text(it, modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text("Spoiler warning", modifier = Modifier.padding(top = 10.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                Text("Spoiler-protected details are hidden until you choose to reveal them.", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { spoilerRevealed = true }) { Text("Reveal character details") }
            }
        }
    }
}

@Composable
private fun CharacterEditorDialog(
    initial: CharacterEntity?,
    onDismiss: () -> Unit,
    onSave: (CharacterDraft) -> Unit,
    error: String?,
    onDelete: (() -> Unit)?
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var aliases by remember(initial?.id) { mutableStateOf(initial?.aliases.orEmpty()) }
    var role by remember(initial?.id) { mutableStateOf(initial?.role.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var details by remember(initial?.id) { mutableStateOf(initial?.details.orEmpty()) }
    var spoiler by remember(initial?.id) { mutableStateOf(initial?.spoilerWarning.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add character" else "Edit character") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                item { OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true) }
                item { OutlinedTextField(role, { role = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Role or group") }, singleLine = true) }
                item { OutlinedTextField(aliases, { aliases = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Aliases") }, supportingText = { Text("Separate names with commas") }) }
                item { OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 3) }
                item { OutlinedTextField(details, { details = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Abilities and notes") }, minLines = 2) }
                item { OutlinedTextField(spoiler, { spoiler = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Spoiler warning (optional)") }, minLines = 2) }
                error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(CharacterDraft(initial?.id, name, aliases, role, description, details, spoiler)) }) { Text("Save") } },
        dismissButton = { Row(verticalAlignment = Alignment.CenterVertically) {
            if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete") }
            TextButton(onClick = onDismiss) { Text("Cancel") }
        } }
    )
}

private fun importMessage(bookTitle: String, result: PackImportResult): String =
    "${bookTitle}: added ${result.added}, updated ${result.updated}, kept your edits ${result.preservedEdits}, skipped duplicates ${result.duplicates}."
