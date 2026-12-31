package com.grimoire.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CatalogBook(
    val title: String,
    val authors: String,
    val year: String?,
    val publisher: String?,
    val language: String?,
    val description: String?,
    val identifier: String?,
    val coverUrl: String?
) {
    val subtitle: String get() = listOfNotNull(authors.takeIf(String::isNotBlank), year, publisher).joinToString(" · ")
}

/** On-demand, low-volume metadata lookup. Results and chosen covers are cached locally. */
class OpenLibraryRepository(context: Context) {
    private val appContext = context.applicationContext

    suspend fun search(title: String, authors: String, identifier: String? = null): List<CatalogBook> = withContext(Dispatchers.IO) {
        val query = listOf(title.trim(), authors.trim()).filter(String::isNotBlank).joinToString(" ")
        val isbn = identifier.orEmpty().filter { it.isDigit() || it.equals('X', ignoreCase = true) }.uppercase()
            .takeIf { it.length == 10 || it.length == 13 }
        require(query.isNotBlank() || isbn != null) { "Add a title, author, or ISBN to search" }
        val fields = "title,author_name,first_publish_year,cover_i,publisher,language,isbn"
        fun searchUrl(q: String) = "https://openlibrary.org/search.json?q=${encode(q)}&fields=$fields&limit=12"
        val isbnResults = isbn?.let { request(searchUrl("isbn:$it")) }
            ?.takeIf { (it.optJSONArray("docs")?.length() ?: 0) > 0 }
        val json = isbnResults ?: if (query.isNotBlank()) request(searchUrl(query)) else return@withContext emptyList()
        val docs = json.optJSONArray("docs") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until docs.length()) {
                val doc = docs.optJSONObject(i) ?: continue
                val resultTitle = doc.optString("title").takeIf(String::isNotBlank) ?: continue
                val authorsArray = doc.optJSONArray("author_name")
                val resultAuthors = (0 until (authorsArray?.length() ?: 0)).mapNotNull { authorsArray?.optString(it)?.takeIf(String::isNotBlank) }.joinToString("; ")
                val publishers = doc.optJSONArray("publisher")
                val languages = doc.optJSONArray("language")
                val isbns = doc.optJSONArray("isbn")
                val coverId = doc.optInt("cover_i", 0).takeIf { it > 0 }
                add(CatalogBook(
                    title = resultTitle,
                    authors = resultAuthors,
                    year = doc.optInt("first_publish_year", 0).takeIf { it > 0 }?.toString(),
                    publisher = publishers?.optString(0)?.takeIf(String::isNotBlank),
                    language = languages?.optString(0)?.takeIf(String::isNotBlank),
                    description = null,
                    identifier = isbns?.optString(0)?.takeIf(String::isNotBlank),
                    coverUrl = coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg?default=false" }
                ))
            }
        }
    }

    suspend fun cacheCover(bookId: String, coverUrl: String?): String? = withContext(Dispatchers.IO) {
        if (coverUrl == null) return@withContext null
        val connection = URL(coverUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("User-Agent", "Grimoire Android reader")
        try {
            connection.connect()
            check(connection.responseCode in 200..299) { "Cover image could not be downloaded" }
            check(connection.contentType?.startsWith("image/", ignoreCase = true) != false) { "The catalog did not return an image" }
            val bytes = connection.inputStream.use { readLimited(it, MAX_COVER_BYTES) }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            check(bounds.outWidth in 1..12_000 && bounds.outHeight in 1..12_000) { "The catalog returned an invalid cover size" }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 960 || bounds.outHeight / sampleSize > 1440) sampleSize *= 2
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sampleSize })
                ?: error("The catalog returned an unreadable cover")
            val resized = resize(bitmap)
            val file = File(File(appContext.filesDir, "covers").apply { mkdirs() }, "$bookId.jpg")
            FileOutputStream(file).use { output ->
                check(resized.compress(Bitmap.CompressFormat.JPEG, 88, output)) { "Could not save cover image" }
                output.fd.sync()
            }
            if (resized !== bitmap) resized.recycle()
            bitmap.recycle()
            file.absolutePath
        } finally {
            connection.disconnect()
        }
    }

    private fun request(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "Grimoire Android reader")
        return try {
            connection.connect()
            check(connection.responseCode in 200..299) { "Open Library lookup failed (${connection.responseCode})" }
            JSONObject(connection.inputStream.use { String(readLimited(it, MAX_JSON_BYTES), Charsets.UTF_8) })
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun readLimited(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            check(output.size() + count <= maxBytes) { "The catalog response is too large" }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun resize(bitmap: Bitmap): Bitmap {
        val scale = minOf(1f, 480f / bitmap.width, 720f / bitmap.height)
        return if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true) else bitmap
    }

    private companion object {
        const val MAX_JSON_BYTES = 2 * 1024 * 1024
        const val MAX_COVER_BYTES = 8 * 1024 * 1024
    }
}
