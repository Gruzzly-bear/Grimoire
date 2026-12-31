package com.grimoire.app.data

import java.security.MessageDigest
import java.util.Base64

/** A stored series wins over title inference, except when it merely repeats the book title. */
internal data class SeriesMatchInput(
    val id: String,
    val title: String,
    val sourceName: String?,
    val authors: String,
    val series: String?,
    val seriesIndex: String?
) {
    fun displaySeries(): SeriesMetadata? {
        val inferred = SeriesMetadataResolver.infer(title, sourceName, authors)
        val current = SeriesMetadataResolver.canonicalSeriesName(series, authors)
            ?.takeUnless(SeriesMetadataResolver::isPlaceholderSeries)
        val titleIsSeries = current != null &&
            SeriesMetadataResolver.normalizeIdentity(current) == SeriesMetadataResolver.normalizeIdentity(title)
        return when {
            inferred != null && (current == null || titleIsSeries) -> SeriesMetadata(inferred.name, seriesIndex ?: inferred.index)
            current != null -> SeriesMetadata(
                current,
                seriesIndex ?: inferred?.takeIf {
                    SeriesMetadataResolver.normalizeIdentity(it.name) == SeriesMetadataResolver.normalizeIdentity(current)
                }?.index
            )
            else -> null
        }
    }
}

/** Small validated disk cache for the expensive title/series inference pass. */
internal object SeriesMatchCache {
    private const val FORMAT_VERSION = 1

    fun fingerprint(inputs: List<SeriesMatchInput>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputs.sortedBy(SeriesMatchInput::id).forEach { input ->
            listOf(input.id, input.title, input.sourceName, input.authors, input.series, input.seriesIndex).forEach { value ->
                digest.update((value?.let { "1$it" } ?: "0").toByteArray(Charsets.UTF_8))
                digest.update(0.toByte())
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun decode(json: String?, expectedFingerprint: String): Map<String, SeriesMetadata>? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val lines = json.lineSequence().toList()
            val header = lines.firstOrNull()?.split('\t') ?: return null
            if (header.size != 2 || header[0].toIntOrNull() != FORMAT_VERSION || header[1] != expectedFingerprint) return null
            buildMap {
                lines.drop(1).forEach { line ->
                    val columns = line.split('\t')
                    if (columns.size != 3) return@forEach
                    val id = decodeValue(columns[0])?.takeIf(String::isNotBlank) ?: return@forEach
                    val name = decodeValue(columns[1])?.takeIf(String::isNotBlank) ?: return@forEach
                    put(id, SeriesMetadata(name, decodeValue(columns[2])))
                }
            }
        }.getOrNull()
    }

    fun encode(fingerprint: String, matches: Map<String, SeriesMetadata>): String = buildString {
        append(FORMAT_VERSION).append('\t').append(fingerprint).append('\n')
        matches.toSortedMap().forEach { (id, metadata) ->
            append(encodeValue(id)).append('\t')
            append(encodeValue(metadata.name)).append('\t')
            append(encodeValue(metadata.index)).append('\n')
        }
    }

    private fun encodeValue(value: String?): String = value?.let {
        Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray(Charsets.UTF_8))
    } ?: "-"

    private fun decodeValue(value: String): String? = if (value == "-") null else {
        String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
    }
}
