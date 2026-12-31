package com.grimoire.app.update

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class GrimoireRelease(
    val version: String,
    val pageUrl: String,
    val apkUrl: String?
)

internal object AppUpdateRepository {
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/gruzzly-bear/Grimoire/releases/latest"

    fun latestRelease(): GrimoireRelease {
        val connection = URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        connection.setRequestProperty("User-Agent", "Grimoire-Android")
        return try {
            check(connection.responseCode in 200..299) { "GitHub returned HTTP ${connection.responseCode}" }
            val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val release = JSONObject(response)
            val assets = release.optJSONArray("assets")
            val apkUrl = (0 until (assets?.length() ?: 0)).asSequence()
                .mapNotNull { assets?.optJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                ?.optString("browser_download_url")
                ?.takeIf(String::isNotBlank)
            GrimoireRelease(
                version = release.optString("tag_name").removePrefix("v").takeIf(String::isNotBlank)
                    ?: error("The latest release has no version tag"),
                pageUrl = release.optString("html_url").takeIf(String::isNotBlank)
                    ?: error("The latest release has no GitHub page"),
                apkUrl = apkUrl
            )
        } finally {
            connection.disconnect()
        }
    }
}

internal fun isNewerGrimoireVersion(candidate: String, installed: String): Boolean {
    fun parse(version: String): List<Int>? = version.trim().removePrefix("v").split('.').takeIf { parts ->
        parts.isNotEmpty() && parts.all { part -> part.toIntOrNull() != null }
    }?.map(String::toInt)

    val newerParts = parse(candidate) ?: return false
    val installedParts = parse(installed) ?: return false
    for (index in 0 until maxOf(newerParts.size, installedParts.size)) {
        val newer = newerParts.getOrElse(index) { 0 }
        val current = installedParts.getOrElse(index) { 0 }
        if (newer != current) return newer > current
    }
    return false
}
