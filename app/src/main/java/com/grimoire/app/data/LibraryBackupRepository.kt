package com.grimoire.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Versioned library metadata backup. EPUB source files remain at their current locations. */
object LibraryBackupRepository {
    private const val FORMAT = "grimoire-library-backup"
    private const val VERSION = 2
    private const val MAX_BACKUP_BYTES = 24_000_000

    suspend fun readLimited(input: InputStream): String = withContext(Dispatchers.IO) {
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = stream.read(buffer)
                if (count < 0) break
                require(output.size() + count <= MAX_BACKUP_BYTES) { "Backup is too large" }
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name())
        }
    }

    suspend fun export(database: GrimoireDatabase): String {
        val root = JSONObject().put("format", FORMAT).put("version", VERSION)
        root.put("books", JSONArray().apply { database.bookDao().allForBackup().forEach { put(it.toJson()) } })
        root.put("annotations", JSONArray().apply { database.annotationDao().allForBackup().forEach { put(it.toJson()) } })
        root.put("characters", JSONArray().apply { database.characterDao().allForBackup().forEach { put(it.toJson()) } })
        root.put("collections", JSONArray().apply { database.collectionDao().allForBackup().forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("createdAt", it.createdAt)) } })
        root.put("memberships", JSONArray().apply { database.collectionDao().allMembershipsForBackup().forEach { put(JSONObject().put("bookId", it.bookId).put("collectionId", it.collectionId)) } })
        root.put("readingSessions", JSONArray().apply { database.readingSessionDao().allForBackup().forEach { put(JSONObject().put("id", it.id).put("bookId", it.bookId).put("startedAt", it.startedAt).put("durationSeconds", it.durationSeconds)) } })
        return root.toString(2)
    }

    suspend fun restore(database: GrimoireDatabase, json: String): Int {
        require(json.length <= 20_000_000) { "Backup is too large" }
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT && root.optInt("version") in 1..VERSION) { "This backup is not supported" }
        val booksJson = root.optJSONArray("books") ?: JSONArray()
        val annotationsJson = root.optJSONArray("annotations") ?: JSONArray()
        val charactersJson = root.optJSONArray("characters") ?: JSONArray()
        val collectionsJson = root.optJSONArray("collections") ?: JSONArray()
        val membershipsJson = root.optJSONArray("memberships") ?: JSONArray()
        val sessionsJson = root.optJSONArray("readingSessions") ?: JSONArray()
        require(booksJson.length() <= 100_000 && annotationsJson.length() <= 1_000_000 && charactersJson.length() <= 1_000_000 && collectionsJson.length() <= 100_000 && membershipsJson.length() <= 1_000_000 && sessionsJson.length() <= 1_000_000) { "Backup contains too many records" }
        var importedBooks = 0
        database.withTransaction {
            val books = database.bookDao()
            val bookIds = mutableMapOf<String, String>()
            val collectionIds = mutableMapOf<String, String>()
            for (index in 0 until booksJson.length()) {
                val saved = booksJson.getJSONObject(index).toBook()
                val existing = books.findById(saved.id) ?: books.findByHash(saved.contentHash)
                val restored = mergeBookForRestore(saved, existing)
                if (existing == null) books.insert(restored) else books.update(restored)
                bookIds[saved.id] = restored.id
                importedBooks++
            }
            for (index in 0 until collectionsJson.length()) {
                val item = collectionsJson.getJSONObject(index)
                val savedId = item.getString("id")
                val name = item.getString("name").trim().take(120)
                require(name.isNotBlank()) { "Collection name is empty" }
                val existing = database.collectionDao().findByName(name)
                val restored = existing ?: CollectionEntity(savedId, name, item.optLong("createdAt"))
                if (existing == null) database.collectionDao().create(restored)
                collectionIds[savedId] = restored.id
            }
            for (index in 0 until annotationsJson.length()) {
                val saved = annotationsJson.getJSONObject(index).toAnnotation()
                bookIds[saved.bookId]?.let { database.annotationDao().upsert(saved.copy(bookId = it)) }
            }
            for (index in 0 until charactersJson.length()) {
                val saved = charactersJson.getJSONObject(index).toCharacter()
                bookIds[saved.bookId]?.let { database.characterDao().put(saved.copy(bookId = it)) }
            }
            for (index in 0 until membershipsJson.length()) {
                val item = membershipsJson.getJSONObject(index)
                val bookId = bookIds[item.getString("bookId")] ?: continue
                val collectionId = collectionIds[item.getString("collectionId")] ?: continue
                database.collectionDao().addBook(BookCollectionEntity(bookId, collectionId))
            }
            for (index in 0 until sessionsJson.length()) {
                val item = sessionsJson.getJSONObject(index)
                val bookId = bookIds[item.getString("bookId")] ?: continue
                database.readingSessionDao().insertIfMissing(ReadingSessionEntity(
                    id = item.getString("id"),
                    bookId = bookId,
                    startedAt = item.getLong("startedAt"),
                    durationSeconds = item.getLong("durationSeconds").coerceAtLeast(0L)
                ))
            }
        }
        return importedBooks
    }

    private fun BookEntity.toJson() = JSONObject()
        .put("id", id).put("title", title).put("authors", authors).put("sourceUri", sourceUri.jsonValue())
        .put("sourceTreeUri", sourceTreeUri.jsonValue()).put("sourceDisplayName", sourceDisplayName.jsonValue())
        .put("sourceAvailable", sourceAvailable.jsonValue()).put("filePath", filePath).put("contentHash", contentHash)
        .put("importedAt", importedAt).put("lastOpenedAt", lastOpenedAt.jsonValue()).put("locatorJson", locatorJson.jsonValue())
        .put("preferencesJson", preferencesJson.jsonValue()).put("publisher", publisher.jsonValue()).put("published", published.jsonValue())
        .put("language", language.jsonValue()).put("description", description.jsonValue()).put("identifier", identifier.jsonValue())
        .put("series", series.jsonValue()).put("seriesIndex", seriesIndex.jsonValue())
        .put("genre", genre.jsonValue()).put("tags", tags.jsonValue()).put("seriesGroup", seriesGroup.jsonValue())
        .put("universe", universe.jsonValue())

    private fun JSONObject.toBook() = BookEntity(
        id = getString("id"), title = getString("title"), authors = optString("authors"),
        sourceUri = nullableString("sourceUri"), sourceTreeUri = nullableString("sourceTreeUri"), sourceDisplayName = nullableString("sourceDisplayName"),
        sourceAvailable = nullableBoolean("sourceAvailable"), filePath = optString("filePath"), contentHash = getString("contentHash"),
        importedAt = getLong("importedAt"), lastOpenedAt = nullableLong("lastOpenedAt"), locatorJson = nullableString("locatorJson"),
        preferencesJson = nullableString("preferencesJson"), publisher = nullableString("publisher"), published = nullableString("published"),
        language = nullableString("language"), description = nullableString("description"), identifier = nullableString("identifier"),
        series = nullableString("series"), seriesIndex = nullableString("seriesIndex"),
        genre = nullableString("genre"), tags = nullableString("tags"), seriesGroup = nullableString("seriesGroup"),
        universe = nullableString("universe")
    )

    private fun AnnotationEntity.toJson() = JSONObject().put("id", id).put("bookId", bookId).put("locatorJson", locatorJson).put("kind", kind).put("selectedText", selectedText.jsonValue()).put("note", note.jsonValue()).put("color", color).put("createdAt", createdAt)
    private fun JSONObject.toAnnotation() = AnnotationEntity(getString("id"), getString("bookId"), getString("locatorJson"), getString("kind"), nullableString("selectedText"), nullableString("note"), optInt("color"), getLong("createdAt"))
    private fun CharacterEntity.toJson() = JSONObject().put("id", id).put("bookId", bookId).put("seriesKey", seriesKey.jsonValue()).put("normalizedName", normalizedName).put("name", name).put("aliases", aliases).put("role", role).put("description", description).put("details", details).put("spoilerWarning", spoilerWarning.jsonValue()).put("sourcePackId", sourcePackId.jsonValue()).put("sourcePackCharacterId", sourcePackCharacterId.jsonValue()).put("userEdited", userEdited).put("updatedAt", updatedAt)
    private fun JSONObject.toCharacter() = CharacterEntity(
        id = getString("id"), bookId = getString("bookId"), seriesKey = nullableString("seriesKey"),
        normalizedName = getString("normalizedName"), name = getString("name"), aliases = optString("aliases"), role = optString("role"),
        description = optString("description"), details = optString("details"), spoilerWarning = nullableString("spoilerWarning"),
        sourcePackId = nullableString("sourcePackId"), sourcePackCharacterId = nullableString("sourcePackCharacterId"),
        userEdited = optBoolean("userEdited"), updatedAt = optLong("updatedAt")
    )
    private fun String?.jsonValue(): Any = this ?: JSONObject.NULL
    private fun Long?.jsonValue(): Any = this ?: JSONObject.NULL
    private fun Boolean?.jsonValue(): Any = this ?: JSONObject.NULL
    private fun JSONObject.nullableString(key: String): String? = if (isNull(key)) null else optString(key).takeIf(String::isNotEmpty)
    private fun JSONObject.nullableLong(key: String): Long? = if (isNull(key)) null else optLong(key)
    private fun JSONObject.nullableBoolean(key: String): Boolean? = if (isNull(key)) null else optBoolean(key)
}
