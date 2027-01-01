package com.grimoire.app.reader

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.text.Html
import android.content.Intent
import android.speech.tts.UtteranceProgressListener
import android.net.Uri
import android.view.View
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.KeyEvent
import android.animation.ValueAnimator
import android.view.animation.DecelerateInterpolator
import java.util.Locale
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.fragment.app.FragmentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.epub.EpubPreferencesSerializer
import org.readium.r2.navigator.Decoration
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.navigator.preferences.TextAlign
import org.readium.r2.navigator.preferences.Color as ReadiumColor
import org.readium.r2.navigator.util.DirectionalNavigationAdapter
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.services.search.search
import org.readium.r2.shared.publication.services.positions
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.toAbsoluteUrl
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import com.grimoire.app.data.BookEntity
import com.grimoire.app.data.AnnotationEntity
import com.grimoire.app.data.GrimoireDatabase
import com.grimoire.app.data.EpubImportRepository
import com.grimoire.app.data.SeriesMetadataResolver
import com.grimoire.app.data.getFloatCompatible
import com.grimoire.app.codex.CodexActivity
import com.grimoire.app.core.theme.GrimoireTheme
import com.grimoire.app.core.theme.AppThemeMode
import com.grimoire.app.core.theme.AppPalette
import com.grimoire.app.core.theme.motionDurationMillis
import java.io.File

@OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)
private enum class ReaderPageTurnStyle(val id: String) {
    INSTANT("instant"), SLIDE("slide"), CURL("curl");

    companion object {
        fun fromId(id: String?): ReaderPageTurnStyle? = entries.firstOrNull { it.id == id }
    }
}

private data class PendingCurlRelease(val dx: Float, val velocityX: Float, val cancelled: Boolean)

class ReaderActivity : FragmentActivity() {
    private val bookDao by lazy { GrimoireDatabase.get(this).bookDao() }
    private val annotationDao by lazy { GrimoireDatabase.get(this).annotationDao() }
    private val locatorPersistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val locatorWrites = Channel<Pair<String, String>>(Channel.CONFLATED)
    init {
        locatorPersistenceScope.launch {
            for ((bookId, locatorJson) in locatorWrites) {
                runCatching { bookDao.saveLocator(bookId, locatorJson) }
                    .onFailure { android.util.Log.e("GrimoireReader", "Could not save reading position", it) }
            }
        }
    }
    @Volatile private var activeBookId: String? = null
    @Volatile private var activeLocatorJson: String? = null
    @Volatile private var volumeKeysTurnPagesEnabled = false
    @Volatile private var volumeKeyPageTurnHandler: ((Int) -> Boolean)? = null
    private var volumeKeySequenceConsumed = false
    private var textToSpeech: TextToSpeech? = null
    private var speechReady = false
    private var speechIsActive by mutableStateOf(false)
    @Volatile private var speechNavigator: EpubNavigatorFragment? = null
    @Volatile private var speechSegments: List<SpeechSegment> = emptyList()
    @Volatile private var speechChunkStarts: Map<String, Int> = emptyMap()
    @Volatile private var speechTextForHighlight: String = ""
    @Volatile private var speechPublication: org.readium.r2.shared.publication.Publication? = null
    @Volatile private var speechNextResourceIndex: Int? = null
    @Volatile private var speechGeneration = 0
    @Volatile private var speechNavigatedHref: String? = null
    private var selectedSpeechVoice by mutableStateOf<String?>(null)
    private var speechRate by mutableStateOf(1f)
    private var speechPitch by mutableStateOf(1f)
    private var sleepTimerRemainingMinutes by mutableStateOf<Int?>(null)
    private var sleepTimer: android.os.CountDownTimer? = null
    private var glossaryTarget by mutableStateOf<Locator?>(null)
    private var readingSessionStartedAt: Long? = null
    private var pagePositions by mutableStateOf<List<Locator>>(emptyList())
    private val relinkLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val bookId = intent.getStringExtra(EXTRA_BOOK_ID)
        if (uri != null && bookId != null) lifecycleScope.launch {
            runCatching { EpubImportRepository(this@ReaderActivity, bookDao, GrimoireDatabase.get(this@ReaderActivity).scannedFolderDao()).relink(bookId, uri) }
                .onSuccess { recreate() }
                .onFailure { error ->
                    android.widget.Toast.makeText(this@ReaderActivity, error.message ?: "Could not relink EPUB", android.widget.Toast.LENGTH_LONG).show()
                }
        }
    }

    companion object {
        const val EXTRA_BOOK_ID = "com.grimoire.app.reader.BOOK_ID"
        const val EXTRA_LOCATOR_JSON = "locator_json"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (getSharedPreferences("reader-settings", MODE_PRIVATE).getBoolean("keep_screen_on", false)) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val speechSettings = getSharedPreferences("reader-settings", MODE_PRIVATE)
        selectedSpeechVoice = speechSettings.getString("speech_voice", null)
        speechRate = speechSettings.getFloatCompatible("speech_rate", 1f).coerceIn(0.5f, 2f)
        speechPitch = speechSettings.getFloatCompatible("speech_pitch", 1f).coerceIn(0.5f, 2f)
        val speechEnginePackage = speechSettings.getString("speech_engine", null)
        textToSpeech = TextToSpeech(this, { status ->
            speechReady = status == TextToSpeech.SUCCESS
            if (speechReady) {
                val engine = textToSpeech ?: return@TextToSpeech
                engine.setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                engine.setSpeechRate(speechRate)
                engine.setPitch(speechPitch)
                configureSpeechEngine(engine)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { runOnUiThread { speechIsActive = true } }
                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        if (android.os.Build.VERSION.SDK_INT < 26 || utteranceId == null) return
                        val base = speechChunkStarts[utteranceId] ?: return
                        val text = speechTextForHighlight
                        val rangeStart = (base + start).coerceIn(0, text.length)
                        val rangeEnd = (base + end).coerceIn(rangeStart, text.length)
                        if (rangeStart >= rangeEnd) return
                        val range = text.substring(rangeStart, rangeEnd)
                        val first = range.indexOfFirst(Char::isLetterOrDigit).takeIf { it >= 0 } ?: return
                        val last = range.indexOfLast(Char::isLetterOrDigit) + 1
                        val startIndex = rangeStart + first
                        val endIndex = rangeStart + last
                        val segment = speechSegments.firstOrNull { rangeStart in it.start until it.end } ?: return
                        val locator = segment.locator
                        val segmentStart = segment.start
                        val segmentEnd = segment.end
                        val wordLocator = locator.copy(
                            locations = locator.locations.copy(otherLocations = emptyMap()),
                            text = Locator.Text(
                                before = text.substring((startIndex - 32).coerceAtLeast(segmentStart), startIndex),
                                highlight = text.substring(startIndex, endIndex),
                                after = text.substring(endIndex, (endIndex + 48).coerceAtMost(segmentEnd))
                            )
                        )
                        val wordHref = wordLocator.href.toString()
                        val shouldNavigate = speechNavigatedHref != wordHref
                        if (shouldNavigate) speechNavigatedHref = wordHref
                        runOnUiThread {
                            speechNavigator?.let { navigator -> lifecycleScope.launch {
                                navigator.applyDecorations(
                                    listOf(Decoration("reader-tts-word", wordLocator, Decoration.Style.Highlight(tint = 0x99B39DFF.toInt()))),
                                    "reader-tts"
                                )
                                if (shouldNavigate) runCatching { navigator.go(wordLocator, animated = false) }
                            } }
                        }
                    }
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId?.endsWith("-last") == true) runOnUiThread {
                            if (speechNextResourceIndex == null) clearSpeechHighlight()
                            else lifecycleScope.launch { speakNextResource() }
                        }
                    }
                    @Deprecated("Deprecated in Android")
                    override fun onError(utteranceId: String?) { runOnUiThread { speechFailure("The reading voice could not start. Check the installed TTS voice and try again.") } }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        runOnUiThread { speechFailure("The reading voice stopped (error $errorCode). Check the installed TTS voice and try again.") }
                    }
                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        if (interrupted) runOnUiThread { clearSpeechHighlight() }
                    }
                })
            }
        }, speechEnginePackage)
        val root = FrameLayout(this)
        val navigatorContainer = ReaderGestureContainer(this).apply { id = View.generateViewId() }
        root.addView(navigatorContainer, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        lifecycleScope.launch {
            runCatching {
                val bookId = intent.getStringExtra(EXTRA_BOOK_ID) ?: error("No book was selected")
                val book = bookDao.findById(bookId) ?: error("This book is no longer in your library")
                try {
                    openBook(root, navigatorContainer.id, book)
                } catch (error: Exception) {
                    if (book.sourceUri != null && !isSourceReadable(Uri.parse(book.sourceUri))) {
                        bookDao.markSourceAvailability(book.id, false)
                    }
                    throw error
                }
            }
                .onFailure { error ->
                    root.removeAllViews()
                    val message = if (intent.getStringExtra(EXTRA_BOOK_ID)?.let { bookDao.findById(it)?.sourceAvailable == false } == true) {
                        "This EPUB is no longer available at its saved location. Choose it again to reconnect the shelf entry."
                    } else "Could not open this EPUB\n${error.message}"
                    root.addView(LinearLayout(this@ReaderActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(32, 48, 32, 32)
                        addView(android.widget.TextView(this@ReaderActivity).apply { text = message; textSize = 18f })
                        addView(android.widget.Button(this@ReaderActivity).apply {
                            text = "Locate EPUB"
                            setOnClickListener { relinkLauncher.launch(arrayOf("*/*")) }
                        })
                        addView(android.widget.Button(this@ReaderActivity).apply {
                            text = "Back to shelf"
                            setOnClickListener { finish() }
                        })
                    })
                }
        }
    }

    private fun clearSpeechHighlight() {
        speechIsActive = false
        speechChunkStarts = emptyMap()
        speechSegments = emptyList()
        speechPublication = null
        speechNextResourceIndex = null
        speechNavigator?.let { navigator -> lifecycleScope.launch { navigator.applyDecorations(emptyList(), "reader-tts") } }
    }

    private fun speechFailure(message: String) {
        textToSpeech?.stop()
        clearSpeechHighlight()
        // A synchronous TextToSpeech.ERROR can arrive before speechIsActive is
        // set, so always surface failures instead of silently returning to idle.
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }

    private suspend fun speakPublication(
        publication: org.readium.r2.shared.publication.Publication,
        navigator: EpubNavigatorFragment,
        current: Locator,
        selectionOnly: Boolean
    ) {
        val selection = runCatching { navigator.currentSelection() }.getOrNull()
        val selectedQuote = selection?.locator?.text?.highlight?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        if (selectionOnly && selectedQuote.isBlank()) {
            android.widget.Toast.makeText(this, "Select a sentence or passage first", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val readingOrder = publication.readingOrder
        val currentIndex = readingOrder.indexOfFirst { it.href == current.href }
        val startIndex = currentIndex.takeIf { it >= 0 } ?: 0
        val text: String
        val targetLocator: Locator
        val nextIndex: Int?
        if (selectionOnly) {
            text = selectedQuote.take(3500)
            targetLocator = selection!!.locator
            nextIndex = null
        } else {
            val link = readingOrder.getOrNull(startIndex)
            if (link == null) {
                android.widget.Toast.makeText(this, "Could not find this chapter in the book", android.widget.Toast.LENGTH_SHORT).show()
                return
            }
            val chapter = readSpeechResource(publication, link)
            val selectedStart = selectedQuote.takeIf(String::isNotBlank)
                ?.let { quote -> chapter.indexOf(quote).takeIf { it >= 0 } }
            val progressStart = current.locations.progression
                ?.takeIf { it.isFinite() && it in 0.0..1.0 }
                ?.let { (chapter.length * it).toInt() }
            val start = (selectedStart ?: progressStart ?: 0).coerceIn(0, chapter.length)
            text = chapter.drop(start).trimStart()
            targetLocator = current
            nextIndex = if (startIndex + 1 < readingOrder.size) startIndex + 1 else null
        }
        if (text.isBlank()) {
            android.widget.Toast.makeText(this, "There is no readable text after this position", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        speechPublication = publication
        queueSpeechText(text, targetLocator, nextIndex)
    }

    private suspend fun readSpeechResource(
        publication: org.readium.r2.shared.publication.Publication,
        link: org.readium.r2.shared.publication.Link
    ): String {
        val resource = publication.get(link) ?: return ""
        val html = resource.read().getOrElse { error("Could not read this chapter: $it") }
        return Html.fromHtml(String(html, Charsets.UTF_8), Html.FROM_HTML_MODE_COMPACT).toString()
            .replace(Regex("\\s+"), " ").trim()
    }

    private fun queueSpeechText(text: String, locator: Locator, nextResourceIndex: Int?) {
        val engine = textToSpeech ?: run { speechFailure("The reading voice is unavailable. Reopen the book and try again."); return }
        val chunks = chunkSpeechText(text)
        if (chunks.isEmpty()) { speechFailure("There is no readable text here."); return }
        speechGeneration += 1
        val generation = speechGeneration
        speechNavigatedHref = locator.href.toString()
        speechTextForHighlight = text
        speechSegments = listOf(SpeechSegment(0, text.length, locator))
        speechNextResourceIndex = nextResourceIndex
        var offset = 0
        speechChunkStarts = chunks.mapIndexed { index, chunk ->
            val id = "grimoire-read-aloud-$generation-$index${if (index == chunks.lastIndex) "-last" else ""}"
            id to offset.also { offset += chunk.length + 1 }
        }.toMap()
        configureSpeechEngine(engine)
        chunks.forEachIndexed { index, chunk ->
            val lastPart = if (index == chunks.lastIndex) "-last" else ""
            val result = engine.speak(chunk, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "grimoire-read-aloud-$generation-$index$lastPart")
            if (result == TextToSpeech.ERROR) {
                speechFailure("Android rejected the reading voice request. Check the installed TTS voice and try again.")
                return
            }
        }
        speechIsActive = true
    }

    private suspend fun speakNextResource() {
        val publication = speechPublication ?: return clearSpeechHighlight()
        val readingOrder = publication.readingOrder
        var index = speechNextResourceIndex ?: return clearSpeechHighlight()
        speechNextResourceIndex = null
        while (index < readingOrder.size) {
            val link = readingOrder[index]
            val text = runCatching { readSpeechResource(publication, link) }.getOrElse { "" }
            val locator = publication.locatorFromLink(link)
            if (text.isNotBlank() && locator != null) {
                speechNextResourceIndex = (index + 1).takeIf { it < readingOrder.size }
                queueSpeechText(text, locator, speechNextResourceIndex)
                return
            }
            index += 1
        }
        clearSpeechHighlight()
    }

    override fun onPause() {
        finishReadingSession()
        persistCurrentLocator()
        super.onPause()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val isVolumeKey = keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (volumeKeysTurnPagesEnabled && isVolumeKey) {
            if (event.repeatCount == 0) volumeKeySequenceConsumed = volumeKeyPageTurnHandler?.invoke(keyCode) == true
            if (volumeKeySequenceConsumed) return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val isVolumeKey = keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (volumeKeysTurnPagesEnabled && isVolumeKey && volumeKeySequenceConsumed) {
            volumeKeySequenceConsumed = false
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onStop() {
        persistCurrentLocator()
        super.onStop()
    }

    override fun onDestroy() {
        volumeKeyPageTurnHandler = null
        locatorWrites.close()
        sleepTimer?.cancel()
        sleepTimer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        beginReadingSession()
        refreshSpeechVoices()
    }

    private fun beginReadingSession() {
        if (activeBookId != null && readingSessionStartedAt == null) {
            readingSessionStartedAt = android.os.SystemClock.elapsedRealtime()
        }
    }

    private fun finishReadingSession() {
        val started = readingSessionStartedAt ?: return
        readingSessionStartedAt = null
        val bookId = activeBookId ?: return
        val duration = ((android.os.SystemClock.elapsedRealtime() - started) / 1000L).coerceAtLeast(1L)
        locatorPersistenceScope.launch {
            runCatching {
                GrimoireDatabase.get(this@ReaderActivity).readingSessionDao().insert(
                    com.grimoire.app.data.ReadingSessionEntity(
                        id = java.util.UUID.randomUUID().toString(),
                        bookId = bookId,
                        startedAt = System.currentTimeMillis() - duration * 1000L,
                        durationSeconds = duration
                    )
                )
            }
        }
    }

    private fun refreshSpeechVoices() {
        val engine = textToSpeech ?: return
        if (!speechReady) return
        configureSpeechEngine(engine)
    }

    private fun configureSpeechEngine(engine: TextToSpeech) {
        // Reader speech options can be edited without recreating this Activity.
        // Read preferences at each playback start so the book uses the same
        // voice, rate and pitch that the preview just saved.
        val settings = getSharedPreferences("reader-settings", MODE_PRIVATE)
        selectedSpeechVoice = settings.getString("speech_voice", null)
        speechRate = settings.getFloatCompatible("speech_rate", 1f).coerceIn(0.5f, 2f)
        speechPitch = settings.getFloatCompatible("speech_pitch", 1f).coerceIn(0.5f, 2f)
        engine.setSpeechRate(speechRate)
        engine.setPitch(speechPitch)
        val preferredLocale = resources.configuration.locales[0] ?: Locale.getDefault()
        val matchingOfflineVoices = engine.voices.orEmpty()
            .filterNot { it.isNetworkConnectionRequired() || TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in it.features }
            .filter { it.locale.language.equals(preferredLocale.language, ignoreCase = true) }
            .sortedWith(
                compareByDescending<Voice> { it.locale == preferredLocale }
                    .thenByDescending { it.quality }
                    .thenBy { it.latency }
                    .thenBy { it.name }
            )
        val savedVoice = selectedSpeechVoice?.let { voiceId -> matchingOfflineVoices.firstOrNull { it.name == voiceId } }
        if (selectedSpeechVoice != null && savedVoice == null) {
            selectedSpeechVoice = null
            getSharedPreferences("reader-settings", MODE_PRIVATE).edit().remove("speech_voice").apply()
        }
        // Match the voice preview screen: when the user has not picked a voice,
        // let Android choose its configured voice for this locale. Picking the
        // first offline voice here can select a different, unusable voice than
        // the one that worked in the preview.
        if (savedVoice != null) engine.setVoice(savedVoice) else engine.setLanguage(preferredLocale)
    }

    private fun persistCurrentLocator() {
        val bookId = activeBookId ?: return
        val locatorJson = activeLocatorJson ?: return
        locatorWrites.trySend(bookId to locatorJson)
    }

    private suspend fun openBook(root: FrameLayout, containerId: Int, book: BookEntity) {
        activeBookId = book.id
        beginReadingSession()
        val speechSettings = getSharedPreferences("reader-settings", MODE_PRIVATE)
        val publication = withContext(Dispatchers.IO) {
            val httpClient = DefaultHttpClient()
            val assetRetriever = AssetRetriever(contentResolver, httpClient)
            val asset = if (book.sourceUri != null) {
                val uri = Uri.parse(book.sourceUri)
                check(isSourceReadable(uri)) { "The EPUB is missing or its provider is unavailable" }
                val url = uri.toAbsoluteUrl() ?: error("The saved document location is no longer valid")
                assetRetriever.retrieve(url).getOrElse { error("Could not retrieve EPUB asset: $it") }
            } else {
                val bookFile = File(book.filePath)
                check(bookFile.isFile) { "The imported EPUB file is missing" }
                assetRetriever.retrieve(bookFile).getOrElse { error("Could not retrieve EPUB asset: $it") }
            }
            val parser = DefaultPublicationParser(this@ReaderActivity, httpClient, assetRetriever, pdfFactory = null)
            PublicationOpener(parser).open(asset, allowUserInteraction = true)
                .getOrElse { error("Could not parse EPUB: $it") }
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val positions = runCatching { publication.positions() }.getOrDefault(emptyList())
            withContext(Dispatchers.Main) { pagePositions = positions }
        }
        bookDao.markSourceAvailability(book.id, true)
        val requestedLocatorJson = intent.getStringExtra(EXTRA_LOCATOR_JSON)
        val locator = (requestedLocatorJson ?: book.locatorJson)?.let { runCatching { Locator.fromJSON(JSONObject(it)) }.getOrNull() }
        val nextSeriesBook = book.series?.takeIf(String::isNotBlank)?.let { series ->
            val currentIndex = book.seriesIndex?.toDoubleOrNull()
            if (currentIndex == null) null else bookDao.allForBackup()
                .asSequence()
                .filter { it.id != book.id && it.series?.trim()?.equals(series.trim(), ignoreCase = true) == true }
                .filter { (it.seriesIndex?.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY) > currentIndex }
                .minByOrNull { it.seriesIndex?.toDoubleOrNull() ?: Double.MAX_VALUE }
        }
        activeLocatorJson = locator?.toJSON()?.toString()
        val preferencesSerializer = EpubPreferencesSerializer()
        val readerSettings = getSharedPreferences("reader-settings", MODE_PRIVATE)
        volumeKeysTurnPagesEnabled = readerSettings.getBoolean("volume_keys_turn_pages", false)
        val defaultPreferences = readerSettings
            .getString("default_appearance", null)
            ?.let { runCatching { preferencesSerializer.deserialize(it) }.getOrNull() }
        val sharedPageAppearance = readerSettings
            .getString("shared_page_appearance", null)
            ?.let { runCatching { preferencesSerializer.deserialize(it) }.getOrNull() }
        var savedAppearancePresets by mutableStateOf(loadAppearancePresets(readerSettings.getString("appearance_presets", null), preferencesSerializer))
        val bookInitialPreferences = book.preferencesJson
            ?.let { runCatching { preferencesSerializer.deserialize(it) }.getOrNull() }
            ?: defaultPreferences
            ?: EpubPreferences(
                scroll = false,
                fontFamily = FontFamily.SERIF,
                lineHeight = 1.5,
                publisherStyles = false
            )
        val initialPreferences = sharedPageAppearance?.let { shared ->
            bookInitialPreferences.copy(
                theme = shared.theme,
                backgroundColor = shared.backgroundColor,
                textColor = shared.textColor
            )
        } ?: bookInitialPreferences
        val appAppearance = getSharedPreferences("library-ui", MODE_PRIVATE)
        val navigatorFactory = EpubNavigatorFactory(publication)
        supportFragmentManager.fragmentFactory = navigatorFactory.createFragmentFactory(
            initialLocator = locator,
            initialPreferences = initialPreferences,
            listener = object : EpubNavigatorFragment.Listener {
                override fun onExternalLinkActivated(url: org.readium.r2.shared.util.AbsoluteUrl) = Unit
            }
        )
        val fragment = supportFragmentManager.fragmentFactory.instantiate(classLoader, EpubNavigatorFragment::class.java.name)
        supportFragmentManager.beginTransaction().replace(containerId, fragment).commitNow()
        val navigator = fragment as EpubNavigatorFragment
        speechNavigator = navigator
        lifecycleScope.launch { applyHighlights(navigator, annotationDao.forBook(book.id)) }

        var currentLocator by mutableStateOf(locator)
        var currentPreferences by mutableStateOf(initialPreferences)
        var pageTurnStyle by mutableStateOf(
            ReaderPageTurnStyle.fromId(readerSettings.getString("page_turn_style", null))
                ?: if (readerSettings.getBoolean("animate_page_turns", false)) ReaderPageTurnStyle.SLIDE else ReaderPageTurnStyle.INSTANT
        )
        var pageTurnAdapter: DirectionalNavigationAdapter? = null
        val gestureContainer = root.findViewById<ReaderGestureContainer>(containerId)
        val curlOverlay = PageCurlOverlayView(this).apply { visibility = View.INVISIBLE }
        root.addView(curlOverlay, FrameLayout.LayoutParams(-1, -1))
        var curlTransactionActive = false
        volumeKeyPageTurnHandler = { keyCode ->
            if (currentPreferences.scroll == true || speechIsActive) {
                false
            } else if (curlTransactionActive) {
                true
            } else {
                val animated = pageTurnStyle == ReaderPageTurnStyle.SLIDE
                if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) navigator.goForward(animated = animated)
                else navigator.goBackward(animated = animated)
                true
            }
        }
        var curlSavedLocator: Locator? = null
        var curlDestinationObserved = false
        var curlRestoreObserved = false
        var curlRestoreRequested = false
        var curlOutcome: Boolean? = null
        var curlAnimationFinished = false
        var curlFinishScheduled = false
        var curlAnimation: ValueAnimator? = null
        var curlWatchdog: Runnable? = null
        var curlTravelSign = 0f
        var curlForward = true
        var curlSnapshotPending = false
        var curlNavigationStarted = false
        var curlSnapshotFingerX = 0f
        var curlSnapshotFingerY = 0f
        var curlPendingRelease: PendingCurlRelease? = null
        var preCurlBitmap: Bitmap? = null
        var preCurlCaptureGeneration = 0
        var preCurlTouchActive = false
        fun preCaptureCurlPage() {
            val navigatorView = navigator.view ?: return
            if (pageTurnStyle != ReaderPageTurnStyle.CURL || currentPreferences.scroll == true ||
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O || navigatorView.width <= 0 || navigatorView.height <= 0
            ) return
            preCurlTouchActive = true
            preCurlBitmap?.recycle()
            preCurlBitmap = null
            val generation = ++preCurlCaptureGeneration
            val bitmap = runCatching {
                Bitmap.createBitmap(
                    (navigatorView.width * 0.5f).toInt().coerceAtLeast(1),
                    (navigatorView.height * 0.5f).toInt().coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888
                )
            }.getOrNull() ?: return
            val location = IntArray(2)
            navigatorView.getLocationInWindow(location)
            val source = Rect(location[0], location[1], location[0] + navigatorView.width, location[1] + navigatorView.height)
            val requested = runCatching {
                PixelCopy.request(window, source, bitmap, { result ->
                    if (generation == preCurlCaptureGeneration && preCurlTouchActive &&
                        pageTurnStyle == ReaderPageTurnStyle.CURL && result == PixelCopy.SUCCESS
                    ) {
                        preCurlBitmap = bitmap
                    } else bitmap.recycle()
                }, Handler(Looper.getMainLooper()))
                true
            }.getOrDefault(false)
            if (!requested) bitmap.recycle()
        }
        fun samePosition(first: Locator, second: Locator): Boolean {
            if (first.href != second.href) return false
            val firstProgress = first.locations.progression
            val secondProgress = second.locations.progression
            if (firstProgress != null && secondProgress != null) {
                return kotlin.math.abs(firstProgress - secondProgress) < 0.0001
            }
            return first.locations.position == second.locations.position
        }
        fun finishCurlTransaction(committed: Boolean) {
            val saved = curlSavedLocator ?: return
            curlWatchdog?.let(curlOverlay::removeCallbacks)
            curlWatchdog = null
            val finishingAnimation = curlAnimation
            curlAnimation = null
            finishingAnimation?.cancel()
            curlOverlay.finish()
            // Removing the hardware-rendered curl can leave WebView's last
            // frame unpresented after a slow pagination update. Explicitly
            // invalidate the reader surface once the sheet is gone.
            navigator.view?.let { readerView ->
                readerView.invalidate()
                readerView.postInvalidateOnAnimation()
                readerView.postDelayed({
                    if (readerView.isAttachedToWindow) readerView.postInvalidateOnAnimation()
                }, 80L)
            }
            root.invalidate()
            curlTransactionActive = false
            curlSnapshotPending = false
            curlNavigationStarted = false
            curlPendingRelease = null
            curlOutcome = null
            curlAnimationFinished = false
            curlFinishScheduled = false
            if (committed) {
                currentLocator?.let { activeLocatorJson = it.toJSON().toString() }
            } else {
                currentLocator = saved
                activeLocatorJson = saved.toJSON().toString()
            }
            curlSavedLocator = null
            persistCurrentLocator()
        }
        fun finishCommittedCurlAfterFrames() {
            if (!curlTransactionActive || curlOutcome != true || !curlDestinationObserved ||
                !curlAnimationFinished || curlFinishScheduled
            ) return
            val readerView = navigator.view ?: run {
                finishCurlTransaction(true)
                return
            }
            curlFinishScheduled = true
            // Ask WebView to draw the new page, then keep input locked through
            // several frames before the next swipe can snapshot it. Chromium
            // can publish the locator just before its destination tiles land.
            readerView.invalidate()
            readerView.postInvalidateOnAnimation()
            fun waitForSettledFrame(remaining: Int) {
                readerView.postOnAnimation {
                    if (curlTransactionActive && curlOutcome == true && curlDestinationObserved && curlAnimationFinished) {
                        if (remaining > 1) waitForSettledFrame(remaining - 1)
                        else finishCurlTransaction(true)
                    } else {
                        curlFinishScheduled = false
                    }
                }
            }
            waitForSettledFrame(4)
        }
        fun requestCurlRestore() {
            if (curlRestoreRequested) return
            val saved = curlSavedLocator ?: return
            curlRestoreRequested = true
            navigator.go(saved, animated = false)
        }
        fun scheduleCurlWatchdog(committed: Boolean, delayMillis: Long) {
            val watchdog = Runnable {
                if (!curlTransactionActive || curlSavedLocator == null || curlOutcome != committed) return@Runnable
                if (!committed && curlNavigationStarted && !curlRestoreRequested) requestCurlRestore()
                if (committed && !curlDestinationObserved) {
                    // Readium can advance its WebView before publishing the
                    // locator. Never command it back after a committed turn.
                    // A late locator will still be persisted by the collector.
                    finishCurlTransaction(true)
                } else if (committed) {
                    if (curlAnimationFinished) finishCommittedCurlAfterFrames()
                    else finishCurlTransaction(true)
                } else if (curlNavigationStarted && !curlRestoreObserved) {
                    requestCurlRestore()
                    val restoreDeadline = Runnable {
                        if (curlTransactionActive && curlOutcome == false) finishCurlTransaction(false)
                    }
                    curlWatchdog = restoreDeadline
                    curlOverlay.postDelayed(restoreDeadline, 750L)
                } else {
                    finishCurlTransaction(false)
                }
            }
            curlWatchdog = watchdog
            curlOverlay.postDelayed(watchdog, delayMillis)
        }
        fun animateCurlTo(target: Float, committed: Boolean) {
            if (curlSavedLocator == null) return
            curlWatchdog?.let(curlOverlay::removeCallbacks)
            curlOutcome = committed
            curlAnimationFinished = false
            val previousAnimation = curlAnimation
            curlAnimation = null
            previousAnimation?.cancel()
            if (!committed) {
                curlRestoreObserved = false
                if (curlNavigationStarted && !curlRestoreRequested) requestCurlRestore()
            }
            val start = curlOverlay.progress
            val animator = ValueAnimator.ofFloat(start, target).apply {
                val reducedMotion = getSharedPreferences("library-ui", MODE_PRIVATE).getBoolean("reduce_motion", false)
                val animatorScale = android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
                duration = if (reducedMotion || animatorScale <= 0f) 0L else ((if (committed) 150L else 190L) * animatorScale.coerceAtMost(1f)).toLong()
                interpolator = DecelerateInterpolator()
                addUpdateListener { curlOverlay.setProgress(it.animatedValue as Float) }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        if (curlAnimation !== this@apply) return
                        curlAnimation = null
                        curlAnimationFinished = true
                        if (committed && curlDestinationObserved) finishCommittedCurlAfterFrames()
                        else if (!committed && (!curlNavigationStarted || curlRestoreObserved)) finishCurlTransaction(false)
                        // Keep a committed curl at its completed frame while
                        // Readium finishes pagination. Resetting to zero here
                        // exposes the old page, then the destination appears
                        // when its locator arrives, which looks like a flash.
                    }
                })
            }
            curlAnimation = animator
            animator.start()
            // Readium usually reports the new locator before the curl settles,
            // but a slow WebView can miss that window. Keep the transaction
            // bounded so the invisible overlay cannot permanently block input.
            scheduleCurlWatchdog(committed, if (committed) 1500L else 1800L)
        }
        fun finishCurlGesture(dx: Float, velocityX: Float, cancelled: Boolean) {
            if (!curlTransactionActive) return
            if (curlSnapshotPending) {
                curlPendingRelease = PendingCurlRelease(dx, velocityX, cancelled)
                return
            }
            val pageWidth = navigator.view?.width?.toFloat()?.takeIf { it > 0f } ?: 1f
            val reversedAtRelease = velocityX * curlTravelSign < -250f
            val commit = !cancelled && !reversedAtRelease && dx * curlTravelSign > 0f &&
                (kotlin.math.abs(dx) >= pageWidth * 0.42f || (velocityX * curlTravelSign >= 1500f && kotlin.math.abs(dx) >= pageWidth * 0.12f))
            if (commit) {
                animateCurlTo(1f, committed = true)
            } else {
                animateCurlTo(0f, committed = false)
            }
        }
        fun startCurlDestinationNavigation() {
            if (!curlTransactionActive || curlNavigationStarted) return
            curlNavigationStarted = true
            val moved = if (curlForward) navigator.goForward(animated = false) else navigator.goBackward(animated = false)
            if (!moved) {
                curlNavigationStarted = false
                curlPendingRelease = null
                animateCurlTo(0f, committed = false)
            } else {
                curlOverlay.setDragPosition(curlSnapshotFingerX, curlSnapshotFingerY)
                curlPendingRelease?.let { release ->
                    curlPendingRelease = null
                    finishCurlGesture(release.dx, release.velocityX, release.cancelled)
                }
            }
        }
        fun beginCurl(startX: Float, startY: Float, dx: Float, dy: Float): Boolean {
            val navigatorView = navigator.view ?: return false
            if (navigatorView.width <= 0 || navigatorView.height <= 0) return false
            val saved = currentLocator ?: return false
            // WebView content is omitted when drawn into a software bitmap on
            // modern Android, which made the lifted sheet appear entirely black.
            // PixelCopy captures the actual composed window pixels instead.
            val bitmapWidth = (navigatorView.width * 0.5f).toInt().coerceAtLeast(1)
            val bitmapHeight = (navigatorView.height * 0.5f).toInt().coerceAtLeast(1)
            val bitmap = runCatching { Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888) }.getOrNull() ?: return false
            curlSavedLocator = saved
            curlTravelSign = if (dx < 0f) -1f else 1f
            curlForward = if (navigator.overflow.value.readingProgression == org.readium.r2.navigator.preferences.ReadingProgression.RTL) dx > 0f else dx < 0f
            curlDestinationObserved = false
            curlRestoreObserved = false
            curlRestoreRequested = false
            curlOutcome = null
            curlAnimationFinished = false
            curlFinishScheduled = false
            curlTransactionActive = true
            curlSnapshotPending = true
            curlSnapshotFingerX = startX + dx
            curlSnapshotFingerY = startY + dy
            curlPendingRelease = null
            val prefetched = preCurlBitmap
            preCurlBitmap = null
            preCurlTouchActive = false
            preCurlCaptureGeneration++
            if (prefetched != null && !prefetched.isRecycled) {
                curlSnapshotPending = false
                curlOverlay.begin(prefetched, startX, curlSnapshotFingerX, curlSnapshotFingerY)
                startCurlDestinationNavigation()
                return true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val location = IntArray(2)
                navigatorView.getLocationInWindow(location)
                val source = Rect(location[0], location[1], location[0] + navigatorView.width, location[1] + navigatorView.height)
                val requested = runCatching {
                    PixelCopy.request(window, source, bitmap, { result ->
                        if (!curlTransactionActive || !curlSnapshotPending) {
                            bitmap.recycle()
                        } else if (result != PixelCopy.SUCCESS) {
                            bitmap.recycle()
                            curlSnapshotPending = false
                            curlPendingRelease = null
                            curlSavedLocator = null
                            curlTransactionActive = false
                        } else {
                            curlSnapshotPending = false
                            curlOverlay.begin(bitmap, startX, curlSnapshotFingerX, curlSnapshotFingerY)
                            startCurlDestinationNavigation()
                        }
                    }, Handler(Looper.getMainLooper()))
                    true
                }.getOrDefault(false)
                if (!requested) {
                    bitmap.recycle()
                    curlSnapshotPending = false
                    curlPendingRelease = null
                    curlSavedLocator = null
                    curlTransactionActive = false
                    return false
                }
            } else {
                Canvas(bitmap).apply {
                    drawColor(if (currentPreferences.theme == Theme.DARK) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                    scale(bitmapWidth.toFloat() / navigatorView.width, bitmapHeight.toFloat() / navigatorView.height)
                    navigatorView.draw(this)
                }
                curlSnapshotPending = false
                curlOverlay.begin(bitmap, startX, curlSnapshotFingerX, curlSnapshotFingerY)
                startCurlDestinationNavigation()
            }
            return true
        }
        gestureContainer?.apply {
            // Do not let a second touch start another navigation while the
            // curl transaction is finishing its destination/restore animation.
            canCapturePageDrag = { !curlTransactionActive && currentPreferences.scroll != true && pageTurnStyle != ReaderPageTurnStyle.SLIDE }
            // Curl turns are swipe-only. Edge taps remain available to the
            // EPUB for its normal text/link behavior and never turn a page.
            capturePageEdgesOnDown = { false }
            onPointerDown = { _, _ -> preCaptureCurlPage() }
            onPointerFinished = {
                if (!curlTransactionActive) {
                    preCurlTouchActive = false
                    preCurlCaptureGeneration++
                    preCurlBitmap?.recycle()
                    preCurlBitmap = null
                }
            }
            onPageEdgeTapped = { x ->
                if (!curlTransactionActive && pageTurnStyle != ReaderPageTurnStyle.CURL) {
                    val rtl = navigator.overflow.value.readingProgression == org.readium.r2.navigator.preferences.ReadingProgression.RTL
                    val forward = if (rtl) x < width / 2f else x >= width / 2f
                    if (forward) navigator.goForward(animated = false) else navigator.goBackward(animated = false)
                }
            }
            onPageDragStarted = { startX, startY, dx, dy ->
                if (pageTurnStyle == ReaderPageTurnStyle.CURL) beginCurl(startX, startY, dx, dy)
            }
            onPageDragMoved = { x, y, dx, _ ->
                if (pageTurnStyle == ReaderPageTurnStyle.CURL && curlTransactionActive) {
                    if (curlSnapshotPending) {
                        curlSnapshotFingerX = x
                        curlSnapshotFingerY = y
                    } else curlOverlay.setDragPosition(x, y)
                }
            }
            onPageDragEnded = { dx, _, velocityX, cancelled ->
                val pageWidth = navigator.view?.width?.toFloat()?.takeIf { it > 0f } ?: 1f
                val isForward = if (navigator.overflow.value.readingProgression == org.readium.r2.navigator.preferences.ReadingProgression.RTL) dx > 0f else dx < 0f
                if (pageTurnStyle == ReaderPageTurnStyle.CURL) {
                    finishCurlGesture(dx, velocityX, cancelled)
                    // If the curl snapshot could not start, consume the drag
                    // without navigating. Falling through to Readium here can
                    // look like a different page-turn animation.
                } else if (!cancelled && kotlin.math.abs(dx) >= pageWidth * 0.12f) {
                    if (isForward) navigator.goForward(animated = false) else navigator.goBackward(animated = false)
                }
            }
        }
        var nextVolumePrompt by mutableStateOf<BookEntity?>(null)
        var nextVolumePromptShown = false
        var controlsVisible by mutableStateOf(false)
        var searchFeedback by mutableStateOf<Pair<List<ReaderSearchHit>, String?>?>(null)
        var savedRecaps by mutableStateOf(emptyList<AnnotationEntity>())
        var recapDraft by mutableStateOf<String?>(null)
        var recapBusy by mutableStateOf(false)
        var recapError by mutableStateOf<String?>(null)
        lifecycleScope.launch {
            annotationDao.observeBook(book.id).collectLatest { annotations ->
                savedRecaps = annotations.filter { it.kind == "RECAP" }
            }
        }
        var inputConfigured = false
        fun applyPageTurnStyle(style: ReaderPageTurnStyle) {
            pageTurnStyle = style
            readerSettings.edit()
                .putString("page_turn_style", style.id)
                .putBoolean("animate_page_turns", style == ReaderPageTurnStyle.SLIDE)
                .apply()
            pageTurnAdapter?.let(navigator::removeInputListener)
            pageTurnAdapter = null
            if (inputConfigured && style == ReaderPageTurnStyle.SLIDE) {
                pageTurnAdapter = DirectionalNavigationAdapter(
                    navigator,
                    horizontalEdgeThresholdPercent = 0.15,
                    animatedTransition = true
                ).also(navigator::addInputListener)
            }
        }
        lifecycleScope.launch {
            bookDao.markOpened(book.id, System.currentTimeMillis())
            navigator.currentLocator.collectLatest { current ->
                if (!inputConfigured) {
                    inputConfigured = true
                    navigator.addInputListener(object : InputListener {
                        override fun onTap(event: org.readium.r2.navigator.input.TapEvent): Boolean {
                            val width = navigator.view?.width?.toFloat()?.takeIf { it > 0f } ?: return false
                            val height = navigator.view?.height?.toFloat()?.takeIf { it > 0f } ?: return false
                            val point = event.point
                            val centerTap = point.x in (width * 0.18f)..(width * 0.82f) && point.y in (height * 0.12f)..(height * 0.88f)
                            if (centerTap) {
                                controlsVisible = !controlsVisible
                                return true
                            }
                            // In curl mode edge taps are owned by
                            // ReaderGestureContainer. Consuming this fallback
                            // prevents Readium and the container from both
                            // issuing navigation for the same touch sequence.
                            if (curlTransactionActive && pageTurnStyle == ReaderPageTurnStyle.CURL &&
                                (point.x <= width * 0.15f || point.x >= width * 0.85f)
                            ) return true
                            if (pageTurnStyle == ReaderPageTurnStyle.INSTANT) {
                                if (point.x <= width * 0.15f) {
                                    navigator.goBackward(animated = false)
                                    return true
                                }
                                if (point.x >= width * 0.85f) {
                                    navigator.goForward(animated = false)
                                    return true
                                }
                            }
                            return false
                        }
                    })
                    if (pageTurnStyle == ReaderPageTurnStyle.SLIDE) {
                        pageTurnAdapter = DirectionalNavigationAdapter(
                            navigator,
                            horizontalEdgeThresholdPercent = 0.15,
                            animatedTransition = true
                        ).also(navigator::addInputListener)
                    }
                }
                if (curlTransactionActive) {
                    currentLocator = current
                    val saved = curlSavedLocator
                    if (saved != null) {
                        if (samePosition(current, saved)) {
                            if (curlOutcome == false) {
                                curlRestoreObserved = true
                                if (curlAnimationFinished) finishCurlTransaction(false)
                            }
                        } else {
                            curlDestinationObserved = true
                            curlOverlay.setDragPosition(curlSnapshotFingerX, curlSnapshotFingerY)
                            curlPendingRelease?.let { release ->
                                curlPendingRelease = null
                                finishCurlGesture(release.dx, release.velocityX, release.cancelled)
                                return@collectLatest
                            }
                            if (curlOutcome == true && curlAnimation == null && !curlAnimationFinished) {
                                animateCurlTo(1f, committed = true)
                            } else if (curlOutcome == true && curlAnimationFinished) finishCommittedCurlAfterFrames()
                            else if (curlOutcome == false) requestCurlRestore()
                        }
                    }
                    return@collectLatest
                }
                currentLocator = current
                activeLocatorJson = current.toJSON().toString()
                persistCurrentLocator()
                val lastReadingOrderHref = publication.readingOrder.lastOrNull()?.href
                if (!nextVolumePromptShown && nextSeriesBook != null && current.href == lastReadingOrderHref && (current.locations.progression ?: 0.0) >= 0.97) {
                    nextVolumePromptShown = true
                    nextVolumePrompt = nextSeriesBook
                }
            }
        }

        root.addView(ComposeView(this).apply {
            setContent {
                val preferences = getSharedPreferences("library-ui", MODE_PRIVATE)
                val appThemeMode = preferences.getString("theme_mode", null)?.let(AppThemeMode::fromId)
                    ?: if (preferences.getBoolean("dark_theme", true)) AppThemeMode.DUSK else AppThemeMode.LIGHT
                val palette = AppPalette.fromId(preferences.getString("theme_palette", null))
                val dynamic = preferences.getBoolean("dynamic_colors", false)
                val fontScale = preferences.getFloatCompatible("ui_font_scale", 1f)
                GrimoireTheme(mode = appThemeMode, palette = palette, useDynamicColors = dynamic, uiFontScale = fontScale) {
                val updatePreferences: (EpubPreferences) -> Unit = { updated ->
                    val pageAppearanceChanged = updated.theme != currentPreferences.theme ||
                        updated.backgroundColor != currentPreferences.backgroundColor ||
                        updated.textColor != currentPreferences.textColor
                    currentPreferences = updated
                    navigator.submitPreferences(updated)
                    lifecycleScope.launch { bookDao.savePreferences(book.id, preferencesSerializer.serialize(updated)) }
                    if (pageAppearanceChanged) {
                        val sharedPageAppearance = EpubPreferences(
                            theme = updated.theme,
                            backgroundColor = updated.backgroundColor,
                            textColor = updated.textColor
                        )
                        readerSettings.edit()
                            .putString("shared_page_appearance", preferencesSerializer.serialize(sharedPageAppearance))
                            .apply()
                    }
                }
                ReaderControls(
                    title = currentLocator?.title ?: publication.metadata.title ?: book.title,
                    progress = currentLocator?.locations?.totalProgression?.toFloat()?.coerceIn(0f, 1f) ?: 0f,
                    currentPage = currentLocator?.locations?.position?.toInt(),
                    pageCount = pagePositions.size,
                    onJumpToPage = { page -> pagePositions.getOrNull(page - 1)?.let { navigator.go(it, animated = pageTurnStyle == ReaderPageTurnStyle.SLIDE) } },
                    visible = controlsVisible,
                    onBack = { finish() },
                    onPrevious = { navigator.goBackward(animated = pageTurnStyle == ReaderPageTurnStyle.SLIDE) },
                    onNext = { navigator.goForward(animated = pageTurnStyle == ReaderPageTurnStyle.SLIDE) },
                    pageTurnStyle = pageTurnStyle,
                    onSetPageTurnStyle = ::applyPageTurnStyle,
                    volumeKeysTurnPages = volumeKeysTurnPagesEnabled,
                    onVolumeKeysTurnPagesChange = { enabled ->
                        volumeKeysTurnPagesEnabled = enabled
                        readerSettings.edit().putBoolean("volume_keys_turn_pages", enabled).apply()
                    },
                    isScrolling = currentPreferences.scroll == true,
                    preferences = currentPreferences,
                    onFontSizeStep = { step -> updatePreferences(currentPreferences.copy(fontSize = ((currentPreferences.fontSize ?: 1.0) + step).coerceIn(0.7, 2.0), publisherStyles = false)) },
                    speechActive = speechIsActive,
                    onReadSelectedText = {
                        val locatorAtTap = currentLocator
                        if (!speechReady || locatorAtTap == null) android.widget.Toast.makeText(this@ReaderActivity, "Read aloud is getting ready", android.widget.Toast.LENGTH_SHORT).show()
                        else lifecycleScope.launch {
                            runCatching { speakPublication(publication, navigator, locatorAtTap, selectionOnly = true) }
                                .onFailure { error -> android.widget.Toast.makeText(this@ReaderActivity, error.message ?: "Read aloud failed", android.widget.Toast.LENGTH_LONG).show() }
                        }
                    },
                    onAddGlossaryTerm = {
                        lifecycleScope.launch {
                            val selection = runCatching { navigator.currentSelection() }.getOrNull()
                            if (selection?.locator?.text?.highlight.isNullOrBlank()) {
                                android.widget.Toast.makeText(this@ReaderActivity, "Select a word first", android.widget.Toast.LENGTH_SHORT).show()
                            } else glossaryTarget = selection?.locator
                        }
                    },
                    sleepTimerMinutesRemaining = sleepTimerRemainingMinutes,
                    onSetSleepTimer = { minutes ->
                        sleepTimer?.cancel()
                        sleepTimer = null
                        sleepTimerRemainingMinutes = minutes
                        if (minutes != null) {
                            sleepTimer = object : android.os.CountDownTimer(minutes * 60_000L, 60_000L) {
                                override fun onTick(millisUntilFinished: Long) {
                                    sleepTimerRemainingMinutes = ((millisUntilFinished + 59_999L) / 60_000L).toInt()
                                }
                                override fun onFinish() {
                                    sleepTimerRemainingMinutes = null
                                    textToSpeech?.stop()
                                    clearSpeechHighlight()
                                }
                            }.start()
                        }
                    },
                    onSaveDefault = { getSharedPreferences("reader-settings", MODE_PRIVATE).edit().putString("default_appearance", preferencesSerializer.serialize(currentPreferences)).apply() },
                    onResetAppearance = {
                        val reset = defaultPreferences ?: EpubPreferences(scroll = false)
                        updatePreferences(reset)
                    },
                    savedAppearancePresets = savedAppearancePresets,
                    onApplyAppearancePreset = { name -> savedAppearancePresets[name]?.let(updatePreferences) },
                    onSaveAppearancePreset = { name ->
                        val cleaned = name.trim().take(32)
                        if (cleaned.isNotBlank()) {
                            savedAppearancePresets = savedAppearancePresets + (cleaned to currentPreferences)
                            readerSettings.edit().putString("appearance_presets", serializeAppearancePresets(savedAppearancePresets, preferencesSerializer)).apply()
                        }
                    },
                    onSaveMark = {
                        lifecycleScope.launch {
                            val selection = runCatching { navigator.currentSelection() }.getOrNull()
                            val locatorToSave = selection?.locator ?: currentLocator
                            if (locatorToSave != null) {
                                val selectedText = selection?.locator?.text?.highlight?.takeIf(String::isNotBlank)
                                annotationDao.upsert(AnnotationEntity(
                                    id = java.util.UUID.randomUUID().toString(),
                                    bookId = book.id,
                                    locatorJson = locatorToSave.toJSON().toString(),
                                    kind = if (selectedText != null) "HIGHLIGHT" else "BOOKMARK",
                                    selectedText = selectedText,
                                    color = 0xFFFFD54F.toInt(),
                                    createdAt = System.currentTimeMillis()
                                ))
                                applyHighlights(navigator, annotationDao.forBook(book.id))
                                navigator.clearSelection()
                            }
                        }
                    },
                    tableOfContents = publication.tableOfContents,
                    onGoToLink = { link -> navigator.go(link, animated = pageTurnStyle == ReaderPageTurnStyle.SLIDE) },
                    onGoToLocator = { target -> navigator.go(target, animated = pageTurnStyle == ReaderPageTurnStyle.SLIDE) },
                    onSearch = { query, receive ->
                        lifecycleScope.launch {
                            val outcome = runCatching {
                                val iterator = publication.search(query) ?: return@runCatching emptyList()
                                try {
                                    val hits = mutableListOf<ReaderSearchHit>()
                                    for (iteration in 0 until 40) {
                                        val page = iterator.next().getOrElse { error("Search failed: $it") } ?: break
                                        val locators = page.locators
                                        if (locators.isEmpty()) break
                                        locators.forEach { target ->
                                            val quote = target.text.highlight.orEmpty().replace(Regex("\\s+"), " ").trim()
                                            hits += ReaderSearchHit(target, quote.ifBlank { target.title ?: target.href.toString() })
                                        }
                                    }
                                    hits
                                } finally {
                                    iterator.close()
                                }
                            }
                            outcome.onSuccess { receive(it, null) }.onFailure { receive(emptyList(), it.message ?: "Search could not run") }
                        }
                    },
                    onReadAloud = {
                        val locatorAtTap = currentLocator
                        if (!speechReady || locatorAtTap == null) {
                            android.widget.Toast.makeText(this@ReaderActivity, "Read aloud is getting ready", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            lifecycleScope.launch {
                                runCatching { speakPublication(publication, navigator, locatorAtTap, selectionOnly = false) }
                                    .onFailure { error ->
                                    android.widget.Toast.makeText(this@ReaderActivity, error.message ?: "Read aloud failed", android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    savedRecaps = savedRecaps,
                    recapDraft = recapDraft,
                    recapBusy = recapBusy,
                    recapError = recapError,
                    onGenerateRecap = {
                        val boundary = currentLocator
                        if (boundary == null) {
                            recapError = "Reading position is not available yet."
                        } else {
                            recapBusy = true
                            recapDraft = null
                            recapError = null
                            lifecycleScope.launch {
                                runCatching { extractRecapDraft(publication, boundary) }
                                    .onSuccess { draft ->
                                        if (draft.isBlank()) recapError = "No readable text was found before this position."
                                        else recapDraft = draft
                                    }
                                    .onFailure { error -> recapError = error.message ?: "Could not prepare a recap." }
                                recapBusy = false
                            }
                        }
                    },
                    onRecapDraftChange = { recapDraft = it },
                    onSaveRecap = { text ->
                        val boundary = currentLocator
                        if (boundary != null && text.isNotBlank()) lifecycleScope.launch {
                            annotationDao.upsert(AnnotationEntity(
                                id = java.util.UUID.randomUUID().toString(),
                                bookId = book.id,
                                locatorJson = boundary.toJSON().toString(),
                                kind = "RECAP",
                                selectedText = boundary.title ?: "Reading position ${(boundary.locations.totalProgression?.times(100))?.toInt() ?: 0}%",
                                note = text.trim(),
                                createdAt = System.currentTimeMillis()
                            ))
                            recapDraft = null
                            recapError = null
                        }
                    },
                    onDismissRecapDraft = { recapDraft = null; recapError = null },
                    onStopSpeech = { textToSpeech?.stop(); clearSpeechHighlight() },
                    onToggleLayout = {
                        val updated = currentPreferences.copy(scroll = currentPreferences.scroll != true)
                        currentPreferences = updated
                        navigator.submitPreferences(updated)
                        lifecycleScope.launch { bookDao.savePreferences(book.id, preferencesSerializer.serialize(updated)) }
                    },
                    onOpenCodex = {
                        startActivity(Intent(this@ReaderActivity, CodexActivity::class.java).putExtra(CodexActivity.EXTRA_BOOK_ID, book.id))
                    },
                    onPreferencesChange = updatePreferences
                )
                glossaryTarget?.let { target ->
                    GlossaryDefinitionDialog(
                        term = target.text.highlight.orEmpty(),
                        onDismiss = { glossaryTarget = null },
                        onSave = { definition ->
                            lifecycleScope.launch {
                                annotationDao.upsert(AnnotationEntity(
                                    id = java.util.UUID.randomUUID().toString(),
                                    bookId = book.id,
                                    locatorJson = target.toJSON().toString(),
                                    kind = "GLOSSARY",
                                    selectedText = target.text.highlight,
                                    note = definition.trim().ifBlank { null },
                                    color = 0xFFC29B61.toInt(),
                                    createdAt = System.currentTimeMillis()
                                ))
                            }
                            glossaryTarget = null
                        }
                    )
                }
                nextVolumePrompt?.let { next ->
                    AlertDialog(
                        onDismissRequest = { nextVolumePrompt = null },
                        title = { Text("Next in the series") },
                        text = { Text("You’re at the end of this book. Open ${next.title}?") },
                        confirmButton = {
                            TextButton(onClick = {
                                startActivity(Intent(this@ReaderActivity, ReaderActivity::class.java).putExtra(EXTRA_BOOK_ID, next.id))
                                finish()
                            }) { Text("Open next book") }
                        },
                        dismissButton = { TextButton(onClick = { nextVolumePrompt = null }) { Text("Stay here") } }
                    )
                }
                }
            }
        }, FrameLayout.LayoutParams(-1, -1))
    }

    private fun isSourceReadable(uri: Uri): Boolean = runCatching {
        contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
    }.getOrDefault(false)

    private suspend fun applyHighlights(navigator: EpubNavigatorFragment, annotations: List<AnnotationEntity>) {
        val decorations = annotations.filter { it.kind == "HIGHLIGHT" }.mapNotNull { mark ->
            runCatching {
                val locator = Locator.fromJSON(JSONObject(mark.locatorJson)) ?: return@runCatching null
                Decoration(
                    id = mark.id,
                    locator = locator,
                    style = Decoration.Style.Highlight(tint = mark.color)
                )
            }.getOrNull()
        }
        navigator.applyDecorations(decorations, "reader-highlights")
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderControls(
    title: String,
    progress: Float,
    currentPage: Int?,
    pageCount: Int,
    onJumpToPage: (Int) -> Unit,
    visible: Boolean,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    pageTurnStyle: ReaderPageTurnStyle,
    onSetPageTurnStyle: (ReaderPageTurnStyle) -> Unit,
    volumeKeysTurnPages: Boolean,
    onVolumeKeysTurnPagesChange: (Boolean) -> Unit,
    isScrolling: Boolean,
    preferences: EpubPreferences,
    onFontSizeStep: (Double) -> Unit,
    speechActive: Boolean,
    onReadSelectedText: () -> Unit,
    onAddGlossaryTerm: () -> Unit,
    sleepTimerMinutesRemaining: Int?,
    onSetSleepTimer: (Int?) -> Unit,
    onSaveDefault: () -> Unit,
    onResetAppearance: () -> Unit,
    savedAppearancePresets: Map<String, EpubPreferences>,
    onApplyAppearancePreset: (String) -> Unit,
    onSaveAppearancePreset: (String) -> Unit,
    onSaveMark: () -> Unit,
    onSearch: (String, (List<ReaderSearchHit>, String?) -> Unit) -> Unit,
    onGoToLocator: (Locator) -> Unit,
    onReadAloud: () -> Unit,
    onStopSpeech: () -> Unit,
    savedRecaps: List<AnnotationEntity>,
    recapDraft: String?,
    recapBusy: Boolean,
    recapError: String?,
    onGenerateRecap: () -> Unit,
    onRecapDraftChange: (String) -> Unit,
    onSaveRecap: (String) -> Unit,
    onDismissRecapDraft: () -> Unit,
    tableOfContents: List<org.readium.r2.shared.publication.Link>,
    onGoToLink: (org.readium.r2.shared.publication.Link) -> Unit,
    onToggleLayout: () -> Unit,
    onOpenCodex: () -> Unit,
    onPreferencesChange: (EpubPreferences) -> Unit
) {
    var showTypography by androidx.compose.runtime.remember { mutableStateOf(false) }
    var showContents by androidx.compose.runtime.remember { mutableStateOf(false) }
    var showSearch by androidx.compose.runtime.remember { mutableStateOf(false) }
    var searchQuery by androidx.compose.runtime.remember { mutableStateOf("") }
    var searchHits by androidx.compose.runtime.remember { mutableStateOf<List<ReaderSearchHit>>(emptyList()) }
    var searchMessage by androidx.compose.runtime.remember { mutableStateOf<String?>(null) }
    var searching by androidx.compose.runtime.remember { mutableStateOf(false) }
    var showPageJump by remember { mutableStateOf(false) }
    var pageQuery by remember { mutableStateOf("") }
    var showReaderOptions by remember { mutableStateOf(false) }
    var showRecap by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var selectedSavedRecap by remember { mutableStateOf<AnnotationEntity?>(null) }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val controlDuration = motionDurationMillis(155)
    val fadeDuration = motionDurationMillis(125)
    val fadeOutDuration = motionDurationMillis(115)
    val controlMotion = tween<IntOffset>(durationMillis = controlDuration, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
    val controlFadeOut = tween<Float>(durationMillis = fadeOutDuration, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            enter = slideInVertically(animationSpec = controlMotion) { -it } + fadeIn(animationSpec = tween(fadeDuration)),
            exit = slideOutVertically(animationSpec = controlMotion) { -it } + fadeOut(animationSpec = controlFadeOut)
        ) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RectangleShape, color = MaterialTheme.colorScheme.background, tonalElevation = 0.dp, shadowElevation = 0.dp) {
            Column {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = topInset + 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to shelf")
                }
                Text(title, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                IconButton(onClick = { showContents = true }, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = "Table of contents")
                }
            }
            Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
            }
        }
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            enter = slideInVertically(animationSpec = controlMotion) { it } + fadeIn(animationSpec = tween(fadeDuration)),
            exit = slideOutVertically(animationSpec = controlMotion) { it } + fadeOut(animationSpec = controlFadeOut)
        ) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RectangleShape, color = MaterialTheme.colorScheme.background, tonalElevation = 0.dp, shadowElevation = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous page")
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.weight(1f))
                    Column(
                        modifier = Modifier.clickable { pageQuery = currentPage?.toString().orEmpty(); showPageJump = true }.padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        if (pageCount > 0) Text("${currentPage ?: 1}/$pageCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = "Next page")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReaderMenuAction("Contents", Icons.AutoMirrored.Outlined.MenuBook, { showContents = true }, Modifier.weight(1f))
                    ReaderMenuAction("Appearance", Icons.Outlined.FormatSize, { showTypography = true }, Modifier.weight(1f))
                    ReaderMenuAction("TTS", if (speechActive) Icons.Outlined.Stop else Icons.Outlined.VolumeUp, { if (speechActive) onStopSpeech() else onReadAloud() }, Modifier.weight(1f))
                    ReaderMenuAction("Cast", Icons.Outlined.Groups, onOpenCodex, Modifier.weight(1f))
                    ReaderMenuAction("Search", Icons.Outlined.Search, { showSearch = true }, Modifier.weight(1f))
                    ReaderMenuAction("More", Icons.Outlined.Settings, { showReaderOptions = true }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(bottomInset))
            }
        }
        }
    }
    if (showReaderOptions) {
        ModalBottomSheet(
            onDismissRequest = { showReaderOptions = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Reader options", style = MaterialTheme.typography.headlineSmall)
                        Text("Quick tools for this book", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { showReaderOptions = false }) { Text("Done") }
                }
                Text("Page turn", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ReaderPageTurnStyle.CURL, ReaderPageTurnStyle.SLIDE, ReaderPageTurnStyle.INSTANT).forEach { style ->
                        val selected = style == pageTurnStyle
                        val label = when (style) {
                            ReaderPageTurnStyle.CURL -> "Curl"
                            ReaderPageTurnStyle.SLIDE -> "Slide"
                            ReaderPageTurnStyle.INSTANT -> "Instant"
                        }
                        Surface(
                            modifier = Modifier.weight(1f).border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).clickable { onSetPageTurnStyle(style) },
                            shape = RoundedCornerShape(5.dp),
                            color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                        ) {
                            Text(label, modifier = Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onVolumeKeysTurnPagesChange(!volumeKeysTurnPages) }.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Volume buttons turn pages", style = MaterialTheme.typography.bodyMedium)
                        Text("Down: next · Up: previous", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = volumeKeysTurnPages, onCheckedChange = onVolumeKeysTurnPagesChange)
                }
                Divider(color = MaterialTheme.colorScheme.outline)
                Text("Display", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Text size", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onFontSizeStep(-0.1) }) { Text("A−") }
                    Text("${((preferences.fontSize ?: 1.0) * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { onFontSizeStep(0.1) }) { Text("A+") }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Scroll mode", style = MaterialTheme.typography.bodyMedium)
                        Text("Use continuous page movement", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isScrolling, onCheckedChange = { onToggleLayout() })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Night", "Sepia", "Day").forEach { themeLabel ->
                        val selected = when (themeLabel) {
                            "Night" -> preferences.theme == Theme.DARK
                            "Sepia" -> preferences.theme == Theme.SEPIA
                            else -> preferences.theme != Theme.DARK && preferences.theme != Theme.SEPIA
                        }
                        val pageStyle = when (themeLabel) {
                            "Night" -> readerPageStyles.first { it.label == "Night Charcoal" }
                            "Sepia" -> readerPageStyles.first { it.label == "Cream" }
                            else -> readerPageStyles.first { it.label == "Paper" }
                        }
                        Surface(
                            modifier = Modifier.weight(1f).border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).clickable {
                                onPreferencesChange(preferences.copy(theme = pageStyle.theme, backgroundColor = ReadiumColor(pageStyle.background), textColor = ReadiumColor(pageStyle.foreground), publisherStyles = false))
                            },
                            shape = RoundedCornerShape(5.dp),
                            color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                        ) {
                            Text(themeLabel, modifier = Modifier.padding(vertical = 7.dp), style = MaterialTheme.typography.labelMedium, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.outline)
                Text("Audio & tools", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                ReaderSettingsActionRow("Sleep timer", Icons.Outlined.History, { showReaderOptions = false; showSleepTimer = true }, sleepTimerMinutesRemaining?.let { "$it min left" })
                ReaderSettingsActionRow("Read selection", Icons.Outlined.VolumeUp, { showReaderOptions = false; onReadSelectedText() })
                ReaderSettingsActionRow("Glossary", Icons.Outlined.Search, { showReaderOptions = false; onAddGlossaryTerm() })
                ReaderSettingsActionRow("Recap", Icons.Outlined.History, { showReaderOptions = false; showRecap = true })
                ReaderSettingsActionRow("Bookmark", Icons.Outlined.BookmarkAdd, { showReaderOptions = false; onSaveMark() })
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    if (showRecap) {
        AlertDialog(
            onDismissRequest = { showRecap = false; onDismissRecapDraft() },
            title = { Text("Recap up to here") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This private, on-device draft selects representative sentences from earlier sections. The current chapter cutoff is approximate, so review for accuracy and spoilers before saving.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (recapBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("Reading earlier chapters…", style = MaterialTheme.typography.bodySmall)
                    }
                    recapError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    recapDraft?.let { draft ->
                        OutlinedTextField(value = draft, onValueChange = onRecapDraftChange, label = { Text("Edit recap") }, minLines = 5, maxLines = 9, modifier = Modifier.fillMaxWidth())
                    }
                    if (recapDraft == null && !recapBusy && savedRecaps.isNotEmpty()) {
                        Text("Saved recaps", style = MaterialTheme.typography.titleSmall)
                        androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(180.dp)) {
                            items(savedRecaps.take(12), key = AnnotationEntity::id) { item ->
                                TextButton(onClick = { selectedSavedRecap = item }, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(item.selectedText ?: "Saved recap", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.note.orEmpty().take(140), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (recapDraft != null) TextButton(onClick = { onSaveRecap(recapDraft); showRecap = false }) { Text("Save recap") }
                else TextButton(enabled = !recapBusy, onClick = onGenerateRecap) { Text(if (savedRecaps.isEmpty()) "Create recap" else "New recap") }
            },
            dismissButton = { TextButton(onClick = { showRecap = false; onDismissRecapDraft() }) { Text("Close") } }
        )
    }
    if (showSleepTimer) {
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            title = { Text("Sleep timer") },
            text = { Text("Stop read-aloud after the selected time.") },
            confirmButton = {
                Row {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        TextButton(onClick = { onSetSleepTimer(minutes); showSleepTimer = false }) { Text("$minutes") }
                    }
                }
            },
            dismissButton = {
                Row {
                    if (sleepTimerMinutesRemaining != null) TextButton(onClick = { onSetSleepTimer(null); showSleepTimer = false }) { Text("Cancel timer") }
                    TextButton(onClick = { showSleepTimer = false }) { Text("Close") }
                }
            }
        )
    }
    selectedSavedRecap?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedSavedRecap = null },
            title = { Text(item.selectedText ?: "Saved recap") },
            text = { Text(item.note.orEmpty(), modifier = Modifier.fillMaxWidth().height(320.dp).verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { selectedSavedRecap = null }) { Text("Done") } }
        )
    }
    if (showTypography) {
        ReaderAppearanceDialog(
            preferences = preferences,
            onDismiss = { showTypography = false },
            onChange = onPreferencesChange,
            onSaveDefault = onSaveDefault,
            onResetAppearance = onResetAppearance,
            savedPresets = savedAppearancePresets,
            onApplyPreset = onApplyAppearancePreset,
            onSavePreset = onSaveAppearancePreset
        )
    }
    if (showContents) {
        val links = remember(tableOfContents) { flattenContents(tableOfContents) }
        AlertDialog(
            onDismissRequest = { showContents = false },
            title = { Text("Table of contents") },
            text = {
                if (links.isEmpty()) Text("This EPUB does not provide a table of contents.")
                else androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(380.dp)) {
                    items(links.size) { index ->
                        val item = links[index]
                        TextButton(onClick = { showContents = false; onGoToLink(item.link) }, modifier = Modifier.fillMaxWidth()) {
                            Text(item.link.title ?: "Untitled section", modifier = Modifier.fillMaxWidth().padding(start = (item.depth * 14).dp), maxLines = 2)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showContents = false }) { Text("Close") } }
        )
    }
    if (showPageJump) {
        AlertDialog(
            onDismissRequest = { showPageJump = false },
            title = { Text("Go to page") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (pageCount > 0) "Approximate position ${currentPage ?: 1} of $pageCount" else "Page positions are not available for this EPUB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pageQuery,
                        onValueChange = { pageQuery = it.filter(Char::isDigit).take(8) },
                        label = { Text("Page number") },
                        singleLine = true,
                        enabled = pageCount > 0
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = pageQuery.toIntOrNull() in 1..pageCount, onClick = {
                    pageQuery.toIntOrNull()?.let(onJumpToPage)
                    showPageJump = false
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { showPageJump = false }) { Text("Cancel") } }
        )
    }
    if (showSearch) {
        AlertDialog(
            onDismissRequest = { showSearch = false },
            title = { Text("Search this book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Find a word or phrase") },
                            singleLine = true
                        )
                        TextButton(enabled = searchQuery.isNotBlank() && !searching, onClick = {
                            searching = true
                            searchMessage = null
                            searchHits = emptyList()
                            onSearch(searchQuery.trim()) { hits, message -> searchHits = hits; searchMessage = message; searching = false }
                        }) { Text(if (searching) "…" else "Find") }
                    }
                    searchMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (searchHits.isEmpty() && searchMessage == null && !searching) Text("Search results will appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(290.dp)) {
                        items(searchHits) { hit ->
                            TextButton(onClick = { onGoToLocator(hit.locator); showSearch = false }) {
                                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                    Text(hit.locator.title ?: "Match", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(hit.excerpt, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSearch = false }) { Text("Close") } }
        )
    }
}

private data class ReaderSearchHit(val locator: Locator, val excerpt: String)

private suspend fun extractRecapDraft(
    publication: org.readium.r2.shared.publication.Publication,
    boundary: Locator
): String = withContext(Dispatchers.IO) {
    val orderedLinks = publication.readingOrder
    val boundaryIndex = orderedLinks.indexOfFirst { it.href.toString() == boundary.href.toString() }
    if (boundaryIndex < 0) error("Could not match the current reading position to this EPUB.")
    val chapterNotes = mutableListOf<Pair<String, String>>()
    for (index in 0..boundaryIndex) {
        val link = orderedLinks[index]
        val resource = publication.get(link) ?: continue
        val bytes = resource.read().getOrElse { continue }
        var plainText = Html.fromHtml(String(bytes, Charsets.UTF_8), Html.FROM_HTML_MODE_COMPACT)
            .toString().replace(Regex("\\s+"), " ").trim()
        if (index == boundaryIndex) {
            val fraction = boundary.locations.progression
            if (fraction == null || fraction <= 0.025) continue
            val cutoff = (plainText.length * fraction.coerceIn(0.0, 1.0)).toInt()
            val sentenceEnd = plainText.lastIndexOfAny(charArrayOf('.', '!', '?'), cutoff.coerceAtMost(plainText.lastIndex))
            plainText = if (sentenceEnd > 0) plainText.substring(0, sentenceEnd + 1)
            else plainText.substring(0, cutoff.coerceAtMost(plainText.length))
        }
        if (plainText.length < 120) continue
        val title = link.title?.trim().orEmpty().ifBlank { "Chapter ${index + 1}" }
        selectRecapSentences(plainText).forEach { sentence -> chapterNotes += title to sentence }
    }
    if (chapterNotes.isEmpty()) return@withContext ""
    val selected = if (chapterNotes.size <= 8) chapterNotes else {
        val step = (chapterNotes.size - 1).toDouble() / 7.0
        (0..7).map { chapterNotes[(it * step).toInt()] }
    }
    selected.distinct().joinToString("\n") { (chapter, sentence) -> "• $chapter — $sentence" }
}

private fun selectRecapSentences(text: String): List<String> {
    val sentences = Regex("(?<=[.!?])\\s+").split(text)
        .map { it.trim() }
        .filter { it.length in 55..360 && it.count(Char::isLetter) >= 35 }
    if (sentences.isEmpty()) return emptyList()
    val ignored = setOf("about", "after", "again", "also", "another", "because", "before", "being", "could", "every", "first", "found", "from", "have", "into", "just", "more", "other", "over", "said", "some", "than", "that", "their", "there", "these", "they", "this", "through", "under", "very", "were", "which", "while", "with", "would")
    val counts = sentences.flatMap { Regex("[\\p{L}]{4,}").findAll(it.lowercase()).map { match -> match.value } }
        .filterNot { it in ignored }.groupingBy { it }.eachCount()
    return sentences.withIndex()
        .map { (index, sentence) ->
            val words = Regex("[\\p{L}]{4,}").findAll(sentence.lowercase()).map { it.value }.filterNot { it in ignored }.toList()
            val score = words.sumOf { (counts[it] ?: 0).coerceAtMost(8) } / words.size.coerceAtLeast(1).toDouble() + (if (index == 0) 0.35 else 0.0)
            sentence to score
        }
        .sortedByDescending { it.second }
        .take(2)
        .sortedBy { sentences.indexOf(it.first) }
        .map { it.first }
}

private fun chunkSpeechText(text: String, maximumLength: Int = 3500): List<String> {
    val chunks = mutableListOf<String>()
    val current = StringBuilder()
    text.split(Regex("\\s+")).forEach { word ->
        if (current.isNotEmpty() && current.length + word.length + 1 > maximumLength) {
            chunks += current.toString()
            current.clear()
        }
        if (current.isNotEmpty()) current.append(' ')
        current.append(word)
    }
    if (current.isNotEmpty()) chunks += current.toString()
    return chunks
}

private data class SpeechSegment(val start: Int, val end: Int, val locator: Locator)

@Composable
private fun GlossaryDefinitionDialog(term: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var definition by remember(term) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(term) },
        text = { OutlinedTextField(value = definition, onValueChange = { definition = it }, label = { Text("Definition or note") }, minLines = 2) },
        confirmButton = { TextButton(onClick = { onSave(definition) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ReaderSettingsActionRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    detail: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        detail?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Divider(color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun ReaderMenuAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
    }
}

private data class ContentsEntry(val link: org.readium.r2.shared.publication.Link, val depth: Int)

private fun flattenContents(links: List<org.readium.r2.shared.publication.Link>, depth: Int = 0): List<ContentsEntry> =
    links.flatMap { link -> listOf(ContentsEntry(link, depth)) + flattenContents(link.children, depth + 1) }

@Composable
private fun ReaderAppearanceDialog(
    preferences: EpubPreferences,
    onDismiss: () -> Unit,
    onChange: (EpubPreferences) -> Unit,
    onSaveDefault: () -> Unit,
    onResetAppearance: () -> Unit,
    savedPresets: Map<String, EpubPreferences>,
    onApplyPreset: (String) -> Unit,
    onSavePreset: (String) -> Unit
) {
    var presetName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reading appearance") },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Reading presets", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Classic", "Large", "Compact", "Night").forEach { preset ->
                            TextButton(onClick = { onChange(readerPreset(preferences, preset)) }) { Text(preset) }
                        }
                    }
                    if (savedPresets.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            savedPresets.keys.sorted().forEach { name ->
                                TextButton(onClick = { onApplyPreset(name) }) { Text(name, maxLines = 1) }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = presetName, onValueChange = { presetName = it.take(32) }, modifier = Modifier.weight(1f), label = { Text("Save current preset") }, singleLine = true)
                        TextButton(enabled = presetName.isNotBlank(), onClick = { onSavePreset(presetName); presetName = "" }) { Text("Save") }
                    }
                }
                item {
                    Text("Page style", style = MaterialTheme.typography.titleSmall)
                    Text("Choose a comfortable page and text color.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        readerPageStyles.forEach { style ->
                            val selected = preferences.backgroundColor?.int?.let { it == style.background }
                                ?: (style.label == defaultReaderStyleLabel(preferences.theme))
                            Card(
                                modifier = Modifier.width(62.dp).clickable {
                                    onChange(preferences.copy(
                                        theme = style.theme,
                                        backgroundColor = ReadiumColor(style.background),
                                        textColor = ReadiumColor(style.foreground),
                                        publisherStyles = false
                                    ))
                                },
                                shape = RoundedCornerShape(5.dp),
                                colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                        color = Color(style.background),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text("Aa", modifier = Modifier.padding(top = 6.dp), color = Color(style.foreground), style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    }
                                    Text(style.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                item {
                    val selectedStyle = preferences.backgroundColor?.int?.let { background -> readerPageStyles.firstOrNull { it.background == background } }
                        ?: readerPageStyles.first { it.label == defaultReaderStyleLabel(preferences.theme) }
                    val textTones = if (selectedStyle.background.isDarkColor()) {
                        listOf("Soft" to 0xFFB8B4AA.toInt(), "Bright" to 0xFFE4E2DC.toInt(), "Silver" to 0xFF8E8E93.toInt())
                    } else {
                        listOf("Ink" to 0xFF292722.toInt(), "Warm" to 0xFF514538.toInt(), "Soft" to 0xFF44434A.toInt())
                    }
                    Text("Text color", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        textTones.forEach { (label, color) ->
                            Column(
                                modifier = Modifier.clickable { onChange(preferences.copy(textColor = ReadiumColor(color), publisherStyles = false)) }.padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    modifier = Modifier.size(28.dp),
                                    color = Color(color),
                                    shape = RoundedCornerShape(50),
                                    border = androidx.compose.foundation.BorderStroke(2.dp, if (preferences.textColor?.int == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                ) {}
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                item {
                    Text("Text size · ${((preferences.fontSize ?: 1.0) * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onChange(preferences.copy(fontSize = ((preferences.fontSize ?: 1.0) - 0.1).coerceAtLeast(0.7), publisherStyles = false)) }) { Text("A−") }
                        Slider(
                            value = (preferences.fontSize ?: 1.0).toFloat().coerceIn(0.7f, 2.0f),
                            onValueChange = { onChange(preferences.copy(fontSize = it.toDouble(), publisherStyles = false)) },
                            valueRange = 0.7f..2.0f,
                            steps = 12,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onChange(preferences.copy(fontSize = ((preferences.fontSize ?: 1.0) + 0.1).coerceAtMost(2.0), publisherStyles = false)) }) { Text("A+") }
                    }
                }
                item {
                    Text("Font", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Serif" to FontFamily.SERIF, "Sans" to FontFamily.SANS_SERIF, "Dyslexic" to FontFamily.OPEN_DYSLEXIC).forEach { (label, family) ->
                            val selected = preferences.fontFamily == family
                            TextButton(onClick = { onChange(preferences.copy(fontFamily = family, publisherStyles = false)) }) { Text(if (selected) "✓ $label" else label) }
                        }
                    }
                }
                item {
                    Text("Line spacing · ${"%.1f".format(preferences.lineHeight ?: 1.4)}×", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = (preferences.lineHeight ?: 1.4).toFloat().coerceIn(1.0f, 2.0f),
                        onValueChange = { onChange(preferences.copy(lineHeight = it.toDouble(), publisherStyles = false)) },
                        valueRange = 1.0f..2.0f,
                        steps = 9
                    )
                }
                item {
                    Text("Page margins · ${"%.1f".format(preferences.pageMargins ?: 1.0)}×", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = (preferences.pageMargins ?: 1.0).toFloat().coerceIn(0.5f, 2.0f),
                        onValueChange = { onChange(preferences.copy(pageMargins = it.toDouble(), publisherStyles = false)) },
                        valueRange = 0.5f..2.0f,
                        steps = 9
                    )
                }
                item {
                    Text("Paragraph spacing · ${"%.1f".format(preferences.paragraphSpacing ?: 0.5)}×", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = (preferences.paragraphSpacing ?: 0.5).toFloat().coerceIn(0f, 1.5f),
                        onValueChange = { onChange(preferences.copy(paragraphSpacing = it.toDouble(), publisherStyles = false)) },
                        valueRange = 0f..1.5f,
                        steps = 5
                    )
                }
                item {
                    Text("Paragraph indent · ${"%.1f".format(preferences.paragraphIndent ?: 1.0)}×", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = (preferences.paragraphIndent ?: 1.0).toFloat().coerceIn(0f, 2f),
                        onValueChange = { onChange(preferences.copy(paragraphIndent = it.toDouble(), publisherStyles = false)) },
                        valueRange = 0f..2f,
                        steps = 7
                    )
                }
                item {
                    Text("Letter spacing · ${"%.2f".format(preferences.letterSpacing ?: 0.0)}em", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = (preferences.letterSpacing ?: 0.0).toFloat().coerceIn(0f, 0.12f),
                        onValueChange = { onChange(preferences.copy(letterSpacing = it.toDouble(), publisherStyles = false)) },
                        valueRange = 0f..0.12f,
                        steps = 5
                    )
                }
                item {
                    Text("Text weight · ${((preferences.fontWeight ?: 400.0)).toInt()}", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = (preferences.fontWeight ?: 400.0).toFloat().coerceIn(300f, 700f),
                        onValueChange = { onChange(preferences.copy(fontWeight = it.toDouble(), publisherStyles = false)) },
                        valueRange = 300f..700f,
                        steps = 3
                    )
                }
                item {
                    Text("Alignment", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Default" to null, "Left" to TextAlign.LEFT, "Justify" to TextAlign.JUSTIFY).forEach { (label, alignment) ->
                            TextButton(onClick = { onChange(preferences.copy(textAlign = alignment, publisherStyles = false)) }) { Text(if (preferences.textAlign == alignment) "✓ $label" else label) }
                        }
                    }
                }
                item {
                    Text("Formatting", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { onChange(preferences.copy(publisherStyles = preferences.publisherStyles != true)) }) {
                        Text(if (preferences.publisherStyles == false) "Use publisher formatting" else "Use reader formatting")
                    }
                    Text("Reader formatting lets these choices override styles defined by the book.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = onResetAppearance) { Text("Reset this book") }
                        TextButton(onClick = onSaveDefault) { Text("Set as new-book default") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

private fun readerPreset(current: EpubPreferences, name: String): EpubPreferences {
    val (style, size, lineHeight, margins, font) = when (name) {
        "Large" -> listOf("Cream", 1.35, 1.6, 1.2, FontFamily.SERIF)
        "Compact" -> listOf("Paper", 0.95, 1.2, 0.8, FontFamily.SANS_SERIF)
        "Night" -> listOf("Night Charcoal", 1.0, 1.5, 1.0, FontFamily.SERIF)
        else -> listOf("Paper", 1.0, 1.5, 1.0, FontFamily.SERIF)
    }
    val pageStyle = readerPageStyles.first { it.label == style }
    return current.copy(
        theme = pageStyle.theme,
        backgroundColor = ReadiumColor(pageStyle.background),
        textColor = ReadiumColor(pageStyle.foreground),
        fontSize = size as Double,
        lineHeight = lineHeight as Double,
        pageMargins = margins as Double,
        fontFamily = font as FontFamily,
        publisherStyles = false
    )
}

private fun loadAppearancePresets(json: String?, serializer: EpubPreferencesSerializer): Map<String, EpubPreferences> {
    val root = runCatching { JSONObject(json ?: "{}") }.getOrNull() ?: return emptyMap()
    val result = linkedMapOf<String, EpubPreferences>()
    val keys = root.keys()
    while (keys.hasNext()) {
        val name = keys.next()
        root.optString(name).takeIf(String::isNotBlank)?.let { encoded ->
            runCatching { serializer.deserialize(encoded) }.getOrNull()?.let { result[name] = it }
        }
    }
    return result
}

private fun serializeAppearancePresets(presets: Map<String, EpubPreferences>, serializer: EpubPreferencesSerializer): String {
    val json = JSONObject()
    presets.toSortedMap().forEach { (name, preferences) -> json.put(name, serializer.serialize(preferences)) }
    return json.toString()
}

private data class ReaderPageStyle(val label: String, val theme: Theme, val background: Int, val foreground: Int)

private val readerPageStyles = listOf(
    ReaderPageStyle("Paper", Theme.LIGHT, 0xFFFFFEFC.toInt(), 0xFF292722.toInt()),
    ReaderPageStyle("Cream", Theme.SEPIA, 0xFFF4E9D5.toInt(), 0xFF3D3328.toInt()),
    ReaderPageStyle("Sage", Theme.LIGHT, 0xFFE7E4DC.toInt(), 0xFF302E29.toInt()),
    ReaderPageStyle("Dim", Theme.DARK, 0xFF222225.toInt(), 0xFFE4E4E7.toInt()),
    ReaderPageStyle("Night Charcoal", Theme.DARK, 0xFF1A1A1C.toInt(), 0xFFD4D2CC.toInt()),
    ReaderPageStyle("OLED", Theme.DARK, 0xFF000000.toInt(), 0xFFE3E1D9.toInt())
)

private fun defaultReaderStyleLabel(theme: Theme?): String = when (theme) {
    Theme.SEPIA -> "Cream"
    Theme.DARK -> "Night Charcoal"
    else -> "Paper"
}

private fun Int.isDarkColor(): Boolean = {
    val red = (this shr 16 and 0xFF) / 255.0
    val green = (this shr 8 and 0xFF) / 255.0
    val blue = (this and 0xFF) / 255.0
    0.2126 * red + 0.7152 * green + 0.0722 * blue < 0.35
}()
