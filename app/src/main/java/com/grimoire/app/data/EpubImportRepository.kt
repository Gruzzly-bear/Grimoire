package com.grimoire.app.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.cover
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.toAbsoluteUrl
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

data class ImportReport(
    val added: Int,
    val duplicates: Int,
    val failed: List<String>,
    val refreshedCovers: Int = 0
)

data class ImportProgress(val stage: String, val completed: Int = 0, val total: Int? = null, val currentFile: String? = null)
data class SeriesScanReport(val scanned: Int, val assigned: Int, val normalized: Int, val alreadySet: Int, val noMatch: Int, val failed: Int)
data class MetadataFieldChange(val field: String, val before: String?, val after: String)
data class MetadataRepairItem(val bookId: String, val title: String, val fallbackTitle: String, val fallbackAuthors: String, val updated: BookEntity, val replaceGenre: Boolean, val replaceTags: Boolean, val changes: List<MetadataFieldChange>)
data class MetadataRepairReport(val checked: Int, val unchanged: Int, val failed: Int, val questionable: Int, val noSeriesData: Int, val noGenreData: Int, val items: List<MetadataRepairItem>)

class EpubImportRepository(context: Context, private val books: BookDao, private val folders: ScannedFolderDao) {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    fun observeBooks(): Flow<List<BookEntity>> = books.observeAll()

    suspend fun importDocuments(uris: List<Uri>, onProgress: (ImportProgress) -> Unit = {}): ImportReport = withContext(Dispatchers.IO) {
        importCandidates(uris.map { ImportCandidate(it, displayName(resolver, it) ?: "selected.epub", null) }, onProgress)
    }

    suspend fun importTree(treeUri: Uri, onProgress: (ImportProgress) -> Unit = {}): ImportReport = withContext(Dispatchers.IO) {
        takePersistentReadGrant(treeUri)
        folders.save(ScannedFolderEntity(treeUri.toString(), folderName(treeUri), System.currentTimeMillis()))
        onProgress(ImportProgress("Scanning folders"))
        val files = listEpubsInTree(resolver, treeUri) { visited -> onProgress(ImportProgress("Scanning folders", completed = visited)) }
        importCandidates(files.map { (uri, name) -> ImportCandidate(uri, name, treeUri.toString()) }, onProgress)
    }

    suspend fun relink(bookId: String, uri: Uri) = withContext(Dispatchers.IO) {
        val book = books.findById(bookId) ?: error("This book is no longer in your library")
        takePersistentReadGrant(uri)
        val name = displayName(resolver, uri) ?: "selected.epub"
        check(name.endsWith(".epub", ignoreCase = true)) { "Choose an EPUB file" }
        val hash = contentHash(uri)
        val otherBook = books.findByHash(hash)
        check(otherBook == null || otherBook.id == book.id) { "This EPUB is already in your library" }
        val publication = openPublication(uri, allowUserInteraction = false)
        val series = SeriesMetadataResolver.fromReadium(publication.metadata)
            ?: SeriesMetadataResolver.infer(publication.metadata.title ?: book.title, name, publication.metadata.authors.joinToString("; ") { it.name })
        val universe = books.findUniverseForSeries(series?.name.orEmpty())
            ?: UniverseMetadataResolver.classify(
                publication.metadata.title ?: book.title,
                series?.name,
                publication.metadata.authors.joinToString("; ") { it.name } + "; " + book.authors,
                publication.metadata.publishers.joinToString("; ") { it.name } + "; " + book.publisher.orEmpty()
            )?.universe
        val subjectOrganization = SubjectMetadataResolver.fromSubjects(publication.metadata.subjects)
        val coverPath = saveCover(book.id, publication.cover())
        books.updateSource(
            id = book.id,
            sourceUri = uri.toString(),
            sourceTreeUri = null,
            displayName = name,
            title = publication.metadata.title?.takeIf(String::isNotBlank) ?: name,
            authors = publication.metadata.authors.joinToString("; ") { it.name },
            coverPath = coverPath,
            contentHash = hash,
            publisher = publication.metadata.publishers.joinToString("; ") { it.name }.ifBlank { null },
            published = publication.metadata.published?.toString(),
            language = publication.metadata.languages.joinToString(", ").ifBlank { null },
            description = publication.metadata.description,
            identifier = publication.metadata.identifier,
            series = series?.name,
            seriesIndex = series?.index,
            universe = universe,
            genre = SubjectMetadataResolver.inferGenre(subjectOrganization.tags + listOf(publication.metadata.title ?: book.title) + listOfNotNull(series?.name)) ?: subjectOrganization.genre,
            tags = SubjectMetadataResolver.withBuiltInLitRpgTag(subjectOrganization.tags, publication.metadata.title ?: book.title, series?.name).joinToString(", ").ifBlank { null }
        )
    }

    private suspend fun importCandidates(candidates: List<ImportCandidate>, onProgress: (ImportProgress) -> Unit): ImportReport {
        var added = 0
        var duplicates = 0
        var refreshedCovers = 0
        val failed = mutableListOf<String>()
        onProgress(ImportProgress(if (candidates.isEmpty()) "No EPUB files found" else "Found ${candidates.size} EPUBs", total = candidates.size))
        candidates.forEachIndexed { index, candidate ->
            currentCoroutineContext().ensureActive()
            onProgress(ImportProgress("Checking EPUBs", index + 1, candidates.size, candidate.name))
            if (!candidate.name.endsWith(".epub", ignoreCase = true)) return@forEachIndexed
            try {
                if (candidate.treeUri == null) takePersistentReadGrant(candidate.uri)
                when (importOne(candidate)) {
                    ImportResult.Added -> added++
                    ImportResult.Duplicate -> duplicates++
                    ImportResult.Refreshed -> refreshedCovers++
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                failed += "${candidate.name}: ${error.message ?: "could not register EPUB"}"
            }
        }
        return ImportReport(added, duplicates, failed, refreshedCovers)
    }

    private suspend fun importOne(candidate: ImportCandidate): ImportResult {
        books.findBySourceUri(candidate.uri.toString())?.let { existing ->
            return if (restoreMissingCover(existing, candidate)) ImportResult.Refreshed else ImportResult.Duplicate
        }
        val hash = contentHash(candidate.uri)
        books.findByHash(hash)?.let { existing ->
            return if (restoreMissingCover(existing, candidate)) ImportResult.Refreshed else ImportResult.Duplicate
        }
        val publication = openPublication(candidate.uri, allowUserInteraction = false)
        val name = candidate.name
        val title = publication.metadata.title?.takeIf(String::isNotBlank) ?: name
        val authors = publication.metadata.authors.joinToString("; ") { it.name }
        val series = SeriesMetadataResolver.fromReadium(publication.metadata)
            ?: SeriesMetadataResolver.infer(title, name, authors)
        val universe = books.findUniverseForSeries(series?.name.orEmpty())
            ?: UniverseMetadataResolver.classify(
                title,
                series?.name,
                publication.metadata.authors.joinToString("; ") { it.name },
                publication.metadata.publishers.joinToString("; ") { it.name }
            )?.universe
        val subjectOrganization = SubjectMetadataResolver.fromSubjects(publication.metadata.subjects)
        val id = UUID.randomUUID().toString()
        val coverPath = saveCover(id, publication.cover())
        try {
            books.insert(
                BookEntity(
                    id = id,
                    title = title,
                    authors = authors,
                    coverPath = coverPath,
                    sourceUri = candidate.uri.toString(),
                    sourceTreeUri = candidate.treeUri,
                    sourceDisplayName = name,
                    filePath = "",
                    contentHash = hash,
                    importedAt = System.currentTimeMillis(),
                    publisher = publication.metadata.publishers.joinToString("; ") { it.name }.ifBlank { null },
                    published = publication.metadata.published?.toString(),
                    language = publication.metadata.languages.joinToString(", ").ifBlank { null },
                    description = publication.metadata.description,
                    identifier = publication.metadata.identifier,
                    series = series?.name,
                    seriesIndex = series?.index,
                    universe = universe,
                    genre = SubjectMetadataResolver.inferGenre(subjectOrganization.tags + listOf(title) + listOfNotNull(series?.name)) ?: subjectOrganization.genre,
                    tags = SubjectMetadataResolver.withBuiltInLitRpgTag(subjectOrganization.tags, title, series?.name).joinToString(", ").ifBlank { null }
                )
            )
        } catch (error: Exception) {
            coverPath?.let { File(it).delete() }
            throw error
        }
        return ImportResult.Added
    }

    private suspend fun restoreMissingCover(book: BookEntity, candidate: ImportCandidate): Boolean {
        if (book.coverPath?.let(::File)?.isFile == true) return false
        val publication = openPublication(candidate.uri, allowUserInteraction = false)
        val coverPath = saveCover(book.id, publication.cover())
        books.restoreSourceAndCover(book.id, candidate.uri.toString(), candidate.treeUri, candidate.name, coverPath)
        return coverPath != null
    }

    suspend fun scanForSeries(onProgress: (ImportProgress) -> Unit = {}): SeriesScanReport = withContext(Dispatchers.IO) {
        val library = books.allForBackup()
        var assigned = 0
        var normalized = 0
        var alreadySet = 0
        var noMatch = 0
        var failed = 0
        onProgress(ImportProgress("Checking series information", total = library.size))
        library.forEachIndexed { index, book ->
            currentCoroutineContext().ensureActive()
            onProgress(ImportProgress("Checking series information", index + 1, library.size, book.title))
            try {
                val publication = openBookPublication(book)
                val title = publication.metadata.title?.takeIf(String::isNotBlank) ?: book.title
                val authors = publication.metadata.authors.joinToString("; ") { it.name }.ifBlank { book.authors }
                val knownTitleMatch = SeriesMetadataResolver.inferKnownSeries(title, authors)
                val embedded = SeriesMetadataResolver.fromReadium(publication.metadata)
                    ?.takeUnless { SeriesMetadataResolver.isPlaceholderSeries(it.name) }
                val inferred = SeriesMetadataResolver.infer(title, book.sourceDisplayName, authors)
                    ?.takeUnless { SeriesMetadataResolver.isPlaceholderSeries(it.name) }
                val suggested = knownTitleMatch ?: embedded ?: inferred
                val current = book.series?.takeIf(String::isNotBlank)
                val placeholderCurrent = SeriesMetadataResolver.isPlaceholderSeries(current)
                val currentCanonical = SeriesMetadataResolver.canonicalSeriesName(current, authors)
                val canonicalizeCurrent = current != null && currentCanonical != null &&
                    SeriesMetadataResolver.normalizeIdentity(current) != SeriesMetadataResolver.normalizeIdentity(currentCanonical)
                val titleWasUsedAsSeries = current != null &&
                    SeriesMetadataResolver.normalizeIdentity(current) == SeriesMetadataResolver.normalizeIdentity(title)
                val replaceSingletonWithKnown = titleWasUsedAsSeries && knownTitleMatch != null &&
                    SeriesMetadataResolver.normalizeIdentity(current) != SeriesMetadataResolver.normalizeIdentity(knownTitleMatch.name)
                val target = when {
                    current == null -> suggested?.name
                    placeholderCurrent -> suggested?.name
                    replaceSingletonWithKnown -> knownTitleMatch?.name
                    canonicalizeCurrent -> currentCanonical
                    else -> null
                }
                if (target == null) {
                    if (current != null) alreadySet++ else noMatch++
                } else if (current == null) {
                    books.updateSeriesCanonical(book.id, target, suggested?.index)
                    assigned++
                } else if (SeriesMetadataResolver.normalizeIdentity(target) != SeriesMetadataResolver.normalizeIdentity(current)) {
                    books.updateSeriesCanonical(book.id, target, suggested?.index ?: knownTitleMatch?.index)
                    normalized++
                } else {
                    alreadySet++
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed++
            }
        }
        SeriesScanReport(library.size, assigned, normalized, alreadySet, noMatch, failed)
    }

    suspend fun previewMetadataRepairs(onProgress: (ImportProgress) -> Unit = {}): MetadataRepairReport = withContext(Dispatchers.IO) {
        val library = books.allForBackup()
        val savedUniverseBySeries = library.asSequence()
            .filter { !it.series.isNullOrBlank() && !it.universe.isNullOrBlank() }
            .associate { SeriesMetadataResolver.seriesKey(it.series, it.authors).orEmpty() to it.universe!! }
        val suggestions = mutableListOf<MetadataRepairItem>()
        var unchanged = 0
        var failed = 0
        var questionable = 0
        var noSeriesData = 0
        var noGenreData = 0
        onProgress(ImportProgress("Reading embedded book details", total = library.size))
        library.forEachIndexed { index, book ->
            currentCoroutineContext().ensureActive()
            onProgress(ImportProgress("Reading embedded book details", index + 1, library.size, book.title))
            try {
                val metadata = openBookPublication(book).metadata
                val embeddedTitle = metadata.title?.trim()?.takeIf(String::isNotBlank)
                val sourceTitle = (book.sourceDisplayName ?: book.filePath.substringAfterLast('/').substringAfterLast('\\'))
                    .substringBeforeLast('.', missingDelimiterValue = "").trim()
                val replaceFallbackTitle = embeddedTitle != null && sourceTitle.isNotBlank() && book.title.trim().equals(sourceTitle, ignoreCase = true) &&
                    SeriesMetadataResolver.normalizeIdentity(embeddedTitle) != SeriesMetadataResolver.normalizeIdentity(book.title)
                val embeddedSeries = SeriesMetadataResolver.fromReadium(metadata)
                    ?.takeUnless { SeriesMetadataResolver.isPlaceholderSeries(it.name) }
                val knownTitleMatch = SeriesMetadataResolver.inferKnownSeries(
                    embeddedTitle ?: book.title,
                    metadata.authors.joinToString("; ") { it.name }.ifBlank { book.authors }
                )
                val existingCanonicalName = SeriesMetadataResolver.canonicalSeriesName(book.series, book.authors)
                val placeholderSeries = SeriesMetadataResolver.isPlaceholderSeries(book.series)
                val existingNeedsNormalization = !book.series.isNullOrBlank() && existingCanonicalName != null &&
                    SeriesMetadataResolver.normalizeIdentity(existingCanonicalName) != SeriesMetadataResolver.normalizeIdentity(book.series)
                val existingNumberedIndex = book.series?.let { SeriesMetadataResolver.infer(it)?.index }
                val existingCanonicalSeries = if (existingNeedsNormalization) SeriesMetadata(existingCanonicalName!!, existingNumberedIndex) else null
                val rawSeries = knownTitleMatch ?: embeddedSeries ?: existingCanonicalSeries
                    ?: SeriesMetadataResolver.infer(embeddedTitle ?: book.title, book.sourceDisplayName, metadata.authors.joinToString("; ") { it.name })
                val resolvedSeries = rawSeries?.takeIf { isSafeSeries(it, embeddedTitle ?: book.title) }
                if ((book.series.isNullOrBlank() || placeholderSeries) && resolvedSeries == null) noSeriesData++
                val rawAuthors = metadata.authors.map { it.name.trim() }.filter(String::isNotBlank)
                val safeAuthors = rawAuthors.filter { isSafeAuthor(it, embeddedTitle ?: book.title) }.distinctBy { SeriesMetadataResolver.normalizeIdentity(it) }
                val authors = safeAuthors.joinToString("; ")
                val replaceUnreliableAuthor = !book.authors.isBlank() && !isSafeAuthor(book.authors, book.title) && authors.isNotBlank() &&
                    SeriesMetadataResolver.normalizeIdentity(book.authors) != SeriesMetadataResolver.normalizeIdentity(authors)
                val needsAuthor = book.authors.isBlank() || replaceUnreliableAuthor
                var questionableBook = needsAuthor && rawAuthors.isNotEmpty() && safeAuthors.isEmpty()
                if (rawSeries != null && resolvedSeries == null && book.series.isNullOrBlank()) questionableBook = true
                if (questionableBook) questionable++
                val publisher = metadata.publishers.joinToString("; ") { it.name.trim() }.trim().takeIf(String::isNotBlank)
                val published = metadata.published?.toString()?.takeIf(String::isNotBlank)
                val language = metadata.languages.joinToString(", ").trim().takeIf(String::isNotBlank)
                val description = metadata.description?.trim()?.takeIf(String::isNotBlank)
                val identifier = metadata.identifier?.trim()?.takeIf(String::isNotBlank)
                val universeMatch = if (book.universe.isNullOrBlank()) {
                    UniverseMetadataResolver.classify(
                        embeddedTitle ?: book.title,
                        resolvedSeries?.name ?: book.series,
                        metadata.authors.joinToString("; ") { it.name } + "; " + book.authors,
                        metadata.publishers.joinToString("; ") { it.name } + "; " + book.publisher.orEmpty()
                    ) ?: savedUniverseBySeries[SeriesMetadataResolver.seriesKey(resolvedSeries?.name ?: book.series, book.authors).orEmpty()]?.let {
                        UniverseClassification(it, 75, listOf("previously assigned series"))
                    }
                } else null
                val inferredUniverse = universeMatch?.universe
                val subjects = SubjectMetadataResolver.fromSubjects(metadata.subjects)
                val existingTags = book.tags.orEmpty().split(',').map(String::trim).filter(String::isNotBlank)
                val confirmedLitRpg = SubjectMetadataResolver.isKnownLitRpgTitleOrSeries(embeddedTitle ?: book.title, resolvedSeries?.name ?: book.series)
                val genreTags = existingTags.filterNot { !confirmedLitRpg && SubjectMetadataResolver.canonicalGenre(it) == "LitRPG" }
                val inferredGenre = SubjectMetadataResolver.inferGenre(subjects.tags + genreTags + listOfNotNull(embeddedTitle, book.title, resolvedSeries?.name ?: book.series))
                val existingGenre = SubjectMetadataResolver.canonicalGenre(book.genre)
                val upgradeToSpecificGenre = existingGenre in setOf("Fantasy", "Sci-fi") && SubjectMetadataResolver.isSpecificFantasyGenre(inferredGenre)
                val correctStaleLitRpg = existingGenre == "LitRPG" && !confirmedLitRpg && inferredGenre != null && inferredGenre != "LitRPG"
                val genre = if (inferredGenre != null && (book.genre.isNullOrBlank() || upgradeToSpecificGenre || correctStaleLitRpg)) inferredGenre else existingGenre
                val replaceGenre = genre != null && genre != book.genre
                val mergedTags = SubjectMetadataResolver.withBuiltInLitRpgTag(existingTags + subjects.tags, embeddedTitle, book.title, book.series)
                val tags = mergedTags.joinToString(", ").ifBlank { null }
                val replaceTags = tags != book.tags
                if (genre == null) noGenreData++
                val normalizeExistingSeries = existingNeedsNormalization && !placeholderSeries && existingCanonicalSeries != null && resolvedSeries != null &&
                    (embeddedSeries == null || SeriesMetadataResolver.seriesKey(embeddedSeries.name) == SeriesMetadataResolver.seriesKey(existingCanonicalSeries.name))
                val replacePlaceholderWithMatch = placeholderSeries && resolvedSeries != null
                val removeUnmatchedPlaceholder = placeholderSeries && resolvedSeries == null
                val replaceWithKnownTitleMatch = knownTitleMatch != null && !placeholderSeries && !book.series.isNullOrBlank() &&
                    SeriesMetadataResolver.normalizeIdentity(book.series) == SeriesMetadataResolver.normalizeIdentity(book.title) &&
                    SeriesMetadataResolver.normalizeIdentity(existingCanonicalName.orEmpty()) != SeriesMetadataResolver.normalizeIdentity(knownTitleMatch.name)
                val finalSeriesName = when {
                    replaceWithKnownTitleMatch -> knownTitleMatch?.name
                    normalizeExistingSeries -> existingCanonicalSeries?.name
                    replacePlaceholderWithMatch -> resolvedSeries?.name
                    removeUnmatchedPlaceholder -> null
                    else -> resolvedSeries?.name
                }
                val useSeries = (book.series.isNullOrBlank() && resolvedSeries != null) || normalizeExistingSeries || replacePlaceholderWithMatch || removeUnmatchedPlaceholder || replaceWithKnownTitleMatch
                val useSeriesIndex = resolvedSeries?.index != null &&
                    (book.seriesIndex.isNullOrBlank() || placeholderSeries || replaceWithKnownTitleMatch) &&
                    (useSeries || SeriesMetadataResolver.seriesKey(book.series, book.authors) == SeriesMetadataResolver.seriesKey(resolvedSeries.name, book.authors))
                val changes = buildList {
                    if (replaceFallbackTitle) add(MetadataFieldChange("Title", book.title, embeddedTitle!!))
                    if (needsAuthor && authors.isNotBlank()) add(MetadataFieldChange("Author", book.authors.takeIf(String::isNotBlank), authors))
                    if (book.publisher.isNullOrBlank() && publisher != null) add(MetadataFieldChange("Publisher", null, publisher))
                    if (book.published.isNullOrBlank() && published != null) add(MetadataFieldChange("Publication date", null, published))
                    if (book.language.isNullOrBlank() && language != null) add(MetadataFieldChange("Language", null, language))
                    if (book.description.isNullOrBlank() && description != null) add(MetadataFieldChange("Description", null, description.take(100) + if (description.length > 100) "…" else ""))
                    if (book.identifier.isNullOrBlank() && identifier != null) add(MetadataFieldChange("Identifier", null, identifier))
                    if (useSeries) add(MetadataFieldChange("Series", book.series?.takeIf(String::isNotBlank), finalSeriesName ?: "Not set (placeholder removed)"))
                    if (useSeriesIndex) add(MetadataFieldChange("Series number", null, resolvedSeries!!.index!!))
                    if (inferredUniverse != null) add(MetadataFieldChange("Universe", null, "$inferredUniverse · ${universeMatch?.evidence?.joinToString(" + ")} match"))
                    if (replaceGenre && genre != null) add(MetadataFieldChange("Genre", book.genre?.takeIf(String::isNotBlank), genre))
                    if (replaceTags && tags != null) add(MetadataFieldChange("Tags", book.tags?.takeIf(String::isNotBlank), tags))
                }
                if (changes.isEmpty()) {
                    unchanged++
                } else {
                    suggestions += MetadataRepairItem(
                        bookId = book.id,
                        title = book.title,
                        fallbackTitle = sourceTitle,
                        fallbackAuthors = book.authors,
                        replaceGenre = replaceGenre,
                        replaceTags = replaceTags,
                        updated = book.copy(
                            title = if (replaceFallbackTitle) embeddedTitle!! else book.title,
                            authors = if (needsAuthor && authors.isNotBlank()) authors else book.authors,
                            publisher = book.publisher?.takeIf(String::isNotBlank) ?: publisher,
                            published = book.published?.takeIf(String::isNotBlank) ?: published,
                            language = book.language?.takeIf(String::isNotBlank) ?: language,
                            description = book.description?.takeIf(String::isNotBlank) ?: description,
                            identifier = book.identifier?.takeIf(String::isNotBlank) ?: identifier,
                            series = if (useSeries) finalSeriesName else book.series,
                            seriesIndex = if (useSeriesIndex) resolvedSeries?.index else book.seriesIndex,
                            universe = inferredUniverse ?: book.universe,
                            genre = if (replaceGenre) genre else book.genre,
                            tags = if (replaceTags) tags else book.tags
                        ),
                        changes = changes
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed++
            }
        }
        MetadataRepairReport(checked = library.size, unchanged = unchanged, failed = failed, questionable = questionable, noSeriesData = noSeriesData, noGenreData = noGenreData, items = suggestions)
    }

    suspend fun applyMetadataRepairs(report: MetadataRepairReport): Int = withContext(Dispatchers.IO) {
        report.items.forEach { item ->
            currentCoroutineContext().ensureActive()
            val book = item.updated
            books.applyMetadataRepair(item.bookId, item.fallbackTitle, item.fallbackAuthors, book.title, book.authors, book.publisher, book.published, book.language, book.description, book.identifier, book.series, book.seriesIndex, book.genre, book.tags, book.universe, item.replaceGenre, item.replaceTags)
        }
        report.items.size
    }

    private fun isSafeAuthor(author: String, title: String): Boolean {
        val normalized = SeriesMetadataResolver.normalizeIdentity(author)
        if (normalized.length < 2 || normalized.length > 100) return false
        if (normalized in setOf("unknown", "unknown author", "anonymous", "n a", "none", "null", "undefined", "various", "various authors")) return false
        if (author.contains(Regex("https?://|www\\.|[/\\\\]"))) return false
        if (SeriesMetadataResolver.normalizeIdentity(title) == normalized) return false
        if (author.count { it.isLetter() } < 2) return false
        return true
    }

    private fun isSafeSeries(series: SeriesMetadata, title: String): Boolean {
        val normalized = SeriesMetadataResolver.normalizeIdentity(series.name)
        if (normalized.length < 2 || normalized.length > 100) return false
        if (SeriesMetadataResolver.isPlaceholderSeries(series.name) || normalized in setOf("none", "null", "undefined", "volume", "chapter", "episode", "part")) return false
        if (normalized == SeriesMetadataResolver.normalizeIdentity(title)) return false
        if (series.index != null && !series.index.matches(Regex("\\d{1,3}(?:\\.\\d+)?"))) return false
        return true
    }

    private suspend fun openBookPublication(book: BookEntity): Publication {
        val httpClient = DefaultHttpClient()
        val assetRetriever = AssetRetriever(resolver, httpClient)
        val asset = if (!book.sourceUri.isNullOrBlank()) {
            val url = Uri.parse(book.sourceUri).toAbsoluteUrl() ?: error("The saved EPUB location is unavailable")
            assetRetriever.retrieve(url).getOrElse { error("Could not read saved EPUB: $it") }
        } else {
            val file = File(book.filePath)
            check(file.isFile) { "The saved EPUB file is unavailable" }
            assetRetriever.retrieve(file).getOrElse { error("Could not read saved EPUB: $it") }
        }
        val parser = DefaultPublicationParser(appContext, httpClient, assetRetriever, pdfFactory = null)
        return PublicationOpener(parser).open(asset, allowUserInteraction = false)
            .getOrElse { error("Could not parse saved EPUB: $it") }
    }

    private suspend fun contentHash(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = resolver.openInputStream(uri) ?: error("The selected EPUB is no longer available")
        input.use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = stream.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private suspend fun openPublication(uri: Uri, allowUserInteraction: Boolean): Publication {
        val httpClient = DefaultHttpClient()
        val assetRetriever = AssetRetriever(resolver, httpClient)
        val url = uri.toAbsoluteUrl() ?: error("The selected document does not have a usable location")
        val asset = assetRetriever.retrieve(url).getOrElse { error("Not a readable EPUB: $it") }
        val parser = DefaultPublicationParser(appContext, httpClient, assetRetriever, pdfFactory = null)
        return PublicationOpener(parser).open(asset, allowUserInteraction = allowUserInteraction)
            .getOrElse { error("Could not parse EPUB: $it") }
    }

    private fun saveCover(bookId: String, bitmap: Bitmap?): String? {
        if (bitmap == null) return null
        val maxWidth = 480
        val maxHeight = 720
        val scale = minOf(1f, maxWidth.toFloat() / bitmap.width, maxHeight.toFloat() / bitmap.height)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        ) else bitmap
        val file = File(File(appContext.filesDir, "covers").apply { mkdirs() }, "$bookId.jpg")
        FileOutputStream(file).use { output ->
            check(resized.compress(Bitmap.CompressFormat.JPEG, 88, output)) { "Could not save cover image" }
            output.fd.sync()
        }
        if (resized !== bitmap) resized.recycle()
        return file.absolutePath
    }

    private fun takePersistentReadGrant(uri: Uri) {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private suspend fun listEpubsInTree(resolver: ContentResolver, treeUri: Uri, onDirectoryScanned: (Int) -> Unit): List<Pair<Uri, String>> {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val pending = ArrayDeque<String>()
        val visited = HashSet<String>()
        val files = mutableListOf<Pair<Uri, String>>()
        pending.add(rootId)
        var visitedDirectories = 0
        while (pending.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            val parentId = pending.removeFirst()
            if (!visited.add(parentId)) continue
            visitedDirectories++
            onDirectoryScanned(visitedDirectories)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            val cursor = resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ),
                null,
                null,
                null
            ) ?: error("This folder could not be read")
            cursor.use {
                val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val id = cursor.getString(idIndex)
                    val name = cursor.getString(nameIndex) ?: continue
                    val mime = cursor.getString(mimeIndex)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        pending.add(id)
                    } else if (name.endsWith(".epub", ignoreCase = true)) {
                        files += DocumentsContract.buildDocumentUriUsingTree(treeUri, id) to name
                    }
                }
            }
        }
        return files
    }

    private fun displayName(resolver: ContentResolver, uri: Uri): String? = resolver.query(
        uri,
        arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }

    private fun folderName(treeUri: Uri): String {
        val root = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
        return displayName(resolver, root)?.takeIf(String::isNotBlank) ?: "Scanned folder"
    }

    private data class ImportCandidate(val uri: Uri, val name: String, val treeUri: String?)

    private sealed interface ImportResult {
        data object Added : ImportResult
        data object Duplicate : ImportResult
        data object Refreshed : ImportResult
    }
}
