package com.devjhawar.myhabits

import android.content.Context
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

internal const val ProjectUrl = "https://github.com/DEVJHAWAR11/my-habits"
private const val LatestReleaseUrl = "https://api.github.com/repos/DEVJHAWAR11/my-habits/releases/latest"

internal data class ReleaseUpdate(val tag: String, val downloadUrl: String?)

internal data class UpdateStatus(
    val release: ReleaseUpdate?,
    val checked: Boolean,
    val dismissedTag: String?,
    val checking: Boolean = false,
) {
    val banner: ReleaseUpdate? get() = release?.takeUnless { it.tag == dismissedTag }
}

internal class UpdateChecker(context: Context) {
    private val preferences = context.getSharedPreferences("release_updates", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(cachedStatus())
    val status = state.asStateFlow()

    fun dismiss(tag: String) {
        preferences.edit().putString("dismissed_tag", tag).apply()
        state.update { it.copy(dismissedTag = tag) }
    }

    suspend fun check(force: Boolean = false) = withContext(Dispatchers.IO) {
        CheckLock.withLock {
            val now = System.currentTimeMillis()
            val lastCheck = preferences.getLong("last_check", 0)
            if (!force && now - lastCheck in 0L until TimeUnit.HOURS.toMillis(6)) {
                state.update { cachedStatus() }
                return@withLock
            }
            preferences.edit().putLong("last_check", now).apply()
            state.update { it.copy(checking = true) }
            try {
                val release = fetchRelease()
                preferences.edit()
                    .putString("latest_tag", release.tag)
                    .putString("download_url", release.downloadUrl)
                    .apply()
                state.update { it.copy(release = release.takeIf { isNewer(it.tag) }, checked = true) }
            } catch (_: IOException) {
                // Keep the last successful result if GitHub cannot be reached.
            } catch (_: JSONException) {
                // Ignore incomplete release metadata.
            } finally {
                state.update { it.copy(checking = false) }
            }
        }
    }

    private fun cachedStatus(): UpdateStatus {
        val tag = preferences.getString("latest_tag", null)
        return UpdateStatus(
            release = tag?.takeIf(::isNewer)?.let { ReleaseUpdate(it, preferences.getString("download_url", null)) },
            checked = tag != null,
            dismissedTag = preferences.getString("dismissed_tag", null),
        )
    }

    private fun fetchRelease(): ReleaseUpdate {
        val connection = URL(LatestReleaseUrl).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "My-Habits/${BuildConfig.VERSION_NAME}")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub release unavailable")
            val release = connection.inputStream.bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
            val tag = release.getString("tag_name")
            if (versionParts(tag) == null) throw JSONException("Invalid release version")
            val assets = release.optJSONArray("assets")
            for (index in 0 until (assets?.length() ?: 0)) {
                val asset = assets?.optJSONObject(index) ?: continue
                if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                    val url = asset.optString("browser_download_url").takeIf { it.startsWith("https://") }
                    return ReleaseUpdate(tag, url)
                }
            }
            return ReleaseUpdate(tag, null)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private val CheckLock = Mutex()
    }
}

private fun isNewer(tag: String): Boolean {
    val latest = versionParts(tag) ?: return false
    val installed = versionParts(BuildConfig.VERSION_NAME) ?: return false
    for (index in 0 until maxOf(latest.size, installed.size)) {
        val comparison = latest.getOrElse(index) { 0 }.compareTo(installed.getOrElse(index) { 0 })
        if (comparison != 0) return comparison > 0
    }
    return false
}

private fun versionParts(version: String): List<Int>? {
    val parts = version.removePrefix("v").split('.')
    return parts.map { part -> part.toIntOrNull()?.takeIf { it >= 0 } ?: return null }
}
