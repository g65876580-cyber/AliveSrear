// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RearUpdateInfo(
    val tagName: String,
    val version: String,
    val releaseUrl: String,
    val releaseName: String,
)

/** Reads the repository's public "latest release" endpoint; no account or token is involved. */
object RearUpdateChecker {
    private const val LATEST_URL =
        "https://api.github.com/repos/g65876580-cyber/AliveSrear/releases/latest"
    private val USER_AGENT = "AliveSrear/$MODULE_VERSION (Android)"

    /** Blocking network call; invoke from Dispatchers.IO. Returns null when unreachable/invalid. */
    fun check(): RearUpdateInfo? {
        val connection = URL(LATEST_URL).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 4_500
            connection.readTimeout = 5_500
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("Accept-Encoding", "identity")
            if (connection.responseCode !in 200..299) return null
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(text)
            val tag = json.optString("tag_name").trim()
            val url = json.optString("html_url").trim()
            if (tag.isEmpty() || !url.startsWith("https://github.com/")) return null
            RearUpdateInfo(
                tagName = tag,
                version = tag.removePrefix("v").removePrefix("V"),
                releaseUrl = url,
                releaseName = json.optString("name").ifBlank { tag },
            )
        } catch (_: Throwable) {
            null
        } finally {
            connection.disconnect()
        }
    }

    /** True when [latest] is a higher dotted numeric version than [current]. */
    fun isNewer(latest: String, current: String): Boolean {
        val a = versionParts(latest)
        val b = versionParts(current)
        if (a.isEmpty() || b.isEmpty()) return false
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun versionParts(value: String): List<Int> {
        val cleaned = value.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        return cleaned.split('.').map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
    }
}

class RearUpdateStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun lastCheckedAt(): Long = prefs.getLong(KEY_CHECKED_AT, 0L)

    fun cachedInfo(): RearUpdateInfo? {
        val tag = prefs.getString(KEY_TAG, null)?.takeIf { it.isNotBlank() } ?: return null
        val url = prefs.getString(KEY_URL, null)?.takeIf { it.isNotBlank() } ?: return null
        return RearUpdateInfo(
            tagName = tag,
            version = prefs.getString(KEY_VERSION, null)?.takeIf { it.isNotBlank() }
                ?: tag.removePrefix("v"),
            releaseUrl = url,
            releaseName = prefs.getString(KEY_NAME, "").orEmpty(),
        )
    }

    fun shouldAutoCheck(now: Long = System.currentTimeMillis()): Boolean {
        val last = lastCheckedAt()
        return last <= 0L || last > now || now - last >= AUTO_INTERVAL_MS
    }

    fun markChecked(info: RearUpdateInfo?, now: Long = System.currentTimeMillis()) {
        val edit = prefs.edit().putLong(KEY_CHECKED_AT, now)
        if (info != null) {
            edit.putString(KEY_TAG, info.tagName)
                .putString(KEY_VERSION, info.version)
                .putString(KEY_URL, info.releaseUrl)
                .putString(KEY_NAME, info.releaseName)
        }
        edit.apply()
    }

    private companion object {
        const val PREFS_NAME = "rear_update"
        const val KEY_CHECKED_AT = "last_checked_at"
        const val KEY_TAG = "latest_tag"
        const val KEY_VERSION = "latest_version"
        const val KEY_URL = "latest_url"
        const val KEY_NAME = "latest_name"
        const val AUTO_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
