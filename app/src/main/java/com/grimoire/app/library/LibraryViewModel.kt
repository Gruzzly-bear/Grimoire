package com.grimoire.app.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.grimoire.app.data.BookEntity
import com.grimoire.app.data.AnnotationEntity
import com.grimoire.app.data.BookCollectionEntity
import com.grimoire.app.data.CollectionEntity
import com.grimoire.app.data.EpubImportRepository
import com.grimoire.app.data.GrimoireDatabase
import com.grimoire.app.data.ImportReport
import com.grimoire.app.data.ImportProgress
import com.grimoire.app.data.MetadataRepairReport
import com.grimoire.app.data.SeriesMetadataResolver
import com.grimoire.app.data.ScannedFolderEntity
import com.grimoire.app.data.ReadingSessionEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LibraryUiState(
    val books: List<BookEntity> = emptyList(),
    val annotations: List<AnnotationEntity> = emptyList(),
    val collections: List<CollectionEntity> = emptyList(),
    val memberships: List<BookCollectionEntity> = emptyList(),
    val scannedFolders: List<ScannedFolderEntity> = emptyList(),
    val readingSessions: List<ReadingSessionEntity> = emptyList(),
    val isImporting: Boolean = false,
    val message: String? = null,
    val importProgress: ImportProgress? = null,
    val completedImport: ImportReport? = null,
    val metadataRepairReport: MetadataRepairReport? = null
)

private data class LibraryBaseState(
    val books: List<BookEntity>,
    val isImporting: Boolean,
    val message: String?,
    val progress: ImportProgress?,
    val completedImport: ImportReport?
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = GrimoireDatabase.get(application).bookDao()
    private val database = GrimoireDatabase.get(application)
    private val repository = EpubImportRepository(application, dao, database.scannedFolderDao())
    private val importing = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val message = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val progress = kotlinx.coroutines.flow.MutableStateFlow<ImportProgress?>(null)
    private val completedImport = kotlinx.coroutines.flow.MutableStateFlow<ImportReport?>(null)
    private val metadataRepairReport = kotlinx.coroutines.flow.MutableStateFlow<MetadataRepairReport?>(null)

    private val baseState = combine(repository.observeBooks(), importing, message, progress, completedImport) { books, isImporting, notice, importProgress, report ->
        LibraryBaseState(books, isImporting, notice, importProgress, report)
    }
    private val libraryState = combine(
        baseState,
        database.annotationDao().observeAll(),
        database.collectionDao().observeAll(),
        database.collectionDao().observeMemberships(),
        database.scannedFolderDao().observeAll()
    ) { base, annotations, collections, memberships, scannedFolders ->
        LibraryUiState(
            books = base.books,
            annotations = annotations,
            collections = collections,
            memberships = memberships,
            scannedFolders = scannedFolders,
            isImporting = base.isImporting,
            message = base.message,
            importProgress = base.progress,
            completedImport = base.completedImport
        )
    }
    private val stateWithSessions = combine(libraryState, database.readingSessionDao().observeAll()) { current, sessions ->
        current.copy(readingSessions = sessions)
    }
    val state: StateFlow<LibraryUiState> = combine(stateWithSessions, metadataRepairReport) { current, repairReport ->
        current.copy(metadataRepairReport = repairReport)
    // Keep the last Room-backed library snapshot warm while the Activity is
    // temporarily backgrounded (for example, while leaving and returning from
    // system/app options). WhileSubscribed tears down these queries after five
    // seconds and forces a full cold emission when the screen is resumed.
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LibraryUiState())

    fun importDocuments(uris: List<Uri>) = import("Importing selected EPUBs…") { progress -> repository.importDocuments(uris, progress) }

    fun importTree(uri: Uri) = import("Scanning folder for EPUBs…") { progress -> repository.importTree(uri, progress) }

    fun scanSeries() {
        if (importing.value) return
        viewModelScope.launch {
            importing.value = true
            message.value = "Checking your EPUBs for series information…"
            progress.value = ImportProgress("Checking series information")
            try {
                val report = repository.scanForSeries { progress.value = it }
                message.value = "Series scan complete. Added ${report.assigned} books and merged ${report.normalized} series names. ${report.noMatch} books had no clear match${if (report.failed > 0) ", and ${report.failed} could not be checked" else ""}."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Series scan could not finish. ${error.message ?: "Please try again."}"
            } finally {
                importing.value = false
                progress.value = null
            }
        }
    }

    fun previewMetadataRepairs() {
        if (importing.value) return
        viewModelScope.launch {
            importing.value = true
            metadataRepairReport.value = null
            message.value = "Checking embedded metadata in your EPUBs…"
            progress.value = ImportProgress("Reading embedded book details")
            try {
                val report = repository.previewMetadataRepairs { progress.value = it }
                metadataRepairReport.value = report
                message.value = "Metadata scan finished. ${report.items.size} books have safe fixes ready to review."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Metadata scan could not finish. ${error.message ?: "Please try again."}"
            } finally {
                importing.value = false
                progress.value = null
            }
        }
    }

    fun applyMetadataRepairs() {
        val report = metadataRepairReport.value ?: return
        if (importing.value) return
        viewModelScope.launch {
            importing.value = true
            message.value = "Applying safe metadata fixes…"
            progress.value = ImportProgress("Saving metadata fixes", total = report.items.size)
            try {
                val count = repository.applyMetadataRepairs(report)
                message.value = "Fixed metadata for $count ${if (count == 1) "book" else "books"}."
                metadataRepairReport.value = null
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Some metadata fixes could not be saved. ${error.message ?: "Please try again."}"
            } finally {
                importing.value = false
                progress.value = null
            }
        }
    }

    fun dismissMetadataRepairPreview() { metadataRepairReport.value = null }

    fun exportMetadataList(uri: Uri) {
        if (importing.value) return
        viewModelScope.launch {
            importing.value = true
            message.value = "Exporting book metadata…"
            progress.value = ImportProgress("Preparing metadata list")
            try {
                val books = dao.allForBackup()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                        writer.write("Title,Authors,Series,Publisher,Identifier,Universe,Genre,Tags\r\n")
                        books.forEachIndexed { index, book ->
                            writer.write(listOf(book.title, book.authors, book.series, book.publisher, book.identifier, book.universe, book.genre, book.tags)
                                .joinToString(",") { csvCell(it.orEmpty()) })
                            writer.write("\r\n")
                            if (index % 50 == 0) progress.value = ImportProgress("Writing metadata list", index + 1, books.size)
                        }
                    } ?: error("Could not write the CSV file")
                }
                message.value = "Exported metadata for ${books.size} books. No file paths or reading data were included."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Metadata export could not finish. ${error.message ?: "Please try again."}"
            } finally {
                importing.value = false
                progress.value = null
            }
        }
    }

    private fun csvCell(value: String): String {
        val safeValue = if (value.trimStart().startsWithAny("=", "+", "-", "@")) "'$value" else value
        return "\"${safeValue.replace("\"", "\"\"")}\""
    }

    private fun String.startsWithAny(vararg prefixes: String): Boolean = prefixes.any(::startsWith)

    fun organizeSeries(books: List<BookEntity>, seriesName: String, genre: String, tags: String, customGroup: String, universe: String) {
        val name = seriesName.trim().take(120)
        if (name.isBlank() || books.isEmpty() || importing.value) return
        viewModelScope.launch {
            importing.value = true
            message.value = "Saving series organization…"
            try {
                val cleanedGenre = genre.trim().take(80).ifBlank { null }
                val cleanedTags = tags.split(',').map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }.joinToString(", ").take(500).ifBlank { null }
                val cleanedGroup = customGroup.trim().take(100).ifBlank { null }
                val cleanedUniverse = universe.trim().take(120).ifBlank { null }
                val newSeriesKey = SeriesMetadataResolver.seriesKey(name).orEmpty()
                val oldSeriesKeys = books.flatMap { book ->
                    listOfNotNull(
                        SeriesMetadataResolver.seriesKey(book.series, book.authors),
                        book.series?.let(SeriesMetadataResolver::normalizeIdentity)
                    )
                }.distinct()
                database.withTransaction {
                    val selectedIds = books.map(BookEntity::id).toSet()
                    val otherBooks = database.bookDao().allForBackup().filterNot { it.id in selectedIds }
                    books.forEach { book ->
                        val numberFromLabel = book.series?.let { SeriesMetadataResolver.infer(it)?.index }
                        database.bookDao().updateSeriesOrganization(book.id, name, book.seriesIndex ?: numberFromLabel, cleanedGenre, cleanedTags, cleanedGroup, cleanedUniverse)
                    }
                    oldSeriesKeys.filter { oldKey -> oldKey != newSeriesKey && otherBooks.none { SeriesMetadataResolver.seriesKey(it.series, it.authors) == oldKey } }
                        .forEach { database.characterDao().renameSeriesKey(it, newSeriesKey) }
                }
                message.value = "Updated series details for ${books.size} books."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Series changes could not be saved. ${error.message ?: "Please try again."}"
            } finally {
                importing.value = false
            }
        }
    }

    fun batchEditBooks(books: List<BookEntity>, authors: String, genre: String, seriesName: String, universe: String) {
        if (books.isEmpty() || importing.value) return
        viewModelScope.launch {
            importing.value = true
            message.value = "Saving selected book metadata…"
            try {
                val cleanAuthors = authors.trim().take(300).ifBlank { null }
                val cleanGenre = genre.trim().take(80).ifBlank { null }
                val cleanSeries = seriesName.trim().take(120).ifBlank { null }
                val cleanUniverse = universe.trim().take(120).ifBlank { null }
                database.withTransaction {
                    books.forEach { book ->
                        database.bookDao().updateBatchSeriesMetadata(book.id, cleanAuthors, cleanSeries, cleanGenre, cleanUniverse)
                    }
                }
                message.value = "Applied metadata to ${books.size} books."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Selected book changes could not be saved. ${error.message ?: "Please try again."}"
            } finally {
                importing.value = false
            }
        }
    }

    fun acknowledgeImport() { completedImport.value = null }

    fun relink(bookId: String, uri: Uri) {
        if (importing.value) return
        viewModelScope.launch {
            importing.value = true
            message.value = "Checking the selected EPUB…"
            progress.value = null
            completedImport.value = null
            try {
                repository.relink(bookId, uri)
                message.value = "Book location updated"
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Could not update the book location. ${error.message ?: "Please choose another EPUB."}"
            } finally {
                importing.value = false
            }
        }
    }

    fun clearMessage() {
        message.value = null
    }

    fun createCollection(name: String) = viewModelScope.launch {
        val cleaned = name.trim()
        if (cleaned.isNotBlank()) database.collectionDao().create(CollectionEntity(java.util.UUID.randomUUID().toString(), cleaned, System.currentTimeMillis()))
    }

    fun setBookCollection(bookId: String, collectionId: String, selected: Boolean) = viewModelScope.launch {
        if (selected) database.collectionDao().addBook(BookCollectionEntity(bookId, collectionId))
        else database.collectionDao().removeBook(bookId, collectionId)
    }

    fun deleteCollection(collectionId: String) = viewModelScope.launch { database.collectionDao().delete(collectionId) }

    fun saveAnnotationNote(annotationId: String, note: String) = viewModelScope.launch { database.annotationDao().saveNote(annotationId, note.trim().ifBlank { null }) }

    fun deleteAnnotation(annotationId: String) = viewModelScope.launch { database.annotationDao().delete(annotationId) }

    private fun import(startMessage: String, operation: suspend ((ImportProgress) -> Unit) -> ImportReport) {
        if (importing.value) return
        viewModelScope.launch {
            importing.value = true
            message.value = startMessage
            progress.value = ImportProgress(startMessage)
            completedImport.value = null
            try {
                val result = operation { progress.value = it }
                val importedText = "Added ${result.added} book${if (result.added == 1) "" else "s"}"
                val refreshedText = if (result.refreshedCovers > 0) ", restored ${result.refreshedCovers} cover${if (result.refreshedCovers == 1) "" else "s"}" else ""
                val duplicateText = if (result.duplicates > 0) ", skipped ${result.duplicates} duplicate${if (result.duplicates == 1) "" else "s"}" else ""
                val failureText = if (result.failed.isNotEmpty()) ", ${result.failed.size} failed" else ""
                message.value = importedText + refreshedText + duplicateText + failureText
                if (result.failed.isNotEmpty()) message.value += ". ${result.failed.take(3).joinToString(". ")}"
                completedImport.value = result
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message.value = "Import could not finish. ${error.message ?: "Please try again."}"
            } finally {
                importing.value = false
                progress.value = null
            }
        }
    }
}
