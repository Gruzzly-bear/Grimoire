package com.grimoire.app.codex

import android.content.ContentResolver
import android.net.Uri
import com.grimoire.app.data.CharacterDao
import com.grimoire.app.data.CharacterEntity
import com.grimoire.app.data.BookDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

data class CharacterDraft(
    val id: String? = null,
    val name: String,
    val aliases: String = "",
    val role: String = "",
    val description: String = "",
    val details: String = "",
    val spoilerWarning: String? = null
)

data class CharacterPack(
    val packId: String,
    val title: String,
    val authors: String,
    val characters: List<CharacterDraft>,
    val universe: String? = null
)

data class CharacterPackLibrary(val packId: String, val packs: List<CharacterPack>)

sealed interface CharacterPackFile {
    data class Single(val pack: CharacterPack) : CharacterPackFile
    data class Library(val library: CharacterPackLibrary) : CharacterPackFile
}

data class PackImportResult(val added: Int, val updated: Int, val preservedEdits: Int, val duplicates: Int)
data class CharacterLibraryImportResult(val books: Int, val added: Int, val updated: Int, val preservedEdits: Int, val duplicates: Int)
data class PackSeriesMember(val bookId: String, val seriesIndex: String?)
data class PackSeriesAssignment(
    val anchorBookId: String,
    val seriesName: String,
    val seriesKey: String?,
    val members: List<PackSeriesMember>
)

class CharacterPackRepository(private val characterDao: CharacterDao) {
    suspend fun readBundled(context: android.content.Context, assetPath: String): CharacterPack = withContext(Dispatchers.IO) {
        require(assetPath.startsWith("codex/packs/") && !assetPath.contains("..")) { "Invalid built-in pack path" }
        context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { parsePack(it.readText()) }
    }

    suspend fun readBundledLibrary(context: android.content.Context, assetPath: String): CharacterPackLibrary = withContext(Dispatchers.IO) {
        require(assetPath.startsWith("codex/packs/") && !assetPath.contains("..")) { "Invalid built-in pack path" }
        context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { parseLibrary(it.readText()) }
    }

    suspend fun saveManual(bookId: String, draft: CharacterDraft, seriesKey: String? = null): CharacterEntity {
        val name = draft.name.trim().requireText("Character name", 120)
        val normalizedName = normalizeName(name)
        val existing = draft.id?.let { characterDao.findAny(it) }
        val scopeKey = existing?.seriesKey ?: seriesKey
        val collision = if (scopeKey != null) characterDao.findByNameInSeries(scopeKey, normalizedName) else characterDao.findByName(bookId, normalizedName)
        require(collision == null || collision.id == existing?.id) { "A character with that name already exists for this book." }
        val entity = CharacterEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            bookId = bookId,
            seriesKey = scopeKey,
            normalizedName = normalizedName,
            name = name,
            aliases = draft.aliases.trim().limit(600),
            role = draft.role.trim().limit(160),
            description = draft.description.trim().limit(4000),
            details = draft.details.trim().limit(4000),
            spoilerWarning = draft.spoilerWarning?.trim()?.takeIf(String::isNotBlank)?.limit(500),
            sourcePackId = existing?.sourcePackId,
            sourcePackCharacterId = existing?.sourcePackCharacterId,
            userEdited = true,
            updatedAt = System.currentTimeMillis()
        )
        characterDao.put(entity)
        return entity
    }

    suspend fun delete(bookId: String, id: String) = characterDao.deleteById(id)

    suspend fun readFromUri(contentResolver: ContentResolver, uri: Uri): CharacterPack {
        val input = contentResolver.openInputStream(uri) ?: error("Could not open the selected character pack")
        return withContext(Dispatchers.IO) { input.use { stream -> parsePack(readLimited(stream)) } }
    }

    suspend fun readAnyFromUri(contentResolver: ContentResolver, uri: Uri): CharacterPackFile {
        val input = contentResolver.openInputStream(uri) ?: error("Could not open the selected character pack")
        return withContext(Dispatchers.IO) {
            input.use {
                val text = readLimited(it)
                val root = JSONObject(text)
                if (root.optString("format") == LIBRARY_FORMAT) CharacterPackFile.Library(parseLibrary(text))
                else CharacterPackFile.Single(parsePack(text))
            }
        }
    }

    suspend fun downloadPack(address: String): CharacterPack = withContext(Dispatchers.IO) {
        val url = URL(address.trim())
        require(url.protocol.equals("https", ignoreCase = true)) { "Character packs must use a secure HTTPS link." }
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Grimoire Android")
        }
        try {
            connection.connect()
            require(connection.url.protocol.equals("https", ignoreCase = true)) { "The pack link redirected to an insecure connection." }
            require(connection.responseCode in 200..299) { "Pack download failed with HTTP ${connection.responseCode}." }
            val declaredLength = connection.contentLengthLong
            require(declaredLength <= MAX_PACK_BYTES || declaredLength < 0) { "This character pack is larger than 2 MB." }
            connection.inputStream.use { stream -> parsePack(readLimited(stream)) }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun importPack(bookId: String, pack: CharacterPack, seriesKey: String? = null): PackImportResult = withContext(Dispatchers.IO) {
        var added = 0
        var updated = 0
        var preservedEdits = 0
        var duplicates = 0
        val entities = mutableListOf<CharacterEntity>()
        for (draft in pack.characters) {
            val packCharacterId = draft.id ?: error("Every character in a pack needs a stable id.")
            val normalizedName = normalizeName(draft.name)
            val byPackId = if (seriesKey != null) characterDao.findPackCharacterInSeries(seriesKey, pack.packId, packCharacterId) else characterDao.findPackCharacter(bookId, pack.packId, packCharacterId)
            val byName = if (seriesKey != null) characterDao.findByNameInSeries(seriesKey, normalizedName) else characterDao.findByName(bookId, normalizedName)
            val current = byPackId ?: byName
            if (current?.userEdited == true) {
                preservedEdits++
                continue
            }
            if (byName != null && byPackId == null && byName.sourcePackId != pack.packId) {
                duplicates++
                continue
            }
            if (byName != null && byPackId != null && byName.id != byPackId.id) {
                duplicates++
                continue
            }
            if (byPackId != null) updated++ else added++
            entities += CharacterEntity(
                id = current?.id ?: UUID.randomUUID().toString(),
                bookId = bookId,
                seriesKey = seriesKey,
                normalizedName = normalizedName,
                name = draft.name.trim(),
                aliases = draft.aliases.trim(),
                role = draft.role.trim(),
                description = draft.description.trim(),
                details = draft.details.trim(),
                spoilerWarning = draft.spoilerWarning?.trim()?.takeIf(String::isNotBlank),
                sourcePackId = pack.packId,
                sourcePackCharacterId = packCharacterId,
                userEdited = false,
                updatedAt = System.currentTimeMillis()
            )
        }
        characterDao.putAll(entities)
        PackImportResult(added, updated, preservedEdits, duplicates)
    }

    suspend fun importLibrary(
        library: CharacterPackLibrary,
        assignments: Map<String, PackSeriesAssignment>,
        bookDao: BookDao
    ): CharacterLibraryImportResult {
        var added = 0
        var updated = 0
        var preservedEdits = 0
        var duplicates = 0
        var books = 0
        for (pack in library.packs) {
            val assignment = assignments[pack.packId] ?: continue
            assignment.members.forEach { member ->
                val book = bookDao.findById(member.bookId)
                if (book?.series.isNullOrBlank()) {
                    bookDao.updateSeriesIfBlank(member.bookId, assignment.seriesName, member.seriesIndex)
                }
            }
            val result = importPack(assignment.anchorBookId, pack, assignment.seriesKey)
            books++
            added += result.added
            updated += result.updated
            preservedEdits += result.preservedEdits
            duplicates += result.duplicates
        }
        return CharacterLibraryImportResult(books, added, updated, preservedEdits, duplicates)
    }

    private fun parsePack(text: String): CharacterPack {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "This file is not a Grimoire character pack." }
        require(root.optInt("schemaVersion", -1) == 1) { "This character pack version is not supported." }
        val packId = root.optString("packId").trim().requireText("Pack id", 100)
        val title = root.optString("bookTitle").trim().requireText("Book title", 300)
        val authors = root.optString("authors").trim().limit(300)
        val array = root.optJSONArray("characters") ?: error("The pack does not contain a character list.")
        require(array.length() in 1..MAX_CHARACTERS) { "A character pack must contain between 1 and $MAX_CHARACTERS characters." }
        val seenIds = mutableSetOf<String>()
        val seenNames = mutableSetOf<String>()
        val characters = (0 until array.length()).map { index ->
            val item = array.optJSONObject(index) ?: error("Character ${index + 1} is not valid JSON.")
            val id = item.optString("id").trim().requireText("Character id", 100)
            require(seenIds.add(id)) { "The pack contains duplicate character ids." }
            val name = item.optString("name").trim().requireText("Character name", 120)
            require(seenNames.add(normalizeName(name))) { "The pack contains duplicate character names." }
            CharacterDraft(
                id = id,
                name = name,
                aliases = item.optString("aliases").limit(600),
                role = item.optString("role").limit(160),
                description = item.optString("description").limit(4000),
                details = item.optString("details").limit(4000),
                spoilerWarning = item.optString("spoilerWarning").takeIf(String::isNotBlank)?.limit(500)
            )
        }
        return CharacterPack(packId, title, authors, characters, root.optString("universe").takeIf(String::isNotBlank))
    }

    private fun parseLibrary(text: String): CharacterPackLibrary {
        val root = JSONObject(text)
        require(root.optString("format") == LIBRARY_FORMAT) { "This is not a Grimoire character-pack library." }
        require(root.optInt("schemaVersion", -1) == 1) { "This character-pack library version is not supported." }
        val packId = root.optString("packId").trim().requireText("Pack id", 100)
        val array = root.optJSONArray("books") ?: error("The LitRPG library has no book sections.")
        require(array.length() in 1..100) { "A pack library must contain between 1 and 100 book sections." }
        val packs = (0 until array.length()).map { index ->
            val item = array.optJSONObject(index) ?: error("Book section ${index + 1} is not valid JSON.")
            val characters = item.optJSONArray("characters") ?: error("Book section ${index + 1} has no characters.")
            parsePack(JSONObject()
                .put("format", FORMAT)
                .put("schemaVersion", 1)
                .put("packId", item.optString("packId"))
                .put("bookTitle", item.optString("bookTitle"))
                .put("authors", item.optString("authors"))
                .put("universe", item.optString("universe"))
                .put("characters", characters)
                .toString())
        }
        require(packs.sumOf { it.characters.size } <= MAX_LIBRARY_CHARACTERS) { "This pack library has too many character entries." }
        require(packs.map { it.packId }.toSet().size == packs.size) { "This library contains duplicate book pack ids." }
        return CharacterPackLibrary(packId, packs)
    }

    private fun readLimited(stream: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            require(output.size() + count <= MAX_PACK_BYTES) { "This character pack is larger than 2 MB." }
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun normalizeName(name: String): String = Normalizer.normalize(name.trim(), Normalizer.Form.NFKC).lowercase(Locale.ROOT)

    private fun String.requireText(label: String, maxLength: Int): String {
        require(isNotBlank()) { "$label is required." }
        require(length <= maxLength) { "$label is too long." }
        return this
    }

    private fun String.limit(maxLength: Int): String = take(maxLength)

    companion object {
        const val FORMAT = "grimoire-character-pack"
        const val LIBRARY_FORMAT = "grimoire-character-pack-library"
        private const val MAX_PACK_BYTES = 2 * 1024 * 1024
        private const val MAX_CHARACTERS = 500
        private const val MAX_LIBRARY_CHARACTERS = 2_000
    }
}
